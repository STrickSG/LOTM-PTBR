package de.jakob.lotm.entity.custom;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.item.custom.SeveredLimbItem;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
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
        refreshDimensions();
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
        if (!level().isClientSide && tickCount > 20 * 60 * 5) discard();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return part() >= 4 ? EntityDimensions.fixed(0.5f, 0.5f) : super.getDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (PART.equals(accessor)) refreshDimensions();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        UUID id = owner().orElse(getUUID());
        ServerPlayer online = level().getServer() == null ? null : level().getServer().getPlayerList().getPlayer(id);
        ItemStack head;
        if (part() == 4) {
            head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponents.PROFILE, online != null ? new ResolvableProfile(online.getGameProfile())
                    : new ResolvableProfile(Optional.empty(), Optional.of(id), new PropertyMap()));
        } else {
            head = SeveredLimbItem.create(id, online != null ? online.getGameProfile() : null, part());
        }
        if (!player.getInventory().add(head)) player.drop(head, false);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 0.8f);
        discard();
        return InteractionResult.CONSUME;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
