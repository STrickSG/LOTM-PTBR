package de.jakob.lotm.beyonders.abilities.hanged_man.grazing;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class SoulReleaseAbility extends Ability {

    public SoulReleaseAbility(String id) {
        super(id, 8f, "soul");
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
        cannotBeStolen = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 60;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        GrazedSoul soul = GrazingHandler.souls(player).active();
        if (soul == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.soul_release.no_soul").withColor(HangedManUtil.SHADOW_COLOR));
            AbilityUtil.refund(player, this);
            return;
        }
        if (!GrazingHandler.release(player, soul.id())) AbilityUtil.refund(player, this);
    }
}
