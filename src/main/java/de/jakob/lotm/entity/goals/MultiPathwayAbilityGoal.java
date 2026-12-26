package de.jakob.lotm.entity.goals;

import com.mojang.logging.LogUtils;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class MultiPathwayAbilityGoal extends Goal {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final Mob entity;
   private final Map<String, Integer> pathways;
   private final float castSpeed;
   private final Random random = new Random();
   private final Set<String> broken = new HashSet<>();
   private List<Ability> abilities;
   private Ability lastUsed;
   private int castDelay;

   public MultiPathwayAbilityGoal(Mob entity, Map<String, Integer> pathways, float castSpeed) {
      this.entity = entity;
      this.pathways = pathways;
      this.castSpeed = castSpeed;
      this.setFlags(EnumSet.noneOf(Flag.class));
   }

   private List<Ability> abilities() {
      if (this.abilities == null) {
         List<Ability> list = new ArrayList<>();

         for (Entry<String, Integer> entry : this.pathways.entrySet()) {
            for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequence(entry.getKey(), entry.getValue())) {
               if (ability.canBeUsedByNPC && !list.contains(ability)) {
                  list.add(ability);
               }
            }
         }

         this.abilities = list;
      }

      return this.abilities;
   }

   public boolean canUse() {
      return NPCAI.hasTarget(this.entity);
   }

   public boolean canContinueToUse() {
      return NPCAI.hasTarget(this.entity);
   }

   public void start() {
      this.castDelay = 10 + this.random.nextInt(10);
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void tick() {
      if (this.castDelay > 0) {
         this.castDelay--;
      } else if (this.entity.level() instanceof ServerLevel level) {
         Ability var5 = this.cast(level);
         int sequence = Math.clamp((long)BeyonderData.getSequence(this.entity), 0, 9);
         int base = Math.round((12 + sequence * 3) / this.castSpeed);
         this.castDelay = var5 == null ? 4 + this.random.nextInt(6) : base + this.random.nextInt(base / 2 + 1);
      }
   }

   private Ability cast(ServerLevel level) {
      LivingEntity target = NPCAI.target(this.entity);
      boolean canSee = target != null && this.entity.hasLineOfSight(target);
      AbilityCooldownComponent cooldowns = (AbilityCooldownComponent)this.entity.getData(ModAttachments.COOLDOWN_COMPONENT);
      double distance = NPCAI.distance(this.entity);
      List<Ability> candidates = new ArrayList<>();
      List<Double> weights = new ArrayList<>();
      double total = 0.0;

      for (Ability ability : this.abilities()) {
         if (this.broken.contains(ability.getId())) {
            continue;
         }
         if (cooldowns.isOnCooldown(ability.getId())) {
            continue;
         }
         if (ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(this.entity) && !toggle.shouldNPCStop(this.entity)) {
            continue;
         }
         if (target != null && ability.hasOptimalDistance && !canSee) {
            continue;
         }

         boolean wanted;
         try {
            wanted = ability.shouldUseAbility(this.entity);
         } catch (RuntimeException e) {
            wanted = false;
         }
         if (!wanted) {
            continue;
         }

         double weight = Math.max(0.05, (double)ability.getNPCPriority(this.entity));
         int tier = Math.clamp((long)ability.lowestSequenceUsable(), 0, 9);
         weight *= 1.0 + (9 - tier) * 0.15;
         if (ability.hasOptimalDistance && distance != Double.MAX_VALUE) {
            double tolerance = Math.max(3.0, ability.optimalDistance * 0.5);
            double offset = Math.abs(distance - ability.optimalDistance) / tolerance;
            weight *= Math.max(0.15, 1.0 / (1.0 + offset * offset));
         }

         if (ability == this.lastUsed) {
            weight *= 0.3;
         }

         candidates.add(ability);
         weights.add(weight);
         total += weight;
      }

      if (candidates.isEmpty()) {
         return null;
      } else {
         double roll = this.random.nextDouble() * total;
         Ability selected = candidates.getLast();

         for (int i = 0; i < candidates.size(); i++) {
            roll -= weights.get(i);
            if (roll <= 0.0) {
               selected = candidates.get(i);
               break;
            }
         }

         if (target != null) {
            this.aimAt(target);
         }

         try {
            selected.useAbility(level, this.entity, false, false, false, false);
         } catch (RuntimeException e) {
            this.broken.add(selected.getId());
            LOGGER.warn("Boss {} could not use {}: {}", new Object[]{this.entity.getName().getString(), selected.getId(), e.toString()});
            return null;
         }

         this.lastUsed = selected;
         return selected;
      }
   }

   private void aimAt(LivingEntity target) {
      Vec3 delta = target.getEyePosition().subtract(0.0, target.getEyeHeight() * 0.4, 0.0).subtract(this.entity.getEyePosition());
      double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
      float yaw = (float)(Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
      float pitch = (float)(-Math.toDegrees(Math.atan2(delta.y, horizontal)));
      this.entity.setYRot(yaw);
      this.entity.setXRot(pitch);
      this.entity.yRotO = yaw;
      this.entity.xRotO = pitch;
      this.entity.setYHeadRot(yaw);
      this.entity.yBodyRot = yaw;
   }
}
