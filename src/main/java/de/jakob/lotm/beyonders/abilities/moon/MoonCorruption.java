package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class MoonCorruption {
   private MoonCorruption() {
   }

   public static CorruptionTier tier(LivingEntity entity) {
      return CorruptionManager.get(entity).getTier("moon");
   }

   public static void addProgress(LivingEntity entity, float percent) {
      if (!(entity instanceof Player p && (p.isCreative() || p.isSpectator()))) {
         CorruptionComponent component = CorruptionManager.get(entity);
         component.addTemporary("moon", percent);
         if (component.isMeterFull()) {
            CorruptionManager.awardPermanentTier(entity);
         } else {
            CorruptionManager.sync(entity);
         }
      }
   }

   public static void minorOrProgress(LivingEntity entity, float progressIfPresent) {
      if (!(entity instanceof Player p && (p.isCreative() || p.isSpectator()))) {
         if (tier(entity) == CorruptionTier.NONE) {
            CorruptionManager.setPermanentTier(entity, "moon", CorruptionTier.MINOR);
         } else {
            addProgress(entity, progressIfPresent);
         }
      }
   }

   public static void atLeast(LivingEntity entity, CorruptionTier tier) {
      if (tier(entity).level() < tier.level()) {
         CorruptionManager.setPermanentTier(entity, "moon", tier);
      }
   }

   public static void set(LivingEntity entity, CorruptionTier tier) {
      CorruptionManager.setPermanentTier(entity, "moon", tier);
      CorruptionEffectRegistry.onTierChanged(entity, "moon", tier);
   }
}
