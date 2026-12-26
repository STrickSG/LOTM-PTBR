package de.jakob.lotm.entity.custom;

import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarManager;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteState;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class ParasiteWormEntity extends Projectile {

    private static final EntityDataAccessor<Integer> TARGET =
            SynchedEntityData.defineId(ParasiteWormEntity.class, EntityDataSerializers.INT);
    private static final int MAX_LIFE = 80;
    private static final double SPEED = 0.85;

    private String charPathway = ParasiteState.NONE;
    private int charSeq = ParasiteState.NO_SEQ;
    private boolean silentWorm;
    private boolean resolved;
    @Nullable private UUID ownerId;

    public ParasiteWormEntity(EntityType<? extends ParasiteWormEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setup(ServerPlayer owner, LivingEntity target, String charPathway, int charSeq, boolean silent) {
        setOwner(owner);
        this.ownerId = owner.getUUID();
        this.charPathway = charPathway;
        this.charSeq = charSeq;
        this.silentWorm = silent;
        Vec3 eye = owner.getEyePosition();
        moveTo(eye.x, eye.y - 0.25, eye.z, owner.getYRot(), owner.getXRot());
        this.entityData.set(TARGET, target.getId());
        Vec3 direction = target.getBoundingBox().getCenter().subtract(position());
        if (direction.lengthSqr() > 1.0E-6) setDeltaMovement(direction.normalize().scale(SPEED));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TARGET, -1);
    }

    public String charPathway() {
        return charPathway;
    }

    public int charSeq() {
        return charSeq;
    }

    public boolean isSilentWorm() {
        return silentWorm;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();

        if (!level().isClientSide) {
            if (resolved) return;
            if (tickCount > MAX_LIFE || ownerId == null) {
                fail();
                return;
            }
            Entity entity = level().getEntity(this.entityData.get(TARGET));
            if (!(entity instanceof LivingEntity target) || !target.isAlive()) {
                fail();
                return;
            }
            Vec3 to = target.getBoundingBox().getCenter().subtract(position());
            double distance = to.length();
            if (distance <= SPEED + target.getBbWidth() * 0.5) {
                resolved = true;
                AvatarManager.onWormArrived(this, ownerId, target);
                discard();
                return;
            }
            motion = to.scale(SPEED / distance);
            setDeltaMovement(motion);
        }

        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        if (motion.lengthSqr() > 1.0E-6) {
            double horizontal = motion.horizontalDistance();
            setYRot((float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG));
            setXRot((float) (Mth.atan2(motion.y, horizontal) * Mth.RAD_TO_DEG));
            yRotO = getYRot();
            xRotO = getXRot();
        }
    }

    public boolean isChasing(Entity entity) {
        return this.entityData.get(TARGET) == entity.getId();
    }

    public void repel() {
        if (!resolved) fail();
    }

    private void fail() {
        resolved = true;
        refund();
        discard();
    }

    private void refund() {
        MinecraftServer server = getServer();
        if (server != null && ownerId != null) AvatarManager.refund(server, ownerId, charPathway, charSeq);
        charPathway = ParasiteState.NONE;
    }

    @Override
    public void onRemovedFromLevel() {
        if (!level().isClientSide && !resolved) {
            resolved = true;
            RemovalReason reason = getRemovalReason();
            if ((reason == null || !reason.shouldDestroy()) && level() instanceof ServerLevel serverLevel) {
                ServerScheduler.scheduleDelayed(1, this::refund, serverLevel);
            } else {
                refund();
            }
        }
        super.onRemovedFromLevel();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
