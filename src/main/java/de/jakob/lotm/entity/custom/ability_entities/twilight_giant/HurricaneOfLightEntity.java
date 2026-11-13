package de.jakob.lotm.entity.custom.ability_entities.twilight_giant;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.fx.FXRuntime;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ConcurrentModificationException;

public class HurricaneOfLightEntity extends TwilightVisualEntity {
    public static final float HEIGHT = 10.0F;
    public static final float AUTHORED_RADIUS = 5.0F;
    public static final int FADE_TICKS = 20;

    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(HurricaneOfLightEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RELEASING =
            SynchedEntityData.defineId(HurricaneOfLightEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> RELEASE_AGE =
            SynchedEntityData.defineId(HurricaneOfLightEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TWILIGHT =
            SynchedEntityData.defineId(HurricaneOfLightEntity.class, EntityDataSerializers.BOOLEAN);

    private EntityEffectExecutor executor;
    private boolean executorTwilight;
    private float executorRadius;

    public HurricaneOfLightEntity(EntityType<? extends HurricaneOfLightEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, -1);
        builder.define(RELEASING, false);
        builder.define(RELEASE_AGE, 0);
        builder.define(TWILIGHT, false);
    }

    public void setTwilight(boolean twilight) {
        this.entityData.set(TWILIGHT, twilight);
    }

    public boolean twilight() {
        return this.entityData.get(TWILIGHT);
    }

    public void setOwner(Entity owner) {
        this.entityData.set(OWNER, owner.getId());
    }

    public Entity owner() {
        return this.level().getEntity(this.entityData.get(OWNER));
    }

    public boolean releasing() {
        return this.entityData.get(RELEASING);
    }

    public void release() {
        if (releasing()) return;
        this.entityData.set(RELEASING, true);
        this.entityData.set(RELEASE_AGE, this.age);
    }

    public float fade(float partialTick) {
        if (!releasing()) return 0.0F;
        return Mth.clamp((getAge(partialTick) - this.entityData.get(RELEASE_AGE)) / FADE_TICKS, 0.0F, 1.0F);
    }

    public void drift(Vec3 goal, double speed) {
        Vec3 flat = new Vec3(goal.x - getX(), 0, goal.z - getZ());
        double dist = flat.length();
        Vec3 step = dist <= speed ? flat : flat.scale(speed / dist);
        double nx = getX() + step.x, nz = getZ() + step.z;
        double ny = groundY(nx, nz, getY());
        setPos(nx, Mth.lerp(0.35, getY(), ny), nz);
    }

    private double groundY(double x, double z, double reference) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, reference + 3, z);
        for (int i = 0; i < 12; i++) {
            BlockPos below = pos.below();
            if (!level().getBlockState(below).getCollisionShape(level(), below).isEmpty()
                    && level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()) {
                return pos.getY();
            }
            pos.move(0, -1, 0);
        }
        return reference;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            tickEffect();
        } else if (owner() == null && this.age > 2 && !releasing()) {
            release();
        }
        if (releasing() && this.age >= this.entityData.get(RELEASE_AGE) + FADE_TICKS + (this.level().isClientSide ? 8 : 0)) {
            discard();
        }
    }

    private void tickEffect() {
        if (releasing()) {
            if (executor != null) {
                FXRuntime runtime = executor.getRuntime();
                if (runtime != null) runtime.destroy(false);
                executor = null;
            }
            return;
        }
        boolean twilight = twilight();
        float radius = radius();
        if (executor != null && executorTwilight == twilight && Math.abs(executorRadius - radius) < 0.01F) return;
        if (executor != null && executor.getRuntime() != null) executor.getRuntime().destroy(true);
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID,
                twilight ? "hurricane_of_light_twilight" : "hurricane_of_light"));
        if (fx == null) return;
        executor = new EntityEffectExecutor(fx, level(), this, EntityEffectExecutor.AutoRotate.NONE);
        executor.setForcedDeath(true);
        executor.setOffset(0, -getEyeHeight(), 0);
        float scale = Math.max(0.4F, radius / AUTHORED_RADIUS);
        executor.setScale(scale, scale, scale);
        executorTwilight = twilight;
        executorRadius = radius;
        try {
            executor.start();
        } catch (ConcurrentModificationException ignored) {
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }
}
