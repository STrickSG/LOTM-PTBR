package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.AnalysisAbility;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class AnalysisHandler {
   public static final int REPEAT_TICKS = 100;
   private static final Map<String, Long> LAST = new HashMap<>();

   private AnalysisHandler() {
   }

   public static boolean analyzing(LivingEntity entity) {
      return LOTMCraft.abilityHandler.getById("white_tower_analysis_ability") instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onAbilityUsed(AbilityUsedEvent event) {
      if (!event.isCanceled() && event.getAbility() != null && event.getEntity() != null) {
         LivingEntity user = event.getEntity();
         Ability ability = event.getAbility();
         if (!(ability instanceof AnalysisAbility)) {
            ServerLevel level = event.getLevel();
            String pathway = WhiteTowerUtil.abilityPathway(user, ability);
            if (pathway != null) {
               long now = TraceTracker.now(level.getServer());

               for (ServerPlayer observer : level.players()) {
                  if (observer != user) {
                     boolean omniscient = WhiteTowerUtil.has(observer, "omniscient_knowledge_ability");
                     if ((omniscient || !(observer.distanceToSqr(user) > 400.0))
                        && (omniscient || WhiteTowerUtil.isWhiteTower(observer, 6) && analyzing(observer))
                        && !ConcealmentAbility.veiled(observer, user)) {
                        String key = observer.getUUID() + "/" + user.getUUID() + "/" + ability.getId();
                        Long last = LAST.get(key);
                        if (last == null || now - last >= 100L) {
                           LAST.put(key, now);
                           WhiteTowerUtil.analyze(observer, ability.getId(), pathway, WhiteTowerUtil.castSequence(user, ability));
                        }
                     }
                  }
               }

               if (LAST.size() > 4096) {
                  LAST.values().removeIf(time -> now - time > 100L);
               }
            }
         }
      }
   }

   public static void forget(LivingEntity observer) {
      String prefix = observer.getUUID() + "/";
      LAST.keySet().removeIf(key -> key.startsWith(prefix));
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      LAST.clear();
   }
}
