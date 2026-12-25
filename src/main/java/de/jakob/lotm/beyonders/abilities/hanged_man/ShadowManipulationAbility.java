package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class ShadowManipulationAbility extends Ability {

    public ShadowManipulationAbility(String id) {
        super(id, 9f, "shadow");
        optimalDistance = 10.0f;
        baseDamage = 8.4f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 40;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 22, 1.4f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(HangedManUtil.SHADOW_COLOR));
            return;
        }
        boolean lurking = ShadowLurkingAbility.isLurking(entity);
        int duration = lurking ? 100 : 60;
        if (random.nextDouble() < AbilityUtil.getSequenceFailureChance(entity, target)) {
            duration = 20;
        }
        float damage = baseDamage * (lurking ? 1.5f : 1f);
        Vec3 anchor = target.position();

        FxHandler.play(serverLevel, "shadow_grasp", anchor, Math.max(1.0, target.getBbWidth() / 0.6 * 0.8));
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 0.5f, 0.5f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 0.9f, 1.3f);
        HangedManUtil.shadowHit(serverLevel, entity, target, damage);
        HangedManCurses.markShadowGrabbed(target, serverLevel.getGameTime() + 20 * 30);
        if (lurking) ShadowLurkingAbility.forceStop(serverLevel, entity);

        int ticks = duration;
        TargetLock.hold(entity, target, ServerScheduler.scheduleForDuration(0, 1, ticks, () -> {
            if (!target.isAlive()) return;
            Vec3 pos = target.position();
            if (pos.distanceToSqr(anchor) > 0.04) {
                target.teleportTo(anchor.x, Math.min(pos.y, anchor.y + 0.1), anchor.z);
            }
            Vec3 motion = target.getDeltaMovement();
            target.setDeltaMovement(0, Math.min(0, motion.y), 0);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 5, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.JUMP, 3, 128, false, false));
        }, serverLevel));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 22) && !NPCAI.targetHas(entity, MobEffects.MOVEMENT_SLOWDOWN);
    }
}
