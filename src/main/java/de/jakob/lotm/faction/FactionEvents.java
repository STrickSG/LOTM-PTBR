package de.jakob.lotm.faction;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncFactionsPacket;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class FactionEvents {
   private static final String WRONGED_BY = "lotm_faction_wronged_by";

   @SubscribeEvent
   public static void onDatapackSync(OnDatapackSyncEvent event) {
      SyncFactionsPacket packet = ClientFactions.build();
      if (event.getPlayer() != null) {
         PacketHandler.sendToPlayer(event.getPlayer(), packet);
      } else {
         for (ServerPlayer player : event.getPlayerList().getPlayers()) {
            PacketHandler.sendToPlayer(player, packet);
         }
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      if (!(event.getEntity() instanceof BeyonderNPCEntity npc) || npc.level().isClientSide) {
         return;
      }
      if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) {
         return;
      }
      if (!CallForHelp.isHelper(npc)) {
         FactionMissions.onKill(killer, npc);
         if (!npc.isRogue()) {
            PlayerFactions.onMemberKilled(killer, npc.getFactionId());
         }
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      if (!(event.getEntity() instanceof BeyonderNPCEntity npc) || npc.level().isClientSide || npc.isRogue()) {
         return;
      }
      if (CallForHelp.isHelper(npc)) {
         return;
      }
      if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
         return;
      }
      FactionData data = PlayerFactions.get(player);
      if (data.isMemberOf(npc.getFactionId()) && npc.getTarget() != player) {
         ListTag wronged = npc.getPersistentData().getList("lotm_faction_wronged_by", 8);
         String id = player.getStringUUID();

         for (int i = 0; i < wronged.size(); i++) {
            if (wronged.getString(i).equals(id)) {
               return;
            }
         }

         wronged.add(StringTag.valueOf(id));
         npc.getPersistentData().put("lotm_faction_wronged_by", wronged);
         boolean outranks = data.getRank().ordinal() - NpcFactionRules.rankOf(npc).ordinal() >= 2;
         PlayerFactions.changeReputation(player, npc.getFactionId(), -(outranks ? 2 : 10));
      }
   }
}
