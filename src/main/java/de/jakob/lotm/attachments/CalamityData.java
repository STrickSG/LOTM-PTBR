package de.jakob.lotm.attachments;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;

public class CalamityData extends SavedData {
   private static final String DATA_NAME = "lotm_natural_calamities";
   public static final int DEFAULT_CHANCE = 5;
   public static final Factory<CalamityData> FACTORY = new Factory<CalamityData>(CalamityData::new, CalamityData::load, null);
   private final Map<String, Boolean> enabled = new LinkedHashMap<>();
   private final Map<String, Integer> chances = new LinkedHashMap<>();
   private long lastDay = -1L;

   public static CalamityData get(ServerLevel level) {
      return (CalamityData)level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "lotm_natural_calamities");
   }

   public boolean enabled(String type) {
      return this.enabled.getOrDefault(type, true);
   }

   public int chance(String type) {
      return this.chances.getOrDefault(type, 5);
   }

   public void setEnabled(String type, boolean value) {
      this.enabled.put(type, value);
      this.setDirty();
   }

   public void setChance(String type, int value) {
      this.chances.put(type, Math.max(0, Math.min(100, value)));
      this.setDirty();
   }

   public long lastDay() {
      return this.lastDay;
   }

   public void setLastDay(long day) {
      this.lastDay = day;
      this.setDirty();
   }

   public CompoundTag save(CompoundTag tag, Provider provider) {
      CompoundTag enabledTag = new CompoundTag();
      this.enabled.forEach(enabledTag::putBoolean);
      CompoundTag chanceTag = new CompoundTag();
      this.chances.forEach(chanceTag::putInt);
      tag.put("Enabled", enabledTag);
      tag.put("Chances", chanceTag);
      tag.putLong("LastDay", this.lastDay);
      return tag;
   }

   public static CalamityData load(CompoundTag tag, Provider provider) {
      CalamityData data = new CalamityData();
      CompoundTag enabledTag = tag.getCompound("Enabled");

      for (String key : enabledTag.getAllKeys()) {
         data.enabled.put(key, enabledTag.getBoolean(key));
      }

      CompoundTag chanceTag = tag.getCompound("Chances");

      for (String key : chanceTag.getAllKeys()) {
         data.chances.put(key, chanceTag.getInt(key));
      }

      data.lastDay = tag.contains("LastDay") ? tag.getLong("LastDay") : -1L;
      return data;
   }
}
