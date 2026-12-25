package de.jakob.lotm.util.helper;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class EntityCleanup {
   private static final List<Map<UUID, ?>> MAPS = new CopyOnWriteArrayList<>();
   private static final List<Set<UUID>> SETS = new CopyOnWriteArrayList<>();

   private EntityCleanup() {
   }

   public static <M extends Map<UUID, ?>> M track(M map) {
      MAPS.add(map);
      return map;
   }

   public static <S extends Set<UUID>> S track(S set) {
      SETS.add(set);
      return set;
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent event) {
      Entity entity = event.getEntity();
      if (!event.getLevel().isClientSide() && !(entity instanceof Player)) {
         RemovalReason reason = entity.getRemovalReason();
         if (reason != null && reason.shouldDestroy()) {
            UUID id = entity.getUUID();

            for (Map<UUID, ?> map : MAPS) {
               map.remove(id);
            }

            for (Set<UUID> set : SETS) {
               set.remove(id);
            }
         }
      }
   }
}
