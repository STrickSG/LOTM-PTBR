package de.jakob.lotm.entity.custom;

import de.jakob.lotm.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

public class SeveredLimbEntity extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(SeveredLimbEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Byte> PART = SynchedEntityData.defineId(SeveredLimbEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> SPIN = SynchedEntityData.defineId(SeveredLimbEntity.class, EntityDataSerializers.FLOAT);

    public float tumble;
    public float tumbleO;

    public SeveredLimbEntity(EntityType<? extends SeveredLimbEntity> type, Level level) {
        super(type, level);
    }

    public SeveredLimbEntity(Level level, UUID owner, int part, Vec3 pos, Vec3 velocity, float yaw) {
        this(ModEntities.SEVERED_LIMB.get(), level);
        entityData.set(OWNER, Optional.of(owner));
        entityData.set(PART, (byte) part);
        entityData.set(SPIN, 18f + random.nextFloat() * 22f);
        setPos(pos);
        setDeltaMovement(velocity);
        setYRot(yaw);
        yRotO = yaw;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, Optional.empty());
        builder.define(PART, (byte) 0);
        builder.define(SPIN, 0f);
    }

    public Optional<UUID> owner() {
        return entityData.get(OWNER);
    }

    public int part() {
        return entityData.get(PART);
    }

    @Override
    public void tick() {
        super.tick();
        tumbleO = tumble;
        Vec3 motion = getDeltaMovement();
        if (!isNoGravity()) motion = motion.add(0, -0.04, 0);
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        Vec3 after = getDeltaMovement();
        if (onGround()) {
            after = new Vec3(after.x * 0.55, motion.y < -0.12 ? -motion.y * 0.3 : 0, after.z * 0.55);
        } else {
            after = after.scale(0.98);
            tumble += entityData.get(SPIN);
        }
        if (horizontalCollision) after = new Vec3(-after.x * 0.4, after.y, -after.z * 0.4);
        setDeltaMovement(after);
        if (!level().isClientSide && tickCount > 20 * 30) discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
