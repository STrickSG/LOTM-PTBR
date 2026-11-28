package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.mother.GolemBoulderEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CameraShakePacket;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class EarthAuthorityAbility extends SelectableAbility {
    private static final int TREMBLE = 0, SPLIT = 1, PASSAGE = 2;
    private static final int QUAKE_TICKS = 20 * 8;
    private static final double QUAKE_RADIUS = 70;
    private static final int SPLIT_LENGTH = 200, SPLIT_HALF_WIDTH = 10;
    private static final int PASSAGE_RANGE = 120, PASSAGE_RADIUS = 20;

    public EarthAuthorityAbility(String id) {
        super(id, 20);
        optimalDistance = 40;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeUsedInArtifact = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(20));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9000f));

        baseDamage = 14;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 9000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.earth_authority.tremble", "ability.lotmcraft.earth_authority.split", "ability.lotmcraft.earth_authority.passage_to_hell"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (abilityIndex != TREMBLE && !BeyonderData.isGriefingEnabled(entity)) {
            MotherUtil.warn(entity, "ability.lotmcraft.mother.needs_griefing");
            if (entity instanceof net.minecraft.world.entity.player.Player player) AbilityUtil.refund(player, this);
            return;
        }
        switch (abilityIndex) {
            case TREMBLE -> tremble(serverLevel, entity);
            case SPLIT -> split(serverLevel, entity);
            case PASSAGE -> passageToHell(serverLevel, entity);
        }
    }

    private void tremble(ServerLevel level, LivingEntity entity) {
        Vec3 center = entity.position();
        float damage = baseDamage;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        Random random = new Random();

        FxHandler.play(level, "tremble", center.add(0, 0.05, 0), 4);
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 4f, 0.4f);
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4f, 0.4f);
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3f, 0.3f);
        de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake.sendVisuals(level, center, (float) QUAKE_RADIUS, QUAKE_TICKS, 1.2f, random.nextLong());

        int[] step = {0};
        ServerScheduler.scheduleForDuration(0, 10, QUAKE_TICKS, () -> {
            if (step[0]++ % 2 == 0) FxHandler.play(level, "tremble_wave", center.add(0, 0.1, 0), QUAKE_RADIUS / 10);
            level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_DIG, SoundSource.PLAYERS, 3f, 0.4f + random.nextFloat() * 0.2f);
            for (int i = 0; i < 8; i++) {
                double a = random.nextDouble() * Mth.TWO_PI, r = 4 + random.nextDouble() * (QUAKE_RADIUS - 4);
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(center.x + Math.cos(a) * r, 0, center.z + Math.sin(a) * r));
                hurlRock(level, top, random, 1);
            }
            for (int i = 0; i < 30; i++) {
                double a = random.nextDouble() * Mth.TWO_PI, r = random.nextDouble() * QUAKE_RADIUS;
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(center.x + Math.cos(a) * r, 0, center.z + Math.sin(a) * r));
                BlockState ground = level.getBlockState(top.below());
                if (!ground.isAir())
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), top.getX() + 0.5, top.getY() + 0.1, top.getZ() + 0.5, 6, 0.6, 0.05, 0.6, 0.1);
                level.sendParticles(ModParticles.EARTHQUAKE.get(), top.getX() + 0.5, top.getY() + 0.3, top.getZ() + 0.5, 1, 0.5, 0.1, 0.5, 0);
            }
            for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, level, center, QUAKE_RADIUS)) {
                if (!e.onGround()) continue;
                e.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, entity), damage);
                e.setDeltaMovement(e.getDeltaMovement().add((random.nextDouble() - 0.5) * 0.5, 0.35 + random.nextDouble() * 0.3, (random.nextDouble() - 0.5) * 0.5));
                e.hurtMarked = true;
            }
        }, null, level, () -> AbilityUtil.getTimeInArea(entity, new Location(center, level)));

        if (!griefing) return;
        int ravines = 5 + random.nextInt(2);
        double startAngle = random.nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < ravines; i++) {
            double angle = startAngle + i * Mth.TWO_PI / ravines + (random.nextDouble() - 0.5) * 0.5;
            carveRavine(level, entity, center, angle, 60 + random.nextInt(30), random);
        }
    }

    private static void hurlRock(ServerLevel level, BlockPos top, Random random, double power) {
        BlockState ground = level.getBlockState(top.below());
        if (ground.isAir() || !ground.getFluidState().isEmpty() || ground.getRenderShape() != RenderShape.MODEL) return;
        Vec3 velocity = new Vec3((random.nextDouble() - 0.5) * 0.35, (0.55 + random.nextDouble() * 0.5) * power, (random.nextDouble() - 0.5) * 0.35);
        GolemBoulderEntity.debris(level, Vec3.atBottomCenterOf(top).add(0, 0.3, 0), ground, velocity, 0.5f + random.nextFloat() * 0.9f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), top.getX() + 0.5, top.getY() + 0.1, top.getZ() + 0.5, 10, 0.5, 0.1, 0.5, 0.15);
    }

    private void carveRavine(ServerLevel level, LivingEntity entity, Vec3 center, double angle, int length, Random random) {
        double bend = (random.nextDouble() - 0.5) * 0.02;
        int depth = 18 + random.nextInt(10);
        List<Vec3> path = new ArrayList<>();
        Vec3 point = center.add(Math.cos(angle) * 4, 0, Math.sin(angle) * 4);
        for (int i = 0; i < length; i++) {
            angle += bend + (random.nextDouble() - 0.5) * 0.08;
            point = point.add(Math.cos(angle), 0, Math.sin(angle));
            path.add(point);
        }
        int stepsPerTick = Math.max(1, length / (QUAKE_TICKS - 20));
        for (int i = 0; i < path.size(); i++) {
            Vec3 p = path.get(i);
            double t = i / (double) path.size();
            double halfWidth = 1.4 + 3.0 * Math.sin(Math.PI * Math.min(1, t * 1.15));
            int localDepth = (int) Math.round(depth * (0.45 + 0.55 * Math.sin(Math.PI * t)));
            double dirAngle = angle;
            int delay = 10 + i / stepsPerTick;
            ServerScheduler.scheduleDelayed(delay, () -> carveSlice(level, p, dirAngle, halfWidth, localDepth, random), level,
                    () -> AbilityUtil.getTimeInArea(entity, new Location(p, level)));
        }
    }

    private static void carveSlice(ServerLevel level, Vec3 p, double angle, double halfWidth, int depth, Random random) {
        double px = -Math.sin(angle), pz = Math.cos(angle);
        Set<BlockPos> columns = new HashSet<>();
        for (double w = -halfWidth; w <= halfWidth; w += 0.5) columns.add(BlockPos.containing(p.x + px * w, 0, p.z + pz * w));
        boolean burst = random.nextInt(9) == 0;
        for (BlockPos column : columns) {
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            int topY = top.getY();
            int bottom = Math.max(level.getMinBuildHeight() + 1, topY - depth);
            for (int y = topY + 3; y >= bottom; y--) {
                BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
                BlockState state = level.getBlockState(pos);
                if (state.getDestroySpeed(level, pos) < 0) continue;
                BlockState into = y <= bottom + 1 ? Blocks.LAVA.defaultBlockState() : Blocks.AIR.defaultBlockState();
                if (state == into || (state.isAir() && into.isAir())) continue;
                level.setBlock(pos, into, Block.UPDATE_CLIENTS);
            }
            if (burst) {
                level.sendParticles(ParticleTypes.LAVA, column.getX() + 0.5, bottom + 2, column.getZ() + 0.5, 4, 0.4, 0.2, 0.4, 0);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, column.getX() + 0.5, topY, column.getZ() + 0.5, 3, 0.6, 0.4, 0.6, 0.02);
            }
        }
        BlockPos mid = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p));
        if (random.nextInt(4) == 0) level.playSound(null, mid, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 2.2f, 0.4f);
        if (random.nextInt(3) == 0) {
            double sideOffset = (halfWidth + 1) * (random.nextBoolean() ? 1 : -1);
            BlockPos edge = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(p.x + px * sideOffset, 0, p.z + pz * sideOffset));
            hurlRock(level, edge, random, 1.2);
        }
        if (random.nextInt(5) == 0) FxHandler.play(level, "earth_rupture", Vec3.atBottomCenterOf(mid), 1 + halfWidth / 3);
        if (burst) FxHandler.play(level, "ravine_lava", Vec3.atBottomCenterOf(mid).subtract(0, Math.min(depth, 8), 0), 1);
    }

    private void split(ServerLevel level, LivingEntity entity) {
        Vec3 dir = entity.getLookAngle().multiply(1, 0, 1);
        if (dir.lengthSqr() < 1.0E-4) dir = Vec3.directionFromRotation(0, entity.getYRot());
        Vec3 forward = dir.normalize();
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        int floorY = entity.getBlockY();
        Vec3 start = entity.position();

        List<Vec3> slices = new ArrayList<>();
        boolean metRock = false;
        int open = 0;
        for (int i = 1; i <= SPLIT_LENGTH; i++) {
            Vec3 p = start.add(forward.scale(i));
            boolean solid = false;
            for (int w = -SPLIT_HALF_WIDTH; w <= SPLIT_HALF_WIDTH && !solid; w++) {
                BlockPos column = BlockPos.containing(p.add(side.scale(w)));
                for (int y = floorY; y < floorY + 4 && !solid; y++) {
                    BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
                    solid = !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
                }
            }
            if (solid) {
                metRock = true;
                open = 0;
            } else if (metRock && ++open >= 3) break;
            slices.add(p);
        }
        if (!metRock) {
            MotherUtil.warn(entity, "ability.lotmcraft.earth_authority.nothing_to_split");
            if (entity instanceof net.minecraft.world.entity.player.Player player) AbilityUtil.refund(player, this);
            return;
        }

        FxHandler.play(level, "earth_split", start.add(0, 0.05, 0), 1.6 * (SPLIT_HALF_WIDTH + 1) / 3.0, FxHandler.yawTowards(forward));
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 4f, 0.6f);
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceTo(start) < 64)
                PacketHandler.sendToPlayer(player, new CameraShakePacket(player == entity ? 0.8f : 2f, slices.size() / 3 + 10));
        }
        Random random = new Random();
        for (int i = 0; i < slices.size(); i++) {
            Vec3 p = slices.get(i);
            int index = i;
            ServerScheduler.scheduleDelayed(i / 3, () -> {
                if (index % 6 == 0) FxHandler.play(level, "earth_rupture", new Vec3(p.x, floorY, p.z), 1.6 * (SPLIT_HALF_WIDTH + 1) / 3.0);
                if (index % 2 == 0) {
                    double w = (SPLIT_HALF_WIDTH + 1) * (random.nextBoolean() ? 1 : -1);
                    BlockPos farWall = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p.add(side.scale(-w))));
                    if (index % 4 == 0) hurlRock(level, farWall, random, 0.9);
                    BlockPos wall = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p.add(side.scale(w))));
                    hurlRock(level, wall, random, 0.9);
                }
                // half steps so a diagonal cut leaves no pillars standing
                for (double w = -SPLIT_HALF_WIDTH; w <= SPLIT_HALF_WIDTH; w += 0.5) {
                    BlockPos column = BlockPos.containing(p.add(side.scale(w)));
                    int top = Math.max(floorY + 3, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column).getY());
                    for (int y = floorY; y <= top; y++) {
                        BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || state.getDestroySpeed(level, pos) < 0) continue;
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        if (y < floorY + 3 && level.random.nextInt(5) == 0)
                            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.4, 0.4, 0.4, 0.1);
                    }
                }
                if (level.random.nextInt(3) == 0) level.playSound(null, BlockPos.containing(p), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 2f, 0.4f);
            }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(p, level)));
        }
    }

    private void passageToHell(ServerLevel level, LivingEntity entity) {
        Vec3 target = AbilityUtil.getTargetLocation(entity, PASSAGE_RANGE, 1.5f, true);
        BlockPos center = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(target));
        int radius = PASSAGE_RADIUS;
        Random random = new Random();
        int topY = center.getY() + 2;
        int bottomY = level.getMinBuildHeight();

        FxHandler.play(level, "hell_passage", Vec3.atBottomCenterOf(center).add(0, 0.05, 0), 2.0 * radius / 8);
        level.playSound(null, center, SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 4f, 0.3f);
        level.playSound(null, center, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4f, 0.5f);
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceTo(Vec3.atCenterOf(center)) < 80) PacketHandler.sendToPlayer(player, new CameraShakePacket(2.5f, 60));
        }
        int rocks = 18 * radius / 8;
        for (int i = 0; i < rocks; i++) {
            double a = i * Mth.TWO_PI / rocks + random.nextDouble() * 0.3;
            BlockPos rim = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(center.getX() + 0.5 + Math.cos(a) * (radius + 1.5), 0, center.getZ() + 0.5 + Math.sin(a) * (radius + 1.5)));
            hurlRock(level, rim, random, 1.1);
        }

        int layersPerTick = 4;
        for (int y = topY, step = 0; y >= bottomY; y -= layersPerTick, step++) {
            int fromY = y;
            ServerScheduler.scheduleDelayed(step, () -> {
                for (int ly = fromY; ly > fromY - layersPerTick && ly >= bottomY; ly--) {
                    for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            double d = Math.sqrt(dx * dx + dz * dz);
                            if (d > radius + 0.3) continue;
                            BlockPos pos = new BlockPos(center.getX() + dx, ly, center.getZ() + dz);
                            BlockState state = level.getBlockState(pos);
                            if (state.isAir() || state.getDestroySpeed(level, pos) < 0) continue;
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
                if (fromY % 12 < layersPerTick)
                    level.playSound(null, new BlockPos(center.getX(), fromY, center.getZ()), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 2.5f, 0.4f);
            }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(Vec3.atCenterOf(center), level)));
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.attack(entity, 30) && NPCAI.worthy(entity) ? npcFirst(entity, TREMBLE) : -1;
    }
}
