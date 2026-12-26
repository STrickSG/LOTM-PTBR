package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class WrathPassiveAbility extends PassiveAbility {
   private static final int EFFECT_TICKS = 30;
   private static WrathPassiveAbility instance;

   public WrathPassiveAbility(String id) {
      super(id);
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 8));
   }

   public static boolean active(LivingEntity entity) {
      return instance != null && entity != null && instance.shouldApplyTo(entity) && RageHandler.hasRage(entity) && RageHandler.reachedThresholds(entity) >= 1;
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide && active(entity)) {
         entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30, 0, false, false, true));
         entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false, true));
         entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, false, false, true));
      }
   }
}
