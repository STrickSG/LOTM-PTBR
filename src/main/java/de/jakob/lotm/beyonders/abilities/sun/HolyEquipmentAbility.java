package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HolyEquipmentAbility extends SelectableAbility {

    public static final String TIER = "lotm_holy_tier";
    public static final String OWNER = "lotm_holy_owner";
    private static final int BOUND_SEQUENCE = 4;
    private static final int COLOR = 0xffd04f;

    public HolyEquipmentAbility(String id) {
        super(id, 20 * 60 * 5);
        canBeUsedByNPC = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(60, 90, 120, 180, 600));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("sun", 4);
    }

    @Override
    protected float getSpiritualityCost() {
        return 1000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        String[] names = new String[5];
        for (int t = 0; t <= 4; t++) names[t] = "ability.lotmcraft.holy_equipment.tier_" + t;
        return names;
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        List<String> out = new ArrayList<>();
        for (int t = Math.max(0, sequence); t <= 4; t++) out.add("ability.lotmcraft.holy_equipment.tier_" + t);
        return out.toArray(String[]::new);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        int tier = Math.max(0, seq) + selected;
        if (tier > 4) return;

        ServerPlayer receiver = player;
        if (seq < BOUND_SEQUENCE && AbilityUtil.getTargetEntity(player, 8, 1.5f, true, true) instanceof ServerPlayer aimed
                && AllyUtil.areAllies(player, aimed)) {
            receiver = aimed;
        }
        UUID owner = seq >= BOUND_SEQUENCE ? player.getUUID() : null;

        give(receiver, EquipmentSlot.HEAD, forge(new ItemStack(ModItems.HOLY_HELMET.get()), tier, owner));
        give(receiver, EquipmentSlot.CHEST, forge(new ItemStack(ModItems.HOLY_CHESTPLATE.get()), tier, owner));
        give(receiver, EquipmentSlot.LEGS, forge(new ItemStack(ModItems.HOLY_LEGGINGS.get()), tier, owner));
        give(receiver, EquipmentSlot.FEET, forge(new ItemStack(ModItems.HOLY_BOOTS.get()), tier, owner));
        give(receiver, EquipmentSlot.MAINHAND, forge(new ItemStack(ModItems.HOLY_SWORD.get()), tier, owner));

        FxHandler.playOnBody(serverLevel, "holy_equipment_forge", receiver);
        serverLevel.playSound(null, receiver.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.5f, 1.2f);
        serverLevel.playSound(null, receiver.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 1.4f);
    }

    private static void give(ServerPlayer p, EquipmentSlot slot, ItemStack stack) {
        if (p.getItemBySlot(slot).isEmpty()) p.setItemSlot(slot, stack);
        else if (!p.addItem(stack)) p.drop(stack, false);
    }

    public static double tierFactor(int tier) {
        return switch (tier) {
            case 0 -> 3.0;
            case 1 -> 2.2;
            case 2 -> 1.7;
            case 3 -> 1.3;
            default -> 1.0;
        };
    }

    private static ItemStack forge(ItemStack stack, int tier, UUID owner) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(TIER, tier);
        if (owner != null) tag.putUUID(OWNER, owner);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        double factor = tierFactor(tier);
        if (factor != 1.0) {
            ItemAttributeModifiers base = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            if (base.modifiers().isEmpty()) base = stack.getItem().getDefaultAttributeModifiers(stack);
            ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
            for (ItemAttributeModifiers.Entry e : base.modifiers()) {
                AttributeModifier m = e.modifier();
                boolean scale = m.amount() > 0 && m.operation() == AttributeModifier.Operation.ADD_VALUE;
                builder.add(e.attribute(), scale ? new AttributeModifier(m.id(), m.amount() * factor, m.operation()) : m, e.slot());
            }
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
        }
        List<Component> lore = new ArrayList<>();
        lore.add(Component.translatable("item.lotmcraft.holy_equipment.tier", tier).withColor(COLOR));
        if (owner != null) lore.add(Component.translatable("item.lotmcraft.holy_equipment.bound").withColor(0xb89a60));
        stack.set(DataComponents.LORE, new ItemLore(lore));
        return stack;
    }

    public static boolean isHoly(ItemStack stack) {
        return stack.is(ModItems.HOLY_HELMET.get()) || stack.is(ModItems.HOLY_CHESTPLATE.get()) || stack.is(ModItems.HOLY_LEGGINGS.get())
                || stack.is(ModItems.HOLY_BOOTS.get()) || stack.is(ModItems.HOLY_SWORD.get());
    }

    public static int tierOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(TIER) ? data.copyTag().getInt(TIER) : 4;
    }

    private static UUID ownerOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().hasUUID(OWNER) ? data.copyTag().getUUID(OWNER) : null;
    }

    @SubscribeEvent
    public static void onWearerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity wearer) || wearer.level().isClientSide || wearer.tickCount % 20 != 0) return;
        int strongest = Integer.MAX_VALUE;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = wearer.getItemBySlot(slot);
            if (!isHoly(stack)) continue;
            UUID owner = ownerOf(stack);
            if (owner != null && !owner.equals(wearer.getUUID())) {
                wearer.setItemSlot(slot, ItemStack.EMPTY);
                if (!(wearer instanceof ServerPlayer p) || !p.addItem(stack)) wearer.spawnAtLocation(stack);
                if (wearer instanceof ServerPlayer p) AbilityUtil.sendActionBar(p, Component.translatable("item.lotmcraft.holy_equipment.rejects").withColor(COLOR));
                continue;
            }
            strongest = Math.min(strongest, tierOf(stack));
        }
        if (strongest == Integer.MAX_VALUE) return;

        SunPurity.purifyAtSequence(wearer, strongest, 60);
        wearer.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 15, 0, true, false, false));

        int wearerSeq = BeyonderData.isBeyonder(wearer) ? BeyonderData.getSequence(wearer) : LOTMCraft.NON_BEYONDER_SEQ;
        if (wearerSeq > strongest + 1) {
            wearer.setRemainingFireTicks(Math.max(wearer.getRemainingFireTicks(), 40));
            if (wearer.tickCount % 100 == 0) SunPurity.drainDigestion(wearer, 0.01f);
        }
    }

    @SubscribeEvent
    public static void onSwordHit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getSource().getDirectEntity() != attacker) return;
        if (!attacker.getMainHandItem().is(ModItems.HOLY_SWORD.get())) return;
        LivingEntity target = event.getEntity();
        if (SunPurity.isEvil(target) && !AllyUtil.areAllies(attacker, target)) {
            event.setAmount(event.getAmount() * 2f);
            SunPurity.purify(target, attacker, 40);
        }
    }
}
