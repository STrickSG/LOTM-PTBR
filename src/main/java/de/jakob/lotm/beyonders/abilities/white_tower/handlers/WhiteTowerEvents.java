package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class WhiteTowerEvents {
   public static final float FIRST_KILL_KNOWLEDGE = 2.0F;

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (victim.level().isClientSide || event.isCanceled() || !BeyonderData.isBeyonder(victim)) {
         return;
      }

      ServerPlayer player = event.getSource().getEntity() instanceof ServerPlayer source
         ? source
         : (victim.getKillCredit() instanceof ServerPlayer credit ? credit : null);
      if (player == null || player == victim || !WhiteTowerUtil.isWhiteTower(player, 9)) {
         return;
      }

      String pathway = BeyonderData.getPathway(victim);
      boolean studied = WhiteTowerUtil.study(player, pathway, BeyonderData.getSequence(victim));
      if (!WhiteTowerUtil.codex(player).slay(pathway)) {
         if (studied) {
            player.syncData(ModAttachments.KNOWLEDGE);
         }
         return;
      }

      if (WhiteTowerUtil.gain(player, pathway, FIRST_KILL_KNOWLEDGE) <= 0.0F) {
         player.syncData(ModAttachments.KNOWLEDGE);
      }
   }
}
