package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.attachments.DisabledFlightComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFields;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class MoonlightTransformationAbility extends ToggleAbility {
   private static final float SPEED = 0.12F;

   public MoonlightTransformationAbility(String id) {
      super(id);
      this.clientTicks = false;
      this.moonSealable = true;
      this.canBeShared = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 5));
   }

   @Override
   protected float getSpiritualityCost() {
      return 8.0F;
   }

   private static boolean veiled(LivingEntity entity) {
      if (!MoonUtil.isMoon(entity, 1)) {
         return false;
      } else {
         Level level = entity.level();
         if (MoonUtil.isNight(level) && !MoonFields.daylightAt(level, entity.position())) {
            return true;
         } else {
            MoonFields.Type type = MoonFields.typeAt(level, entity.position());
            if (type == MoonFields.Type.FULL_MOON) {
               return true;
            } else {
               for (MoonFields.Field f : MoonFields.all()) {
                  if (f.owner.equals(entity.getUUID()) && (f.type == MoonFields.Type.SILVER_MOON || f.type == MoonFields.Type.BLOOD_MOON)) {
                     return true;
                  }
               }

               return false;
            }
         }
      }
   }

   private static TransformationComponent.TransformationType form(LivingEntity entity) {
      return veiled(entity) ? TransformationComponent.TransformationType.MOONLIGHT_VEILED : TransformationComponent.TransformationType.MOONLIGHT;
   }

   private static boolean isMoonlight(TransformationComponent c) {
      return c.isTransformed()
         && (
            c.getTransformationIndex() == TransformationComponent.TransformationType.MOONLIGHT.getIndex()
               || c.getTransformationIndex() == TransformationComponent.TransformationType.MOONLIGHT_VEILED.getIndex()
         );
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         if (((DisabledFlightComponent)entity.getData(ModAttachments.FLIGHT_DISABLE_COMPONENT)).getCooldownTicks() <= 0
            && MoonUtil.moonlightSpellsAllowed(entity)) {
            TransformationComponent c = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
            c.setTransformedAndSync(true, entity);
            c.setTransformationIndexAndSync(form(entity), entity);
            if (!veiled(entity)) {
               MoonFx.send((ServerLevel)level, MoonFx.Kind.FLASH, entity.position().add(0.0, 1.0, 0.0), 1.4F, 15214142, 14);
            }

            level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.4F);
         } else {
            if (!MoonUtil.moonlightSpellsAllowed(entity)) {
               MoonUtil.msg(entity, -6090721, "lotm.moon.moonlight.need_night");
            }

            this.cancel((ServerLevel)level, entity);
         }
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         TransformationComponent c = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
         if (((DisabledFlightComponent)entity.getData(ModAttachments.FLIGHT_DISABLE_COMPONENT)).getCooldownTicks() <= 0
            && isMoonlight(c)
            && MoonUtil.moonlightSpellsAllowed(entity)) {
            TransformationComponent.TransformationType want = form(entity);
            if (c.getTransformationIndex() != want.getIndex()) {
               c.setTransformationIndexAndSync(want, entity);
            }

            if (entity instanceof Player player) {
               player.getAbilities().mayfly = true;
               player.getAbilities().flying = true;
               player.getAbilities().setFlyingSpeed(0.12F * (BeyonderData.getSequence(entity) <= 2 ? 1.2F : 1.0F));
               player.onUpdateAbilities();
            }
         } else {
            this.cancel((ServerLevel)level, entity);
         }
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         if (entity instanceof Player player) {
            if (!player.isCreative() && !player.isSpectator()) {
               player.getAbilities().mayfly = false;
               player.getAbilities().flying = false;
            }

            player.getAbilities().setFlyingSpeed(0.05F);
            player.onUpdateAbilities();
         }

         TransformationComponent c = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
         if (isMoonlight(c)) {
            c.setTransformedAndSync(false, entity);
         }

         ServerScheduler.scheduleForDuration(0, 1, 50, entity::resetFallDistance);
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return false;
   }
}
