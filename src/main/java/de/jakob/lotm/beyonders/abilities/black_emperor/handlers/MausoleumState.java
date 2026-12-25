package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class MausoleumState {
   public static final int MAX_CHARGES = 2;
   public static final int RECHARGE_TICKS = 36000;
   private static final String ANCHOR = "MAUSOLEUM_ANCHOR";
   private static final String CHARGES = "MAUSOLEUM_CHARGES";
   private static final String CHARGE_AT = "MAUSOLEUM_CHARGE_AT";
   private static final String DIMENSION = "MAUSOLEUM_DIMENSION";
   private static final String RETURNING = "MAUSOLEUM_RETURNING";

   private MausoleumState() {
   }

   private static CompoundTag persisted(Player player) {
      CompoundTag data = player.getPersistentData();
      return !data.contains("PlayerPersisted") ? new CompoundTag() : data.getCompound("PlayerPersisted").copy();
   }

   private static void store(Player player, CompoundTag persisted) {
      player.getPersistentData().put("PlayerPersisted", persisted);
   }

   public static long anchor(Player player) {
      CompoundTag persisted = persisted(player);
      if (persisted.contains("MAUSOLEUM_ANCHOR")) {
         return persisted.getLong("MAUSOLEUM_ANCHOR");
      } else {
         CompoundTag data = player.getPersistentData();
         if (!data.contains("MAUSOLEUM_ANCHOR")) {
            return 0L;
         } else {
            persisted.putLong("MAUSOLEUM_ANCHOR", data.getLong("MAUSOLEUM_ANCHOR"));
            persisted.putInt("MAUSOLEUM_CHARGES", data.getInt("MAUSOLEUM_CHARGES"));
            persisted.putLong("MAUSOLEUM_CHARGE_AT", data.getLong("MAUSOLEUM_CHARGE_AT"));
            store(player, persisted);
            data.remove("MAUSOLEUM_ANCHOR");
            data.remove("MAUSOLEUM_CHARGES");
            data.remove("MAUSOLEUM_CHARGE_AT");
            return persisted.getLong("MAUSOLEUM_ANCHOR");
         }
      }
   }

   public static boolean hasAnchor(Player player) {
      return anchor(player) != 0L;
   }

   public static int charges(Player player) {
      CompoundTag persisted = persisted(player);
      return persisted.contains("MAUSOLEUM_CHARGES") ? persisted.getInt("MAUSOLEUM_CHARGES") : 0;
   }

   public static void setCharges(Player player, int charges) {
      CompoundTag persisted = persisted(player);
      persisted.putInt("MAUSOLEUM_CHARGES", charges);
      store(player, persisted);
   }

   public static long chargeAt(Player player) {
      CompoundTag persisted = persisted(player);
      return persisted.contains("MAUSOLEUM_CHARGE_AT") ? persisted.getLong("MAUSOLEUM_CHARGE_AT") : 0L;
   }

   public static void setChargeAt(Player player, long at) {
      CompoundTag persisted = persisted(player);
      persisted.putLong("MAUSOLEUM_CHARGE_AT", at);
      store(player, persisted);
   }

   public static boolean returning(Player player) {
      return persisted(player).getBoolean("MAUSOLEUM_RETURNING");
   }

   public static void setReturning(Player player, boolean returning) {
      CompoundTag persisted = persisted(player);
      persisted.putBoolean("MAUSOLEUM_RETURNING", returning);
      store(player, persisted);
   }

   public static void bind(Player player, BlockPos pos, ServerLevel level) {
      CompoundTag persisted = persisted(player);
      persisted.putLong("MAUSOLEUM_ANCHOR", pos.asLong());
      persisted.putString("MAUSOLEUM_DIMENSION", level.dimension().location().toString());
      if (!persisted.contains("MAUSOLEUM_CHARGES")) {
         persisted.putInt("MAUSOLEUM_CHARGES", 2);
         persisted.putLong("MAUSOLEUM_CHARGE_AT", level.getGameTime() + 36000L);
      }

      store(player, persisted);
   }

   public static void clear(Player player, BlockPos pos) {
      CompoundTag persisted = persisted(player);
      if (persisted.contains("MAUSOLEUM_ANCHOR") && persisted.getLong("MAUSOLEUM_ANCHOR") == pos.asLong()) {
         persisted.remove("MAUSOLEUM_ANCHOR");
         persisted.remove("MAUSOLEUM_DIMENSION");
         persisted.remove("MAUSOLEUM_RETURNING");
         store(player, persisted);
      }
   }

   public static ServerLevel level(ServerPlayer player) {
      CompoundTag persisted = persisted(player);
      if (!persisted.contains("MAUSOLEUM_DIMENSION")) {
         return player.serverLevel();
      } else {
         ResourceLocation id = ResourceLocation.tryParse(persisted.getString("MAUSOLEUM_DIMENSION"));
         return id == null ? player.serverLevel() : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
      }
   }
}
