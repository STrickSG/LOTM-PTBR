package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenRhythmGamePacket;
import de.jakob.lotm.network.packets.toClient.SyncTyrantVoicePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class TyrantVoice {
   public static final int NONE = 0;
   public static final int BEAUTY = 1;
   public static final int HORROR = 2;
   private static final String KEY = "lotm_tyrant_voice";
   private static final int NOTES = 40;
   private static final int PASS_PERCENT = 75;
   private static final int RESEND_TICKS = 2400;
   private static final int COLOR = 4169688;
   private static final Map<UUID, Long> PENDING = new ConcurrentHashMap<>();
   public static int clientVoice;

   private TyrantVoice() {
   }

   public static int get(LivingEntity entity) {
      if (entity instanceof Player player) {
         return player.level().isClientSide ? clientVoice : player.getPersistentData().getCompound("PlayerPersisted").getInt("lotm_tyrant_voice");
      } else {
         return 1 + Math.floorMod(entity.getUUID().hashCode(), 2);
      }
   }

   private static boolean eligible(Player player) {
      return "tyrant".equals(BeyonderData.getPathway(player)) && BeyonderData.getSequence(player) <= 5;
   }

   private static void set(ServerPlayer player, int voice) {
      CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
      persisted.putInt("lotm_tyrant_voice", voice);
      player.getPersistentData().put("PlayerPersisted", persisted);
      sync(player);
   }

   public static void sync(ServerPlayer player) {
      PacketHandler.sendToPlayer(player, new SyncTyrantVoicePacket(get(player)));
   }

   public static void onResult(ServerPlayer player, int hits, int total) {
      if (PENDING.remove(player.getUUID()) != null && total == 40 && hits <= total && get(player) == 0 && eligible(player)) {
         int voice = Math.max(0, hits) * 100 >= total * 75 ? 1 : 2;
         set(player, voice);
         AbilityUtil.sendActionBar(
            player,
            Component.translatable(voice == 1 ? "ability.lotmcraft.siren_song.voice_beauty" : "ability.lotmcraft.siren_song.voice_horror").withColor(4169688)
         );
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
      if (!eligible(player) || get(player) != 0) return;
      long now = player.level().getGameTime();
      Long sent = PENDING.get(player.getUUID());
      if (sent == null || now - sent >= 2400L || now < sent) {
         PENDING.put(player.getUUID(), now);
         PacketHandler.sendToPlayer(player, new OpenRhythmGamePacket(40));
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sync(player);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      PENDING.remove(event.getEntity().getUUID());
   }
}
