package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.source.HermitPryingSource;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class CosmosSight {
   private static final Map<UUID, Integer> STARING = new ConcurrentHashMap<>();

   private CosmosSight() {
   }

   public static boolean looking(Player player) {
      return HermitUtil.atLeast(player, 4)
         && EyesOfMysteryAbility.eyesOpen(player)
         && player.level().isNight()
         && player.getXRot() < -65.0F
         && player.level().canSeeSky(player.blockPosition().above());
   }

   static void tick(ServerPlayer player, long now) {
      if (!looking(player)) {
         STARING.remove(player.getUUID());
      } else {
         int seconds = STARING.merge(player.getUUID(), 1, Integer::sum);
         if (seconds == 1) {
            player.displayClientMessage(
               Component.translatable("lotm.hermit.cosmos.see").withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC}), true
            );
         }

         if (seconds >= 10) {
            STARING.put(player.getUUID(), 0);
            CorruptionManager.applyCorruption(player, new HermitPryingSource("hermit", 0, 10.0F), false);
            ((SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(0.05F, player);
            player.displayClientMessage(
               Component.translatable("lotm.hermit.cosmos.gaze").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.ITALIC}), false
            );
         }
      }
   }
}
