package de.jakob.lotm.beyonders.abilities.paragon;

import net.minecraft.world.phys.Vec3;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.beyonders.abilities.paragon.handler.StorytellingHandler;
import java.util.Arrays;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.fool.miracle_creation.MiracleHandler;
import de.jakob.lotm.beyonders.abilities.paragon.handler.CivilizationHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.PendingTeleportRequests;
import de.jakob.lotm.network.packets.handlers.TeleportUse;
import de.jakob.lotm.network.packets.toClient.OpenCoordinateScreenPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class CivilizationAuthorityAbility extends SelectableAbility {
    private static final int TARGET_RANGE = 30;
    private static final int TEMPLE_HALF = 3;
    private static final int TEMPLE_HEIGHT = 5;
    private static final int TEMPLE_TICKS = 20 * 60;
    private static final int WALL_HALF_WIDTH = 7;
    private static final int WALL_HEIGHT = 8;
    private static final int WALL_DISTANCE = 4;
    private static final int WALL_TICKS = 20 * 20;
    private static final int WALL_PARTICLE_INTERVAL = 3;
    private static final DustParticleOptions WALL_DUST = new DustParticleOptions(new Vector3f(0.03f, 0.02f, 0.05f), 3f);
    private static final double MEDICAL_RADIUS = 15;
    private static final int GOD_SEQUENCE = 0;
    private static final int BASE_SUBABILITIES = 7;
    private static final int FALL_RANGE = 60;
    private static final int FALL_DELAY = 40;
    private static final float FALL_POWER = 14f;
    private static final double FALL_RADIUS = 18;
    private static final float FALL_DAMAGE = 120f;
    private static final BlockState[] TEMPLE_BLOCKS = {
            Blocks.COBBLESTONE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
            Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
    };

    public CivilizationAuthorityAbility(String id) {
        super(id, 3f);
        canBeCopied = false;
        canBeShared = false;
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 3000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.civilization_authority.create_civilization",
                "ability.lotmcraft.civilization_authority.seal",
                "ability.lotmcraft.civilization_authority.fortification",
                "ability.lotmcraft.civilization_authority.medical_care",
                "ability.lotmcraft.civilization_authority.rebirth",
                "ability.lotmcraft.civilization_authority.transportation",
                "ability.lotmcraft.civilization_authority.transportation_failure",
                "ability.lotmcraft.civilization_authority.fall",
                "ability.lotmcraft.civilization_authority.storytelling",
                "ability.lotmcraft.civilization_authority.story_dimension"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] names = getAllAbilityNames();
        return sequence <= GOD_SEQUENCE ? names : Arrays.copyOf(names, BASE_SUBABILITIES);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> MiracleHandler.performMiracle("summon_village", serverLevel, entity);
            case 1 -> seal(serverLevel, entity);
            case 2 -> fortify(serverLevel, entity);
            case 3 -> medicalCare(serverLevel, entity);
            case 4 -> rebirth(serverLevel, entity);
            case 5 -> transport(entity);
            case 6 -> {
                CivilizationHandler.createFailureZone(serverLevel, entity);
                ParticleUtil.spawnCircleParticles(serverLevel, ParticleTypes.REVERSE_PORTAL, entity.position().add(0, 0.2, 0), 30, 120);
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 2f, 0.6f);
            }
            case 7 -> fall(serverLevel, entity);
            case 8 -> {
                if (entity instanceof ServerPlayer player) StorytellingHandler.tell(serverLevel, player);
            }
            case 9 -> {
                if (entity instanceof ServerPlayer player) StorytellingHandler.cycleDimension(player);
            }
        }
    }

    private void fall(ServerLevel level, LivingEntity entity) {
        Vec3 target = AbilityUtil.getTargetLocation(entity, FALL_RANGE, 2f);
        EffectManager.playEffect(EffectIds.MIRACLE, target.x, target.y, target.z, level);
        level.playSound(null, BlockPos.containing(target), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 3f, 0.5f);
        level.playSound(null, BlockPos.containing(target), SoundEvents.VILLAGER_CELEBRATE, SoundSource.PLAYERS, 3f, 0.8f);
        ParticleUtil.spawnSphereParticles(level, ParticleTypes.HAPPY_VILLAGER, target, 10, 200);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        ServerScheduler.scheduleDelayed(FALL_DELAY, () -> {
            level.explode(entity, target.x, target.y, target.z, FALL_POWER, griefing,
                    griefing ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
            for (LivingEntity victim : AbilityUtil.getNearbyEntities(entity, level, target, FALL_RADIUS)) {
                victim.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, entity), FALL_DAMAGE);
            }
            ParticleUtil.spawnSphereParticles(level, ParticleTypes.EXPLOSION_EMITTER, target, 6, 30);
            ParticleUtil.spawnSphereParticles(level, ParticleTypes.LARGE_SMOKE, target, FALL_RADIUS, 300);
        }, level);
    }

    private void seal(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 1.5f, true);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.civilization_authority.no_target").withStyle(ChatFormatting.RED));
            return;
        }
        BlockPos center = target.blockPosition();
        target.teleportTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
        for (int x = -TEMPLE_HALF; x <= TEMPLE_HALF; x++) {
            for (int z = -TEMPLE_HALF; z <= TEMPLE_HALF; z++) {
                for (int y = -1; y <= TEMPLE_HEIGHT; y++) {
                    boolean shell = y == -1 || y == TEMPLE_HEIGHT || Math.abs(x) == TEMPLE_HALF || Math.abs(z) == TEMPLE_HALF;
                    if (!shell) continue;
                    boolean corner = Math.abs(x) == TEMPLE_HALF && Math.abs(z) == TEMPLE_HALF;
                    BlockState state = corner ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : TEMPLE_BLOCKS[level.getRandom().nextInt(TEMPLE_BLOCKS.length)];
                    CivilizationHandler.placeTemporary(level, center.offset(x, y, z), state, TEMPLE_TICKS);
                }
            }
        }
        level.playSound(null, center, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 2f, 0.6f);
    }

    private void fortify(ServerLevel level, LivingEntity entity) {
        Direction facing = entity.getDirection();
        Direction side = facing.getClockWise();
        BlockPos base = entity.blockPosition().relative(facing, WALL_DISTANCE);
        List<BlockPos> wall = new ArrayList<>();
        for (int w = -WALL_HALF_WIDTH; w <= WALL_HALF_WIDTH; w++) {
            for (int h = -1; h < WALL_HEIGHT; h++) {
                BlockPos pos = base.relative(side, w).above(h);
                if (CivilizationHandler.placeTemporary(level, pos, Blocks.BARRIER.defaultBlockState(), WALL_TICKS)) wall.add(pos);
            }
        }
        level.playSound(null, base, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6f, 1.6f);
        level.playSound(null, base, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 2f, 0.6f);
        ServerScheduler.scheduleForDuration(0, WALL_PARTICLE_INTERVAL, WALL_TICKS, () -> {
            for (BlockPos pos : wall) {
                Vec3 center = pos.getCenter();
                level.sendParticles(WALL_DUST, center.x, center.y, center.z, 2, 0.4, 0.4, 0.4, 0);
                if (level.getRandom().nextInt(4) == 0) level.sendParticles(ParticleTypes.SQUID_INK, center.x, center.y, center.z, 1, 0.3, 0.3, 0.3, 0.01);
                for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, 1f)) {
                    if (AllyUtil.areAllies(entity, target)) continue;
                    Vec3 knockback = target.position().subtract(center).normalize().add(0, .2, 0).scale(1.4f);
                    target.setDeltaMovement(knockback);
                    target.hurtMarked = true;
                }
            }
        }, () -> level.playSound(null, base, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 2f, 0.8f), level);
    }

    private void medicalCare(ServerLevel level, LivingEntity entity) {
        for (LivingEntity target : AbilityUtil.getNearbyEntities(null, level, entity.position(), MEDICAL_RADIUS)) {
            if (target != entity && !AllyUtil.areAllies(entity, target)) continue;
            for (MobEffectInstance effect : new ArrayList<>(target.getActiveEffects())) {
                if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) target.removeEffect(effect.getEffect());
            }
            target.clearFire();
            if (target instanceof ServerPlayer player) {
                for (Map.Entry<String, CorruptionTier> entry : new HashMap<>(CorruptionManager.get(player).getPermanent()).entrySet()) {
                    if (!entry.getValue().isAbove(CorruptionTier.MAJOR)) CorruptionManager.removePermanent(player, entry.getKey());
                }
                CorruptionManager.resetMeter(player);
            }
            level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + target.getBbHeight(), target.getZ(), 5, 0.4, 0.3, 0.4, 0);
        }
        ParticleUtil.spawnCircleParticles(level, ParticleTypes.HAPPY_VILLAGER, entity.position().add(0, 0.2, 0), MEDICAL_RADIUS, 80);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1f, 1.4f);
    }

    private void rebirth(ServerLevel level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return;
        BlockPos pos = AbilityUtil.getTargetBlock(entity, TARGET_RANGE, true);
        int villagers = CivilizationHandler.villagersAround(level, pos);
        if (villagers < CivilizationHandler.REQUIRED_VILLAGERS) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.civilization_authority.not_enough_villagers", villagers, CivilizationHandler.REQUIRED_VILLAGERS).withStyle(ChatFormatting.RED));
            return;
        }
        BlockState current = level.getBlockState(pos);
        if (!current.isAir() && !current.canBeReplaced()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.civilization_authority.blocked").withStyle(ChatFormatting.RED));
            return;
        }
        level.setBlockAndUpdate(pos, Blocks.LODESTONE.defaultBlockState());
        CivilizationHandler.setAnchor(player, level, pos, villagers);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 40, 0.4, 0.8, 0.4, 0.05);
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5f, 1f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.civilization_authority.anchor_set").withStyle(ChatFormatting.GOLD));
    }

    private void transport(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return;
        PendingTeleportRequests.arm(player, TeleportUse.TELEPORTATION, Double.POSITIVE_INFINITY, 20 * 30);
        PacketHandler.sendToPlayer(player, new OpenCoordinateScreenPacket("teleportation"));
    }
}
