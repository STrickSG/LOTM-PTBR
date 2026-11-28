package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

// Global guards against two classes of number bugs.
// <p>
// Damage: plenty of abilities "kill" by hurting for {@link Float#MAX_VALUE}. Any multiplier above 1 on the way
// overflows that to infinity, and infinity times a zero reduction (or infinity minus infinity in the absorption
// step) is NaN. A NaN health is neither alive nor dead: the entity keeps moving, displays 0 health, and every later
// hit stays NaN, so it can never die. Non-finite damage is clamped back to a finite lethal amount here, and any
// entity that still ends up with NaN health is finished off.
// <p>
// Jump: several abilities root targets with Jump Boost amplifier 128+, the pre-1.20 overflow trick. Since 1.21 the
// amplifier is a plain int, so that is a ~13 block/tick launch instead. Treat it as "can't jump" as intended.
// if you have any questions about it just ask me -jakob (:))

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class NumericGuardHandler {

    private static final int JUMP_LOCK_AMPLIFIER = 127;

    private NumericGuardHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!Float.isFinite(event.getAmount())) event.setAmount(Float.MAX_VALUE);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!Float.isFinite(event.getNewDamage())) event.setNewDamage(Float.MAX_VALUE);
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity living) || living.level().isClientSide || living.isRemoved()) return;
        if (!Float.isFinite(living.getAbsorptionAmount())) living.setAbsorptionAmount(0f);
        if (Float.isNaN(living.getHealth())) {
            living.setHealth(0f);
            living.die(living.damageSources().genericKill());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        MobEffectInstance jump = entity.getEffect(MobEffects.JUMP);
        if (jump == null || jump.getAmplifier() < JUMP_LOCK_AMPLIFIER) return;
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x, Math.min(0, motion.y), motion.z);
        entity.hurtMarked = true;
    }
}
