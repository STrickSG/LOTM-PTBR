package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Blood chain. Two modes:
 *  MODE 0 - /b_chained outside a domain: bursts from the player's chest, flies to the creature under the cursor and shackles it.
 *  MODE 1/2 - /b_chained inside a domain: grows from a point on the domain surface (anchor), rises in an arc and
 *            shackles the creature's body with a ring at height END_FRAC (legs / waist / chest). MODE 2 is the creature's "main" chain,
 *            it plays the grab sound (so three chains on one creature don't all shout at once).
 *
 * Timeline: [0..SHOOT] the chain shoots out (the head crawls along a winding curve), SHOOT - the shackles snap shut,
 * then HOLD_TICKS the chain is taut and pulsing, then BREAK_TICKS - disintegration.
 * The positions of the ends are computed on the client (owner/anchor and target), so the chain is "alive" and follows the creature.
 */
public class BloodChainEntity extends Entity {
    /** Aiming range, in blocks. */
    public static final double RANGE = 32.0;
    /** How many ticks the chain holds after it has latched on. */
    public static final int HOLD_TICKS = 160;
    /** Chain disintegration, in ticks. */
    public static final int BREAK_TICKS = 16;
    /** Chain head launch speed, in blocks per tick. */
    public static final double SHOOT_SPEED = 3.0;
    /** Spacing between links. */
    public static final float LINK_PITCH = 0.46F;
    /** Parameters of the pulse wave running along the chain: phase = s * K - age * W. */
    public static final float PULSE_K = 0.8F;
    public static final float PULSE_W = 0.5F;

    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(BloodChainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_ID =
            SynchedEntityData.defineId(BloodChainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHOOT =
            SynchedEntityData.defineId(BloodChainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> END_TICK =
            SynchedEntityData.defineId(BloodChainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(BloodChainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> ANCHOR =
            SynchedEntityData.defineId(BloodChainEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> END_FRAC =
            SynchedEntityData.defineId(BloodChainEntity.class, EntityDataSerializers.FLOAT);

    public BloodChainEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER_ID, -1);
        builder.define(TARGET_ID, -1);
        builder.define(SHOOT, 0);
        builder.define(END_TICK, -1);
        builder.define(MODE, 0);
        builder.define(ANCHOR, new Vector3f());
        builder.define(END_FRAC, 0.5F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    /** Mode 0: from the owner's chest to the target. Call AFTER setPos and BEFORE addFreshEntity. */
    public void bind(Entity owner, Entity target) {
        double dist = chestOf(owner, 1.0F, 0.62F).distanceTo(chestOf(target, 1.0F, 0.5F));
        this.entityData.set(OWNER_ID, owner.getId());
        this.entityData.set(TARGET_ID, target.getId());
        this.entityData.set(SHOOT, Mth.clamp((int) Math.ceil(dist / SHOOT_SPEED), 5, 14));
    }

    /** Domain mode: from the anchor point to a ring at height endFrac of the target's body. */
    public void bindGrounded(Vec3 anchor, Entity target, float endFrac, boolean main) {
        double dist = anchor.distanceTo(chestOf(target, 1.0F, endFrac));
        this.entityData.set(MODE, main ? 2 : 1);
        this.entityData.set(ANCHOR, new Vector3f((float) anchor.x, (float) anchor.y, (float) anchor.z));
        this.entityData.set(TARGET_ID, target.getId());
        this.entityData.set(END_FRAC, endFrac);
        this.entityData.set(SHOOT, Mth.clamp((int) Math.ceil(dist / SHOOT_SPEED), 4, 10));
    }

    public boolean isGrounded() {
        return this.entityData.get(MODE) > 0;
    }

    private boolean isMain() {
        return this.entityData.get(MODE) != 1;
    }

    public Vec3 anchorVec() {
        Vector3f a = this.entityData.get(ANCHOR);
        return new Vec3(a.x(), a.y(), a.z());
    }

    private float endFrac() {
        return this.entityData.get(END_FRAC);
    }

    public int getShoot() {
        return this.entityData.get(SHOOT);
    }

    /** Tick at which the chain started to break (-1 - still holding). */
    public int getEndTick() {
        return this.entityData.get(END_TICK);
    }

    public Entity owner() {
        int id = this.entityData.get(OWNER_ID);
        return id < 0 ? null : this.level().getEntity(id);
    }

    public Entity target() {
        int id = this.entityData.get(TARGET_ID);
        return id < 0 ? null : this.level().getEntity(id);
    }

    // ------------------------------------------------------------------ chain geometry

    /** Point on the creature's body: frac - fraction of height (0 = feet, 1 = top of the head). */
    public static Vec3 chestOf(Entity e, float pt, float frac) {
        return new Vec3(
                Mth.lerp(pt, e.xo, e.getX()),
                Mth.lerp(pt, e.yo, e.getY()) + e.getBbHeight() * frac,
                Mth.lerp(pt, e.zo, e.getZ()));
    }

    public Vec3 startPoint(float pt) {
        if (isGrounded()) {
            return anchorVec();
        }
        Entity o = owner();
        return o == null ? position() : chestOf(o, pt, 0.62F);
    }

    public static float ringRadius(Entity target) {
        return Math.max(target.getBbWidth() * 0.7F, 0.45F);
    }

    /** Centre of the shackle ring on the target's body (height depends on END_FRAC). */
    public Vec3 waistPoint(float pt) {
        Entity t = target();
        return t == null ? position() : chestOf(t, pt, endFrac());
    }

    /** Chain end: the point of the shackle ring closest to the chain start. */
    public Vec3 endPoint(float pt) {
        Entity t = target();
        if (t == null) {
            return position();
        }
        Vec3 waist = chestOf(t, pt, endFrac());
        Vec3 toStart = startPoint(pt).subtract(waist);
        Vec3 h = new Vec3(toStart.x, 0.0, toStart.z);
        h = h.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : h.normalize();
        return waist.add(h.scale(ringRadius(t)));
    }

    /**
     * Chain point at path fraction s (0..1). Static shape: a straight line from a to b with constant sag under gravity
     * (for a chain from the ground - a constant upward arc). No wiggles and no dependence on time.
     * The age and shoot parameters are kept for call compatibility and are unused.
     */
    public static Vec3 curvePoint(Vec3 a, Vec3 b, float s, float age, int shoot, boolean grounded) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 1.0E-4) {
            return a;
        }
        double sag = grounded
                ? -len * 0.12 * Mth.sin(Mth.PI * s)
                : len * 0.02 * 4.0 * s * (1.0 - s);
        return a.add(d.scale(s)).subtract(0.0, sag, 0.0);
    }

    // ------------------------------------------------------------------ server

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            BloodChainClient.tick(this);
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        Entity owner = owner();
        Entity target = target();
        boolean grounded = isGrounded();
        boolean valid;
        if (grounded) {
            valid = target != null && target.isAlive() && target.level() == level;
        } else {
            valid = owner != null && owner.isAlive() && owner.level() == level
                    && target != null && target.isAlive() && target.level() == level
                    && chestOf(owner, 1.0F, 0.62F).distanceTo(chestOf(target, 1.0F, 0.5F)) < RANGE + 16.0;
        }
        int t = this.tickCount;
        int shoot = getShoot();

        if (getEndTick() >= 0) {
            if (t >= getEndTick() + BREAK_TICKS) {
                this.discard();
            }
            return;
        }
        if (!valid || t >= shoot + HOLD_TICKS) {
            startBreak(level, target);
            return;
        }

        if (t == 1) {
            if (grounded) {
                groundEruption(level, target);
            } else {
                eruption(level, owner, target);
            }
        }
        if (t == shoot) {
            attach(level, target);
        }
    }

    private void startBreak(ServerLevel level, Entity target) {
        this.entityData.set(END_TICK, this.tickCount);
        if (target == null) {
            return;
        }
        // the chain is breaking: blood needles and drops along the whole length
        RandomSource rnd = this.random;
        boolean grounded = isGrounded();
        Vec3 a = startPoint(1.0F);
        Vec3 b = chestOf(target, 1.0F, grounded ? endFrac() : 0.5F);
        int samples = grounded ? 8 : 18;
        for (int i = 0; i < samples; i++) {
            Vec3 p = curvePoint(a, b, rnd.nextFloat(), this.tickCount, getShoot(), grounded);
            level.sendParticles(ModParticles.BLOOD_DROP.get(), p.x, p.y, p.z, grounded ? 3 : 6, 0.1, 0.1, 0.1, 0.12);
            for (int k = 0; k < 2; k++) {
                level.sendParticles(ModParticles.BLOOD_STREAK.get(), p.x, p.y, p.z, 0,
                        rnd.nextGaussian() * 0.35, 0.1 + rnd.nextDouble() * 0.3, rnd.nextGaussian() * 0.35, 1.0);
            }
        }
    }

    /** Mode 0: the chain bursts from the chest: a cone of needles forward, a shock ring, splashes backward, veins on the ground. */
    private void eruption(ServerLevel level, Entity owner, Entity target) {
        RandomSource rnd = this.random;
        Vec3 chest = chestOf(owner, 1.0F, 0.62F);
        Vec3 to = chestOf(target, 1.0F, 0.5F).subtract(chest);
        Vec3 dir = to.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : to.normalize();

        // 1) cone of needles forward along the chain direction
        for (int i = 0; i < 40; i++) {
            Vec3 v = dir.add(gauss(rnd, 0.35)).normalize().scale(0.5 + rnd.nextDouble() * 1.0);
            level.sendParticles(ModParticles.BLOOD_STREAK.get(), chest.x, chest.y, chest.z, 0, v.x, v.y, v.z, 1.0);
        }
        // 2) shock ring across the chain
        Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
        Vec3 up2 = side.cross(dir);
        for (int i = 0; i < 26; i++) {
            double ang = Math.PI * 2.0 * i / 26.0;
            double sp = 0.35 + rnd.nextDouble() * 0.45;
            Vec3 v = side.scale(Math.cos(ang) * sp).add(up2.scale(Math.sin(ang) * sp));
            level.sendParticles(ModParticles.BLOOD_STREAK.get(), chest.x, chest.y, chest.z, 0, v.x, v.y, v.z, 1.0);
        }
        // 3) ragged splashes backward
        for (int i = 0; i < 14; i++) {
            Vec3 v = dir.scale(-1.0).add(gauss(rnd, 0.6)).normalize().scale(0.2 + rnd.nextDouble() * 0.3);
            level.sendParticles(ModParticles.BLOOD_STREAK.get(), chest.x, chest.y, chest.z, 0, v.x, v.y + 0.1, v.z, 1.0);
        }
        // 4) directed splashes forward (without the fan-shaped "waves") + mist
        BloodSprayEffect.spawn(level, owner.getX(), owner.getY(), owner.getZ(), dir.x, dir.z, 0.6, BloodShared.NO_WAVES);
        level.sendParticles(ModParticles.BLOOD_MIST.get(), chest.x, chest.y, chest.z, 14, 0.25, 0.3, 0.25, 0.05);
        // 5) veins on the ground around the owner
        veinsAround(level, owner.getX(), owner.getY(), owner.getZ(), 5, 0.3, 1.6);

    }

    /** Domain mode: the chain pierces the surface at the anchor point. */
    private void groundEruption(ServerLevel level, Entity target) {
        RandomSource rnd = this.random;
        Vec3 a = anchorVec();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        // needles strike upward in a cone, from under the ground
        for (int i = 0; i < 12; i++) {
            Vec3 v = up.add(gauss(rnd, 0.4)).normalize().scale(0.5 + rnd.nextDouble() * 0.8);
            level.sendParticles(ModParticles.BLOOD_STREAK.get(), a.x, a.y, a.z, 0, v.x, v.y, v.z, 1.0);
        }
        // ring of splashes across the surface
        for (int i = 0; i < 10; i++) {
            double ang = Math.PI * 2.0 * i / 10.0;
            level.sendParticles(ModParticles.BLOOD_STREAK.get(), a.x, a.y + 0.05, a.z, 0,
                    Math.cos(ang) * 0.4, 0.08, Math.sin(ang) * 0.4, 1.0);
        }
        level.sendParticles(ModParticles.BLOOD_DROP.get(), a.x, a.y + 0.1, a.z, 12, 0.15, 0.1, 0.15, 0.2);
        level.sendParticles(ModParticles.BLOOD_RIPPLE.get(), a.x, a.y + 0.05, a.z, 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** The shackles snap shut on the target: ring of needles, column, veins under the feet (weaker in domain mode). */
    private void attach(ServerLevel level, Entity target) {
        RandomSource rnd = this.random;
        boolean grounded = isGrounded();
        Vec3 waist = chestOf(target, 1.0F, grounded ? endFrac() : 0.5F);
        double r = ringRadius(target);
        int ringN = grounded ? 12 : 32;
        int fountainN = grounded ? 5 : 16;

        // ring of needles (horizontal, around the shackle circumference)
        for (int i = 0; i < ringN; i++) {
            double ang = Math.PI * 2.0 * i / ringN;
            double sp = 0.45 + rnd.nextDouble() * 0.45;
            level.sendParticles(ModParticles.BLOOD_STREAK.get(),
                    waist.x + Math.cos(ang) * r, waist.y, waist.z + Math.sin(ang) * r, 0,
                    Math.cos(ang) * sp, 0.05 + rnd.nextDouble() * 0.2, Math.sin(ang) * sp, 1.0);
        }
        // fountain upward
        for (int i = 0; i < fountainN; i++) {
            level.sendParticles(ModParticles.BLOOD_STREAK.get(), waist.x, waist.y, waist.z, 0,
                    rnd.nextGaussian() * 0.12, 0.6 + rnd.nextDouble() * 0.6, rnd.nextGaussian() * 0.12, 1.0);
        }
        level.sendParticles(ModParticles.BLOOD_DROP.get(), waist.x, waist.y, waist.z, grounded ? 18 : 60, 0.3, 0.4, 0.3, 0.3);
        level.sendParticles(ModParticles.BLOOD_MIST.get(), waist.x, waist.y, waist.z, grounded ? 5 : 16, 0.4, 0.4, 0.4, 0.06);
        // veins under the feet
        veinsAround(level, target.getX(), target.getY(), target.getZ(), grounded ? 2 : 6, 0.4, 2.4);

    }

    private void veinsAround(ServerLevel level, double x, double y, double z, int count, double minR, double maxR) {
        RandomSource rnd = this.random;
        for (int i = 0; i < count; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double rad = minR + rnd.nextDouble() * (maxR - minR);
            double vx = x + Math.cos(ang) * rad;
            double vz = z + Math.sin(ang) * rad;
            double gy = BloodSprayEffect.groundY(level, vx, y, vz);
            level.sendParticles(ModParticles.BLOOD_VEIN.get(), vx, gy, vz, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static Vec3 gauss(RandomSource rnd, double s) {
        return new Vec3(rnd.nextGaussian() * s, rnd.nextGaussian() * s, rnd.nextGaussian() * s);
    }
    /** Server: break the chain now (called when the ability's bind ends). */
    public void release() {
        if (this.level() instanceof ServerLevel sl && getEndTick() < 0) {
            startBreak(sl, target());
        }
    }
}
