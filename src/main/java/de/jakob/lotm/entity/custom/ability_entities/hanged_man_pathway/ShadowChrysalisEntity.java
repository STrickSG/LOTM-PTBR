package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ShadowChrysalisEntity extends Entity implements TargetLock.Grip {

    private static final Map<UUID, UUID> HELD = new ConcurrentHashMap<>();

    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(ShadowChrysalisEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(ShadowChrysalisEntity.class, EntityDataSerializers.INT);

    private UUID targetUUID;
    private UUID casterUUID;
    private Vec3 anchor;

    public ShadowChrysalisEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public ShadowChrysalisEntity(EntityType<?> type, Level level, LivingEntity caster, LivingEntity target, int duration) {
        this(type, level);
        this.casterUUID = caster.getUUID();
        this.targetUUID = target.getUUID();
        this.anchor = target.position();
        setPos(anchor);
        entityData.set(DURATION, duration);
        entityData.set(SCALE, Math.max(1f, Math.max(target.getBbHeight() / 2.1f, target.getBbWidth() / 1.0f)));
        HELD.put(target.getUUID(), getUUID());
    }

    public static boolean isHeld(Entity entity) {
        return HELD.containsKey(entity.getUUID());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SCALE, 1f);
        builder.define(DURATION, 80);
    }

    public float getScale() {
        return entityData.get(SCALE);
    }

    public float getStruggle(float partialTick) {
        float t = (tickCount + partialTick) / Math.max(1, entityData.get(DURATION));
        return Mth.clamp((t - 0.45f) * 2.2f, 0f, 1f);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) return;
        Entity target = targetUUID == null ? null : serverLevel.getEntity(targetUUID);
        if (!(target instanceof LivingEntity living) || !living.isAlive() || tickCount >= entityData.get(DURATION)) {
            release(serverLevel);
            return;
        }
        if (anchor == null) anchor = position();
        living.teleportTo(anchor.x, anchor.y, anchor.z);
        living.setDeltaMovement(Vec3.ZERO);
        living.hurtMarked = true;
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 9, false, false));
        living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 5, 4, false, false));
        living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 25, 0, false, false));
        if (tickCount % 12 == 0 && getStruggle(0) > 0.1f) {
            serverLevel.playSound(null, blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.HOSTILE, 0.7f, 0.5f + getStruggle(0) * 0.5f);
        }
    }

    @Override
    public boolean isHolding(Entity entity) {
        return entity.getUUID().equals(targetUUID);
    }

    @Override
    public UUID holderId() {
        return casterUUID;
    }

    @Override
    public void letGo() {
        if (level() instanceof ServerLevel serverLevel) release(serverLevel);
    }

    private void release(ServerLevel level) {
        if (targetUUID != null) HELD.remove(targetUUID);
        FxHandler.play(level, "shadow_chrysalis_burst", position(), getScale());
        level.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 0.6f, 1.6f);
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (targetUUID != null) HELD.remove(targetUUID);
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
