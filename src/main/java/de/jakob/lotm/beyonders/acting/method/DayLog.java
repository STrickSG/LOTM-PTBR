package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

public final class DayLog {
   private DayLog() {
   }

   static CompoundTag log(ActingState st) {
      if (!st.misc.contains("dl", 10)) {
         st.misc.put("dl", new CompoundTag());
      }

      return st.misc.getCompound("dl");
   }

   public static void add(ServerPlayer p, String key, float n) {
      CompoundTag l = log((ActingState)p.getData(ModAttachments.ACTING_STATE));
      l.putFloat(key, l.getFloat(key) + n);
   }

   public static float get(ServerPlayer p, String key) {
      return log((ActingState)p.getData(ModAttachments.ACTING_STATE)).getFloat(key);
   }

   public static void addSet(ServerPlayer p, String key, String value) {
      CompoundTag l = log((ActingState)p.getData(ModAttachments.ACTING_STATE));
      ListTag list = l.getList(key, 8);

      for (int i = 0; i < list.size(); i++) {
         if (list.getString(i).equals(value)) {
            return;
         }
      }

      list.add(StringTag.valueOf(value));
      l.put(key, list);
   }

   public static Set<String> set(ServerPlayer p, String key) {
      Set<String> out = new HashSet<>();
      ListTag list = log((ActingState)p.getData(ModAttachments.ACTING_STATE)).getList(key, 8);

      for (int i = 0; i < list.size(); i++) {
         out.add(list.getString(i));
      }

      return out;
   }

   static ActingCtx close(ServerPlayer p, ActingState st) {
      CompoundTag l = log(st);
      ActingCtx ctx = new ActingCtx(p, "day_end");

      for (String k : l.getAllKeys()) {
         Tag t = l.get(k);
         if (t instanceof ListTag list) {
            ctx.nums.put(k, (float)list.size());
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < list.size(); i++) {
               sb.append(list.getString(i)).append(',');
            }

            ctx.values.put(k, sb.toString());
         } else if (t instanceof NumericTag n) {
            ctx.nums.put(k, n.getAsFloat());
         }
      }

      st.misc.put("dl", new CompoundTag());
      return ctx;
   }
}
