package de.jakob.lotm.combat;

import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class TargetLock {
   private static final double GRIP_RANGE = 128.0;
   private static final Map<UUID, List<TargetLock.Lock>> LOCKS = new ConcurrentHashMap<>();

   public static UUID hold(@Nullable LivingEntity caster, LivingEntity target, UUID taskId) {
      hold(caster, target, () -> ServerScheduler.isScheduled(taskId), () -> ServerScheduler.finishNow(taskId));
      return taskId;
   }

   public static UUID hold(@Nullable LivingEntity caster, LivingEntity target, UUID taskId, Runnable onBreak) {
      hold(caster, target, () -> ServerScheduler.isScheduled(taskId), () -> {
         ServerScheduler.cancel(taskId);
         onBreak.run();
      });
      return taskId;
   }

   public static UUID drop(@Nullable LivingEntity caster, LivingEntity target, UUID taskId) {
      hold(caster, target, () -> ServerScheduler.isScheduled(taskId), () -> ServerScheduler.cancel(taskId));
      return taskId;
   }

   public static void hold(@Nullable LivingEntity caster, LivingEntity target, BooleanSupplier active, Runnable onBreak) {
      if (!(target instanceof ServerPlayer) || caster == target) {
         return;
      }
      if (caster != null && (AllyUtil.areAllies(caster, target) || !SequenceGap.canCounter(target, caster))) {
         return;
      }
      List<TargetLock.Lock> locks = LOCKS.computeIfAbsent(target.getUUID(), id -> new ArrayList<>());
      locks.removeIf(lock -> !lock.active().getAsBoolean());
      locks.add(new TargetLock.Lock(active, onBreak));
   }

   public static void breakAll(ServerPlayer player) {
      boolean broken = false;
      List<TargetLock.Lock> locks = LOCKS.remove(player.getUUID());
      if (locks != null) {
         List<TargetLock.Lock> active = locks.stream().filter(lock -> lock.active().getAsBoolean()).toList();
         active.forEach(lock -> lock.onBreak().run());
         broken = !active.isEmpty();
      }

      for (Entity entity : player.serverLevel()
         .getEntities(
            player,
            player.getBoundingBox().inflate(128.0),
            entityx -> entityx instanceof TargetLock.Grip grip && grip.isHolding(player) && canEscape(player, grip)
         )) {
         ((TargetLock.Grip)entity).letGo();
         broken = true;
      }

      if (broken) {
         loosen(player);
      }
   }

   private static boolean canEscape(ServerPlayer player, TargetLock.Grip grip) {
      UUID holder = grip.holderId();
      return holder == null || SequenceGap.canCounter(player, player.serverLevel().getEntity(holder));
   }

   private static void loosen(ServerPlayer player) {
      for (Holder<MobEffect> effect : List.of(MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN, MobEffects.JUMP, ModEffects.ASLEEP)) {
         MobEffectInstance instance = player.getEffect(effect);
         if (instance != null && instance.getAmplifier() >= 9 && instance.getDuration() <= 40) {
            player.removeEffect(effect);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      LOCKS.remove(event.getEntity().getUUID());
   }

   public interface Grip {
      boolean isHolding(Entity var1);

      @Nullable
      UUID holderId();

      void letGo();
   }

   private record Lock(BooleanSupplier active, Runnable onBreak) {
   }
}
