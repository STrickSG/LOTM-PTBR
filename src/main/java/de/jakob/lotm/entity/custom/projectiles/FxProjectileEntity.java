package de.jakob.lotm.entity.custom.projectiles;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ConcurrentModificationException;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class FxProjectileEntity extends Projectile {

    private static final EntityDataAccessor<String> FX_ID = SynchedEntityData.defineId(FxProjectileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> FX_SCALE = SynchedEntityData.defineId(FxProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DIRECTION = SynchedEntityData.defineId(FxProjectileEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> FX_COLOR = SynchedEntityData.defineId(FxProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VFX_ID = SynchedEntityData.defineId(FxProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VFX_POWER = SynchedEntityData.defineId(FxProjectileEntity.class, EntityDataSerializers.FLOAT);

    private String impactFx;
    private double impactScale = 1;
    private int maxAge = 20 * 10;
    private Predicate<Vec3> entityHit = pos -> false;
    private Consumer<BlockHitResult> blockHit = hit -> {};
    private EntityEffectExecutor executor;
    private boolean vfxStarted;

    public FxProjectileEntity(EntityType<? extends FxProjectileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public FxProjectileEntity(Level level, LivingEntity owner, Vec3 start, Vec3 velocity, String fx, float scale) {
        this(ModEntities.FX_PROJECTILE.get(), level);
        setOwner(owner);
        setPos(start);
        setDeltaMovement(velocity);
        Vec3 dir = velocity.normalize();
        this.entityData.set(FX_ID, fx);
        this.entityData.set(FX_SCALE, scale);
        this.entityData.set(DIRECTION, new Vector3f((float) dir.x, (float) dir.y, (float) dir.z));
        face(dir);
    }

    public void redirect(Vec3 velocity) {
        setDeltaMovement(velocity);
        Vec3 dir = velocity.normalize();
        this.entityData.set(DIRECTION, new Vector3f((float) dir.x, (float) dir.y, (float) dir.z));
        face(dir);
    }

    public FxProjectileEntity vfx(int effectId, float power) {
        this.entityData.set(VFX_ID, effectId);
        this.entityData.set(VFX_POWER, power);
        return this;
    }

    private void face(Vec3 dir) {
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float pitch = (float) Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, -dir.y))));
        setYRot(yaw);
        setXRot(pitch);
        yRotO = yaw;
        xRotO = pitch;
    }

    public FxProjectileEntity impact(String fx, double scale) {
        this.impactFx = fx;
        this.impactScale = scale;
        return this;
    }

    public FxProjectileEntity maxAge(int ticks) {
        this.maxAge = ticks;
        return this;
    }

    public FxProjectileEntity color(int color) {
        this.entityData.set(FX_COLOR, color);
        return this;
    }

    public FxProjectileEntity onEntityHit(Predicate<Vec3> hit) {
        this.entityHit = hit;
        return this;
    }

    public FxProjectileEntity onBlockHit(Consumer<BlockHitResult> hit) {
        this.blockHit = hit;
        return this;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FX_ID, "");
        builder.define(FX_SCALE, 1f);
        builder.define(DIRECTION, new Vector3f(0, 1, 0));
        builder.define(FX_COLOR, -1);
        builder.define(VFX_ID, -1);
        builder.define(VFX_POWER, 0f);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DIRECTION.equals(key) && executor != null && executor.getRuntime() != null) {
            Vector3f dir = entityData.get(DIRECTION);
            executor.getRuntime().getRoot().updateRotation(FxHandler.pointing(new Vec3(dir.x, dir.y, dir.z)));
        }
    }

    private void startEffect() {
        String id = entityData.get(FX_ID);
        if (id.isEmpty()) return;
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, id));
        if (fx == null) return;
        int color = entityData.get(FX_COLOR);
        if (color >= 0) fx = ClientHandler.tintedPhotonEffect(fx, color);
        Vector3f dir = entityData.get(DIRECTION);
        executor = new EntityEffectExecutor(fx, level(), this, EntityEffectExecutor.AutoRotate.NONE);
        executor.setForcedDeath(true);
        float scale = entityData.get(FX_SCALE);
        executor.setScale(scale, scale, scale);
        executor.setOffset(0, getBbHeight() / 2 - getEyeHeight(), 0);
        executor.setRotation(FxHandler.pointing(new Vec3(dir.x, dir.y, dir.z)));
        try {
            executor.start();
        } catch (ConcurrentModificationException ignored) {
        }
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 pos = position();
        Vec3 velocity = getDeltaMovement();
        Vec3 next = pos.add(velocity);

        if (level().isClientSide) {
            Vector3f dir = entityData.get(DIRECTION);
            face(new Vec3(dir.x, dir.y, dir.z));
            if (!vfxStarted && entityData.get(VFX_ID) >= 0) {
                vfxStarted = true;
                ClientHandler.followEffect(entityData.get(VFX_ID), this, entityData.get(FX_SCALE), entityData.get(VFX_POWER));
            }
            if (executor == null) startEffect();
            setPos(next);
            return;
        }

        if (tickCount > maxAge) {
            explode(pos);
            return;
        }

        BlockHitResult clip = level().clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = clip.getType() == HitResult.Type.MISS ? next : clip.getLocation();

        double length = end.distanceTo(pos);
        int steps = Math.max(1, (int) Math.ceil(length / 0.5));
        for (int i = 1; i <= steps; i++) {
            Vec3 sample = pos.lerp(end, i / (double) steps);
            if (entityHit.test(sample)) {
                explode(sample);
                return;
            }
        }

        if (clip.getType() != HitResult.Type.MISS) {
            blockHit.accept(clip);
            explode(clip.getLocation().subtract(velocity.normalize().scale(0.3)));
            return;
        }

        setPos(next);
    }

    private void explode(Vec3 at) {
        if (impactFx != null && level() instanceof ServerLevel serverLevel) {
            FxHandler.play(serverLevel, impactFx, at, impactScale);
        }
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
