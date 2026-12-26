package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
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

public class SpiritualCullAbility extends Ability {

    private static final double RANGE = 16;
    private static final double CONE_COS = Math.cos(Math.toRadians(40));

    public SpiritualCullAbility(String id) {
        super(id, 20f, "words");
        optimalDistance = 6.0f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 500;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Vec3 eye = entity.getEyePosition();
        Vec3 look = entity.getLookAngle();
        FxHandler.play(serverLevel, "spiritual_cull", entity.position().add(0, entity.getBbHeight() * 0.6, 0), 1, FxHandler.pointing(look));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1.2f, 0.4f);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, eye, RANGE)) {
            Vec3 to = target.position().add(0, target.getBbHeight() / 2, 0).subtract(eye);
            if (to.normalize().dot(look) < CONE_COS || !AbilityUtil.mayTarget(entity, target)) continue;
            FxHandler.playAtFeet(serverLevel, "soul_sink", target);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 2));
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
            ServerScheduler.scheduleForDuration(0, 20, 60, () -> {
                if (!target.isAlive()) return;
                HangedManUtil.addDepravity(serverLevel, target, 10f);
                if (HangedManUtil.depravity(target) >= 50f) {
                    AbilityUtil.sealAllTargetAbilities(entity, target, "spiritual_cull", 80);
                }
            }, serverLevel);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 12);
    }
}
