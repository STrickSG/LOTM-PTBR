package de.jakob.lotm.beyonders.acting.method;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

public class ActingState {
   public final Map<String, Integer> evidence = new HashMap<>();
   public final Set<String> realized = new HashSet<>();
   public final Map<String, Integer> readings = new HashMap<>();
   public final Set<String> readingChanged = new HashSet<>();
   public final Map<String, int[]> novelty = new HashMap<>();
   public float immersion = 0.0F;
   public final Map<String, Long> anchors = new HashMap<>();
   public long lastDay = -1L;
   public final Map<String, Integer> timers = new HashMap<>();
   public final Map<String, Integer> timerPaid = new HashMap<>();
   public final Map<String, long[]> streaks = new HashMap<>();
   public CompoundTag misc = new CompoundTag();
   public static final IAttachmentSerializer<CompoundTag, ActingState> SERIALIZER = new IAttachmentSerializer<CompoundTag, ActingState>() {
      public ActingState read(IAttachmentHolder holder, CompoundTag tag, Provider provider) {
         ActingState s = new ActingState();
         s.load(tag);
         return s;
      }

      public CompoundTag write(ActingState state, Provider provider) {
         return state.save();
      }
   };

   public int novelty(String key, long day) {
      int[] n = this.novelty.get(key);
      if (n == null) {
         return 0;
      } else {
         long recovered = Math.max(0L, day - n[1]);
         return (int)Math.max(0L, n[0] - recovered);
      }
   }

   public void use(String key, long day) {
      int current = this.novelty(key, day);
      this.novelty.put(key, new int[]{current + 1, (int)day});
   }

   public long streak(String key, long day) {
      long[] s = this.streaks.get(key);
      if (s == null || day - s[1] > 1L) {
         s = new long[]{0L, day - 1L};
      }

      if (s[1] == day) {
         return s[0];
      } else {
         s = new long[]{s[0] + 1L, day};
         this.streaks.put(key, s);
         return s[0];
      }
   }

   public Set<String> miscSet(String key) {
      Set<String> out = new HashSet<>();
      ListTag list = this.misc.getList(key, 8);

      for (int i = 0; i < list.size(); i++) {
         out.add(list.getString(i));
      }

      return out;
   }

   public boolean miscAdd(String key, String value) {
      Set<String> set = this.miscSet(key);
      if (!set.add(value)) {
         return false;
      } else {
         ListTag list = new ListTag();

         for (String s : set) {
            list.add(StringTag.valueOf(s));
         }

         this.misc.put(key, list);
         return true;
      }
   }

   public int dailyCount(String key, long day, int add) {
      String dayKey = key + "_day";
      if (this.misc.getLong(dayKey) != day) {
         this.misc.putLong(dayKey, day);
         this.misc.putInt(key, 0);
      }

      int v = this.misc.getInt(key) + add;
      this.misc.putInt(key, v);
      return v;
   }

   public int dailySet(String key, long day, String value) {
      String dayKey = key + "_day";
      if (this.misc.getLong(dayKey) != day) {
         this.misc.putLong(dayKey, day);
         this.misc.remove(key);
      }

      this.miscAdd(key, value);
      return this.miscSet(key).size();
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      CompoundTag ev = new CompoundTag();
      this.evidence.forEach(ev::putInt);
      tag.put("evidence", ev);
      tag.put("realized", strings(this.realized));
      CompoundTag rd = new CompoundTag();
      this.readings.forEach(rd::putInt);
      tag.put("readings", rd);
      tag.put("readingChanged", strings(this.readingChanged));
      CompoundTag nv = new CompoundTag();
      this.novelty.forEach((k, v) -> nv.putIntArray(k, v));
      tag.put("novelty", nv);
      tag.putFloat("immersion", this.immersion);
      CompoundTag an = new CompoundTag();
      this.anchors.forEach(an::putLong);
      tag.put("anchors", an);
      tag.putLong("lastDay", this.lastDay);
      CompoundTag tm = new CompoundTag();
      this.timers.forEach(tm::putInt);
      tag.put("timers", tm);
      CompoundTag tp = new CompoundTag();
      this.timerPaid.forEach(tp::putInt);
      tag.put("timerPaid", tp);
      CompoundTag st = new CompoundTag();
      this.streaks.forEach((k, v) -> st.putLongArray(k, v));
      tag.put("streaks", st);
      tag.put("misc", this.misc.copy());
      return tag;
   }

   public void load(CompoundTag tag) {
      CompoundTag ev = tag.getCompound("evidence");

      for (String k : ev.getAllKeys()) {
         this.evidence.put(k, ev.getInt(k));
      }

      readStrings(tag.getList("realized", 8), this.realized);
      CompoundTag rd = tag.getCompound("readings");

      for (String k : rd.getAllKeys()) {
         this.readings.put(k, rd.getInt(k));
      }

      readStrings(tag.getList("readingChanged", 8), this.readingChanged);
      CompoundTag nv = tag.getCompound("novelty");

      for (String k : nv.getAllKeys()) {
         int[] a = nv.getIntArray(k);
         if (a.length == 2) {
            this.novelty.put(k, a);
         }
      }

      this.immersion = tag.getFloat("immersion");
      CompoundTag an = tag.getCompound("anchors");

      for (String kx : an.getAllKeys()) {
         this.anchors.put(kx, an.getLong(kx));
      }

      this.lastDay = tag.contains("lastDay") ? tag.getLong("lastDay") : -1L;
      CompoundTag tm = tag.getCompound("timers");

      for (String kx : tm.getAllKeys()) {
         this.timers.put(kx, tm.getInt(kx));
      }

      CompoundTag tp = tag.getCompound("timerPaid");

      for (String kx : tp.getAllKeys()) {
         this.timerPaid.put(kx, tp.getInt(kx));
      }

      CompoundTag st = tag.getCompound("streaks");

      for (String kx : st.getAllKeys()) {
         long[] a = st.getLongArray(kx);
         if (a.length == 2) {
            this.streaks.put(kx, a);
         }
      }

      this.misc = tag.getCompound("misc").copy();
   }

   private static ListTag strings(Set<String> set) {
      ListTag list = new ListTag();

      for (String s : set) {
         list.add(StringTag.valueOf(s));
      }

      return list;
   }

   private static void readStrings(ListTag list, Set<String> into) {
      for (int i = 0; i < list.size(); i++) {
         into.add(list.getString(i));
      }
   }
}
