package de.jakob.lotm.beyonders.artifacts;

import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;
import java.util.Map;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactDurability {
    private static final int BASE_DURABILITY = 100;
    private static final int DURABILITY_PER_SEQUENCE = 50;
    private static final long REGEN_DELAY = 200;
    private static final int REGEN_SECONDS_TO_FULL = 120;
    private static final int HURT_STRAIN = 1;
    private static final float HURT_STRAIN_PER_DAMAGE = 0.5f;
    private static final EquipmentSlot[] HELD_AND_WORN = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ArtifactDurability() {
    }

    public static int max(ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null) return 0;
        return BASE_DURABILITY + DURABILITY_PER_SEQUENCE * (9 - Math.max(0, Math.min(9, data.sequence())));
    }

    public static int get(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_DURABILITY, max(stack));
    }

    private static boolean tracked(ItemStack stack) {
        return ArtifactInfluenceHandler.isArtifact(stack) && !stack.has(ModDataComponents.MANUFACTURED_EXPIRES);
    }

    private static boolean strain(ItemStack stack, long now, int amount) {
        if (!tracked(stack) || amount <= 0) return false;
        int durability = get(stack) - amount;
        stack.set(ModDataComponents.SEALED_ARTIFACT_LAST_STRAIN, now);
        stack.set(ModDataComponents.SEALED_ARTIFACT_DURABILITY, Math.max(0, durability));
        return durability <= 0;
    }

    public static void regen(ItemStack stack, long now) {
        if (!tracked(stack)) return;
        int max = max(stack);
        int durability = get(stack);
        if (durability >= max) return;
        Long last = stack.get(ModDataComponents.SEALED_ARTIFACT_LAST_STRAIN);
        if (last != null && now - last < REGEN_DELAY) return;
        stack.set(ModDataComponents.SEALED_ARTIFACT_DURABILITY, Math.min(max, durability + Math.max(1, max / REGEN_SECONDS_TO_FULL)));
    }

    private static ItemStack remains(ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || SealedArtifactItem.holdsNoCharacteristic(stack)) return ItemStack.EMPTY;
        BeyonderCharacteristicItem characteristic = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(data.pathway(), data.sequence());
        if (characteristic == null) return ItemStack.EMPTY;
        ItemStack result = new ItemStack(characteristic);
        CorruptedCharacteristics.copy(stack, result);
        return result;
    }

    private static void breakEffects(ServerLevel level, Entity at) {
        level.playSound(null, at.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1f, 0.6f);
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.getX(), at.getY() + 1, at.getZ(), 25, 0.3, 0.4, 0.3, 0.03);
    }

    public static void strain(ServerPlayer player, ItemStack stack, int amount) {
        if (!strain(stack, player.level().getGameTime(), amount)) return;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) != stack) continue;
            inventory.setItem(i, remains(stack));
            breakEffects(player.serverLevel(), player);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.broken").withStyle(ChatFormatting.DARK_RED));
            return;
        }
    }

    public static void tickItemEntity(ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || entity.tickCount % 20 != 0) return;
        ItemStack stack = entity.getItem();
        if (!tracked(stack)) return;
        regen(stack, level.getGameTime());
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0) return;
        if (!breaksArtifacts(event.getSource())) return;
        int amount = HURT_STRAIN + Math.round(event.getNewDamage() * HURT_STRAIN_PER_DAMAGE);
        for (EquipmentSlot slot : HELD_AND_WORN) {
            ItemStack stack = player.getItemBySlot(slot);
            if (tracked(stack)) strain(player, stack, amount);
        }
    }

    private static final Map<UUID, Long> LAST_PURIFIED = new ConcurrentHashMap<>();

    public static void purify(LivingEntity entity, int amount) {
        if (!(entity instanceof ServerPlayer player)) return;
        long now = player.level().getGameTime();
        Long last = LAST_PURIFIED.get(player.getUUID());
        if (last != null && now - last < 20 && now >= last) return;
        LAST_PURIFIED.put(player.getUUID(), now);
        for (EquipmentSlot slot : HELD_AND_WORN) {
            ItemStack stack = player.getItemBySlot(slot);
            if (tracked(stack)) strain(player, stack, amount);
        }
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        List<String> flags = event.getInteractionFlags();
        if (flags == null || (!flags.contains("purification") && !flags.contains("purification_holy"))) return;
        double radius = Math.max(1, event.getInteractionRadius());
        Vec3 center = event.getPosition();
        for (ServerPlayer player : event.getLevel().getEntitiesOfClass(ServerPlayer.class, new AABB(center, center).inflate(radius))) {
            if (player == event.getEntity() || player.position().distanceTo(center) > radius) continue;
            purify(player, 2);
        }
    }

    private static boolean breaksArtifacts(DamageSource source) {
        if (source.is(ModDamageTypes.PURIFICATION)) return true;
        return source.getEntity() instanceof LivingEntity attacker && BeyonderData.isBeyonder(attacker) && BeyonderData.getSequence(attacker) <= 0;
    }
}
