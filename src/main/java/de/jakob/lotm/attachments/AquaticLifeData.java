package de.jakob.lotm.attachments;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;

public class AquaticLifeData extends SavedData {
   private static final String DATA_NAME = "lotm_aquatic_life";
   public static final int MAX_DESIGNS = 16;
   public static final Factory<AquaticLifeData> FACTORY = new Factory<AquaticLifeData>(AquaticLifeData::new, AquaticLifeData::load, null);
   private final List<String> designs = new ArrayList<>();

   public static AquaticLifeData get(ServerLevel level) {
      return (AquaticLifeData)level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "lotm_aquatic_life");
   }

   public List<String> designs() {
      return List.copyOf(this.designs);
   }

   public boolean add(String design) {
      if (this.designs.size() < 16 && !this.designs.contains(design)) {
         this.designs.add(design);
         this.setDirty();
         return true;
      } else {
         return false;
      }
   }

   public void remove(String design) {
      if (this.designs.remove(design)) {
         this.setDirty();
      }
   }

   public CompoundTag save(CompoundTag tag, Provider provider) {
      ListTag list = new ListTag();

      for (String design : this.designs) {
         list.add(StringTag.valueOf(design));
      }

      tag.put("Designs", list);
      return tag;
   }

   public static AquaticLifeData load(CompoundTag tag, Provider provider) {
      AquaticLifeData data = new AquaticLifeData();
      ListTag list = tag.getList("Designs", 8);

      for (int i = 0; i < list.size(); i++) {
         data.designs.add(list.getString(i));
      }

      return data;
   }
}
