package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;


public class BloodSpikeEntity extends Entity {
    /** Maximum gaze ray range, in blocks. */
    public static final double RANGE = 48.0;
    /** Flight speed, in blocks per tick. */
    public static final double SPEED = 3.0;
    /** Spike length. */
    public static final float LENGTH = 3.2F;
    /** Spike radius at the base. */
    public static final float BASE_RADIUS = 0.2F;
    /** How many ticks the spike stays stuck in after the hit. */
    public static final int HOLD_TICKS = 30;
    /** How many ticks the spike takes to dissolve. */
    public static final int FADE_TICKS = 10;
    /** Splash settings on impact (also used by other effects of the mod). */
    public static final BloodSprayEffect.Settings IMPACT = createImpactSettings();

    /** Splash without "waves" (fan-shaped sheets of blood): drops, mist and splats remain. For the spike and the blade. */
    public static final BloodSprayEffect.Settings NO_WAVES = createNoWavesSettings();

    private static BloodSprayEffect.Settings createNoWavesSettings() {
        BloodSprayEffect.Settings s = createImpactSettings();
        s.sheets = 0;
        s.coreSheets = 0;
        return s;
    }

    private static BloodSprayEffect.Settings createImpactSettings() {
        BloodSprayEffect.Settings s = new BloodSprayEffect.Settings();
        s.reach = 1.0;
        s.coneAngleDeg = 55.0;
        s.sheets = 10;
        s.coreSheets = 3;
        s.sheetHeight = 0.6;
        s.upward = 0.8;
        s.drops = 60;
        s.mist = 8;
        s.splats = 30;
        s.splatDistance = 4.0;
        return s;
    }

    private static final EntityDataAccessor<Vector3f> TARGET =
            SynchedEntityData.defineId(BloodSpikeEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> FLIGHT =
            SynchedEntityData.defineId(BloodSpikeEntity.class, EntityDataSerializers.INT);

    public BloodSpikeEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TARGET, new Vector3f());
        builder.define(FLIGHT, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    /** Launch: call AFTER setPos(start) and BEFORE addFreshEntity. */
    public void launch(Vec3 target) {
        double dist = position().distanceTo(target);
        int flight = Mth.clamp((int) Math.ceil(dist / SPEED), 2, 20);
        this.entityData.set(TARGET, new Vector3f((float) target.x, (float) target.y, (float) target.z));
        this.entityData.set(FLIGHT, flight);
    }

    public int getFlightTicks() {
        return this.entityData.get(FLIGHT);
    }

    public Vec3 targetVec() {
        Vector3f t = this.entityData.get(TARGET);
        return new Vec3(t.x(), t.y(), t.z());
    }

    /** How far (in blocks from the start) the spike tip has advanced by moment age. */
    public float travel(float age) {
        int f = getFlightTicks();
        if (f <= 0) {
            return 0.0F;
        }
        float dist = (float) targetVec().subtract(position()).length();
        return dist * Mth.clamp(age / f, 0.0F, 1.0F);
    }

    /** 1 while the spike is visible, then smoothly 0. */
    public float visibility(float age) {
        float hold = getFlightTicks() + HOLD_TICKS;
        return age <= hold ? 1.0F : Mth.clamp(1.0F - (age - hold) / FADE_TICKS, 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            BloodSpikeClient.tick(this);
            return;
        }
        int flight = getFlightTicks();
        if (flight <= 0) {
            if (this.tickCount > 5) {
                this.discard();       // not launched
            }
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        if (this.tickCount == 1) {
            // blood sprays from the launch point
            level.sendParticles(ModParticles.BLOOD_DROP.get(), getX(), getY(), getZ(), 14, 0.1, 0.1, 0.1, 0.15);
        }
        if (this.tickCount == flight) {
            impact(level);
        }
        if (this.tickCount > flight + HOLD_TICKS + FADE_TICKS) {
            this.discard();
        }
    }

    private void impact(ServerLevel level) {
        Vec3 t = targetVec();
        Vec3 d = t.subtract(position());
        double len = d.length();
        double dirX = len > 1.0E-4 ? d.x / len : 0.0;
        double dirZ = len > 1.0E-4 ? d.z / len : 0.0;
        // the splash strikes back from the impact point; if the spike flew almost vertically - in a random direction
        double sx = -dirX;
        double sz = -dirZ;
        if (Math.hypot(sx, sz) < 0.25) {
            double a = this.random.nextDouble() * Math.PI * 2.0;
            sx = Math.cos(a);
            sz = Math.sin(a);
        }
        BloodSprayEffect.spawn(level, t.x, t.y, t.z, sx, sz, 0.7, NO_WAVES);


    }
}
