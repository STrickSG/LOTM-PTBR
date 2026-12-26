package de.jakob.lotm.combat;

import de.jakob.lotm.entity.custom.ParasiteWormEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.DodgeStartedPacket;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class DodgeHandler {
   private static final int UNTARGETABLE_TICKS = 20;
   private static final int COOLDOWN_TICKS = 100;
   private static final double DASH_SPEED = 0.9;
   private static final double TARGET_RANGE = 96.0;
   private static final Map<UUID, Integer> STARTED = new ConcurrentHashMap<>();

   public static void dodge(ServerPlayer player, float strafe, float forward) {
      if (player.isAlive() && !player.isSpectator()) {
         int now = player.server.getTickCount();
         Integer last = STARTED.get(player.getUUID());
         if (last == null || now - last >= 100) {
            STARTED.put(player.getUUID(), now);
            TargetLock.breakAll(player);
            if (!player.isPassenger()) {
               dash(player, strafe, forward);
            }

            dropTargeting(player);
            PacketHandler.sendToPlayer(player, new DodgeStartedPacket(20, 100));
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.3, player.getZ(), 10, 0.25, 0.1, 0.25, 0.02);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.5F, 1.8F);
         }
      }
   }

   public static boolean evades(@Nullable LivingEntity source, @Nullable Entity target) {
      return target instanceof ServerPlayer player && isDodging(player)
         ? source == null || !AllyUtil.areAllies(source, player) && SequenceGap.canCounter(player, source)
         : false;
   }

   private static boolean isDodging(ServerPlayer player) {
      Integer last = STARTED.get(player.getUUID());
      return last != null && player.server.getTickCount() - last <= 20;
   }

   private static void dash(ServerPlayer player, float strafe, float forward) {
      boolean still = !Float.isFinite(strafe) || !Float.isFinite(forward) || Math.abs(strafe) + Math.abs(forward) < 0.01F;
      double side = still ? 0.0 : strafe;
      double ahead = still ? -1.0 : forward;
      double sin = Mth.sin(player.getYRot() * (float) (Math.PI / 180.0));
      double cos = Mth.cos(player.getYRot() * (float) (Math.PI / 180.0));
      Vec3 direction = new Vec3(side * cos - ahead * sin, 0.0, ahead * cos + side * sin).normalize().scale(0.9);
      player.setDeltaMovement(direction.x, player.onGround() ? 0.2 : player.getDeltaMovement().y, direction.z);
      player.hurtMarked = true;
   }

   private static void dropTargeting(ServerPlayer player) {
      AABB area = player.getBoundingBox().inflate(96.0);

      for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, area, mobx -> mobx.getTarget() == player && SequenceGap.canCounter(player, mobx))) {
         mob.setTarget(null);
         mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
         if (mob.getLastHurtByMob() == player) {
            mob.setLastHurtByMob(null);
         }

         mob.getNavigation().stop();
      }

      for (ParasiteWormEntity worm : player.serverLevel()
         .getEntitiesOfClass(ParasiteWormEntity.class, area, wormx -> wormx.isChasing(player) && SequenceGap.canCounter(player, wormx.getOwner()))) {
         worm.repel();
      }
   }

   @SubscribeEvent
   public static void onChangeTarget(LivingChangeTargetEvent event) {
      if (evades(event.getEntity(), event.getNewAboutToBeSetTarget())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      STARTED.remove(event.getEntity().getUUID());
   }
}
