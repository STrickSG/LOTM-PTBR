package de.jakob.lotm.beyonders.abilities.moon.menu;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.moon.OpenMoonChoicePacket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class MoonChoices {
   private static final Map<String, MoonChoices.Handler> HANDLERS = new HashMap<>();
   private static final Map<UUID, MoonChoices.Open> OPEN = new HashMap<>();

   private MoonChoices() {
   }

   public static void register(String kind, MoonChoices.Handler handler) {
      HANDLERS.put(kind, handler);
   }

   public static void open(ServerPlayer player, String kind, Component title, List<MoonChoices.Entry> entries) {
      List<String> keys = new ArrayList<>();
      List<Component> labels = new ArrayList<>();

      for (MoonChoices.Entry e : entries) {
         keys.add(e.key());
         labels.add(e.label());
      }

      OPEN.put(player.getUUID(), new MoonChoices.Open(kind, keys));
      PacketHandler.sendToPlayer(player, new OpenMoonChoicePacket(kind, title, keys, labels));
   }

   public static void handle(ServerPlayer player, String kind, String key) {
      MoonChoices.Open open = OPEN.get(player.getUUID());
      if (open != null && open.kind().equals(kind) && open.keys().contains(key)) {
         OPEN.remove(player.getUUID());
         MoonChoices.Handler handler = HANDLERS.get(kind);
         if (handler != null) {
            handler.pick(player, key);
         }
      }
   }

   public record Entry(String key, Component label) {
   }

   @FunctionalInterface
   public interface Handler {
      void pick(ServerPlayer var1, String var2);
   }

   private record Open(String kind, List<String> keys) {
   }
}
