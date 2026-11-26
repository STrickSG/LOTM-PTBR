package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.DisorderAuthorityPassiveAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.mother.GolemBoulderEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.EarthquakePacket;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

public class Earthquake extends Calamity {

    private static final int STEP = 2;
    private static final Random RANDOM = new Random();

    @Override
    public Component getName() {
        return Component.translatable("lotm.calamity.earthquake");
    }

    @Override
    public void spawnCalamity(ServerLevel level, Vec3 startPos, float damage, boolean griefing, @Nullable LivingEntity caster) {
        spawnCalamity(level, startPos, griefing, 28, damage, caster, false);
    }

    public void spawnCalamity(ServerLevel level, Vec3 startPos, boolean griefing, int radius, float rawDamage, @Nullable LivingEntity caster, boolean damageCaster, boolean isEnvisioned) {
        quake(level, startPos, griefing, radius, rawDamage, caster, damageCaster, 20 * 15, isEnvisioned);
    }

    public void spawnCalamity(ServerLevel level, Vec3 startPos, boolean griefing, int radius, float rawDamage, @Nullable LivingEntity caster, boolean damageCaster) {
        quake(level, startPos, griefing, radius, rawDamage, caster, damageCaster, 20 * 15, isEnvisioned);
    }

    public void spawnCalamity(ServerLevel level, Vec3 startPos, boolean griefing, int radius, float rawDamage, @Nullable LivingEntity caster, boolean damageCaster, int durationTicks) {
        quake(level, startPos, griefing, radius, rawDamage, caster, damageCaster, durationTicks, isEnvisioned);
    }

    public static void sendVisuals(ServerLevel level, Vec3 center, float radius, int duration, float strength, long seed) {
        double felt = QuakeProfile.feltRadius(radius);
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(center) <= felt * felt) {
                PacketHandler.sendToPlayer(player, new EarthquakePacket(center.x, center.y, center.z, radius, duration, strength, seed));
            }
        }
    }

    public static void quake(ServerLevel level, Vec3 center, boolean griefing, int radius, float damage, @Nullable LivingEntity caster,
                             boolean damageCaster, int duration, boolean envisioned) {
        long seed = RANDOM.nextLong();
        Random random = new Random(seed);
        sendVisuals(level, center, radius, duration, 1f, seed);
        level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_EMERGE, SoundSource.AMBIENT, 3f, 0.45f);

        int mainStart = QuakeProfile.mainShockStart(duration);
        AtomicInteger tick = new AtomicInteger();
        List<Fissure> fissures = new ArrayList<>();

        ServerScheduler.scheduleForDuration(0, STEP, duration, () -> {
            int now = tick.getAndAdd(STEP);
            float intensity = QuakeProfile.intensity(now, duration, seed);

            if (now >= mainStart && now < mainStart + STEP) {
                level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 4f, 0.35f);
                level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.AMBIENT, 2f, 0.3f);
                int count = Mth.clamp(3 + radius / 22, 3, 7);
                double startAngle = random.nextDouble() * Mth.TWO_PI;
                for (int i = 0; i < count; i++) {
                    double angle = startAngle + i * Mth.TWO_PI / count + (random.nextDouble() - 0.5) * 0.6;
                    fissures.add(new Fissure(center, angle, radius, random));
                }
            }

            shakeCreatures(level, center, radius, damage, caster, damageCaster, envisioned, intensity, now, duration);

            if (now >= mainStart) {
                for (Fissure fissure : fissures) fissure.advance(level, griefing, random);
            }

            if (now % 10 == 0 && intensity > 0.25f) {
                level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_DIG, SoundSource.AMBIENT, 1.5f + 2f * intensity, 0.35f + random.nextFloat() * 0.15f);
                if (intensity > 0.6f) {
                    for (int i = 0; i < 2; i++) hurlDebris(level, randomSurface(level, center, radius, random), random, intensity);
                }
            }
            if (griefing && now % 20 == 0 && now >= mainStart && intensity > 0.4f) {
                int loose = (int) (2 + 5 * intensity);
                for (int i = 0; i < loose; i++) shakeLoose(level, center, radius, random);
            }
        }, null, level, () -> AbilityUtil.getTimeInArea(caster, new Location(center, level)));
    }

    private static void shakeCreatures(ServerLevel level, Vec3 center, int radius, float damage, @Nullable LivingEntity caster, boolean damageCaster,
                                       boolean envisioned, float intensity, int now, int duration) {
        if (intensity <= 0.05f) return;
        boolean damageTick = now % 20 == 0;
        List<LivingEntity> targets = new ArrayList<>(AbilityUtil.getNearbyEntities(caster, level, center, radius + 6));
        if (damageCaster && caster != null) targets.add(caster);
        for (LivingEntity entity : targets) {
            if (DisorderAuthorityPassiveAbility.skipsAoe(entity)) continue;
            if (AbilityUtil.distanceToGround(level, entity) > 1.5) continue;
            double distance = entity.position().distanceTo(center);
            float strength = intensity * QuakeProfile.falloff(distance, radius);
            if (strength <= 0.02f) continue;

            Vec3 jolt = new Vec3((RANDOM.nextDouble() - 0.5) * 0.22 * strength, 0, (RANDOM.nextDouble() - 0.5) * 0.22 * strength);
            if (onWaveFront(distance, now, duration)) jolt = jolt.add(0, 0.22 + 0.25 * strength, 0);
            entity.setDeltaMovement(entity.getDeltaMovement().add(jolt));
            entity.hurtMarked = true;

            if (damageTick && distance <= radius) {
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, strength > 0.6f ? 1 : 0, false, false, false));
                float amount = damage * strength;
                if (amount <= 0) continue;
                LivingEntity attacker = entity == caster ? null : caster;
                if (envisioned) {
                    entity.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, attacker), amount / 2);
                    entity.hurt(ModDamageTypes.source(level, ModDamageTypes.IMAGINATION, attacker), amount / 2);
                } else {
                    entity.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, attacker), amount);
                }
            }
        }
    }

    private static boolean onWaveFront(double distance, int now, int duration) {
        int start = QuakeProfile.mainShockStart(duration);
        if (now < start || !QuakeProfile.emitsWaves(now, duration)) return false;
        for (int emitted = start; emitted <= now; emitted += QuakeProfile.WAVE_INTERVAL) {
            double front = (now - emitted) * QuakeProfile.WAVE_SPEED;
            if (Math.abs(front - distance) < 1.3) return true;
        }
        return false;
    }

    private static BlockPos randomSurface(ServerLevel level, Vec3 center, int radius, Random random) {
        double a = random.nextDouble() * Mth.TWO_PI, r = Math.sqrt(random.nextDouble()) * radius;
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(center.x + Math.cos(a) * r, 0, center.z + Math.sin(a) * r));
    }

    private static void hurlDebris(ServerLevel level, BlockPos top, Random random, float power) {
        BlockState ground = level.getBlockState(top.below());
        if (ground.isAir() || !ground.getFluidState().isEmpty() || ground.getRenderShape() != RenderShape.MODEL) return;
        Vec3 velocity = new Vec3((random.nextDouble() - 0.5) * 0.3, 0.4 + random.nextDouble() * 0.45 * power, (random.nextDouble() - 0.5) * 0.3);
        GolemBoulderEntity.debris(level, Vec3.atBottomCenterOf(top).add(0, 0.2, 0), ground, velocity, 0.35f + random.nextFloat() * 0.6f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), top.getX() + 0.5, top.getY() + 0.1, top.getZ() + 0.5, 10, 0.5, 0.1, 0.5, 0.15);
    }

    private static void shakeLoose(ServerLevel level, Vec3 center, int radius, Random random) {
        double a = random.nextDouble() * Mth.TWO_PI, r = Math.sqrt(random.nextDouble()) * radius;
        int x = Mth.floor(center.x + Math.cos(a) * r), z = Mth.floor(center.z + Math.sin(a) * r);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top, z);
        for (int i = 0; i < 14 && pos.getY() > level.getMinBuildHeight(); i++) {
            pos.move(0, -1, 0);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !breakable(level, pos, state)) continue;
            if (state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES) || state.is(BlockTags.LEAVES)) {
                level.destroyBlock(pos, false);
                return;
            }
            if (level.getBlockState(pos.below()).isAir() && state.getRenderShape() == RenderShape.MODEL) {
                FallingBlockEntity.fall(level, pos.immutable(), state);
                return;
            }
        }
    }

    private static boolean breakable(ServerLevel level, BlockPos pos, BlockState state) {
        return state.getDestroySpeed(level, pos) >= 0 && !state.hasBlockEntity() && state.getFluidState().isEmpty();
    }

    private static final class Fissure {
        private final List<Vec3> path = new ArrayList<>();
        private final List<Double> angles = new ArrayList<>();
        private int opened;

        Fissure(Vec3 center, double angle, int radius, Random random) {
            double length = radius * (0.45 + random.nextDouble() * 0.4);
            Vec3 point = center.add(Math.cos(angle) * radius * 0.08, 0, Math.sin(angle) * radius * 0.08);
            for (int i = 0; i < length; i++) {
                angle += (random.nextDouble() - 0.5) * 0.5;
                point = point.add(Math.cos(angle), 0, Math.sin(angle));
                path.add(point);
                angles.add(angle);
            }
        }

        void advance(ServerLevel level, boolean griefing, Random random) {
            for (int step = 0; step < 2 && opened < path.size(); step++, opened++) {
                Vec3 p = path.get(opened);
                double t = opened / (double) path.size();
                double angle = angles.get(opened);
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p));
                if (opened % 3 == 0) FxHandler.play(level, "earth_rupture", Vec3.atBottomCenterOf(top), 0.7 + Math.sin(Math.PI * t) * 0.6);
                if (opened % 4 == 0) level.playSound(null, top, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 2f, 0.4f + random.nextFloat() * 0.2f);
                BlockState surface = level.getBlockState(top.below());
                if (!surface.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, surface), p.x, top.getY() + 0.2, p.z, 8, 0.6, 0.1, 0.6, 0.12);
                }
                if (random.nextInt(4) == 0) hurlDebris(level, top, random, 1f);
                if (!griefing) continue;

                int halfWidth = t > 0.2 && t < 0.75 ? 1 : 0;
                int depth = (int) Math.round(2 + 6 * Math.sin(Math.PI * t));
                double px = -Math.sin(angle), pz = Math.cos(angle);
                for (int w = -halfWidth; w <= halfWidth; w++) {
                    BlockPos column = BlockPos.containing(p.x + px * w, 0, p.z + pz * w);
                    int columnTop = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
                    for (int d = 1; d <= depth; d++) {
                        BlockPos pos = new BlockPos(column.getX(), columnTop - d, column.getZ());
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || !breakable(level, pos, state)) continue;
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    crackRim(level, column.offset((int) Math.round(px * (halfWidth + 1)), 0, (int) Math.round(pz * (halfWidth + 1))), random);
                    crackRim(level, column.offset((int) Math.round(-px * (halfWidth + 1)), 0, (int) Math.round(-pz * (halfWidth + 1))), random);
                }
            }
        }

        private static void crackRim(ServerLevel level, BlockPos column, Random random) {
            if (random.nextInt(3) != 0) return;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1;
            BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
            BlockState state = level.getBlockState(pos);
            if (!breakable(level, pos, state)) return;
            if (state.is(BlockTags.BASE_STONE_OVERWORLD)) level.setBlock(pos, Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_ALL);
            else if (state.is(BlockTags.DIRT) || state.is(Blocks.GRASS_BLOCK)) level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
