package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class WhiteTowerFx {
   public static final int BLUE = 0;
   public static final int GOLD = 1;
   public static final int CRIMSON = 2;
   public static final int FIZZLE = 3;
   private static final Map<UUID, UUID> HOLDS = new HashMap<>();
   private static final Map<UUID, Long> STARTED = new HashMap<>();
   private static final Map<String, UUID> KEYED = new HashMap<>();

   private WhiteTowerFx() {
   }

   private static EffectParams params(int duration, float... values) {
      return values.length == 0 ? EffectParams.ofDuration(duration) : EffectParams.of(duration, values);
   }

   public static UUID on(LivingEntity target, int effect, int duration, float... values) {
      return target.level() instanceof ServerLevel level ? EffectManager.playMovableEffect(effect, level, target, params(duration, values)) : null;
   }

   public static UUID onInfinite(LivingEntity target, int effect) {
      return target.level() instanceof ServerLevel level ? EffectManager.playMovableEffect(effect, level, target, EffectParams.asInfinite()) : null;
   }

   public static UUID path(ServerLevel level, Vec3 from, Vec3 to, int effect, int duration, float... extra) {
      return EffectManager.playEffect(
         effect, from.x, from.y, from.z, level, EffectParams.directionWithParams(duration, from.x, from.y, from.z, to.x, to.y, to.z, extra)
      );
   }

   public static UUID onFor(ServerPlayer viewer, LivingEntity target, int effect, int duration, float... values) {
      return EffectManager.playMovableEffect(effect, viewer, target, params(duration, values));
   }

   public static UUID at(ServerLevel level, Vec3 pos, int effect, int duration, float... values) {
      return EffectManager.playEffect(effect, pos.x, pos.y, pos.z, level, params(duration, values));
   }

   public static UUID atFor(ServerPlayer viewer, Vec3 pos, int effect, int duration, float... values) {
      return EffectManager.playEffect(effect, pos.x, pos.y, pos.z, viewer, params(duration, values));
   }

   public static void flare(ServerLevel level, Vec3 pos, float scale, int variant) {
      at(level, pos, 89, 18, scale, variant);
   }

   public static void cancel(LivingEntity owner, UUID id) {
      if (id != null && owner.level() instanceof ServerLevel level) {
         EffectManager.cancelEffect(id, level);
      }
   }

   public static void hold(LivingEntity caster, int ticks, int holdTime, int effect, float... extra) {
      UUID running = HOLDS.get(caster.getUUID());
      if (running != null) {
         if (!starting(caster, ticks)) {
            return;
         }

         cancel(caster, running);
      }

      float[] values = new float[1 + extra.length];
      values[0] = holdTime;
      System.arraycopy(extra, 0, values, 1, extra.length);
      UUID id = on(caster, effect, holdTime + 600, values);
      if (id != null) {
         HOLDS.put(caster.getUUID(), id);
      }
   }

   public static boolean starting(LivingEntity entity, int ticks) {
      if (ticks > 1) {
         return false;
      } else {
         long now = entity.level().getGameTime();
         Long last = STARTED.get(entity.getUUID());
         if (last != null && now - last < 4L) {
            return false;
         } else {
            STARTED.put(entity.getUUID(), now);
            return true;
         }
      }
   }

   public static void holdOn(ServerPlayer caster, LivingEntity target, int ticks, int holdTime, int effect) {
      UUID running = HOLDS.get(caster.getUUID());
      if (running != null) {
         if (!starting(caster, ticks)) {
            return;
         }

         cancel(caster, running);
      }

      UUID id = onFor(caster, target, effect, holdTime + 600, holdTime);
      if (id != null) {
         HOLDS.put(caster.getUUID(), id);
      }
   }

   public static void keyed(LivingEntity owner, String tag, UUID id) {
      UUID old = id == null ? KEYED.remove(owner.getUUID() + tag) : KEYED.put(owner.getUUID() + tag, id);
      cancel(owner, old);
   }

   public static void endHold(LivingEntity caster) {
      UUID id = HOLDS.remove(caster.getUUID());
      cancel(caster, id);
   }

   public static Vec3 chest(LivingEntity entity) {
      return entity.position().add(0.0, entity.getBbHeight() * 0.6, 0.0);
   }

   public static Vec3 hand(LivingEntity entity) {
      return entity.getEyePosition().add(entity.getLookAngle().scale(0.75)).subtract(0.0, 0.38, 0.0);
   }
}
