package de.jakob.lotm.beyonders.rituals.impl;

import de.jakob.lotm.beyonders.abilities.hermit.MysticRitesAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.rituals.RitualResultHandler;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Map;

public class RitualHermitContract implements RitualResultHandler {

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter) {
        if (!HermitUtil.isHermit(player)) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.contract.ignored"));
            return;
        }
        String bound = MysticRitesAbility.bindNextContract(player);
        if (bound == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.contract.none"));
            return;
        }
        player.level().playSound(null, ritualCenter, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1f, 1.2f);
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.contract.bound",
                Component.translatable("entity." + bound.replace(':', '.'))).withColor(HermitUtil.PALE_PURPLE));
        HermitUtil.addKnowledge(player, 6);
    }
}
