package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SealUtil {
   private static final Map<UUID, SealUtil.Seal> SEALS = new ConcurrentHashMap<>();

   private SealUtil() {
   }

   public static void record(LivingEntity sealer, LivingEntity target, String cause, int ticks) {
      if (sealer == null || target == null || cause == null || cause.isEmpty() || ticks <= 0) {
         return;
      }
      if (target.level() instanceof ServerLevel level) {
         SEALS.put(
            target.getUUID(),
            new SealUtil.Seal(
               target.getUUID(),
               sealer.getUUID(),
               sealer.getName().getString(),
               target.getName().getString(),
               BeyonderData.getSequence(sealer),
               level.dimension(),
               target.position(),
               cause,
               level.getGameTime() + ticks
            )
         );
      }
   }

   public static void remove(UUID target) {
      SEALS.remove(target);
   }

   public static boolean extend(UUID target, int ticks) {
      SealUtil.Seal seal = SEALS.get(target);
      if (seal == null) {
         return false;
      } else {
         SEALS.put(
            target,
            new SealUtil.Seal(
               seal.target(),
               seal.sealer(),
               seal.sealerName(),
               seal.targetName(),
               seal.sealerSequence(),
               seal.dimension(),
               seal.placedAt(),
               seal.cause(),
               seal.until() + ticks
            )
         );
         return true;
      }
   }

   public static void clear() {
      SEALS.clear();
   }

   public static SealUtil.Seal sealOn(UUID target) {
      return SEALS.get(target);
   }

   public static String typeLabel(String cause) {
      return switch (cause) {
         // translation keys: the Abolition screen translates labels that start with "lotm."
         case "sealed" -> "lotm.black_emperor.seal_util.seal";
         case "sealed_sealing_authority" -> "lotm.black_emperor.seal_util.authority_seal";
         case "requiem" -> "lotm.black_emperor.seal_util.requiem";
         case "concealment" -> "lotm.black_emperor.seal_util.concealment";
         case "cogitation" -> "lotm.black_emperor.seal_util.cogitation";
         default -> cause != null && !cause.isEmpty() ? (cause.startsWith("lotm.") ? cause : cause.replace('_', ' ')) : "lotm.black_emperor.seal_util.seal";
      };
   }

   public static List<SealUtil.Seal> activeIn(ServerLevel level, Vec3 center, double radius) {
      long now = level.getGameTime();
      double radiusSq = radius * radius;
      List<SealUtil.Seal> found = new ArrayList<>();

      for (SealUtil.Seal seal : SEALS.values()) {
         if (seal.dimension().equals(level.dimension()) && now < seal.until() && !(seal.positionIn(level).distanceToSqr(center) > radiusSq)) {
            found.add(seal);
         }
      }

      SEALS.values().removeIf(sealx -> now >= sealx.until());
      return found;
   }

   public record Seal(
      UUID target, UUID sealer, String sealerName, String targetName, int sealerSequence, ResourceKey<Level> dimension, Vec3 placedAt, String cause, long until
   ) {
      public LivingEntity resolveTarget(ServerLevel level) {
         return level.getEntity(this.target) instanceof LivingEntity living ? living : null;
      }

      public Vec3 positionIn(ServerLevel level) {
         LivingEntity target = this.resolveTarget(level);
         return target != null ? target.position() : this.placedAt;
      }
   }
}
