package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantWater;
import de.jakob.lotm.util.BeyonderData;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class AquaticAffinityAbility extends PassiveAbility {
   private static final String COOLDOWN = "lotm_aquatic_affinity_breath";
   private static final int BREATH_TICKS = 1200;
   private static final int LONG_BREATH_TICKS = 6000;
   private static final int BREATH_COOLDOWN = 12000;
   private static final float DODGE_CHANCE = 0.2F;
   private static AquaticAffinityAbility instance;

   public AquaticAffinityAbility(String id) {
      super(id);
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 9));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         int sequence = BeyonderData.getSequence(entity);
         int amplifier = sequence <= 2 ? 4 : (sequence <= 3 ? 3 : (sequence <= 5 ? 2 : (sequence <= 7 ? 1 : 0)));
         entity.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 300, amplifier, false, false, false));
         if (sequence <= 5) {
            entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 300, 0, false, false, false));
         }
      }
   }

   public static void onSuffocate(LivingEntity entity) {
      if (instance == null || entity.level().isClientSide || !instance.shouldApplyTo(entity)) return;
      if (BeyonderData.getSequence(entity) > 7 || entity.hasEffect(MobEffects.WATER_BREATHING)) return;
      long now = entity.level().getGameTime();
      if (now < entity.getPersistentData().getLong("lotm_aquatic_affinity_breath")) return;
      entity.getPersistentData().putLong("lotm_aquatic_affinity_breath", now + 12000L);
      entity.setAirSupply(entity.getMaxAirSupply());
      int ticks = BeyonderData.getSequence(entity) <= 6 ? 6000 : 1200;
      entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, ticks, 0, false, true, true));
   }

   @SubscribeEvent
   public static void onProjectileDamage(LivingIncomingDamageEvent event) {
      LivingEntity entity = event.getEntity();
      if (!(event.getSource().getDirectEntity() instanceof Projectile projectile) || !(entity.level() instanceof ServerLevel level)) return;
      if (instance == null || !instance.shouldApplyTo(entity) || BeyonderData.getSequence(entity) > 5 || !TyrantWater.inWater(entity)) return;
      if (entity.getRandom().nextFloat() >= 0.2F) return;
      event.setCanceled(true);
      level.sendParticles(ParticleTypes.BUBBLE_POP, entity.getX(), entity.getY() + entity.getBbHeight() / 2.0F, entity.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
      level.playSound(null, entity.blockPosition(), SoundEvents.DOLPHIN_SWIM, entity.getSoundSource(), 1.0F, 1.2F);
      projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-0.1));
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      if (event.getSource().is(DamageTypes.DROWN)) {
         onSuffocate(event.getEntity());
         if (event.getEntity().hasEffect(MobEffects.WATER_BREATHING) && instance != null && instance.shouldApplyTo(event.getEntity())) {
            event.setCanceled(true);
         }
      }
   }
}
