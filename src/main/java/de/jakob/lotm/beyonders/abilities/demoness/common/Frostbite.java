package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class Frostbite {

    private Frostbite() {
    }

    public static int stacks(LivingEntity target) {
        MobEffectInstance effect = target.getEffect(ModEffects.FROSTBITE);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    public static void add(LivingEntity target, int amount) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || amount <= 0) return;
        if (target.isOnFire() || BlackFlame.isBurning(target)) return;
        int next = Math.min(10, stacks(target) + amount);
        if (next >= 10) {
            target.removeEffect(ModEffects.FROSTBITE);
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + 40));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 9, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 4, false, false, false));
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().freeze(), 4);
            level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 1f, 0.6f);
            return;
        }
        target.addEffect(new MobEffectInstance(ModEffects.FROSTBITE, 40, next - 1, false, false, false));
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null || !effect.is(ModEffects.FROSTBITE) || effect.getAmplifier() <= 0) return;
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel)) return;
        int left = effect.getAmplifier();
        ServerScheduler.scheduleDelayed(1, () -> {
            if (!target.isAlive() || target.isOnFire() || BlackFlame.isBurning(target) || target.hasEffect(ModEffects.FROSTBITE)) return;
            target.addEffect(new MobEffectInstance(ModEffects.FROSTBITE, 40, left - 1, false, false, false));
        });
    }
}
