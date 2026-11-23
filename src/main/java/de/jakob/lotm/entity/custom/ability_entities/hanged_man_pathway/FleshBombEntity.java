package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class FleshBombEntity extends FleshLumpEntity {

    private static final double RADIUS = 3.2;

    public FleshBombEntity(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    public FleshBombEntity(Level level, LivingEntity owner, float damage) {
        super(ModEntities.FLESH_BOMB.get(), owner, level, damage);
    }

    @Override
    public float renderScale() {
        return 0.9f;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount % 2 == 0) {
            level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.45f, 0f, 0.04f), 1.2f),
                    getX(), getY() + 0.2, getZ(), 0, -0.05, 0);
        }
    }

    @Override
    protected void impact(HitResult result) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        Vec3 pos = result.getLocation();
        LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
        detonate(serverLevel, owner, pos, damage);
    }

    public static void detonate(ServerLevel level, LivingEntity owner, Vec3 pos, float damage) {
        Vec3 ground = groundBelow(level, pos);
        FxHandler.play(level, "flesh_bomb_explode", ground, 1);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 2f, 0.5f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 1.3f);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(owner, level, pos, RADIUS)) {
            double falloff = 1 - Math.min(0.6, target.distanceToSqr(pos) / (RADIUS * RADIUS));
            if (owner != null ? HangedManUtil.fleshHit(level, owner, target, (float) (damage * falloff)) : target.hurt(level.damageSources().magic(), (float) (damage * falloff))) {
                Vec3 push = target.position().subtract(pos).normalize().scale(0.6);
                target.push(push.x, 0.3, push.z);
                target.hurtMarked = true;
            }
        }
        CorrosiveBloodPoolEntity pool = new CorrosiveBloodPoolEntity(ModEntities.CORROSIVE_BLOOD_POOL.get(), level, owner, damage * 0.18f);
        pool.setPos(ground);
        level.addFreshEntity(pool);
    }

    private static Vec3 groundBelow(ServerLevel level, Vec3 pos) {
        net.minecraft.core.BlockPos.MutableBlockPos cursor = net.minecraft.core.BlockPos.containing(pos).mutable();
        for (int i = 0; i < 5; i++) {
            if (!level.getBlockState(cursor.below()).getCollisionShape(level, cursor.below()).isEmpty()) {
                return new Vec3(pos.x, cursor.getY(), pos.z);
            }
            cursor.move(0, -1, 0);
        }
        return pos;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof FleshLumpEntity);
    }
}
