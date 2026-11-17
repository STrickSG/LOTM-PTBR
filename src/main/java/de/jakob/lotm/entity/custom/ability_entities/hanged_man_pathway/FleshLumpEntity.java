package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public abstract class FleshLumpEntity extends ThrowableProjectile {

    protected float damage = 6f;

    protected FleshLumpEntity(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    protected FleshLumpEntity(EntityType<? extends ThrowableProjectile> type, LivingEntity owner, Level level, float damage) {
        super(type, owner, level);
        this.damage = damage;
    }

    public abstract float renderScale();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 200) discard();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide && result.getType() != HitResult.Type.MISS) {
            impact(result);
            discard();
        }
    }

    protected abstract void impact(HitResult result);

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("Damage");
    }
}
