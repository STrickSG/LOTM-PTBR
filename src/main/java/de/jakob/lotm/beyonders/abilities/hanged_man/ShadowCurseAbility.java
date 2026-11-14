package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ShadowCurseAbility extends Ability {

    public ShadowCurseAbility(String id) {
        super(id, 40f, "curse");
        canBeUsedByNPC = false;
        autoClear = false;
        baseDamage = 3.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 90;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);

        LivingEntity target = HangedManCurses.bloodTarget(serverLevel, player);
        int duration;
        if (target != null) {
            HangedManCurses.consumeBlood(player);
            duration = 20 * 120;
        } else {
            LivingEntity looked = AbilityUtil.getTargetEntity(player, 32, 1.4f);
            if (looked == null || !HangedManCurses.isShadowGrabbed(looked, serverLevel.getGameTime())) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.shadow_curse.no_medium").withColor(HangedManUtil.SHADOW_COLOR));
                clearArtifactScaling(entity);
                return;
            }
            target = looked;
            duration = 20 * 45;
        }

        if (AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(target))) {
            VisionaryLoosingControlHandler.applyEffect(target, entity, this);
            clearArtifactScaling(entity);
            return;
        }
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.shadow_curse.cursed", target.getDisplayName()).withColor(HangedManUtil.SHADOW_COLOR));
        HangedManCurses.curse(serverLevel, entity, target, HangedManCurses.Kind.SHADOW, duration, baseDamage, seq);
        clearArtifactScaling(entity);
    }
}
