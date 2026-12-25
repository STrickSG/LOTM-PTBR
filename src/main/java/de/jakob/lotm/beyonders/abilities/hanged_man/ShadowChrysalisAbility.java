package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowChrysalisEntity;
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

import java.util.HashMap;
import java.util.Map;

public class ShadowChrysalisAbility extends Ability {

    public ShadowChrysalisAbility(String id) {
        super(id, 22f, "shadow");
        optimalDistance = 8.0f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 70;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 14, 1.4f);
        if (target == null || ShadowChrysalisEntity.isHeld(target)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(HangedManUtil.SHADOW_COLOR));
            return;
        }
        FxHandler.play(serverLevel, "shadow_chrysalis_form", target.position(), Math.max(1.0, target.getBbHeight() / 1.8));
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.SCULK_VEIN_PLACE, SoundSource.HOSTILE, 1.2f, 0.4f);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 6, false, false));

        if (random.nextDouble() < AbilityUtil.getSequenceFailureChance(entity, target)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.shadow_chrysalis.resisted").withColor(HangedManUtil.SHADOW_COLOR));
            return;
        }
        int duration = 80 + Math.max(0, 7 - HangedManUtil.seq(entity)) * 20;
        TargetLock.drop(entity, target, ServerScheduler.scheduleDelayed(16, () -> {
            if (!target.isAlive()) return;
            ShadowChrysalisEntity chrysalis = new ShadowChrysalisEntity(ModEntities.SHADOW_CHRYSALIS.get(), serverLevel, entity, target, duration);
            serverLevel.addFreshEntity(chrysalis);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 0.6f, 1.5f);
        }, serverLevel));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 14);
    }
}
