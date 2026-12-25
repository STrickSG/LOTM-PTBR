package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

public class ForgedThreadsAbility extends Ability {
   private static final int TICKS = 300;
   private static final Map<UUID, Long> CUT = new ConcurrentHashMap<>();

   public ForgedThreadsAbility(String id) {
      super(id, 40.0F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.canBeImitated = false;
      this.optimalDistance = 16.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 500.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 1.5F);
         if (target == null) {
            HermitUtil.warn(entity, "lotm.hermit.no_target");
            if (entity instanceof Player p) {
               AbilityUtil.refund(p, this);
            }
         } else {
            long until = level.getGameTime() + 300L;
            HermitHigh.set(target, HermitHigh.State.FORGED, 300);
            List<Mob> followers = new ArrayList<>();

            for (LivingEntity e : SubordinateUtils.getLoadedSubordinates(target)) {
               if (e instanceof Mob m) {
                  followers.add(m);
               }
            }

            for (Mob m : serverLevel.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(64.0))) {
               if (!followers.contains(m)) {
                  boolean owned = m instanceof OwnableEntity own && target.getUUID().equals(own.getOwnerUUID());
                  MarionetteComponent mc = (MarionetteComponent)m.getData(ModAttachments.MARIONETTE_COMPONENT.get());
                  boolean marionette = mc.isMarionette() && target.getStringUUID().equals(mc.getControllerUUID());
                  if (owned || marionette) {
                     followers.add(m);
                  }
               }
            }

            for (Mob m : followers) {
               CUT.put(m.getUUID(), until);
               m.setTarget(null);
               m.getNavigation().stop();
               if (m instanceof TamableAnimal t) {
                  t.setOrderedToSit(false);
               }

               FxHandler.playOnBody(serverLevel, "hermit_knowledge_flood", m);
            }

            boolean freed = false;
            if (SubordinateUtils.isSubordinate(target)) {
               SubordinateUtils.release(target);
               freed = true;
            }

            if (!(target instanceof Player)) {
               MarionetteComponent mc = (MarionetteComponent)target.getData(ModAttachments.MARIONETTE_COMPONENT.get());
               if (mc.isMarionette()) {
                  mc.setMarionette(false);
                  mc.setControllerUUID("");
                  mc.setShouldAttack(false);
                  if (target instanceof Mob m) {
                     m.setTarget(null);
                  }

                  freed = true;
               }
            }

            ServerScheduler.scheduleForDuration(0, 10, 300, () -> {
               for (Mob m : followers) {
                  if (m.isAlive()) {
                     if (m.getTarget() != null) {
                        m.setTarget(null);
                     }

                     if (m.distanceToSqr(target) < 36.0) {
                        m.getNavigation().stop();
                     }
                  }
               }
            }, () -> followers.forEach(m -> CUT.remove(m.getUUID())), serverLevel);
            FxHandler.playOnBody(serverLevel, "hermit_knowledge_flood", target);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 1.2F);
            HermitUtil.message(entity, "lotm.hermit.forged_threads.cast", target.getDisplayName(), followers.size());
            if (freed) {
               HermitUtil.message(entity, "lotm.hermit.forged_threads.freed", target.getDisplayName());
            }
         }
      }
   }

   public static void onRetarget(LivingChangeTargetEvent event) {
      if (!CUT.isEmpty()) {
         LivingEntity mob = event.getEntity();
         Long until = CUT.get(mob.getUUID());
         if (until != null) {
            if (mob.level().getGameTime() >= until) {
               CUT.remove(mob.getUUID());
            } else {
               event.setNewAboutToBeSetTarget(null);
            }
         }
      }
   }
}
