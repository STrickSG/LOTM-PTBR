package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarlightAmberEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class StarlightCageAbility extends Ability {

    public StarlightCageAbility(String id) {
        super(id, 16f);
        isHoldable(12);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInCharm = false;
        canBeUsedInArtifact = false;
        optimalDistance = 14f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 120;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return super.shouldUseAbility(entity) && StarRefinementAbility.stars(entity).size() >= 2;
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (ticks == 1) level.playSound(null, entity.blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.PLAYERS, 0.7f, 1.7f);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 1.6f);
        if (target == null || !AbilityUtil.mayTarget(entity, target)) {
            HermitUtil.warn(entity, "lotm.hermit.no_target");
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        List<StarEntity> stars = StarRefinementAbility.take(entity, 2);
        if (stars.isEmpty()) {
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        float power = HermitUtil.power(entity);
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 1.8f);
        AtomicBoolean sealed = new AtomicBoolean(false);
        for (int i = 0; i < stars.size(); i++) {
            StarEntity star = stars.get(i);
            star.launch(target.position().add(0, target.getBbHeight() * (0.4 + 0.4 * i), 0), 0.7, s -> {
                s.discard();
                if (sealed.getAndSet(true) || !target.isAlive()) return;
                seal(serverLevel, entity, target, power);
            });
        }
    }

    private static void seal(ServerLevel level, LivingEntity caster, LivingEntity target, float power) {
        int ticks = (int) (60 + 12 * power);
        float budget = 35f * power;
        StarlightAmberEntity amber = new StarlightAmberEntity(level, target);
        level.addFreshEntity(amber);
        HermitControl.hold(caster, target, HermitControl.Kind.AMBER, ticks, budget, 0.7f, held -> amber.shatter());
        FxHandler.play(level, "hermit_amber_form", target.position().add(0, target.getBbHeight() * 0.5, 0), Math.max(0.8, target.getBbHeight() / 1.8));
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.6f, 0.6f);
        level.playSound(null, target.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.9f);
    }
}
