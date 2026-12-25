package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ProfaneCurseAbility extends Ability {

    public ProfaneCurseAbility(String id) {
        super(id, 45f, "curse");
        optimalDistance = 12.0f;
        autoClear = false;
        baseDamage = 16f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 700;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 1.5f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(0xC8243A));
            clearArtifactScaling(entity);
            return;
        }
        if (AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(target))) {
            VisionaryLoosingControlHandler.applyEffect(target, entity, this);
            clearArtifactScaling(entity);
            return;
        }
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.profane_curse.cursed", target.getDisplayName()).withColor(0xC8243A));
        HangedManCurses.curse(serverLevel, entity, target, HangedManCurses.Kind.PROFANE, 20 * 60, baseDamage, seq);
        clearArtifactScaling(entity);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 32);
    }
}
