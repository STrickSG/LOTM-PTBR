package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.ParticleUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.level.Level;

public class HandOfWindAbility extends ToggleAbility {
   public static final String ID = "hand_of_wind_ability";
   public static final double REACH = 4.0;
   private static final ResourceLocation REACH_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "hand_of_wind_reach");
   private static final List<Holder<Attribute>> ATTRIBUTES = List.of(Attributes.BLOCK_INTERACTION_RANGE, Attributes.ENTITY_INTERACTION_RANGE);
   private static HandOfWindAbility instance;

   public HandOfWindAbility(String id) {
      super(id);
      this.hasOptimalDistance = false;
      this.canBeUsedByNPC = false;
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 6));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1.0F;
   }

   public static boolean activeFor(LivingEntity entity) {
      return instance != null && entity != null && instance.isActiveForEntity(entity);
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         addReach(entity);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         addReach(entity);
         ParticleUtil.spawnParticles(serverLevel, ParticleTypes.CLOUD, entity.getEyePosition().add(entity.getLookAngle().scale(1.5)), 1, 0.2, 0.01);
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         for (Holder<Attribute> attribute : ATTRIBUTES) {
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance != null) {
               instance.removeModifier(REACH_ID);
            }
         }
      }
   }

   private static void addReach(LivingEntity entity) {
      for (Holder<Attribute> attribute : ATTRIBUTES) {
         AttributeInstance instance = entity.getAttribute(attribute);
         if (instance != null && !instance.hasModifier(REACH_ID)) {
            instance.addTransientModifier(new AttributeModifier(REACH_ID, 4.0, Operation.ADD_VALUE));
         }
      }
   }
}
