package de.jakob.lotm.util;

import de.jakob.lotm.beyonders.abilities.common.RegenerationControlAbility;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.beyonders.permanentWounds.BodyPartDamageHandler;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.WoundTickHandler;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class BeyonderRegeneration {
   private static final Map<UUID, Long> HEAL_TICK = new ConcurrentHashMap<>();
   private static final int TICK_INTERVAL = 5;
   private static final float CHEAP_FACTOR = 0.25F;
   private static final float SPEED_PER_SEQUENCE = 0.25F;
   private static final float VITAL_MIN_SPIRITUALITY = 0.1F;
   private static final int PASSIVE_BONUS = 2;
   private static boolean registered;

   private BeyonderRegeneration() {
   }

   @SubscribeEvent
   public static void onServerAboutToStart(ServerAboutToStartEvent event) {
      if (!registered) {
         registered = true;
         BodyPartDamageHandler.VITAL_PROTECTIONS
            .add((entity, part) -> (part == WoundData.BodyPart.HEAD || part == WoundData.BodyPart.TORSO) && survivesVitals(entity));
         WoundTickHandler.REGENERATION_SOURCES.add(BeyonderRegeneration::regrowth);
      }
   }

   private static int strength(LivingEntity entity) {
      return 4 - Math.max(0, Math.min(4, BeyonderData.getSequence(entity)));
   }

   public static void heal(LivingEntity entity, int level) {
      if (level > 0 && !RegenerationControlAbility.suppressed(entity) && !HealingBlock.blocked(entity)) {
         float missing = entity.getMaxHealth() - entity.getHealth();
         if (!(missing <= 0.0F) && !entity.isDeadOrDying()) {
            int strength = strength(entity);
            int interval = Math.max(1, 50 >> Math.min(level - 1, 6));
            float amount = Math.min(missing, 5.0F / interval * (1.0F + 0.25F * strength));
            if (entity instanceof Player player && !player.hasInfiniteMaterials()) {
               float cost = BeyonderData.getMaxSpirituality(player) * 0.005F * amount;
               if (pathwayAt(player, "moon", 7) || pathwayAt(player, "mother", 8)) {
                  cost *= 0.25F;
               }

               if (BeyonderData.getSpirituality(player) < cost * BeyonderData.getSpiritualityCostMultiplier()) {
                  return;
               }

               BeyonderData.reduceSpirituality(player, cost);
            }

            HEAL_TICK.put(entity.getUUID(), entity.level().getGameTime());
            entity.heal(amount);
         }
      }
   }

   public static void allowHeal(LivingEntity entity) {
      HEAL_TICK.put(entity.getUUID(), entity.level().getGameTime());
   }

   public static boolean isRegenHeal(LivingEntity entity) {
      Long tick = HEAL_TICK.get(entity.getUUID());
      return tick != null && tick == entity.level().getGameTime();
   }

   public static void clear(LivingEntity entity) {
      HEAL_TICK.remove(entity.getUUID());
   }

   private static boolean pathwayAt(LivingEntity entity, String pathway, int sequence) {
      return BeyonderData.isBeyonder(entity) && pathway.equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= sequence;
   }

   private static boolean survivesVitals(LivingEntity entity) {
      if (!pathwayAt(entity, "mother", 4) && !pathwayAt(entity, "hanged_man", 6)) {
         return false;
      } else if (!RegenerationControlAbility.suppressed(entity) && !HealingBlock.blocked(entity)) {
         return entity instanceof Player player && !player.hasInfiniteMaterials()
            ? BeyonderData.getSpirituality(player) >= BeyonderData.getMaxSpirituality(player) * 0.1F
            : true;
      } else {
         return false;
      }
   }

   private static int regrowth(ServerPlayer player) {
      if (BeyonderData.getSequence(player) <= 4 && !RegenerationControlAbility.suppressed(player) && !HealingBlock.blocked(player)) {
         int level = PhysicalEnhancementsAbility.regenerationLevel(player);
         if (pathwayAt(player, "mother", 4) || pathwayAt(player, "hanged_man", 3)) {
            level += 2;
         }

         if (level <= 0) {
            return 0;
         } else {
            int strength = strength(player);
            level += strength / 2;
            if (!player.hasInfiniteMaterials()) {
               float cost = BeyonderData.getMaxSpirituality(player) * 0.005F * level;
               if (pathwayAt(player, "moon", 7) || pathwayAt(player, "mother", 8)) {
                  cost *= 0.25F;
               }

               if (BeyonderData.getSpirituality(player) < cost * BeyonderData.getSpiritualityCostMultiplier()) {
                  return 0;
               }

               BeyonderData.reduceSpirituality(player, cost);
            }

            return level;
         }
      } else {
         return 0;
      }
   }
}
