package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Blood blade (/domen_spike): bursts out of the ground next to the caster, stands, then sinks back into the ground.
 * The base is a point on the ground (the entity position); the "away from the caster" direction is the entity yaw:
 * forward (-sin yaw, cos yaw) points away from the caster, and the blade leans in that direction.
 */
public class BloodBladeEntity extends Entity {
    /** How many ticks the blade lives. */
    public static final int LIFETIME = 90;
    /** Fast emergence from the ground, in ticks. */
    public static final int RISE_TICKS = 5;
    /** Sinking into the ground at the end of life, in ticks. */
    public static final int SINK_TICKS = 14;
    /** Blade height above the ground, in blocks. */
    public static final float HEIGHT = 2.8F;
    /** Half-width at the base. */
    public static final float HALF_WIDTH = 0.40F;
    /** Half-thickness (along the ridge) at the base. */
    public static final float HALF_THICK = 0.11F;
    /** Sideways bend and outward lean of the blade (in blocks at full height). */
    public static final float CURVE = 0.35F;
    public static final float LEAN = 0.25F;

    public BloodBladeEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    // ------------------------------------------------------------------ blade shape (shared by renderer and particles)

    /** Half-width at height fraction s (0 = base, 1 = tip). */
    public static float halfWidth(float s) {
        // widening at the base (the blade "grows" out of the mound), then a smooth taper toward the tip
        return HALF_WIDTH * (float) Math.pow(1.0F - s, 0.7) * (1.0F + 0.35F * (float) Math.exp(-10.0F * s));
    }

    /** Half-thickness of the ridge at height fraction s. */
    public static float halfThick(float s) {
        return HALF_THICK * (float) Math.pow(1.0F - s, 0.55) * (1.0F + 0.3F * (float) Math.exp(-8.0F * s));
    }

    /** Sideways offset of the centre line at height fraction s at full growth. */
    public static float curveX(float s) {
        // smooth bend + a curled hook at the end
        return CURVE * s * s + 0.12F * (float) Math.pow(s, 6.0);
    }

    /** Outward lean at height fraction s at full growth. */
    public static float leanZ(float s) {
        return LEAN * s;
    }

    /** Blade height at moment age: pops out with a slight overshoot, sinks into the ground at the end. */
    public float height(float age) {
        if (age <= 0.0F) {
            return 0.0F;
        }
        float x = Mth.clamp(age / RISE_TICKS, 0.0F, 1.0F) - 1.0F;
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        float rise = 1.0F + c3 * x * x * x + c1 * x * x;
        float sink = Mth.clamp((LIFETIME - age) / SINK_TICKS, 0.0F, 1.0F);
        sink = sink * sink * (3.0F - 2.0F * sink);
        return HEIGHT * Math.max(0.0F, rise) * sink;
    }

    /** Horizontal direction "away from the caster". */
    public Vec3 outward() {
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
    }

    /**
     * World point on the blade: height fraction s, growth scale g (= current height / HEIGHT),
     * xOff - extra sideways offset (already in blocks, e.g. +-halfWidth * g for an edge).
     */
    public Vec3 worldPoint(float s, float g, float xOff) {
        Vec3 f = outward();
        double lx = curveX(s) * g + xOff;
        double lz = leanZ(s) * g;
        // across the blade: (-f.z, 0, f.x)
        return position().add(-f.z * lx + f.x * lz, s * HEIGHT * g, f.x * lx + f.z * lz);
    }

    // ------------------------------------------------------------------ server

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            BloodBladeClient.tick(this);
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        int t = this.tickCount;
        if (t >= LIFETIME) {
            this.discard();
            return;
        }
        if (t == 1) {
            eruption(level);
        }
        if (t == LIFETIME - SINK_TICKS) {
            sinkBurst(level);
        }
    }

    /** The blade punches through the ground: spikes upward in a cone, a ring along the ground, block shards, veins and an outward splash. */
    private void eruption(ServerLevel level) {
        RandomSource rnd = this.random;
        double x = getX();
        double y = getY();
        double z = getZ();
        Vec3 f = outward();

        for (int i = 0; i < 36; i++) {
            Vec3 v = new Vec3(rnd.nextGaussian() * 0.35, 1.0, rnd.nextGaussian() * 0.35)
                    .normalize().scale(0.5 + rnd.nextDouble() * 0.8);
            level.sendParticles(ModParticles.BLOOD_STREAK.get(), x, y + 0.1, z, 0, v.x, v.y, v.z, 1.0);
        }
        for (int i = 0; i < 14; i++) {
            double ang = Math.PI * 2.0 * i / 14.0;
            double sp = 0.35 + rnd.nextDouble() * 0.35;
            level.sendParticles(ModParticles.BLOOD_STREAK.get(), x, y + 0.05, z, 0,
                    Math.cos(ang) * sp, 0.06 + rnd.nextDouble() * 0.1, Math.sin(ang) * sp, 1.0);
        }
        level.sendParticles(ModParticles.BLOOD_DROP.get(), x, y + 0.2, z, 40, 0.3, 0.2, 0.3, 0.25);
        level.sendParticles(ModParticles.BLOOD_MIST.get(), x, y + 0.2, z, 8, 0.3, 0.2, 0.3, 0.05);
        level.sendParticles(ModParticles.BLOOD_RIPPLE.get(), x, y + 0.05, z, 1, 0.0, 0.0, 0.0, 0.0);

        // shards of the block the blade burst from
        BlockPos below = BlockPos.containing(x, y - 0.1, z);
        BlockState ground = level.getBlockState(below);
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, y + 0.1, z, 30, 0.35, 0.1, 0.35, 0.15);
        }

        // veins on the ground around the base
        for (int i = 0; i < 6; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double rad = 0.6 + rnd.nextDouble() * 1.6;
            double vx = x + Math.cos(ang) * rad;
            double vz = z + Math.sin(ang) * rad;
            level.sendParticles(ModParticles.BLOOD_VEIN.get(), vx, BloodSprayEffect.groundY(level, vx, y, vz), vz,
                    1, 0.0, 0.0, 0.0, 0.0);
        }

        // splashes outward from the caster (without the fan-shaped "waves")
        BloodSprayEffect.spawn(level, x, y, z, f.x, f.z, 0.5, BloodShared.NO_WAVES);

    }

    /** The blade starts sinking into the ground: blood runs off it. */
    private void sinkBurst(ServerLevel level) {
        RandomSource rnd = this.random;
        for (int i = 0; i < 8; i++) {
            float s = 0.15F + rnd.nextFloat() * 0.8F;
            Vec3 p = worldPoint(s, 1.0F, (rnd.nextBoolean() ? 1 : -1) * halfWidth(s));
            level.sendParticles(ModParticles.BLOOD_DROP.get(), p.x, p.y, p.z, 4, 0.05, 0.05, 0.05, 0.08);
            level.sendParticles(ModParticles.BLOOD_SOOT.get(), p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.02);
        }
    }
}
