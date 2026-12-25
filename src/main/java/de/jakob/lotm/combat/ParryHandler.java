package de.jakob.lotm.combat;

import de.jakob.lotm.entity.custom.ParasiteWormEntity;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;
import de.jakob.lotm.entity.custom.projectiles.SpiritBlockProjectileEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Pre;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class ParryHandler {
   private static final int WINDOW_TICKS = 10;
   private static final int COOLDOWN_TICKS = 60;
   private static final double REACH = 2.5;
   private static final Map<UUID, Integer> STARTED = new ConcurrentHashMap<>();

   public static void parry(ServerPlayer player) {
      if (player.isAlive() && !player.isSpectator()) {
         int now = player.server.getTickCount();
         Integer last = STARTED.get(player.getUUID());
         if (last == null || now - last >= 60) {
            STARTED.put(player.getUUID(), now);
            player.swing(InteractionHand.MAIN_HAND, true);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.5F);
            reflectNearby(player);
         }
      }
   }

   public static boolean isParrying(ServerPlayer player) {
      Integer last = STARTED.get(player.getUUID());
      return last != null && player.isAlive() && player.server.getTickCount() - last <= 10;
   }

   @SubscribeEvent
   public static void onPlayerTick(Pre event) {
      if (event.getEntity() instanceof ServerPlayer player && isParrying(player)) {
         reflectNearby(player);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      STARTED.remove(event.getEntity().getUUID());
   }

   private static void reflectNearby(ServerPlayer player) {
      ServerLevel level = player.serverLevel();

      for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(12.0), ParryHandler::isReflectable)) {
         Entity owner = ownerOf(entity);
         if (owner != player
            && approaching(player, entity)
            && SequenceGap.canCounter(player, owner)
            && !(owner instanceof LivingEntity living && !AbilityUtil.mayTarget(living, player))) {
            reflect(level, player, entity, owner);
         }
      }
   }

   private static boolean isReflectable(Entity entity) {
      if (entity.isRemoved() || entity.isVehicle()) {
         return false;
      }
      if (entity instanceof SpiritBlockProjectileEntity) {
         return true;
      }
      return entity instanceof Projectile && !(entity instanceof FishingHook) && !(entity instanceof ThrownTrident) && !(entity instanceof ThrownEnderpearl);
   }

   @Nullable
   private static Entity ownerOf(Entity entity) {
      if (entity instanceof SpiritBlockProjectileEntity block) {
         return block.getOwner();
      } else {
         return entity instanceof Projectile projectile ? projectile.getOwner() : null;
      }
   }

   private static boolean approaching(ServerPlayer player, Entity entity) {
      Vec3 pos = entity.position();
      Vec3 motion = entity.getDeltaMovement();
      if (motion.lengthSqr() < 1.0E-4) {
         return false;
      } else if (entity.tickCount > 1 && pos.distanceToSqr(entity.xOld, entity.yOld, entity.zOld) < 1.0E-6) {
         return false;
      } else if (motion.dot(player.getBoundingBox().getCenter().subtract(pos)) <= 0.0) {
         return false;
      } else {
         AABB guard = player.getBoundingBox().inflate(2.5);
         return guard.contains(pos) || guard.clip(pos, pos.add(motion.scale(2.0))).isPresent();
      }
   }

   private static void reflect(ServerLevel level, ServerPlayer player, Entity entity, @Nullable Entity owner) {
      playReflect(player, entity.position());
      if (entity instanceof ParasiteWormEntity worm) {
         worm.repel();
      } else if (entity instanceof ShulkerBullet) {
         if (owner != null && owner.isAlive()) {
            level.addFreshEntity(new ShulkerBullet(level, player, owner, Axis.Y));
         }

         entity.discard();
      } else {
         Vec3 path = returnPath(player, owner, entity.position(), entity.getDeltaMovement());
         Vec3 center = player.getBoundingBox().getCenter();
         if (entity.position().distanceTo(center) < 2.0) {
            Vec3 out = center.add(path.normalize().scale(1.5));
            entity.setPos(level.clip(new ClipContext(center, out, Block.COLLIDER, Fluid.NONE, player)).getLocation());
            path = returnPath(player, owner, entity.position(), path.reverse());
         }

         if (entity instanceof SpiritBlockProjectileEntity block) {
            block.setOwner(player);
         } else if (entity instanceof Projectile projectile) {
            if (owner instanceof LivingEntity living) {
               Reflection.pass(projectile, living, player);
            }

            projectile.setOwner(player);
         }

         if (entity instanceof FxProjectileEntity fx) {
            fx.redirect(path);
         } else {
            entity.setDeltaMovement(path);
         }

         entity.hasImpulse = true;
         entity.hurtMarked = true;
      }
   }

   static Vec3 returnPath(ServerPlayer player, @Nullable Entity target, Vec3 from, Vec3 motion) {
      if (target != null && target.isAlive() && target.level() == player.level() && !(target.distanceTo(player) > 96.0F)) {
         Vec3 aim = target.getBoundingBox().getCenter().subtract(from);
         return aim.lengthSqr() < 1.0E-4 ? motion.reverse() : aim.normalize().scale(motion.length());
      } else {
         return motion.reverse();
      }
   }

   static void playReflect(ServerPlayer player, Vec3 at) {
      ServerLevel level = player.serverLevel();
      level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 14, 0.2, 0.2, 0.2, 0.4);
      level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.4F);
   }
}
