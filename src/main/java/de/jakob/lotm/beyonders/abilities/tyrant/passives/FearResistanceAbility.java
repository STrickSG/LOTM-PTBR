package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class FearResistanceAbility extends PassiveAbility {
   public static final float RESISTANCE = 0.5F;
   private static FearResistanceAbility instance;

   public FearResistanceAbility(String id) {
      super(id);
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 9));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   public static boolean has(LivingEntity entity) {
      return instance != null && entity != null && instance.shouldApplyTo(entity);
   }

   public static float factor(LivingEntity entity) {
      return has(entity) ? 0.5F : 1.0F;
   }

   public static int duration(LivingEntity entity, int ticks) {
      return has(entity) ? Math.max(1, Math.round(ticks * 0.5F)) : ticks;
   }

   public static int amplifier(LivingEntity entity, int amplifier) {
      return has(entity) ? Math.max(0, Math.round((amplifier + 1) * 0.5F) - 1) : amplifier;
   }

   public static double modifier(LivingEntity entity, double value) {
      return has(entity) ? 1.0 - (1.0 - value) * 0.5 : value;
   }

   public static boolean resists(LivingEntity entity) {
      return has(entity) && entity.getRandom().nextFloat() < 0.5F;
   }

   public static MobEffectInstance weaken(LivingEntity entity, MobEffectInstance effect) {
      if (!has(entity) || effect.isInfiniteDuration()) {
         return effect;
      }
      return new MobEffectInstance(
         effect.getEffect(),
         duration(entity, effect.getDuration()),
         amplifier(entity, effect.getAmplifier()),
         effect.isAmbient(),
         effect.isVisible(),
         effect.showIcon()
      );
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      if (event.getEntity().level().isClientSide || !event.getSource().is(ModDamageTypes.HORROR)) {
         return;
      }
      if (has(event.getEntity())) {
         event.setAmount(event.getAmount() * 0.5F);
      }
   }
}
