package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.ShadowShiftAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.death.SpiritWorldTraversalAbility;
import de.jakob.lotm.beyonders.abilities.demoness.MirrorWorldTraversalAbility;
import de.jakob.lotm.beyonders.abilities.door.BlinkAbility;
import de.jakob.lotm.beyonders.abilities.door.BlinkAfterimageAbility;
import de.jakob.lotm.beyonders.abilities.door.PlayerTeleportationAbility;
import de.jakob.lotm.beyonders.abilities.door.TeleportationAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.door.TravelersDoorAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.LightConcealmentAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CivilizationHandler {
    public static final int REQUIRED_VILLAGERS = 15;
    private static final double VILLAGER_RANGE = 200;
    private static final double FAILURE_RADIUS = 30;
    private static final long FAILURE_DURATION = 20L * 30;
    private static final int ANCHOR_CHECK_TICKS = 100;

    private record TemporaryBlock(ResourceKey<Level> dimension, BlockState state, long expires) {}

    private record FailureZone(UUID caster, ResourceKey<Level> dimension, Vec3 center, long expires) {
        boolean contains(LivingEntity entity) {
            return entity.level().dimension().equals(dimension) && entity.position().distanceToSqr(center) <= FAILURE_RADIUS * FAILURE_RADIUS;
        }
    }

    private static final Map<BlockPos, TemporaryBlock> TEMPORARY = new HashMap<>();
    private static final List<FailureZone> FAILURE_ZONES = new ArrayList<>();

    private CivilizationHandler() {
    }

    public static boolean placeTemporary(ServerLevel level, BlockPos pos, BlockState state, int ticks) {
        BlockState current = level.getBlockState(pos);
        if (!current.isAir() && !current.canBeReplaced()) return false;
        level.setBlockAndUpdate(pos, state);
        TEMPORARY.put(pos.immutable(), new TemporaryBlock(level.dimension(), state, level.getGameTime() + ticks));
        return true;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 10 != 0) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<BlockPos, TemporaryBlock>> iterator = TEMPORARY.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, TemporaryBlock> entry = iterator.next();
            TemporaryBlock block = entry.getValue();
            if (!block.dimension().equals(level.dimension()) || block.expires() > now) continue;
            if (level.getBlockState(entry.getKey()) == block.state()) level.setBlockAndUpdate(entry.getKey(), Blocks.AIR.defaultBlockState());
            iterator.remove();
        }
        FAILURE_ZONES.removeIf(zone -> zone.expires() < now);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        TemporaryBlock block = TEMPORARY.get(event.getPos());
        if (block == null || !block.dimension().equals(level.dimension())) return;
        event.setCanceled(true);
        level.setBlockAndUpdate(event.getPos(), Blocks.AIR.defaultBlockState());
        TEMPORARY.remove(event.getPos());
    }

    public static void createFailureZone(ServerLevel level, LivingEntity caster) {
        FAILURE_ZONES.add(new FailureZone(caster.getUUID(), level.dimension(), caster.position(), level.getGameTime() + FAILURE_DURATION));
    }

    public static boolean blocked(LivingEntity entity) {
        for (FailureZone zone : FAILURE_ZONES) {
            if (!zone.caster().equals(entity.getUUID()) && zone.contains(entity)) return true;
        }
        return false;
    }

    private static boolean isTeleport(Ability ability) {
        return ability instanceof SpiritWorldTraversalAbility || ability instanceof TravelersDoorAbility
                || ability instanceof PlayerTeleportationAbility || ability instanceof TeleportationAuthorityAbility
                || ability instanceof BlinkAbility || ability instanceof BlinkAfterimageAbility
                || ability instanceof LightConcealmentAbility || ability instanceof ShadowShiftAbility
                || ability instanceof MirrorWorldTraversalAbility;
    }

    public static boolean blockTeleport(LivingEntity entity) {
        if (FAILURE_ZONES.isEmpty() || !blocked(entity)) return false;
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.civilization_authority.transportation_blocked").withStyle(ChatFormatting.RED));
        return true;
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity caster = event.getEntity();
        if (FAILURE_ZONES.isEmpty() || caster == null || caster.level().isClientSide() || event.getAbility() == null) return;
        if (!isTeleport(event.getAbility()) || !blocked(caster)) return;
        event.setCanceled(true);
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.civilization_authority.transportation_blocked").withStyle(ChatFormatting.RED));
    }

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (FAILURE_ZONES.isEmpty() || event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand) return;
        if (event.getEntity() instanceof LivingEntity living && !living.level().isClientSide() && blocked(living)) event.setCanceled(true);
    }

    public static int villagersAround(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(VILLAGER_RANGE)).size();
    }

    public static void setAnchor(ServerPlayer player, ServerLevel level, BlockPos pos, int villagers) {
        CompoundTag anchor = new CompoundTag();
        anchor.putString("dimension", level.dimension().location().toString());
        anchor.putLong("pos", pos.asLong());
        anchor.putInt("villagers", villagers);
        player.setData(ModAttachments.CIVILIZATION_ANCHOR, anchor);
    }

    private static ServerLevel anchorLevel(ServerPlayer player, CompoundTag anchor) {
        ResourceLocation id = ResourceLocation.tryParse(anchor.getString("dimension"));
        return id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % ANCHOR_CHECK_TICKS != 0) return;
        CompoundTag anchor = player.getData(ModAttachments.CIVILIZATION_ANCHOR);
        if (anchor.isEmpty()) return;
        ServerLevel level = anchorLevel(player, anchor);
        BlockPos pos = BlockPos.of(anchor.getLong("pos"));
        if (level == null || !level.isLoaded(pos)) return;
        if (!level.getBlockState(pos).is(Blocks.LODESTONE)) {
            player.setData(ModAttachments.CIVILIZATION_ANCHOR, new CompoundTag());
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.civilization_authority.anchor_lost").withStyle(ChatFormatting.RED));
            return;
        }
        anchor.putInt("villagers", villagersAround(level, pos));
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 4, 0.2, 0.3, 0.2, 0.01);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag anchor = player.getData(ModAttachments.CIVILIZATION_ANCHOR);
        if (anchor.isEmpty()) return;
        ServerLevel level = anchorLevel(player, anchor);
        BlockPos pos = BlockPos.of(anchor.getLong("pos"));
        if (level == null) return;
        if (level.isLoaded(pos)) {
            if (!level.getBlockState(pos).is(Blocks.LODESTONE)) return;
            anchor.putInt("villagers", villagersAround(level, pos));
        }
        if (anchor.getInt("villagers") < REQUIRED_VILLAGERS) return;
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());
        for (MobEffectInstance effect : new ArrayList<>(player.getActiveEffects())) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) player.removeEffect(effect.getEffect());
        }
        player.clearFire();
        player.resetFallDistance();
        if (!player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            Inventory inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.isEmpty() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) inventory.removeItemNoUpdate(i);
            }
            inventory.dropAll();
        }
        player.teleportTo(level,pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 60, 0.6, 1, 0.6, 0.2);
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2f, 1f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.civilization_authority.reborn").withStyle(ChatFormatting.GOLD));
    }
}
