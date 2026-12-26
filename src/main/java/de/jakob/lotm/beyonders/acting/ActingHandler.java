package de.jakob.lotm.beyonders.acting;

import de.jakob.lotm.addons.corruption.DailyCorruption;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.method.ActingEngine;
import de.jakob.lotm.beyonders.acting.method.ActingState;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleInteractions;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class ActingHandler {

    public static void onActingEvent(Player player, String taskId) {
        if (player instanceof ServerPlayer sp) {
            // Daily corruption: acting that counted (a deed matched, so evidence went up) eases or raises corruption
            int evidenceBefore = totalEvidence(sp);
            float digestionBefore = BeyonderData.getDigestionProgress(sp);
            ActingEngine.event(sp, taskId);
            if (totalEvidence(sp) > evidenceBefore) {
                float gained = Math.max(0f, BeyonderData.getDigestionProgress(sp) - digestionBefore);
                DailyCorruption.onActing(sp, digestionBefore, gained);
            }
            if (taskId.equals("read_written_book") || taskId.equals("use_lectern")) {
                TroubleInteractions.readNearby(sp);
            }
        }
    }

    private static int totalEvidence(ServerPlayer player) {
        ActingState state = player.getData(ModAttachments.ACTING_STATE);
        int total = 0;
        for (int value : state.evidence.values()) total += value;
        return total;
    }
}
