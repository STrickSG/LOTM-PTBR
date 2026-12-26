package de.jakob.lotm.beyonders.abilities.hanged_man.grazing;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class SoulArtAbility extends Ability {

    public enum Art {FIRE_CHARGE, GHAST_FIREBALL, BLINK, FANGS, WEB, SONIC_BOOM, WITHER_SKULL, EXPLOSION, ARROW_VOLLEY, CURSED_BREW, CHARGE, LEVITATION_BULLET}

    private final Art art;

    public SoulArtAbility(String id, Art art, float cooldown) {
        super(id, cooldown);
        this.art = art;
        canBeCopied = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeUsedByNPC = false;
        doesNotIncreaseDigestion = true;
        baseDamage = 13.7f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>();
    }

    @Override
    protected float getSpiritualityCost() {
        return 25;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Vec3 eye = entity.getEyePosition();
        Vec3 look = entity.getLookAngle();
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 1.5f);
        float damage = baseDamage;
        switch (art) {
            case FIRE_CHARGE -> {
                for (int i = 0; i < 3; i++) {
                    int delay = i * 4;
                    ServerScheduler.scheduleDelayed(delay, () -> {
                        Vec3 dir = entity.getLookAngle().add(randomSpread(0.08));
                        SmallFireball fireball = new SmallFireball(serverLevel, entity, dir);
                        fireball.setPos(entity.getEyePosition().add(entity.getLookAngle()));
                        serverLevel.addFreshEntity(fireball);
                        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 1f);
                    }, serverLevel);
                }
            }
            case GHAST_FIREBALL -> {
                LargeFireball fireball = new LargeFireball(serverLevel, entity, look, 1);
                fireball.setPos(eye.add(look.scale(1.5)));
                serverLevel.addFreshEntity(fireball);
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1f, 1f);
            }
            case BLINK -> {
                BlockPos block = AbilityUtil.getTargetBlock(entity, 16, true);
                Vec3 to = Vec3.atBottomCenterOf(block);
                serverLevel.sendParticles(ParticleTypes.PORTAL, entity.getX(), entity.getY() + 1, entity.getZ(), 40, 0.4, 0.8, 0.4, 0.2);
                entity.teleportTo(to.x, to.y, to.z);
                entity.fallDistance = 0;
                serverLevel.sendParticles(ParticleTypes.PORTAL, to.x, to.y + 1, to.z, 40, 0.4, 0.8, 0.4, 0.2);
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
            }
            case FANGS -> {
                float yaw = (float) Mth.atan2(look.z, look.x);
                for (int i = 0; i < 12; i++) {
                    double d = 1.25 * (i + 1);
                    int delay = i;
                    Vec3 at = entity.position().add(Math.cos(yaw) * d, 0, Math.sin(yaw) * d);
                    serverLevel.addFreshEntity(new EvokerFangs(serverLevel, at.x, entity.getY(), at.z, yaw, delay, entity));
                }
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1f, 1f);
            }
            case WEB -> {
                if (target == null) return;
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 5));
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                serverLevel.sendParticles(ParticleTypes.ITEM_COBWEB, target.getX(), target.getY() + 1, target.getZ(), 40, 0.4, 0.6, 0.4, 0.05);
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.SPIDER_AMBIENT, SoundSource.PLAYERS, 1f, 0.6f);
            }
            case SONIC_BOOM -> {
                Vec3 end = eye.add(look.scale(18));
                for (int i = 1; i < 18; i++) {
                    Vec3 p = eye.add(look.scale(i));
                    serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
                for (LivingEntity hit : AbilityUtil.getNearbyEntities(entity, serverLevel, eye.lerp(end, 0.5), 9)) {
                    Vec3 rel = hit.position().add(0, hit.getBbHeight() / 2, 0).subtract(eye);
                    double along = rel.dot(look);
                    if (along < 0 || rel.subtract(look.scale(along)).length() > 1.4) continue;
                    if (AbilityUtil.mayDamage(entity, hit)) hit.hurt(serverLevel.damageSources().sonicBoom(entity), damage * 1.6f);
                }
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2f, 1f);
            }
            case WITHER_SKULL -> {
                WitherSkull skull = new WitherSkull(serverLevel, entity, look);
                skull.setPos(eye.add(look));
                serverLevel.addFreshEntity(skull);
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1f, 1f);
            }
            case EXPLOSION -> {
                FxHandler.play(serverLevel, "flesh_bomb_explode", entity.position(), 0.8);
                serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, entity.getX(), entity.getY() + 1, entity.getZ(), 1, 0, 0, 0, 0);
                for (LivingEntity hit : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 4)) {
                    if (!AbilityUtil.mayDamage(entity, hit)) continue;
                    hit.hurt(serverLevel.damageSources().explosion(entity, entity), damage * 1.4f);
                    Vec3 push = hit.position().subtract(entity.position()).normalize().scale(1.2);
                    hit.push(push.x, 0.4, push.z);
                    hit.hurtMarked = true;
                }
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2f, 1f);
            }
            case ARROW_VOLLEY -> {
                for (int i = 0; i < 5; i++) {
                    Arrow arrow = new Arrow(serverLevel, entity, new ItemStack(Items.ARROW), null);
                    arrow.setPos(eye.add(look));
                    arrow.shootFromRotation(entity, entity.getXRot(), entity.getYRot() + (i - 2) * 6f, 0, 2.6f, 1f);
                    arrow.setBaseDamage(damage * 0.4f);
                    arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                    serverLevel.addFreshEntity(arrow);
                }
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SKELETON_SHOOT, SoundSource.PLAYERS, 1f, 1f);
            }
            case CURSED_BREW -> {
                if (target == null) return;
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
                serverLevel.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 1, target.getZ(), 40, 0.4, 0.6, 0.4, 0.05);
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WITCH_THROW, SoundSource.PLAYERS, 1f, 1f);
            }
            case CHARGE -> {
                Vec3 dash = new Vec3(look.x, 0, look.z).normalize().scale(2.2);
                entity.setDeltaMovement(dash.x, 0.2, dash.z);
                entity.hurtMarked = true;
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1f, 1f);
                ServerScheduler.scheduleDelayed(6, () -> {
                    for (LivingEntity hit : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 2.5)) {
                        if (!AbilityUtil.mayDamage(entity, hit)) continue;
                        hit.hurt(serverLevel.damageSources().mobAttack(entity), damage);
                        hit.push(dash.x * 0.6, 0.5, dash.z * 0.6);
                        hit.hurtMarked = true;
                    }
                }, serverLevel);
            }
            case LEVITATION_BULLET -> {
                if (target == null) return;
                ShulkerBullet bullet = new ShulkerBullet(serverLevel, entity, target, Direction.Axis.Y);
                bullet.setPos(eye.add(look));
                serverLevel.addFreshEntity(bullet);
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 1f, 1f);
            }
        }
    }

    private Vec3 randomSpread(double amount) {
        return new Vec3((random.nextDouble() - 0.5) * amount, (random.nextDouble() - 0.5) * amount, (random.nextDouble() - 0.5) * amount);
    }
}
