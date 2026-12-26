package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class HorrorBonds {
   private static final List<HorrorBonds.Subjugation> SUBJUGATIONS = new CopyOnWriteArrayList<>();
   private static final List<HorrorBonds.Bond> BONDS = new CopyOnWriteArrayList<>();
   private static final Map<UUID, Long> FROZEN = new ConcurrentHashMap<>();

   private HorrorBonds() {
   }

   public static boolean subjugate(LivingEntity target, LivingEntity controller, int ticks) {
      if (!SubordinateUtils.turnEntityIntoSubordinate(target, controller)) {
         return false;
      } else {
         SUBJUGATIONS.add(new HorrorBonds.Subjugation(target.getUUID(), controller.getUUID(), now(target) + ticks));
         return true;
      }
   }

   public static void bind(LivingEntity first, LivingEntity second, int ticks) {
      boolean wereAllies = AllyUtil.areAllies(first, second);
      BONDS.removeIf(bond -> matches(bond, first.getUUID(), second.getUUID()));
      BONDS.add(new HorrorBonds.Bond(first.getUUID(), second.getUUID(), now(first) + ticks, wereAllies));
      if (!wereAllies) {
         AllyUtil.makeAllies(first, second, true);
      }
   }

   public static void freeze(Mob mob, int ticks) {
      mob.setNoAi(true);
      FROZEN.merge(mob.getUUID(), now(mob) + ticks, Math::max);
   }

   public static void calm(ItemStack stack, long millis) {
      long until = System.currentTimeMillis() + millis;
      Long current = (Long)stack.get(ModDataComponents.SEALED_ARTIFACT_CALMED_UNTIL);
      stack.set(ModDataComponents.SEALED_ARTIFACT_CALMED_UNTIL, current == null ? until : Math.max(current, until));
   }

   public static boolean calmed(ItemStack stack) {
      Long until = (Long)stack.get(ModDataComponents.SEALED_ARTIFACT_CALMED_UNTIL);
      return until != null && until > System.currentTimeMillis();
   }

   public static boolean bound(UUID first, UUID second) {
      for (HorrorBonds.Bond bond : BONDS) {
         if (matches(bond, first, second)) {
            return true;
         }
      }

      return false;
   }

   private static boolean matches(HorrorBonds.Bond bond, UUID first, UUID second) {
      return bond.first.equals(first) && bond.second.equals(second) || bond.first.equals(second) && bond.second.equals(first);
   }

   private static long now(LivingEntity entity) {
      return entity.getServer() == null ? 0L : entity.getServer().getTickCount();
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      long now = server.getTickCount();
      if (now % 20L == 0L) {
         for (HorrorBonds.Subjugation subjugation : SUBJUGATIONS) {
            if (now >= subjugation.end) {
               SUBJUGATIONS.remove(subjugation);
               SubordinateUtils.release(server, subjugation.entity, subjugation.controller);
            }
         }

         for (HorrorBonds.Bond bond : BONDS) {
            if (now >= bond.end) {
               BONDS.remove(bond);
               if (!bond.wereAllies) {
                  LivingEntity first = SubordinateUtils.findLoaded(server, bond.first);
                  LivingEntity second = SubordinateUtils.findLoaded(server, bond.second);
                  if (first != null && second != null) {
                     AllyUtil.removeAllies(first, second, true);
                  }
               }
            }
         }

         for (Entry<UUID, Long> entry : FROZEN.entrySet()) {
            if (now >= entry.getValue() && SubordinateUtils.findLoaded(server, entry.getKey()) instanceof Mob mob) {
               mob.setNoAi(false);
               FROZEN.remove(entry.getKey());
            }
         }
      }
   }

   private record Bond(UUID first, UUID second, long end, boolean wereAllies) {
   }

   private record Subjugation(UUID entity, UUID controller, long end) {
   }
}
