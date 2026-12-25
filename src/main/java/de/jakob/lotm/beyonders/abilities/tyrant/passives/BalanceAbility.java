package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class BalanceAbility extends PassiveAbility {
   public static final float RESISTANCE = 0.5F;
   private static BalanceAbility instance;

   public BalanceAbility(String id) {
      super(id);
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 9));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level.isClientSide) {
         return;
      }
      if (entity.hasEffect(MobEffects.CONFUSION)) {
         entity.removeEffect(MobEffects.CONFUSION);
      }
   }

   public static boolean has(Entity entity) {
      return instance != null && entity instanceof LivingEntity living && instance.shouldApplyTo(living);
   }

   public static boolean immovable(Entity entity) {
      return has(entity) && BeyonderData.getSequence((LivingEntity)entity) <= 3;
   }

   public static float pullFactor(Entity entity) {
      if (immovable(entity)) {
         return 0.0F;
      } else {
         return has(entity) ? 0.5F : 1.0F;
      }
   }

   public static Vec3 pull(Entity entity, Vec3 motion) {
      return motion.scale(pullFactor(entity));
   }

   @SubscribeEvent
   public static void onKnockback(LivingKnockBackEvent event) {
      if (event.getEntity().level().isClientSide || !has(event.getEntity())) {
         return;
      }
      if (immovable(event.getEntity())) {
         event.setCanceled(true);
         return;
      }
      event.setStrength(event.getStrength() * 0.5F);
   }

   @SubscribeEvent
   public static void onEffectApplicable(Applicable event) {
      if (event.getEntity().level().isClientSide || event.getEffectInstance() == null) {
         return;
      }
      if (!event.getEffectInstance().is(MobEffects.CONFUSION) || !has(event.getEntity())) {
         return;
      }
      event.setResult(Result.DO_NOT_APPLY);
   }
}
