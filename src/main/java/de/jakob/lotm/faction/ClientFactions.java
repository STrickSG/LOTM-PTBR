package de.jakob.lotm.faction;

import de.jakob.lotm.network.packets.toClient.SyncFactionsPacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class ClientFactions {
   private static Map<String, SyncFactionsPacket.Entry> factions = Map.of();

   private ClientFactions() {
   }

   public static void set(List<SyncFactionsPacket.Entry> entries) {
      Map<String, SyncFactionsPacket.Entry> map = new TreeMap<>();

      for (SyncFactionsPacket.Entry entry : entries) {
         map.put(entry.id(), entry);
      }

      factions = map;
   }

   public static Collection<String> ids() {
      return factions.keySet();
   }

   public static boolean areEnemies(String a, String b) {
      SyncFactionsPacket.Entry entry = factions.get(a);
      return entry != null && entry.enemies().contains(b);
   }

   public static boolean areAllies(String a, String b) {
      SyncFactionsPacket.Entry entry = factions.get(a);
      return entry != null && entry.allies().contains(b);
   }

   public static int color(String id) {
      SyncFactionsPacket.Entry entry = factions.get(id);
      if (entry != null) {
         for (String pathway : entry.pathways()) {
            if (BeyonderData.pathwayInfos.containsKey(pathway)) {
               return BeyonderData.pathwayInfos.get(pathway).color() & 16777215;
            }
         }
      }

      return 14264655;
   }

   static SyncFactionsPacket build() {
      List<SyncFactionsPacket.Entry> entries = new ArrayList<>();

      for (Faction faction : FactionManager.all()) {
         entries.add(
            new SyncFactionsPacket.Entry(
               faction.id(), faction.pathways(), List.copyOf(FactionManager.enemiesOf(faction.id())), List.copyOf(FactionManager.alliesOf(faction.id()))
            )
         );
      }

      return new SyncFactionsPacket(entries);
   }
}
