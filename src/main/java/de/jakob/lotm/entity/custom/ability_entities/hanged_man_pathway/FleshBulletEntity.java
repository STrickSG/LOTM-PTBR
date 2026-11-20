package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.rendering.hanged_man.HangedManClientFx;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class FleshBulletEntity extends FleshLumpEntity {

    private boolean fxStarted;

    public FleshBulletEntity(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    public FleshBulletEntity(Level level, LivingEntity owner, float damage) {
        super(ModEntities.FLESH_BULLET.get(), owner, level, damage);
    }

    @Override
    public float renderScale() {
        return 0.32f;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.008;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && !fxStarted && tickCount > 0) {
            fxStarted = HangedManClientFx.attachAtFeet(this, "flesh_bullet_trail", 1);
        }
        if (!level().isClientSide && tickCount > 60) discard();
    }

    @Override
    protected void impact(HitResult result) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        FxHandler.play(serverLevel, "flesh_bullet_impact", result.getLocation(), 1);
        serverLevel.playSound(null, result.getLocation().x, result.getLocation().y, result.getLocation().z, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.8f, 0.8f + random.nextFloat() * 0.4f);
        if (result instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity target && getOwner() instanceof LivingEntity owner) {
            if (HangedManUtil.fleshHit(serverLevel, owner, target, damage)) {
                target.invulnerableTime = 0;
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof FleshLumpEntity);
    }
}
