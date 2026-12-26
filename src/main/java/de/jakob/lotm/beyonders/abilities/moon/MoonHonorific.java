package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

public final class MoonHonorific {
   private MoonHonorific() {
   }

   public static void onHonorificNameSet(ServerPlayer player, List<String> lines) {
      if (MoonUtil.isMoon(player) && BeyonderData.getSequence(player) != 0) {
         for (String line : lines) {
            for (String word : line.split("[^A-Za-z]+")) {
               if (word.equalsIgnoreCase("moon")) {
                  MoonCorruption.set(player, CorruptionTier.COMPLETE);
                  MoonUtil.chat(player, -6090721, "lotm.moon.honorific.claimed");
                  return;
               }
            }
         }
      }
   }
}
