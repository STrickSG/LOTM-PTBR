package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.shapeShifting.ShapeShiftAccess;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class SeenTracker {
   private static final Map<UUID, Map<UUID, Long>> SEEN = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<UUID, Long>> SEEN_DISGUISED = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_SEEN_BY_SUBJECT = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> AUDIENCE = new ConcurrentHashMap<>();

   private SeenTracker() {
   }

   public static boolean disguised(ServerPlayer p) {
      String shape = ShapeShiftAccess.getShapeShift(p).getShape();
      return shape != null && !shape.isEmpty();
   }

   public static boolean canSee(LivingEntity watcher, ServerPlayer player) {
      return !player.isInvisible() && !player.isSpectator() ? canSee(watcher, player, Places.inDarkness(player) ? 8.0 : 32.0) : false;
   }

   private static boolean canSee(LivingEntity watcher, ServerPlayer player, double range) {
      if (watcher != player && watcher.isAlive()) {
         if (watcher.distanceToSqr(player) > range * range) {
            return false;
         } else {
            boolean targeting = watcher instanceof Mob mob && mob.getTarget() == player;
            if (!targeting && !(watcher instanceof Player)) {
               Vec3 look = watcher.getViewVector(1.0F);
               Vec3 to = player.getEyePosition().subtract(watcher.getEyePosition()).normalize();
               if (look.dot(to) < 0.34) {
                  return false;
               }
            }

            if (watcher instanceof Player other) {
               Vec3 look = other.getViewVector(1.0F);
               Vec3 to = player.getEyePosition().subtract(other.getEyePosition()).normalize();
               if (look.dot(to) < 0.5) {
                  return false;
               }
            }

            return watcher.hasLineOfSight(player);
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 10 == 0) {
         long now = player.level().getGameTime();
         boolean disguised = disguised(player)
            || BleedEffects.active(player, "unrecognised") && ((ActingState)player.getData(ModAttachments.ACTING_STATE)).misc.getBoolean("bleed_unrecognised");
         Map<UUID, Long> seen = SEEN.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
         Map<UUID, Long> seenDis = SEEN_DISGUISED.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
         int audience = 0;
         boolean subjectSaw = false;
         boolean hidden = player.isInvisible() || player.isSpectator();
         double range = Places.inDarkness(player) ? 8.0 : 32.0;

         for (LivingEntity e : hidden ? List.<LivingEntity>of() : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range))) {
            if (e != player && canSee(e, player, range)) {
               if (disguised) {
                  seenDis.put(e.getUUID(), now);
               } else {
                  seen.put(e.getUUID(), now);
               }

               if (!disguised && Relations.isSubject(e, player)) {
                  subjectSaw = true;
                  if (e.distanceTo(player) <= 16.0F) {
                     audience++;
                  }
               } else if (disguised && Relations.isSubject(e, player) && e.distanceTo(player) <= 16.0F) {
                  audience++;
               }
            }
         }

         AUDIENCE.put(player.getUUID(), audience);
         if (subjectSaw) {
            LAST_SEEN_BY_SUBJECT.put(player.getUUID(), now);
         }

         if (player.tickCount % 1200 == 0) {
            seen.values().removeIf(t -> now - t > 48000L);
            seenDis.values().removeIf(t -> now - t > 48000L);
         }
      }
   }

   public static boolean seenBy(LivingEntity watcher, ServerPlayer player, long since) {
      Long t = SEEN.getOrDefault(player.getUUID(), Map.of()).get(watcher.getUUID());
      return t != null && t >= since;
   }

   public static boolean seenDisguisedBy(LivingEntity watcher, ServerPlayer player, long since) {
      Long t = SEEN_DISGUISED.getOrDefault(player.getUUID(), Map.of()).get(watcher.getUUID());
      return t != null && t >= since;
   }

   public static int audience(ServerPlayer player) {
      return AUDIENCE.getOrDefault(player.getUUID(), 0);
   }

   public static long lastSeenBySubject(ServerPlayer player) {
      return LAST_SEEN_BY_SUBJECT.getOrDefault(player.getUUID(), -1L);
   }

   public static boolean seenByAnySubjectSince(ServerPlayer player, long since) {
      return lastSeenBySubject(player) >= since;
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      UUID id = event.getEntity().getUUID();
      SEEN.remove(id);
      SEEN_DISGUISED.remove(id);
      AUDIENCE.remove(id);
      LAST_SEEN_BY_SUBJECT.remove(id);
   }
}
