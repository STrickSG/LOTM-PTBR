package de.jakob.lotm.beyonders.acting.method;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;

public class ActingWorldData extends SavedData {
   public ListTag spirits = new ListTag();
   public CompoundTag reputation = new CompoundTag();
   public CompoundTag prosperity = new CompoundTag();

   public static ActingWorldData get(MinecraftServer server) {
      return (ActingWorldData)server.overworld()
         .getDataStorage()
         .computeIfAbsent(new Factory<ActingWorldData>(ActingWorldData::new, ActingWorldData::load), "lotm_acting_world");
   }

   private static ActingWorldData load(CompoundTag tag, Provider provider) {
      ActingWorldData d = new ActingWorldData();
      d.spirits = tag.getList("spirits", 10);
      d.reputation = tag.getCompound("reputation");
      d.prosperity = tag.getCompound("prosperity");
      return d;
   }

   public CompoundTag save(CompoundTag tag, Provider provider) {
      tag.put("spirits", this.spirits);
      tag.put("reputation", this.reputation);
      tag.put("prosperity", this.prosperity);
      return tag;
   }

   public CompoundTag rep(String settlement, String player) {
      CompoundTag s = this.reputation.getCompound(settlement);
      CompoundTag p = s.getCompound(player);
      s.put(player, p);
      this.reputation.put(settlement, s);
      this.setDirty();
      return p;
   }
}
