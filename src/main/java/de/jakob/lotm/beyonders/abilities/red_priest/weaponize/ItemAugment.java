package de.jakob.lotm.beyonders.abilities.red_priest.weaponize;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Optional;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ItemAugment {

    private static final String TAG = "lotm_augment";

    private ItemAugment() {
    }

    public static boolean isAugmented(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(TAG);
    }

    public static boolean alreadyDeadly(ItemStack stack) {
        if (isAugmented(stack)) return false;
        ItemAttributeModifiers sword = Items.DIAMOND_SWORD.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return attackDamage(stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)) >= attackDamage(sword);
    }

    private static double attackDamage(ItemAttributeModifiers modifiers) {
        double damage = 1;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.attribute().value() == Attributes.ATTACK_DAMAGE.value() && entry.slot().test(EquipmentSlot.MAINHAND)
                    && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) {
                damage += entry.modifier().amount();
            }
        }
        return damage;
    }

    public static void augment(ServerLevel level, ItemStack stack, int ticks) {
        long until = level.getGameTime() + ticks;
        if (isAugmented(stack)) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.getCompound(TAG).putLong("until", until));
            return;
        }
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, level.registryAccess());
        CompoundTag saved = new CompoundTag();
        saved.putLong("until", until);
        remember(stack, DataComponents.ATTRIBUTE_MODIFIERS, "attributes", saved, value -> ItemAttributeModifiers.CODEC.encodeStart(ops, value).result());
        remember(stack, DataComponents.ENCHANTMENT_GLINT_OVERRIDE, "glint", saved, value -> Optional.of(net.minecraft.nbt.ByteTag.valueOf(value)));

        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, Items.DIAMOND_SWORD.components().get(DataComponents.ATTRIBUTE_MODIFIERS));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(TAG, saved));
    }

    private interface Encoder<T> {
        Optional<Tag> encode(T value);
    }

    private static <T> void remember(ItemStack stack, DataComponentType<T> type, String key, CompoundTag saved, Encoder<T> encoder) {
        Optional<? extends T> patched = stack.getComponentsPatch().get(type);
        if (patched == null) return;
        CompoundTag entry = new CompoundTag();
        if (patched.isPresent()) encoder.encode(patched.get()).ifPresent(tag -> entry.put("value", tag));
        else entry.putBoolean("removed", true);
        saved.put(key, entry);
    }

    public static void restore(Level level, ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(TAG)) return;
        CompoundTag saved = data.copyTag().getCompound(TAG);
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, level.registryAccess());

        CompoundTag attributes = saved.getCompound("attributes");
        if (!saved.contains("attributes")) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, stack.getItem().components().get(DataComponents.ATTRIBUTE_MODIFIERS));
        } else if (attributes.getBoolean("removed")) {
            stack.remove(DataComponents.ATTRIBUTE_MODIFIERS);
        } else {
            ItemAttributeModifiers.CODEC.parse(ops, attributes.get("value")).result()
                    .ifPresent(value -> stack.set(DataComponents.ATTRIBUTE_MODIFIERS, value));
        }

        CompoundTag glint = saved.getCompound("glint");
        if (!saved.contains("glint")) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, stack.getItem().components().get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
        } else if (glint.getBoolean("removed")) {
            stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        } else {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, glint.getBoolean("value"));
        }

        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(TAG));
        if (stack.get(DataComponents.CUSTOM_DATA) != null && stack.get(DataComponents.CUSTOM_DATA).isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        }
    }

    private static boolean expired(Level level, ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(TAG) && data.copyTag().getCompound(TAG).getLong("until") <= level.getGameTime();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0) return;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && expired(player.level(), stack)) restore(player.level(), stack);
        }
    }
}
