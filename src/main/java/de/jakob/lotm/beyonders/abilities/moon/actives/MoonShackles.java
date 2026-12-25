package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class MoonShackles {
   private static final Set<UUID> BOUND = ConcurrentHashMap.newKeySet();
   private static final int FADE = 8;

   private MoonShackles() {
   }

   public static boolean isBound(LivingEntity target) {
      return BOUND.contains(target.getUUID());
   }

   public static int duration(int casterSeq, LivingEntity target) {
      int targetSeq = BeyonderData.getSequence(target);
      if (AbilityUtil.isTargetSignificantlyStronger(casterSeq, targetSeq)) {
         return 20;
      } else {
         return AbilityUtil.isTargetSignificantlyWeaker(casterSeq, targetSeq) ? 300 : 100;
      }
   }

   public static boolean bind(ServerLevel level, LivingEntity caster, LivingEntity target, int casterSeq, int ticks, int shackles) {
      if (!BOUND.add(target.getUUID())) {
         return false;
      } else {
         boolean stopMind = target instanceof Mob && (!BeyonderData.isBeyonder(target) || BeyonderData.getSequence(target) - 1 > casterSeq);
         if (stopMind) {
            ((Mob)target).setNoAi(true);
         }

         UUID fx = FxHandler.playAtFeet(level, shackles >= 6 ? "abyss_shackles" : "abyss_shackles_small", target);
         level.playSound(null, target.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.4F, 0.6F);
         level.playSound(null, target.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.35F, 1.6F);
         Location loc = new Location(target.position(), level);
         AtomicBoolean released = new AtomicBoolean(false);
         AtomicReference<UUID> task = new AtomicReference<>();
         Runnable release = () -> {
            if (released.compareAndSet(false, true)) {
               FxHandler.cancelOnEntity(level, fx);
               if (target.isAlive()) {
                  FxHandler.playAtFeet(level, "abyss_shackles_break", target);
               }

               BOUND.remove(target.getUUID());
               if (stopMind && target instanceof Mob mob) {
                  mob.setNoAi(false);
               }

               target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
               target.removeEffect(MobEffects.DIG_SLOWDOWN);
               level.playSound(null, target.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
            }
         };
         task.set(
            TargetLock.hold(
               caster,
               target,
               ServerScheduler.scheduleForDuration(
                  0,
                  5,
                  ticks,
                  () -> {
                     if (!released.get()) {
                        if (target.isAlive()
                           && target.level() == level
                           && !InteractionHandler.isInteractionPossibleForEntity(loc, "escape", casterSeq, target)
                           && !InteractionHandler.isInteractionPossible(loc, "purification")) {
                           target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 10, false, false, false));
                           target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 3, false, false, false));
                           target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 20, 10, false, false, false));
                           target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
                           target.hurtMarked = true;
                           loc.setPosition(target.position());
                        } else {
                           ServerScheduler.cancel(task.get());
                           release.run();
                        }
                     }
                  },
                  release,
                  level,
                  () -> 1.0
               )
            )
         );
         return true;
      }
   }
}
