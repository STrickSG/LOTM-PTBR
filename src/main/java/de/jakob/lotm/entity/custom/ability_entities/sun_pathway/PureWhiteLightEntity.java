package de.jakob.lotm.entity.custom.ability_entities.sun_pathway;

import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class PureWhiteLightEntity extends Entity {

    public static final int MASS = 0, WAVE = 1;
    public static final float MASS_RADIUS = 10f;
    private static final int GROW_TICKS = 60;
    private static final int WAVE_TICKS = 50;
    private static final double WAVE_SPEED = 1.6;
    private static final int HIT_INTERVAL = 5;

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(PureWhiteLightEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(PureWhiteLightEntity.class, EntityDataSerializers.FLOAT);

    private UUID owner;
    private float damage;
    private int lifetime;
    private int age;

    public PureWhiteLightEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static PureWhiteLightEntity mass(EntityType<?> type, Level level, LivingEntity owner, Vec3 pos, float damage, int lifetime) {
        PureWhiteLightEntity e = new PureWhiteLightEntity(type, level);
        e.owner = owner.getUUID();
        e.damage = damage;
        e.lifetime = lifetime;
        e.entityData.set(MODE, MASS);
        e.entityData.set(SIZE, 0.6f);
        e.setPos(pos);
        return e;
    }

    public static PureWhiteLightEntity wave(EntityType<?> type, Level level, LivingEntity owner, Vec3 from, Vec3 to, float damage, float size) {
        PureWhiteLightEntity e = new PureWhiteLightEntity(type, level);
        e.owner = owner.getUUID();
        e.damage = damage;
        e.lifetime = WAVE_TICKS;
        e.entityData.set(MODE, WAVE);
        e.entityData.set(SIZE, size);
        e.setPos(from);
        Vec3 dir = new Vec3(to.x - from.x, 0, to.z - from.z);
        e.setDeltaMovement(dir.lengthSqr() < 1e-4 ? Vec3.ZERO : dir.normalize().scale(WAVE_SPEED));
        e.setPos(from.x, e.groundBelow(from.x, from.y, from.z), from.z);
        return e;
    }

    public int mode() { return entityData.get(MODE); }
    public float size() { return entityData.get(SIZE); }
    public UUID owner() { return owner; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MODE, MASS);
        builder.define(SIZE, 1f);
    }

    @Override
    public void tick() {
        super.tick();
        if (mode() == WAVE) {
            Vec3 next = position().add(getDeltaMovement());
            double ground = groundBelow(next.x, next.y + 2, next.z);
            setPos(next.x, Mth.lerp(0.5, next.y, ground), next.z);
        }
        if (!(level() instanceof ServerLevel level)) return;
        age++;
        if (age >= lifetime) {
            discard();
            return;
        }
        if (mode() == MASS && age <= GROW_TICKS) {
            float t = age / (float) GROW_TICKS;
            entityData.set(SIZE, 0.6f + (MASS_RADIUS - 0.6f) * (1 - (1 - t) * (1 - t)));
        }
        if (age % HIT_INTERVAL == 0) touch(level);
    }

    private double groundBelow(double x, double y, double z) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, y, z).mutable();
        for (int i = 0; i < 24 && pos.getY() > level().getMinBuildHeight(); i++) {
            if (!level().getBlockState(pos.below()).getCollisionShape(level(), pos.below()).isEmpty()) return pos.getY();
            pos.move(0, -1, 0);
        }
        return y;
    }

    private void touch(ServerLevel level) {
        LivingEntity caster = owner == null ? null : level.getEntity(owner) instanceof LivingEntity l ? l : null;
        double r = size();
        Vec3 center = mode() == WAVE ? position().add(0, r * 0.5, 0) : position();
        double reach = mode() == WAVE ? r * 1.5 : r;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(reach))) {
            if (e == caster || !e.isAlive() || e.getBoundingBox().getCenter().distanceTo(center) > reach + e.getBbWidth() / 2) continue;
            if (caster != null && AllyUtil.areAllies(caster, e)) continue;
            e.invulnerableTime = 0;
            e.hurt(caster != null ? ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, caster)
                    : ModDamageTypes.source(level, ModDamageTypes.PURIFICATION), damage);
            if (caster != null) SunPurity.purify(e, caster, 40, 1);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("owner")) owner = tag.getUUID("owner");
        damage = tag.getFloat("damage");
        lifetime = tag.getInt("lifetime");
        age = tag.getInt("age");
        entityData.set(MODE, tag.getInt("mode"));
        entityData.set(SIZE, tag.getFloat("size"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("owner", owner);
        tag.putFloat("damage", damage);
        tag.putInt("lifetime", lifetime);
        tag.putInt("age", age);
        tag.putInt("mode", mode());
        tag.putFloat("size", size());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }
}
