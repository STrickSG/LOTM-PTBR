package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class CorrosiveBloodPoolEntity extends Entity {

    private static final int LIFETIME = 100;
    private static final double RADIUS = 2.5;

    private UUID ownerUUID;
    private float damage = 1.5f;

    public CorrosiveBloodPoolEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public CorrosiveBloodPoolEntity(EntityType<?> type, Level level, @Nullable LivingEntity owner, float damage) {
        this(type, level);
        this.ownerUUID = owner == null ? null : owner.getUUID();
        this.damage = damage;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) return;
        if (tickCount == 1) FxHandler.play(serverLevel, "corrosive_pool", position(), 1);
        if (tickCount > LIFETIME) {
            discard();
            return;
        }
        if (tickCount % 10 != 0) return;
        LivingEntity owner = ownerUUID != null && serverLevel.getEntity(ownerUUID) instanceof LivingEntity living ? living : null;
        for (LivingEntity target : AbilityUtil.getNearbyEntities(owner, serverLevel, position(), RADIUS)) {
            if (Math.abs(target.getY() - getY()) > 1.2) continue;
            boolean hurt = owner != null ? HangedManUtil.fleshHit(serverLevel, owner, target, damage)
                    : target.hurt(serverLevel.damageSources().magic(), damage);
            if (hurt) {
                target.invulnerableTime = 0;
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS}) {
                    if (!target.getItemBySlot(slot).isEmpty()) target.getItemBySlot(slot).hurtAndBreak(2, target, slot);
                }
            }
        }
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
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
