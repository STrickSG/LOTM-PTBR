package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.moon.MoonFxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MoonFx {
   public static final int CRIMSON = 14688314;
   public static final int BLOOD = 9046554;
   public static final int SILVER = 14214399;
   public static final int MOONLIGHT = 15214142;
   public static final int MOON_PALE = 16735856;
   public static final int VIOLET = 9059008;
   public static final int BLACK = 655880;

   private MoonFx() {
   }

   public static void send(ServerLevel level, MoonFx.Kind kind, Vec3 pos, Vec3 dir, float size, int color, int life, @Nullable Entity follow) {
      PacketHandler.sendToNearbyPlayers(
         new MoonFxPacket(
            kind.ordinal(), pos.x, pos.y, pos.z, (float)dir.x, (float)dir.y, (float)dir.z, size, color, life, follow == null ? -1 : follow.getId()
         ),
         level,
         pos,
         128.0
      );
   }

   public static void send(ServerLevel level, MoonFx.Kind kind, Vec3 pos, float size, int color, int life) {
      send(level, kind, pos, Vec3.ZERO, size, color, life, null);
   }

   public static void strand(ServerLevel level, Vec3 from, Vec3 to, int color, int life) {
      send(level, MoonFx.Kind.STRAND, from, to, 1.0F, color, life, null);
   }

   public static enum Kind {
      CLAW,
      RING,
      DOOR,
      EYE,
      FLASH,
      STRAND,
      SPHERE,
      SIGIL;
   }
}
