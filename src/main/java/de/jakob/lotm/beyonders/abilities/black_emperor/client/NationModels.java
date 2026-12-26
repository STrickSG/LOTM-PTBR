package de.jakob.lotm.beyonders.abilities.black_emperor.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

public final class NationModels {
   private static final Map<UUID, UUID> SHOWN = new ConcurrentHashMap<>();
   private static volatile boolean inside;

   private NationModels() {
   }

   public static boolean inside() {
      return inside;
   }

   public static void apply(CompoundTag tag) {
      SHOWN.clear();
      inside = tag.getBoolean("nation");
      if (!tag.getBoolean("clear")) {
         for (String key : tag.getAllKeys()) {
            if (!key.equals("clear") && !key.equals("nation")) {
               try {
                  SHOWN.put(UUID.fromString(key), UUID.fromString(tag.getString(key)));
               } catch (IllegalArgumentException var4) {
               }
            }
         }
      }
   }

   public static void clear() {
      SHOWN.clear();
      inside = false;
   }

   @Nullable
   public static PlayerSkin shownSkin(AbstractClientPlayer player) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player == null || player == minecraft.player) {
         return null;
      } else if (minecraft.getConnection() == null) {
         return null;
      } else {
         UUID shown = SHOWN.get(player.getUUID());
         if (shown == null) {
            return null;
         } else {
            PlayerInfo info = minecraft.getConnection().getPlayerInfo(shown);
            return info == null ? null : info.getSkin();
         }
      }
   }
}
