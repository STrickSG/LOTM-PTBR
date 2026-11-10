package de.jakob.lotm.dimension.forsaken_land;

import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.GiantLightningEntity;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class LeoderoStorm {

    private LeoderoStorm() {}

    public static final double BOLT_DAMAGE = 52.0;

    public static final int RADIUS = 24;

    public static final int DURATION = 100;

    private static final int WAVE_INTERVAL = 5;
    private static final int SPEAKER_EVERY = 4;
    private static final int OTHERS_EVERY = 3;
    private static final int DELAY = 30;
    private static final int COLOR = 0x8FC9FF;

    private static final int IMPACT_DELAY = 3;
    private static final double HIT_RADIUS = 3.0;
    private static final double SPLASH_RADIUS = 6.0;
    private static final double SPLASH_FACTOR = 0.3;

    private static final Map<UUID, Long> ACTIVE = new ConcurrentHashMap<>();

    public static void summon(ServerLevel level, LivingEntity speaker) {
        level.playSound(null, speaker.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.0f, 0.5f);

        long now = level.getGameTime();
        Long until = ACTIVE.get(speaker.getUUID());
        if (until != null && until > now) {
            ServerScheduler.scheduleDelayed(DELAY / 2, () -> strikeSpeaker(level, speaker), level);
            return;
        }
        ACTIVE.put(speaker.getUUID(), now + DELAY + DURATION);

        Vec3 center = speaker.position();
        AtomicInteger wave = new AtomicInteger();
        ServerScheduler.scheduleForDuration(DELAY, WAVE_INTERVAL, DELAY + DURATION,
                () -> wave(level, speaker, center, wave.getAndIncrement()),
                () -> ACTIVE.remove(speaker.getUUID()),
                level);
    }

    private static void wave(ServerLevel level, LivingEntity speaker, Vec3 center, int n) {
        RandomSource random = level.getRandom();

        if (n % SPEAKER_EVERY == 0) strikeSpeaker(level, speaker);

        if (n % OTHERS_EVERY == 1) {
            List<LivingEntity> others = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(RADIUS, 32, RADIUS),
                    e -> e != speaker && e.isAlive() && !e.isSpectator()
                            && e.position().distanceToSqr(center.x, e.getY(), center.z) <= (double) RADIUS * RADIUS);
            if (!others.isEmpty()) bolt(level, speaker, others.get(random.nextInt(others.size())).position());
        }

        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double dist = RADIUS * Math.sqrt(random.nextDouble());
            int x = Mth.floor(center.x + Mth.cos(angle) * dist);
            int z = Mth.floor(center.z + Mth.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            bolt(level, speaker, new Vec3(x + 0.5, y, z + 0.5));
        }
    }

    private static void strikeSpeaker(ServerLevel level, LivingEntity speaker) {
        if (!speaker.isAlive() || speaker.isRemoved() || speaker.level() != level) return;
        bolt(level, speaker, speaker.position());
    }

    private static void bolt(ServerLevel level, LivingEntity speaker, Vec3 target) {
        GiantLightningEntity bolt = new GiantLightningEntity(level, null, target, 50, 6, 0, false, 0f, 200f, COLOR);
        level.addFreshEntity(bolt);
        ServerScheduler.scheduleDelayed(IMPACT_DELAY, () -> impact(level, target), level);
        ServerScheduler.scheduleDelayed(IMPACT_DELAY + 30, bolt::discardEntityAndBranches, level);
    }

    private static void impact(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 2.0f, 0.6f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.5, at.z, 40, 1.5, 0.5, 1.5, 0.2);

        AABB column = new AABB(at.x - SPLASH_RADIUS, at.y - 4, at.z - SPLASH_RADIUS,
                at.x + SPLASH_RADIUS, at.y + 24, at.z + SPLASH_RADIUS);
        for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, column, e -> e.isAlive() && !e.isSpectator())) {
            double dx = hit.getX() - at.x, dz = hit.getZ() - at.z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist <= HIT_RADIUS) hurt(level, hit, (float) BOLT_DAMAGE);
            else if (dist <= SPLASH_RADIUS) hurt(level, hit, (float) (BOLT_DAMAGE * SPLASH_FACTOR));
        }
    }

    private static void hurt(ServerLevel level, LivingEntity target, float amount) {
        float part = amount / 3f;
        hurtAs(level, target, ModDamageTypes.INFORMATION_DESTRUCTION, part);
        hurtAs(level, target, ModDamageTypes.PURIFICATION, part);
        hurtAs(level, target, ModDamageTypes.LIGHTNING, amount - part * 2f);
    }

    private static void hurtAs(ServerLevel level, LivingEntity target, ResourceKey<DamageType> type, float amount) {
        target.hurt(ModDamageTypes.source(level, type), amount);
        target.invulnerableTime = 0;
    }
}
