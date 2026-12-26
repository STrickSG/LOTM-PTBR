package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class InformationSightAbility extends Ability {
   private static final Map<UUID, InformationSightAbility.WeakPoint> MARKED = new ConcurrentHashMap<>();

   public InformationSightAbility(String id) {
      super(id, 1.5F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.canBeImitated = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 80.0F;
   }

   static boolean isBarrier(Entity e) {
      if (e instanceof HermitFieldEntity f) {
         int k = f.kind();
         return k == 1 || k == 13 || k == 24 || k == 12 || k == 0 || k == 20;
      } else {
         String name = e.getClass().getSimpleName();
         return name.contains("Barrier")
            || name.contains("Cage")
            || name.contains("Dome")
            || name.contains("Domain")
            || name.contains("Labyrinth")
            || name.contains("Kingdom")
            || name.contains("Prison")
            || name.contains("Seal");
      }
   }

   static float barrierRadius(Entity e) {
      return e instanceof HermitFieldEntity f ? Math.max(2.0F, f.radius()) : Math.max(2.0F, Math.max(e.getBbWidth(), e.getBbHeight()) * 0.5F);
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         InformationSightAbility.WeakPoint mark = MARKED.get(entity.getUUID());
         if (mark != null && level.getGameTime() < mark.until && mark.barrier.isAlive() && entity.position().distanceTo(mark.point) < 8.0) {
            this.pass(serverLevel, entity, mark);
         } else {
            Entity barrier = lookedAtBarrier(serverLevel, entity);
            if (barrier == null) {
               HermitUtil.warn(entity, "lotm.hermit.information_sight.nothing");
               this.refund(entity);
            } else {
               Vec3 center = barrier.position();
               float radius = barrierRadius(barrier);
               Vec3 dir = entity.position().subtract(center).multiply(1.0, 0.0, 1.0);
               if (dir.lengthSqr() < 1.0E-4) {
                  dir = entity.getLookAngle().multiply(-1.0, 0.0, -1.0);
               }

               Vec3 point = center.add(dir.normalize().scale(radius)).add(0.0, 1.2, 0.0);
               MARKED.put(entity.getUUID(), new InformationSightAbility.WeakPoint(barrier, point, level.getGameTime() + 200L));
               if (entity instanceof ServerPlayer player) {
                  PacketHandler.sendToPlayer(player, HermitHighPacket.at((byte)5, point, 200, ""));
               }

               HermitFieldEntity.openEye(level, entity, 1, 0.75F, 40);
               FxHandler.playAtHead(serverLevel, "hermit_eye_information", entity);
               level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F);
               HermitUtil.message(entity, "lotm.hermit.information_sight.marked");
            }
         }
      }
   }

   private static Entity lookedAtBarrier(ServerLevel level, LivingEntity entity) {
      Vec3 eye = entity.getEyePosition();
      Vec3 look = entity.getLookAngle();
      Entity best = null;
      double bestScore = Double.MAX_VALUE;

      for (Entity e : level.getEntities(entity, entity.getBoundingBox().inflate(48.0))) {
         if (isBarrier(e)) {
            Vec3 to = e.position().subtract(eye);
            float r = barrierRadius(e);
            double along = to.dot(look);
            boolean inside = to.length() < r;
            if (inside || !(along < 0.0)) {
               double off = to.subtract(look.scale(along)).length();
               if (inside || !(off > r + 3.0F)) {
                  double score = inside ? 0.0 : off + along * 0.1;
                  if (score < bestScore) {
                     bestScore = score;
                     best = e;
                  }
               }
            }
         }
      }

      return best;
   }

   private void pass(ServerLevel level, LivingEntity entity, InformationSightAbility.WeakPoint mark) {
      MARKED.remove(entity.getUUID());
      Vec3 center = mark.barrier.position();
      float radius = barrierRadius(mark.barrier);
      Vec3 dir = entity.position().subtract(center).multiply(1.0, 0.0, 1.0);
      if (dir.lengthSqr() < 1.0E-4) {
         dir = entity.getLookAngle().multiply(1.0, 0.0, 1.0);
      }

      dir = dir.normalize();
      boolean inside = entity.position().distanceTo(center) < radius;
      Vec3 dest = center.add(dir.scale(inside ? radius + 2.0F : Math.max(0.5, (double)(radius - 2.0F))));
      Vec3 spot = HermitHigh.hiddenSpot(level, dest, 1);
      HermitHigh.set(entity, HermitHigh.State.PASSAGE, 200);
      FxHandler.playOnBody(level, "hermit_knowledge_flood", entity);
      entity.teleportTo(spot.x, spot.y, spot.z);
      FxHandler.playOnBody(level, "hermit_knowledge_settle", entity);
      level.playSound(null, entity.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.2F, 0.8F);
      HermitUtil.message(entity, "lotm.hermit.information_sight.passed");
   }

   static boolean concealed(LivingEntity e) {
      return e.isInvisible()
         || e.hasEffect(ModEffects.CONCEALMENT)
         || HermitHigh.has(e, HermitHigh.State.CINDERELLA)
         || HermitHigh.has(e, HermitHigh.State.MERMAID)
         || HermitHigh.has(e, HermitHigh.State.HADES);
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
      if (!HermitUtil.atLeast(player, 2) || !(player.level() instanceof ServerLevel level)) return;
      for (LivingEntity e : AbilityUtil.getNearbyEntities(player, level, player.position(), 32.0)) {
         if (e != player
            && concealed(e)
            && (!BeyonderData.isBeyonder(e) || BeyonderData.getSequence(e) >= 2)
            && !HermitHigh.HIDDEN.containsKey(e.getUUID())
            && !HermitHigh.has(e, HermitHigh.State.AVATAR)) {
            PacketHandler.sendToPlayer(player, new HermitHighPacket((byte)4, e.getId(), 30, 1.0F, 0.0, 0.0, 0.0, e.getName().getString()));
         }
      }
   }

   private void refund(LivingEntity entity) {
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, this);
      }
   }

   private record WeakPoint(Entity barrier, Vec3 point, long until) {
   }
}
