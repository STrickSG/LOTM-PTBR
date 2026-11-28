package de.jakob.lotm.entity.custom.ability_entities.twilight_giant;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class ProtectionBarrierEntity extends Entity {
    public static final int GROW_TICKS = 24;
    public static final int FADE_TICKS = 15;
    public static final double WALL_HALF_WIDTH = 3.0D;
    public static final double WALL_BACK = 8.0D;
    public static final double WALL_FRONT = 10.0D;
    public static final double WALL_HEIGHT = 4.0D;
    /** The dome's sphere centre sits this far below the caster, so the shell meets the ground in a circle. */
    public static final double DOME_SINK = 5.0D;

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(ProtectionBarrierEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CLOSE_AT =
            SynchedEntityData.defineId(ProtectionBarrierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WALLS =
            SynchedEntityData.defineId(ProtectionBarrierEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> STRENGTH =
            SynchedEntityData.defineId(ProtectionBarrierEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FACING =
            SynchedEntityData.defineId(ProtectionBarrierEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(ProtectionBarrierEntity.class, EntityDataSerializers.INT);

    public ProtectionBarrierEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setRadius(float radius) {
        this.entityData.set(RADIUS, radius);
    }

    public float radius() {
        return this.entityData.get(RADIUS);
    }

    public void setWalls(Entity owner, float facingYaw) {
        this.entityData.set(WALLS, true);
        this.entityData.set(FACING, facingYaw);
        this.entityData.set(OWNER, owner.getId());
    }

    public boolean walls() {
        return this.entityData.get(WALLS);
    }

    public float facing() {
        return this.entityData.get(FACING);
    }

    public Entity owner() {
        return this.level().getEntity(this.entityData.get(OWNER));
    }

    public void setStrength(float strength) {
        if (Math.abs(strength - strength()) > 0.01F) this.entityData.set(STRENGTH, strength);
    }

    public float strength() {
        return this.entityData.get(STRENGTH);
    }

    public int closeAt() {
        return this.entityData.get(CLOSE_AT);
    }

    public void close() {
        if (closeAt() < 0) this.entityData.set(CLOSE_AT, 0);
        this.discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (closeAt() >= 0) this.discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 15.0F);
        builder.define(CLOSE_AT, -1);
        builder.define(WALLS, false);
        builder.define(STRENGTH, 1.0F);
        builder.define(FACING, 0.0F);
        builder.define(OWNER, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }
}
