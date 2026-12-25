package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class IllusoryBatsAbility extends ToggleAbility {
   private static final float REDUCTION = 0.6F;

   public IllusoryBatsAbility(String id) {
      super(id);
      this.clientTicks = false;
      this.tickRate = 1;
      this.canBeShared = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1.5F;
   }

   private static boolean isSwarm(LivingEntity entity) {
      TransformationComponent c = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      return c.isTransformed() && c.getTransformationIndex() == TransformationComponent.TransformationType.BAT_SWARM.getIndex();
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         TransformationComponent c = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
         c.setTransformedAndSync(true, entity);
         c.setTransformationIndexAndSync(TransformationComponent.TransformationType.BAT_SWARM, entity);
         level.playSound(null, entity.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 1.5F, 0.7F);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         if (!isSwarm(entity)) {
            this.cancel((ServerLevel)level, entity);
         } else {
            Vec3 look = entity.getLookAngle();
            entity.setDeltaMovement(look.scale(0.5));
            entity.hurtMarked = true;
            entity.resetFallDistance();
            if (entity.tickCount % 12 == 0) {
               level.playSound(null, entity.blockPosition(), SoundEvents.BAT_AMBIENT, SoundSource.PLAYERS, 0.5F, 0.8F + entity.getRandom().nextFloat() * 0.3F);
            }
         }
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         if (isSwarm(entity)) {
            ((TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT)).setTransformedAndSync(false, entity);
         }

         entity.resetFallDistance();
         level.playSound(null, entity.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 1.0F, 1.2F);
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return false;
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      LivingEntity e = event.getEntity();
      if (!e.level().isClientSide && isSwarm(e)) {
         if (event.getSource().is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
         } else {
            event.setAmount(event.getAmount() * 0.39999998F);
         }
      }
   }
}
