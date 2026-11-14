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

public class FleshBloodCurseAbility extends Ability {

    public FleshBloodCurseAbility(String id) {
        super(id, 45f, "curse");
        canBeUsedByNPC = false;
        autoClear = false;
        baseDamage = 4.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 110;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        LivingEntity target = HangedManCurses.bloodTarget(serverLevel, player);
        if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.flesh_blood_curse.no_blood").withColor(HangedManUtil.FLESH_COLOR));
            clearArtifactScaling(entity);
            return;
        }
        HangedManCurses.consumeBlood(player);
        if (AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(target))) {
            VisionaryLoosingControlHandler.applyEffect(target, entity, this);
            clearArtifactScaling(entity);
            return;
        }
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.flesh_blood_curse.cursed", target.getDisplayName()).withColor(HangedManUtil.FLESH_COLOR));
        HangedManCurses.curse(serverLevel, entity, target, HangedManCurses.Kind.FLESH, 20 * 90, baseDamage, seq);
        clearArtifactScaling(entity);
    }
}
