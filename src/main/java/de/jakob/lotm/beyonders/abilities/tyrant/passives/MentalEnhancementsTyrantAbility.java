package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.level.Level;

public class MentalEnhancementsTyrantAbility extends PassiveAbility {
   public static final String ID = "mental_enhancements_tyrant_ability";
   private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "mental_enhancements_tyrant");
   private static final double SPEED = 0.05;
   private static final float SANITY = 0.952381F;
   private static final float STRONG_SANITY = 0.8F;
   private static MentalEnhancementsTyrantAbility instance;

   public MentalEnhancementsTyrantAbility(String id) {
      super(id);
      instance = this;
   }

   public static boolean has(LivingEntity entity) {
      return instance != null && entity != null && instance.shouldApplyTo(entity);
   }

   public static float sanityDrain(LivingEntity entity) {
      if (!has(entity)) {
         return 1.0F;
      } else {
         return BeyonderData.getSequence(entity) <= 3 ? 0.8F : 0.952381F;
      }
   }

   public static boolean resistsDementia(LivingEntity entity) {
      return has(entity);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 7));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
         if (speed != null) {
            AttributeModifier existing = speed.getModifier(SPEED_ID);
            if (existing == null || existing.amount() != 0.05) {
               speed.removeModifier(SPEED_ID);
               speed.addTransientModifier(new AttributeModifier(SPEED_ID, 0.05, Operation.ADD_MULTIPLIED_BASE));
            }
         }
      }
   }

   @Override
   public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
      AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
      if (speed != null) {
         speed.removeModifier(SPEED_ID);
      }
   }
}
