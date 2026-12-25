package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.TeleportationUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class DisorderDistanceAbility extends Ability {
   private static final String DISTANCE_TAG = "DISORDER_DISTANCE";
   private static final int COOLDOWN_TICKS = 20;
   private static final int DASH_TICKS = 5;
   private static final double DASH_DISTANCE = 6.0;
   private static final double BLINK_DISTANCE = 15.0;
   private static final double BLINK_SNEAK_DISTANCE = 30.0;

   public DisorderDistanceAbility(String id) {
      super(id, 5.0F);
      this.hasDynamicCooldown = true;
      this.hasDynamicSpirituality = true;
      this.dynamicSpirituality = new LinkedList<>(List.of(1000.0F, 700.0F, 600.0F, 400.0F, 300.0F, 100.0F, 80.0F));
      this.dynamicCooldown = new LinkedList<>(List.of(5, 6, 6, 7, 7, 8));
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (entity instanceof ServerPlayer player && level instanceof ServerLevel serverLevel) {
         if (BeyonderData.getSequence(player) <= 2) {
            blink(serverLevel, player);
         } else {
            this.dash(serverLevel, player);
         }
      }
   }

   private static void blink(ServerLevel level, ServerPlayer player) {
      double distance = player.isShiftKeyDown() ? 30.0 : 15.0;
      Vec3 origin = player.position();
      Vec3 target = AbilityUtil.getTargetBlock(player, distance, true).getCenter().add(0.0, 1.0, 0.0);
      Vec3 targetLoc = TeleportationUtil.clampToBorder(level, target);
      level.playSound(null, targetLoc.x, targetLoc.y, targetLoc.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.0F);
      PacketHandler.sendToPlayer(player, new PlayPhotonBlockEffectPacket("blink", BlockPos.containing(origin), 0.0, 0.0, 0.0, 1.0, null, -1, true, false, null));
      player.teleportTo(targetLoc.x, targetLoc.y, targetLoc.z);
      player.setDeltaMovement(Vec3.ZERO);
      player.hurtMarked = true;
      player.fallDistance = 0.0F;
      Vec3 pos = player.position().add(0.0, player.getEyeHeight() / 2.0F, 0.0);
      BlockPos blockPos = BlockPos.containing(pos);
      double offsetX = pos.x - (blockPos.getX() + 0.5);
      double offsetY = pos.y - (blockPos.getY() + 0.5);
      double offsetZ = pos.z - (blockPos.getZ() + 0.5);
      PacketHandler.sendToNearbyPlayers(
         new PlayPhotonBlockEffectPacket("blink_particles", blockPos, offsetX, offsetY, offsetZ, 1.5, null, -1, false, true, null), level, pos, 128.0
      );
   }

   private void dash(ServerLevel sl, ServerPlayer player) {
      player.getPersistentData().putInt("DISORDER_DISTANCE", 3);
      int[] dashRemain = new int[]{0};
      double[] stepX = new double[]{0.0};
      double[] stepZ = new double[]{0.0};
      Vec3[] lastPos = new Vec3[]{player.position()};
      long[] lastJump = new long[]{0L};
      AtomicBoolean cancelled = new AtomicBoolean(false);
      ServerScheduler.scheduleUntil(sl, () -> {
         if (!player.isAlive() || player.hasDisconnected()) {
            cancelled.set(true);
         } else if (dashRemain[0] > 0) {
            Vec3 from = player.position();
            Vec3 to = from.add(stepX[0], 0.0, stepZ[0]);
            if (wallBetween(sl, player, from, to)) {
               dashRemain[0] = 0;
            } else {
               player.teleportTo(to.x, to.y, to.z);
               dashRemain[0]--;
               lastPos[0] = to;
            }
         } else if (player.getPersistentData().getInt("DISORDER_DISTANCE") <= 0) {
            cancelled.set(true);
         } else if (player.onGround()) {
            Vec3 current = player.position();
            Vec3 delta = current.subtract(lastPos[0]);
            lastPos[0] = current;
            if (!(delta.horizontalDistanceSqr() < 0.01)) {
               long now = sl.getGameTime();
               if (now - lastJump[0] >= 20L) {
                  Vec3 dir = new Vec3(delta.x, 0.0, delta.z).normalize();
                  double dist = wallDistance(sl, player, dir);
                  if (!(dist < 0.6)) {
                     stepX[0] = dir.x * dist / 5.0;
                     stepZ[0] = dir.z * dist / 5.0;
                     dashRemain[0] = 5;
                     FxHandler.play(sl, "disorder_dash", current, 1.0, FxHandler.yawTowards(dir));
                     player.getPersistentData().putInt("DISORDER_DISTANCE", player.getPersistentData().getInt("DISORDER_DISTANCE") - 1);
                     lastJump[0] = now;
                  }
               }
            }
         }
      }, 1, null, cancelled);
   }

   private static double wallDistance(ServerLevel level, ServerPlayer player, Vec3 dir) {
      Vec3 eye = player.getEyePosition();
      Vec3 target = eye.add(dir.scale(6.0));
      ClipContext ctx = new ClipContext(eye, target, Block.COLLIDER, Fluid.NONE, player);
      BlockHitResult hit = level.clip(ctx);
      return hit.getType() == Type.MISS ? 6.0 : Math.max(0.0, eye.distanceTo(hit.getLocation()) - 0.5);
   }

   private static boolean wallBetween(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
      Vec3 chest = from.add(0.0, 0.9, 0.0);
      Vec3 target = new Vec3(to.x, chest.y, to.z);
      ClipContext ctx = new ClipContext(chest, target, Block.COLLIDER, Fluid.NONE, player);
      return level.clip(ctx).getType() != Type.MISS;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 5);
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }
}
