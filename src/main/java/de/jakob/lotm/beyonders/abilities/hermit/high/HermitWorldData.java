package de.jakob.lotm.beyonders.abilities.hermit.high;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import org.jetbrains.annotations.NotNull;

public class HermitWorldData extends SavedData {
   private static final String NAME = "lotmcraft_hermit_world";
   private final Map<String, Set<UUID>> knowers = new HashMap<>();
   private final Set<String> cards = new HashSet<>();

   public static HermitWorldData get(MinecraftServer server) {
      return (HermitWorldData)server.overworld()
         .getDataStorage()
         .computeIfAbsent(new Factory<HermitWorldData>(HermitWorldData::new, HermitWorldData::load, null), "lotmcraft_hermit_world");
   }

   public void addKnower(String reenactment, UUID player) {
      if (this.knowers.computeIfAbsent(reenactment, k -> new HashSet<>()).add(player)) {
         this.setDirty();
      }
   }

   public int knowerCount(String reenactment) {
      return this.knowers.getOrDefault(reenactment, Set.of()).size();
   }

   public float exclusivity(String reenactment) {
      int n = Math.max(1, this.knowerCount(reenactment));
      return n <= 1 ? 1.5F : (n <= 3 ? 1.25F : 1.0F);
   }

   public boolean cardExists(String pathway) {
      return this.cards.contains(pathway);
   }

   public void markCard(String pathway) {
      if (this.cards.add(pathway)) {
         this.setDirty();
      }
   }

   public void releaseCard(String pathway) {
      if (this.cards.remove(pathway)) {
         this.setDirty();
      }
   }

   @NotNull
   public CompoundTag save(@NotNull CompoundTag tag, @NotNull Provider provider) {
      CompoundTag k = new CompoundTag();
      this.knowers.forEach((id, set) -> {
         ListTag list = new ListTag();
         set.forEach(u -> list.add(StringTag.valueOf(u.toString())));
         k.put(id, list);
      });
      tag.put("knowers", k);
      ListTag c = new ListTag();
      this.cards.forEach(p -> c.add(StringTag.valueOf(p)));
      tag.put("cards", c);
      return tag;
   }

   public static HermitWorldData load(CompoundTag tag, Provider provider) {
      HermitWorldData data = new HermitWorldData();
      CompoundTag k = tag.getCompound("knowers");

      for (String id : k.getAllKeys()) {
         Set<UUID> set = new HashSet<>();

         for (Tag t : k.getList(id, 8)) {
            try {
               set.add(UUID.fromString(t.getAsString()));
            } catch (IllegalArgumentException var10) {
            }
         }

         data.knowers.put(id, set);
      }

      for (Tag t : tag.getList("cards", 8)) {
         data.cards.add(t.getAsString());
      }

      return data;
   }
}
