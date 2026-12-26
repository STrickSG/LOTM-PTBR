package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.faction.ActingLessons;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncActingStatePacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;

public final class ActingSync {
   private ActingSync() {
   }

   public static void send(ServerPlayer p) {
      PacketHandler.sendToPlayer(p, new SyncActingStatePacket(view(p)));
   }

   public static CompoundTag view(ServerPlayer p) {
      CompoundTag v = new CompoundTag();
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      v.putFloat("immersion", st.immersion);
      if (!BeyonderData.isBeyonder(p)) {
         return v;
      } else {
         String pathway = BeyonderData.getPathway(p);
         int seq = BeyonderData.getSequence(p);
         v.putFloat("tierCap", ActingEngine.tierCap(p, st));
         v.putBoolean("hold", seq <= 1);
         PrincipleRegistry.PathwayActing pa = PrincipleRegistry.pathway(pathway);
         if (pa != null) {
            v.putString("thread", pa.thread());
            // the texts stay English (fallback); the client translates them with the keys (ActingText):
            // thread -> "threadKey", principle texts -> derived from "id" (+ the index in "readings")
            v.putString("threadKey", ActingText.threadKey(pa.pathway()));
         }

         v.put("principles", list(st, PrincipleRegistry.principles(pathway, seq)));
         ListTag anchors = new ListTag();
         long day = Places.day(p.serverLevel());
         st.anchors.forEach((k, d) -> {
            if (d == day) {
               anchors.add(StringTag.valueOf(k));
            }
         });
         v.put("anchorsToday", anchors);
         return v;
      }
   }

   private static ListTag list(ActingState st, List<PrincipleRegistry.Principle> principles) {
      ListTag out = new ListTag();

      for (PrincipleRegistry.Principle pr : principles) {
         CompoundTag t = new CompoundTag();
         boolean realized = st.realized.contains(pr.id());
         t.putString("id", pr.id());
         t.putString("tier", pr.tier().name());
         int evidence = Math.min(5, st.evidence.getOrDefault(pr.id(), 0));
         t.putString("hint", pr.hint());
         boolean known = realized || evidence > 0 || ActingLessons.isKnown(st, pr.id());
         if (known && !pr.rule().isEmpty()) {
            t.putString("rule", pr.rule());
         }

         t.putBoolean("realized", realized);
         t.putInt("evidence", evidence);
         if (realized) {
            t.putString("name", pr.name());
            t.putString("realization", pr.realization());
         }

         if (pr.hasReadings()) {
            ListTag r = new ListTag();
            pr.readings().forEach(rd -> r.add(StringTag.valueOf(realized ? rd.name() : "???")));
            t.put("readings", r);
            t.putInt("reading", st.readings.getOrDefault(pr.id(), -1));
            t.putBoolean("readingChanged", st.readingChanged.contains(pr.id()));
         }

         out.add(t);
      }

      return out;
   }
}
