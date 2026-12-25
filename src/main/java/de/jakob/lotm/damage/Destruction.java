package de.jakob.lotm.damage;

import de.jakob.lotm.util.AuthorityResistanceManager;
import de.jakob.lotm.util.BeyonderData;
import java.util.function.BooleanSupplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class Destruction {
   private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

   private Destruction() {
   }

   public static boolean run(BooleanSupplier call) {
      boolean previous = ACTIVE.get();
      ACTIVE.set(true);

      boolean var2;
      try {
         var2 = call.getAsBoolean();
      } finally {
         ACTIVE.set(previous);
      }

      return var2;
   }

   public static DamageSource pick(Level level, LivingEntity target, DamageSource original) {
      if (!BeyonderData.isBeyonder(target)) {
         return original;
      } else {
         DamageSource destruction = original.getEntity() != null
            ? ModDamageTypes.source(level, ModDamageTypes.DESTRUCTION, original.getEntity())
            : ModDamageTypes.source(level, ModDamageTypes.DESTRUCTION);
         String pathway = BeyonderData.getPathway(target);
         int sequence = BeyonderData.getSequence(target);
         float own = AuthorityResistanceManager.getResistance(target, original, pathway, sequence);
         float weakest = AuthorityResistanceManager.getResistance(target, destruction, pathway, sequence);
         return weakest > own ? destruction : original;
      }
   }

   public static DamageSource source(Level level, ResourceKey<DamageType> type, Entity attacker, LivingEntity target) {
      return pick(level, target, ModDamageTypes.source(level, type, attacker));
   }

   public static DamageSource active(Level level, LivingEntity target, DamageSource original) {
      return ACTIVE.get() ? pick(level, target, original) : original;
   }
}
