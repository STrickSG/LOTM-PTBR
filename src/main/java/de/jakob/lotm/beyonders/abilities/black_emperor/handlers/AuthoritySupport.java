package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.black_emperor.BlackEmperorEloquenceAbility;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.RingEffectManager;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;


public final class AuthoritySupport {

    public static final int AUTHORITY_COLOR = 0xFF3D2A9C;

    private static final ResourceLocation AUTHORITY_SCALE_ID =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "authority_scale");
    private static final ResourceLocation AUTHORITY_HEALTH_ID =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "authority_health");

    private AuthoritySupport() {
    }

    public static void bar(LivingEntity entity, net.minecraft.network.chat.MutableComponent text) {
        AbilityUtil.sendActionBar(entity, text.withColor(AUTHORITY_COLOR));
    }

    
    public static boolean resists(LivingEntity player, LivingEntity target) {
        if (target == player) return false;
        if (!BeyonderData.isBeyonder(target)) return false;

        int playerSeq = BeyonderData.getSequence(player);
        int targetSeq = BeyonderData.getSequence(target);
        if (targetSeq < playerSeq) return true;

        return !(target.level().random.nextDouble() < BlackEmperorEloquenceAbility.calculateMultiplier(playerSeq, targetSeq));
    }

    public static List<LivingEntity> enemiesNear(LivingEntity player, ServerLevel level, Vec3 center, double radius) {
        return AbilityUtil.getNearbyEntities(player, level, center, radius, false, false);
    }

    public static List<MobEffectInstance> effectsOf(LivingEntity target, MobEffectCategory category) {
        List<MobEffectInstance> found = new ArrayList<>();
        for (MobEffectInstance instance : target.getActiveEffects()) {
            if (instance.getEffect().value().getCategory() == category) {
                found.add(instance);
            }
        }
        return found;
    }

    public static int stripBeneficial(LivingEntity target) {
        List<MobEffectInstance> beneficial = effectsOf(target, MobEffectCategory.BENEFICIAL);
        beneficial.forEach(instance -> target.removeEffect(instance.getEffect()));
        return beneficial.size();
    }

    public static void stripHarmful(LivingEntity target) {
        List<MobEffectInstance> harmful = effectsOf(target, MobEffectCategory.HARMFUL);
        harmful.forEach(instance -> target.removeEffect(instance.getEffect()));
    }

    public static void warpScale(LivingEntity target, double delta, int ticks) {
        if (!(target.level() instanceof ServerLevel level)) return;

        AttributeInstance scale = target.getAttribute(Attributes.SCALE);
        if (scale == null) return;

        scale.removeModifier(AUTHORITY_SCALE_ID);
        scale.addTransientModifier(new AttributeModifier(
                AUTHORITY_SCALE_ID, delta, AttributeModifier.Operation.ADD_VALUE));

        ServerScheduler.scheduleDelayed(ticks, () -> {
            AttributeInstance current = target.getAttribute(Attributes.SCALE);
            if (current != null) current.removeModifier(AUTHORITY_SCALE_ID);
        }, level);
    }

    public static void warpHealth(LivingEntity target, double fraction, int ticks) {
        if (!(target.level() instanceof ServerLevel level)) return;

        AttributeInstance health = target.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;

        health.removeModifier(AUTHORITY_HEALTH_ID);
        health.addTransientModifier(new AttributeModifier(
                AUTHORITY_HEALTH_ID, -target.getMaxHealth() * fraction, AttributeModifier.Operation.ADD_VALUE));
        clampHealth(target);

        ServerScheduler.scheduleDelayed(ticks, () -> {
            AttributeInstance current = target.getAttribute(Attributes.MAX_HEALTH);
            if (current != null) current.removeModifier(AUTHORITY_HEALTH_ID);
            clampHealth(target);
        }, level);
    }

    private static void clampHealth(LivingEntity target) {
        target.setHealth(Mth.clamp(target.getHealth(), 1.0f, target.getMaxHealth()));
    }

    public static void ring(ServerLevel level, Vec3 center, float radius, int duration) {
        RingEffectManager.createRingForAll(center, radius, duration,
                0.24f, 0.16f, 0.61f, 0.95f, 0.45f, 0.4f, 0.9f, true, level);
    }

    public static void groundCircle(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(ModParticles.PURPLE_FLAME.get(), x, center.y + 0.1, z, 1, 0, 0, 0, 0);
        }
    }

    public static void pillar(ServerLevel level, Vec3 base, double height, int points) {
        for (int i = 0; i < points; i++) {
            double y = base.y + (height * i) / points;
            level.sendParticles(ModParticles.DARKER_FLAME.get(), base.x, y, base.z, 1, 0.05, 0, 0.05, 0);
        }
    }

    public static void sphere(ServerLevel level, Vec3 center, double radius, ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            double theta = 2 * Math.PI * level.random.nextDouble();
            double phi = Math.acos(2 * level.random.nextDouble() - 1);
            double x = center.x + radius * Math.sin(phi) * Math.cos(theta);
            double y = center.y + radius * Math.sin(phi) * Math.sin(theta);
            double z = center.z + radius * Math.cos(phi);
            level.sendParticles(particle, x, y, z, 1, 0, 0, 0, 0);
        }
    }

    // Quick burst used when an authority negates something.
    public static void negationBurst(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5,
                entity.getZ(), 12, 0.3, 0.4, 0.3, 0.08);
        level.sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5,
                entity.getZ(), 8, 0.25, 0.3, 0.25, 0.02);
    }

    // Distorts a projectile's heading, keeping its speed.
    public static void bendProjectile(net.minecraft.world.entity.projectile.Projectile projectile, Vec3 awayFrom) {
        Vec3 motion = projectile.getDeltaMovement();
        double speed = motion.length();
        if (speed < 0.01) return;

        Vec3 away = projectile.position().subtract(awayFrom);
        if (away.lengthSqr() < 0.01) {
            away = new Vec3(projectile.getRandom().nextGaussian(), projectile.getRandom().nextGaussian(),
                    projectile.getRandom().nextGaussian());
        }

        Vec3 bent = away.normalize().scale(0.75).add(motion.normalize().scale(0.25));
        Vec3 direction = bent.lengthSqr() < 1.0E-4 ? away.normalize() : bent.normalize();

        projectile.setDeltaMovement(direction.scale(speed));
        projectile.hurtMarked = true;
    }
}
