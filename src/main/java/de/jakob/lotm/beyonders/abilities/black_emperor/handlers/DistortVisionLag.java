package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class DistortVisionLag {
   public static final int DELAY_TICKS = 40;
   private static final Map<UUID, Long> LAGGING = new HashMap<>();
   private static final List<DistortVisionLag.Held> HELD = new ArrayList<>();
   private static boolean replaying;

   private DistortVisionLag() {
   }

   public static void clearServerState() {
      LAGGING.clear();
      HELD.clear();
      replaying = false;
   }

   public static void begin(ServerPlayer player, int durationTicks) {
      LAGGING.put(player.getUUID(), (long)player.server.getTickCount() + durationTicks);
   }

   public static boolean replaying() {
      return replaying;
   }

   public static boolean delay(ServerPlayer player, ServerboundMovePlayerPacket packet) {
      Long until = LAGGING.get(player.getUUID());
      if (until == null) {
         return false;
      } else {
         long now = player.server.getTickCount();
         if (now >= until) {
            stop(player);
            return false;
         } else {
            HELD.add(new DistortVisionLag.Held(player, packet, now + 40L));
            return true;
         }
      }
   }

   private static void stop(ServerPlayer player) {
      LAGGING.remove(player.getUUID());
      HELD.removeIf(held -> held.player() == player);
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      long now = server.getTickCount();
      LAGGING.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
      if (!HELD.isEmpty()) {
         Set<UUID> let = new HashSet<>();

         for (DistortVisionLag.Held held : List.copyOf(HELD)) {
            ServerPlayer player = held.player();
            Long until = LAGGING.get(player.getUUID());
            if (until != null && now < until && !player.hasDisconnected()) {
               if (held.due() <= now && let.add(player.getUUID())) {
                  HELD.remove(held);
                  replaying = true;

                  try {
                     held.packet().handle(player.connection);
                  } finally {
                     replaying = false;
                  }
               }
            } else {
               HELD.remove(held);
            }
         }
      }
   }

   private record Held(ServerPlayer player, ServerboundMovePlayerPacket packet, long due) {
   }
}
