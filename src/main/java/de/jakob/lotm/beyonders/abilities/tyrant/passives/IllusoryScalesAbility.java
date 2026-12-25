package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.util.BeyonderData;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class IllusoryScalesAbility extends PassiveAbility {
   public static final String ID = "illusory_scales_ability";
   private static final ResourceLocation ARMOR_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "illusory_scales_armor");
   private static final ResourceLocation TOUGHNESS_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "illusory_scales_toughness");
   private static final String BOOST_ID = "Scale_Armor";
   private static final int RESISTANCE_BOOST = 15;
   private static final double DIAMOND_ARMOR = 20.0;
   private static final double DIAMOND_TOUGHNESS = 8.0;
   private static IllusoryScalesAbility instance;

   public IllusoryScalesAbility(String id) {
      super(id);
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 9));
   }

   public static boolean has(LivingEntity entity) {
      return instance != null && instance.shouldApplyTo(entity);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         AttributeInstance armor = entity.getAttribute(Attributes.ARMOR);
         if (armor != null) {
            int sequence = BeyonderData.getSequence(entity);
            double amount = sequence <= 5 ? 8.0 : 4.0;
            if (sequence <= 4) {
               if (entity.tickCount % 100 == 0) {
                  PhysicalEnhancementsAbility.addEnhancementBoost(entity, PhysicalEnhancementsAbility.EnhancementType.RESISTANCE, "Scale_Armor", 15);
               }

               topUp(entity, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID, 8.0);
               AttributeModifier own = armor.getModifier(ARMOR_ID);
               amount = Math.max(amount, 20.0 - (armor.getValue() - (own == null ? 0.0 : own.amount())));
            } else {
               removeScaleArmor(entity);
            }

            AttributeModifier existing = armor.getModifier(ARMOR_ID);
            if (existing == null || existing.amount() != amount) {
               armor.removeModifier(ARMOR_ID);
               armor.addTransientModifier(new AttributeModifier(ARMOR_ID, amount, Operation.ADD_VALUE));
            }
         }
      }
   }

   @Override
   public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
      removeArmor(entity);
   }

   private static void removeArmor(LivingEntity entity) {
      AttributeInstance armor = entity.getAttribute(Attributes.ARMOR);
      if (armor != null) {
         armor.removeModifier(ARMOR_ID);
      }

      removeScaleArmor(entity);
   }

   private static void removeScaleArmor(LivingEntity entity) {
      AttributeInstance toughness = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
      if (toughness != null && toughness.getModifier(TOUGHNESS_ID) != null) {
         toughness.removeModifier(TOUGHNESS_ID);
         PhysicalEnhancementsAbility.removeEnhancementBoost(entity, "Scale_Armor");
      }
   }

   private static void topUp(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id, double target) {
      AttributeInstance instance = entity.getAttribute(attribute);
      if (instance != null) {
         AttributeModifier existing = instance.getModifier(id);
         double amount = Math.max(0.01, target - (instance.getValue() - (existing == null ? 0.0 : existing.amount())));
         if (existing == null || existing.amount() != amount) {
            instance.removeModifier(id);
            instance.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_VALUE));
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      Player player = event.getEntity();
      if (!player.level().isClientSide() && player.tickCount % 20 == 0 && !has(player)) {
         removeArmor(player);
      }
   }
}
