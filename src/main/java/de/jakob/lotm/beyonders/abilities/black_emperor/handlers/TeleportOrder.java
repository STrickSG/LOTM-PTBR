package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.beyonders.abilities.black_emperor.AutocratAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.WorldDistortionAuthorityAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class TeleportOrder {
   private static boolean diverting;

   private TeleportOrder() {
   }

   public static boolean diverting() {
      return diverting;
   }

   public static void send(ServerPlayer player, Vec3 to) {
      diverting = true;

      try {
         player.teleportTo(to.x, to.y, to.z);
      } finally {
         diverting = false;
      }
   }

   public static boolean order(ServerPlayer player, double x, double y, double z) {
      if (player.level() instanceof ServerLevel level) {
         if (AutocratAuthorityAbility.blocksPassage(player, level, player.position(), new Vec3(x, y, z))) {
            AuthoritySupport.bar(player, "lotm.black_emperor.teleport_order.no_passage_the_law_holds");
            return false;
         } else {
            Vec3 diverted = WorldDistortionAuthorityAbility.distortStep(player, new Vec3(x, y, z));
            if (diverted == null) {
               return true;
            } else {
               send(player, diverted);
               AuthoritySupport.bar(player, "lotm.black_emperor.teleport_order.the_destination_was_distorted_you");
               return false;
            }
         }
      } else {
         return true;
      }
   }
}
