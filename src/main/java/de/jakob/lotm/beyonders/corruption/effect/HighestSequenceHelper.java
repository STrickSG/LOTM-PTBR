
package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.playerMap.StoredData;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

public final class HighestSequenceHelper {
    private HighestSequenceHelper() {}
    public static int highestSequence(String pathway) {
        if (BeyonderData.playerMap == null) return Integer.MAX_VALUE;
        int bestSequence = Integer.MAX_VALUE;
        for (Map.Entry<java.util.UUID, StoredData> entry : BeyonderData.playerMap.entrySet()) {
            StoredData data = entry.getValue();
            if (data == null || !pathway.equals(data.pathway())) continue;
            int sequence = data.sequence();
            if (sequence >= 0 && sequence < bestSequence) bestSequence = sequence;
        }
        return bestSequence;
    }
    public static boolean isHighest(ServerPlayer player, String pathway) {
        int highest = highestSequence(pathway);
        if (highest == Integer.MAX_VALUE) return true;
        int playerSequence = BeyonderData.getSequence(player, false, true);
        return playerSequence <= highest;
    }
}
