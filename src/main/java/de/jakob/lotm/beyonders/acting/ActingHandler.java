package de.jakob.lotm.beyonders.acting;

import de.jakob.lotm.beyonders.acting.method.ActingEngine;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleInteractions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class ActingHandler {

    public static void onActingEvent(Player player, String taskId) {
        if (player instanceof ServerPlayer sp) {
            ActingEngine.event(sp, taskId);
            if (taskId.equals("read_written_book") || taskId.equals("use_lectern")) {
                TroubleInteractions.readNearby(sp);
            }
        }
    }
}
