package de.jakob.lotm.attachments;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;

public class SeaKingdomData extends SavedData {
   private static final String NAME = "lotm_sea_kingdoms";
   public static final Factory<SeaKingdomData> FACTORY = new Factory<SeaKingdomData>(SeaKingdomData::new, SeaKingdomData::load, null);
   private final Map<UUID, SeaKingdomData.Kingdom> kingdoms = new HashMap<>();

   public static SeaKingdomData get(MinecraftServer server) {
      return (SeaKingdomData)server.overworld().getDataStorage().computeIfAbsent(FACTORY, "lotm_sea_kingdoms");
   }

   public SeaKingdomData.Kingdom get(UUID owner) {
      return this.kingdoms.get(owner);
   }

   public Collection<SeaKingdomData.Kingdom> all() {
      return this.kingdoms.values();
   }

   public void put(SeaKingdomData.Kingdom kingdom) {
      this.kingdoms.put(kingdom.owner, kingdom);
      this.setDirty();
   }

   public SeaKingdomData.Kingdom remove(UUID owner) {
      SeaKingdomData.Kingdom removed = this.kingdoms.remove(owner);
      if (removed != null) {
         this.setDirty();
      }

      return removed;
   }

   public CompoundTag save(CompoundTag tag, Provider registries) {
      ListTag list = new ListTag();

      for (SeaKingdomData.Kingdom kingdom : this.kingdoms.values()) {
         CompoundTag entry = new CompoundTag();
         entry.putUUID("owner", kingdom.owner);
         entry.putString("dimension", kingdom.dimension.location().toString());
         entry.put("center", NbtUtils.writeBlockPos(kingdom.center));
         entry.putInt("radius", kingdom.radius);
         entry.putInt("sequence", kingdom.sequence);
         entry.putBoolean("tower", kingdom.tower);
         ListTag subordinates = new ListTag();

         for (UUID id : kingdom.subordinates) {
            subordinates.add(NbtUtils.createUUID(id));
         }

         entry.put("subordinates", subordinates);
         ListTag respawns = new ListTag();

         for (long time : kingdom.respawns) {
            respawns.add(LongTag.valueOf(time));
         }

         entry.put("respawns", respawns);
         ListTag echoes = new ListTag();

         for (SeaKingdomData.Echo echo : kingdom.echoes) {
            CompoundTag echoTag = new CompoundTag();
            writeVec(echoTag, "pos", echo.position());
            echoTag.putString("victim", echo.victim());
            echoTag.putString("cause", echo.cause());
            echoTag.putString("killer", echo.killer());
            if (echo.killerPosition() != null) {
               writeVec(echoTag, "killerPos", echo.killerPosition());
            }

            echoTag.putLong("time", echo.time());
            echoes.add(echoTag);
         }

         entry.put("echoes", echoes);
         list.add(entry);
      }

      tag.put("kingdoms", list);
      return tag;
   }

   public static SeaKingdomData load(CompoundTag tag, Provider registries) {
      SeaKingdomData data = new SeaKingdomData();

      for (Tag raw : tag.getList("kingdoms", 10)) {
         CompoundTag entry = (CompoundTag)raw;
         ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(entry.getString("dimension")));
         BlockPos center = NbtUtils.readBlockPos(entry, "center").orElse(BlockPos.ZERO);
         SeaKingdomData.Kingdom kingdom = new SeaKingdomData.Kingdom(
            entry.getUUID("owner"), dimension, center, entry.getInt("radius"), entry.getInt("sequence")
         );
         kingdom.tower = !entry.contains("tower") || entry.getBoolean("tower");

         for (Tag id : entry.getList("subordinates", 11)) {
            kingdom.subordinates.add(NbtUtils.loadUUID(id));
         }

         for (Tag time : entry.getList("respawns", 4)) {
            kingdom.respawns.add(((LongTag)time).getAsLong());
         }

         for (Tag rawEcho : entry.getList("echoes", 10)) {
            CompoundTag echoTag = (CompoundTag)rawEcho;
            Vec3 killerPos = echoTag.contains("killerPosX") ? readVec(echoTag, "killerPos") : null;
            kingdom.echoes
               .add(
                  new SeaKingdomData.Echo(
                     readVec(echoTag, "pos"),
                     echoTag.getString("victim"),
                     echoTag.getString("cause"),
                     echoTag.getString("killer"),
                     killerPos,
                     echoTag.getLong("time")
                  )
               );
         }

         data.kingdoms.put(kingdom.owner, kingdom);
      }

      return data;
   }

   private static void writeVec(CompoundTag tag, String key, Vec3 vec) {
      tag.putDouble(key + "X", vec.x);
      tag.putDouble(key + "Y", vec.y);
      tag.putDouble(key + "Z", vec.z);
   }

   private static Vec3 readVec(CompoundTag tag, String key) {
      return new Vec3(tag.getDouble(key + "X"), tag.getDouble(key + "Y"), tag.getDouble(key + "Z"));
   }

   public record Echo(Vec3 position, String victim, String cause, String killer, Vec3 killerPosition, long time) {
   }

   public static class Kingdom {
      public final UUID owner;
      public final ResourceKey<Level> dimension;
      public final BlockPos center;
      public final int radius;
      public final int sequence;
      public boolean tower = true;
      public final List<UUID> subordinates = new ArrayList<>();
      public final List<Long> respawns = new ArrayList<>();
      public final List<SeaKingdomData.Echo> echoes = new ArrayList<>();

      public Kingdom(UUID owner, ResourceKey<Level> dimension, BlockPos center, int radius, int sequence) {
         this.owner = owner;
         this.dimension = dimension;
         this.center = center;
         this.radius = radius;
         this.sequence = sequence;
      }

      public boolean contains(Level level, Vec3 position) {
         if (level != null && level.dimension() == this.dimension) {
            double dx = position.x - (this.center.getX() + 0.5);
            double dz = position.z - (this.center.getZ() + 0.5);
            return dx * dx + dz * dz <= (double)this.radius * this.radius;
         } else {
            return false;
         }
      }
   }
}
