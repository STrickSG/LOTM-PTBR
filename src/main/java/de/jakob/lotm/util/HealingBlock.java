package de.jakob.lotm.util;

import de.jakob.lotm.beyonders.abilities.justiciar.OrderProxyAbility;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class HealingBlock {
   private static final Map<UUID, Long> BLOCKED = new ConcurrentHashMap<>();

   private HealingBlock() {
   }

   public static void apply(LivingEntity entity, int ticks) {
      BLOCKED.merge(entity.getUUID(), entity.level().getGameTime() + ticks, Math::max);
   }

   public static boolean immune(LivingEntity entity) {
      return BeyonderData.isBeyonder(entity) && "mother".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= 4;
   }

   public static boolean blocked(LivingEntity entity) {
      if (entity.level() instanceof ServerLevel level && !immune(entity)) {
         Long until = BLOCKED.get(entity.getUUID());
         if (until != null) {
            if (until > level.getGameTime()) {
               return true;
            }

            BLOCKED.remove(entity.getUUID());
         }

         for (OrderProxyAbility.PermanentProhibitionZone zone : OrderProxyAbility.PERMANENT_PROHIBITION_ZONES) {
            if (zone.type() == OrderProxyAbility.OrderProhibitionType.HEALING
               && !zone.ownerId().equals(entity.getUUID())
               && zone.isInZone(entity.position(), level)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onHeal(LivingHealEvent event) {
      if (blocked(event.getEntity())) {
         event.setCanceled(true);
      }
   }
}
