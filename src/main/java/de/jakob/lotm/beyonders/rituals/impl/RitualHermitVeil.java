package de.jakob.lotm.beyonders.rituals.impl;

import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.rituals.RitualResultHandler;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

public class RitualHermitVeil implements RitualResultHandler {

    private static final int DURATION = 20 * 60 * 30;

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter) {
        HermitUtil.data(player).setMyopiaUntil(player.level().getGameTime() + DURATION);
        HermitUtil.sync(player);
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.veil").withColor(HermitUtil.PALE_PURPLE));
    }
}
