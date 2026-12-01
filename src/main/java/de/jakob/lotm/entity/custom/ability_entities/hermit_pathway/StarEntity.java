package de.jakob.lotm.entity.custom.ability_entities.hermit_pathway;

import de.jakob.lotm.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.function.Consumer;

public class StarEntity extends Entity {

    public static final int ORBIT = 0, FLYING = 1, HANGING = 2;
    public static final int SLOTS = 7;

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(StarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(StarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(StarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> TARGET = SynchedEntityData.defineId(StarEntity.class, EntityDataSerializers.VECTOR3);

    private Consumer<StarEntity> onArrive;
    private int flightTicks;
    private int hangTicks;
    private BlockPos light;
    private double speed = 0.6;

    public StarEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public StarEntity(Level level, LivingEntity owner, int slot) {
        this(ModEntities.HERMIT_STAR.get(), level);
        entityData.set(OWNER, owner.getId());
        entityData.set(SLOT, slot);
        setPos(orbitPosition(owner, slot, owner.tickCount, 1f));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(STATE, ORBIT);
        builder.define(SLOT, 0);
        builder.define(TARGET, new Vector3f());
    }

    public int ownerId() { return entityData.get(OWNER); }
    public int state() { return entityData.get(STATE); }
    public int slot() { return entityData.get(SLOT); }

    public LivingEntity owner() {
        return level().getEntity(ownerId()) instanceof LivingEntity living ? living : null;
    }

    public boolean isOwnedBy(Entity entity) {
        return entity != null && ownerId() == entity.getId();
    }

    public static Vec3 orbitPosition(LivingEntity owner, int slot, float time, float partialTicks) {
        double x = Mth.lerp(partialTicks, owner.xo, owner.getX());
        double y = Mth.lerp(partialTicks, owner.yo, owner.getY());
        double z = Mth.lerp(partialTicks, owner.zo, owner.getZ());
        float t = time + partialTicks;
        double angle = t * 0.045 + slot * Math.PI * 2 / SLOTS;
        double radius = 1.05 + 0.08 * Math.sin(t * 0.06 + slot * 1.7);
        double ox = Math.cos(angle) * radius, oz = Math.sin(angle) * radius;
        double tilt = Math.toRadians(18);
        double oy = oz * Math.sin(tilt) + 0.12 * Math.sin(t * 0.08 + slot * 2.3);
        oz = oz * Math.cos(tilt);
        return new Vec3(x + ox, y + owner.getBbHeight() * 0.62 + oy, z + oz);
    }

    public void launch(Vec3 target, double speed, Consumer<StarEntity> arrive) {
        entityData.set(STATE, FLYING);
        entityData.set(TARGET, new Vector3f((float) target.x, (float) target.y, (float) target.z));
        this.speed = speed;
        this.onArrive = arrive;
        flightTicks = 0;
    }

    public void hang(int ticks) {
        entityData.set(STATE, HANGING);
        hangTicks = ticks;
    }

    public Vec3 target() {
        Vector3f t = entityData.get(TARGET);
        return new Vec3(t.x, t.y, t.z);
    }

    @Override
    public void tick() {
        super.tick();
        int state = state();
        if (state == ORBIT) {
            LivingEntity owner = owner();
            if (owner != null) {
                setPos(orbitPosition(owner, slot(), owner.tickCount, 1f));
            } else if (!level().isClientSide) {
                discard();
            }
            return;
        }
        if (state == FLYING) {
            Vec3 to = target().subtract(position());
            double dist = to.length();
            flightTicks++;
            double step = Math.min(dist, speed + flightTicks * 0.08);
            Vec3 next = position().add(to.normalize().scale(step));
            setDeltaMovement(next.subtract(position()));
            setPos(next);
            if (!level().isClientSide && (dist < 0.35 || flightTicks > 80)) {
                Consumer<StarEntity> arrive = onArrive;
                onArrive = null;
                if (arrive != null) arrive.accept(this);
                else discard();
            }
            return;
        }
        if (state == HANGING && !level().isClientSide) {
            ServerLevel level = (ServerLevel) level();
            BlockPos pos = blockPosition();
            if (light == null && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 3);
                light = pos;
            }
            if (tickCount % 10 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7))) {
                    if (e.isInvisible() || e.hasEffect(de.jakob.lotm.effect.ModEffects.CONCEALMENT)) {
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 15, 0, false, false));
                    }
                }
            }
            if (--hangTicks <= 0) discard();
        }
    }

    @Override
    public void remove(@NotNull RemovalReason reason) {
        if (light != null && !level().isClientSide && level().getBlockState(light).is(Blocks.LIGHT)) {
            level().removeBlock(light, false);
        }
        super.remove(reason);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
    }
}
