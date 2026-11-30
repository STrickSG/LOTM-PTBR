package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.entity.client.ability_entities.abyss_pathway.BloodClawGeometry;
import de.jakob.lotm.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Claw slash (/Klaws). Marks remain only on a hit:
 *   mode 0 (miss)            - three glowing arcs flash in the air and fade within MISS_LIFE ticks, no wounds or mark particles;
 *   mode 1 (block)           - wounds open on the block face, block shards fly out of them, last LIFETIME ticks;
 *   mode 2 (creature)        - wounds on the creature's body, moving together with it; while the creature is alive.
 * Hit timeline: claw swipes (ticks 1-8), the wounds open and "breathe", then close up (CLOSE_TICKS).
 * The server handles one-off splashes and sounds, the client handles rendering (BloodClawRenderer) and atmospheric particles (BloodClawClient).
 */
public class BloodClawEntity extends Entity {
    /** How many ticks a slash that hit a block or creature lives. */
    public static final int LIFETIME = 110;
    /** How many ticks at the end the wounds close up over. */
    public static final int CLOSE_TICKS = 16;
    /** How many ticks the slash flickers on a miss. */
    public static final int MISS_LIFE = 14;

    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(BloodClawEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACH_ID =
            SynchedEntityData.defineId(BloodClawEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> OFFSET =
            SynchedEntityData.defineId(BloodClawEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> NORMAL =
            SynchedEntityData.defineId(BloodClawEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> UPDIR =
            SynchedEntityData.defineId(BloodClawEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(BloodClawEntity.class, EntityDataSerializers.FLOAT);

    /** Server only: what the slash hit. */
    private BlockPos hitPos;
    private BlockState hitState;

    public BloodClawEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MODE, 0);
        builder.define(ATTACH_ID, -1);
        builder.define(OFFSET, new Vector3f());
        builder.define(NORMAL, new Vector3f(0.0F, 0.0F, 1.0F));
        builder.define(UPDIR, new Vector3f(0.0F, 1.0F, 0.0F));
        builder.define(SCALE, 1.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    /**
     * Setup before addFreshEntity (after setPos).
     * mode 2: offset / normal / up are in the creature's LOCAL body coordinates attachId (BloodClawGeometry.encode);
     * otherwise in world coordinates.
     */
    public void setup(int mode, int attachId, Vec3 offset, Vec3 normal, Vec3 up, float scale) {
        this.entityData.set(MODE, mode);
        this.entityData.set(ATTACH_ID, attachId);
        this.entityData.set(OFFSET, vec(offset));
        this.entityData.set(NORMAL, vec(normal));
        this.entityData.set(UPDIR, vec(up));
        this.entityData.set(SCALE, scale);
    }

    public void setBlockHit(BlockPos pos, BlockState state) {
        this.hitPos = pos;
        this.hitState = state;
    }

    private static Vector3f vec(Vec3 v) {
        return new Vector3f((float) v.x, (float) v.y, (float) v.z);
    }

    private static Vec3 vec(Vector3f v) {
        return new Vec3(v.x(), v.y(), v.z());
    }

    public int getHitMode() {
        return this.entityData.get(MODE);
    }

    public Entity attached() {
        int id = this.entityData.get(ATTACH_ID);
        return id < 0 ? null : this.level().getEntity(id);
    }

    public Vec3 offsetVec() {
        return vec(this.entityData.get(OFFSET));
    }

    public Vec3 normalVec() {
        return vec(this.entityData.get(NORMAL));
    }

    public Vec3 upVec() {
        return vec(this.entityData.get(UPDIR));
    }

    public float getScaleFactor() {
        return this.entityData.get(SCALE);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            BloodClawClient.tick(this);
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        int mode = getHitMode();
        int t = this.tickCount;
        if (t >= BloodClawGeometry.lifetime(mode)) {
            this.discard();
            return;
        }
        if (mode == 2) {
            Entity a = attached();
            if (a == null || !a.isAlive()) {
                closeBurst(level);      // the creature died or vanished - the wounds close up immediately
                this.discard();
                return;
            }
        }

        for (int k = 0; k < BloodClawGeometry.CLAWS; k++) {
            if (t == 2 + 2 * k) {
                strikeBurst(level, k, mode);
            }
        }
        if (mode == 0) {
            return;                     // on a miss nothing else remains
        }
        if (t == 7) {
            groundVeins(level);
        }
        if (t == BloodClawGeometry.lifetime(mode) - CLOSE_TICKS) {
            closeBurst(level);
        }
    }

    /** Swipe of claw k: blood needles fly out of the slash in a fan (along the swipe and to the sides). On a hit - also shards/soot. */
    private void strikeBurst(ServerLevel level, int k, int mode) {
        RandomSource rnd = this.random;
        float[] p = new float[2];
        float[] tg = new float[2];
        BloodClawGeometry.Frame f = BloodClawGeometry.frame(this, 1.0F);
        for (int i = 0; i <= 9; i++) {
            float t = i / 9.0F;
            BloodClawGeometry.point(k, t, p);
            BloodClawGeometry.tangent(k, t, tg);
            Vec3 w = BloodClawGeometry.world(f, p[0], p[1], 0.0F);
            Vec3 dir = BloodClawGeometry.worldDir(f, tg[0], tg[1]);
            int streaks = mode == 0 ? 1 : 2;
            for (int s = 0; s < streaks; s++) {
                double side = s == 0 ? 1.0 : -1.0;
                Vec3 v = dir.scale(0.35 + rnd.nextDouble() * 0.5)
                        .add(f.n().scale(side * (0.08 + rnd.nextDouble() * 0.25)))
                        .add(rnd.nextGaussian() * 0.06, rnd.nextGaussian() * 0.06, rnd.nextGaussian() * 0.06);
                level.sendParticles(ModParticles.BLOOD_STREAK.get(), w.x, w.y, w.z, 0, v.x, v.y, v.z, 1.0);
            }
            if (mode == 0) {
                continue;               // miss: only light needles along the swipe
            }
            level.sendParticles(ModParticles.BLOOD_DROP.get(), w.x, w.y, w.z, 3, 0.05, 0.05, 0.05, 0.1);
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.SQUID_INK, w.x, w.y, w.z, 2, 0.06, 0.06, 0.06, 0.02);
                level.sendParticles(ModParticles.BLOOD_SOOT.get(), w.x, w.y, w.z, 2, 0.1, 0.1, 0.1, 0.02);
            }
            if (this.hitState != null && i % 3 == 0) {
                // the claws tear out chunks of the block
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, this.hitState),
                        w.x, w.y, w.z, 4, 0.08, 0.08, 0.08, 0.1);
            }
        }
    }

    /** Veins on the ground under the slash: blood runs down and spreads in cracks. */
    private void groundVeins(ServerLevel level) {
        RandomSource rnd = this.random;
        BloodClawGeometry.Frame f = BloodClawGeometry.frame(this, 1.0F);
        for (int i = 0; i < 4; i++) {
            double x = f.c().x + (rnd.nextDouble() * 2.0 - 1.0) * 1.1;
            double z = f.c().z + (rnd.nextDouble() * 2.0 - 1.0) * 1.1;
            double gy = BloodSprayEffect.groundY(level, x, f.c().y, z);
            level.sendParticles(ModParticles.BLOOD_VEIN.get(), x, gy, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** The wounds close up: a last burst of blood and soot across all the slashes. */
    private void closeBurst(ServerLevel level) {
        RandomSource rnd = this.random;
        float[] p = new float[2];
        BloodClawGeometry.Frame f = BloodClawGeometry.frame(this, 1.0F);
        for (int k = 0; k < BloodClawGeometry.CLAWS; k++) {
            for (int i = 0; i < 6; i++) {
                float t = (i + rnd.nextFloat()) / 6.0F;
                BloodClawGeometry.point(k, t, p);
                Vec3 w = BloodClawGeometry.world(f, p[0], p[1], 0.0F);
                double side = rnd.nextBoolean() ? 1.0 : -1.0;
                level.sendParticles(ModParticles.BLOOD_STREAK.get(), w.x, w.y, w.z, 0,
                        f.n().x * side * 0.25 + rnd.nextGaussian() * 0.08, rnd.nextGaussian() * 0.08 + 0.05,
                        f.n().z * side * 0.25 + rnd.nextGaussian() * 0.08, 1.0);
                level.sendParticles(ModParticles.BLOOD_DROP.get(), w.x, w.y, w.z, 4, 0.05, 0.05, 0.05, 0.08);
                level.sendParticles(ModParticles.BLOOD_SOOT.get(), w.x, w.y, w.z, 2, 0.1, 0.1, 0.1, 0.02);
            }
        }
    }
}
