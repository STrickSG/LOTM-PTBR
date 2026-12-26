package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.attachments.DisabledFlightComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class WingsOfDarknessAbility extends ToggleAbility {
   public WingsOfDarknessAbility(String id) {
      super(id);
      this.clientTicks = false;
      this.canBeShared = false;
      this.moonSealable = true;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 2.0F;
   }

   private static TransformationComponent form(LivingEntity entity) {
      return (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         if (((DisabledFlightComponent)entity.getData(ModAttachments.FLIGHT_DISABLE_COMPONENT)).getCooldownTicks() > 0) {
            this.cancel((ServerLevel)level, entity);
         } else {
            TransformationComponent form = form(entity);
            form.setTransformedAndSync(true, entity);
            form.setTransformationIndexAndSync(TransformationComponent.TransformationType.MOON_WINGS, entity);
            level.playSound(null, entity.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.0F, 0.6F);
         }
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         TransformationComponent form = form(entity);
         if (((DisabledFlightComponent)entity.getData(ModAttachments.FLIGHT_DISABLE_COMPONENT)).getCooldownTicks() <= 0
            && form.isTransformed()
            && form.getTransformationIndex() == TransformationComponent.TransformationType.MOON_WINGS.getIndex()) {
            entity.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 15, 0, false, false, true));
            entity.addEffect(new MobEffectInstance(MobEffects.JUMP, 15, 2, false, false, true));
            if (!entity.onGround() && entity.tickCount % 20 < 5) {
               level.playSound(null, entity.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.35F, 0.9F);
            }
         } else {
            this.cancel((ServerLevel)level, entity);
         }
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         TransformationComponent form = form(entity);
         if (form.isTransformed() && form.getTransformationIndex() == TransformationComponent.TransformationType.MOON_WINGS.getIndex()) {
            form.setTransformedAndSync(false, entity);
         }

         entity.removeEffect(MobEffects.JUMP);
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return false;
   }
}
