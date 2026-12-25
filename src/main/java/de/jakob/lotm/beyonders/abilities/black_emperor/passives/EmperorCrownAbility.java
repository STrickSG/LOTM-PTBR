package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber
public class EmperorCrownAbility extends PassiveAbility {
   public static final String ID = "emperor_crown_ability";
   private static final String CROWNED = "EMPEROR_CROWN_CROWNED";
   private static final String CROWNED_UNTIL = "EMPEROR_CROWN_UNTIL";
   private static final ResourceLocation ARMOR_ID = id("emperor_crown_armor");
   private static final ResourceLocation TOUGHNESS_ID = id("emperor_crown_toughness");
   private static final ResourceLocation KNOCKBACK_ID = id("emperor_crown_knockback");
   private static final double ARMOR = 3.0;
   private static final double TOUGHNESS = 3.0;
   private static final double KNOCKBACK_RESISTANCE = 0.1;
   private static final float PROTECTION_FACTOR = 0.93F;
   private static final float CROWN_SANITY_DRAIN = 0.006F;
   private static final float CROWN_PROTECTION_FACTOR = 0.88F;

   public EmperorCrownAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("lotmcraft", path);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 1);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (entity instanceof ServerPlayer player) {
         if (!player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            strip(player);
         } else {
            apply(player);
            if (AuthoritySupport.atCrown(player)) {
               ((SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT.get())).increaseSanityAndSync(-0.006F, player);
            }

            if (player.isUnderWater()) {
               player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, false));
            }
         }
      }
   }

   @Override
   public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
      if (entity instanceof ServerPlayer player) {
         strip(player);
      }
   }

   private static void apply(ServerPlayer player) {
      add(player, Attributes.ARMOR, ARMOR_ID, 3.0);
      add(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID, 3.0);
      add(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, 0.1);
      player.getPersistentData().remove("EMPEROR_CROWN_CROWNED");
      player.getPersistentData().putLong("EMPEROR_CROWN_UNTIL", player.level().getGameTime() + 20L);
   }

   private static void strip(ServerPlayer player) {
      remove(player, Attributes.ARMOR, ARMOR_ID);
      remove(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID);
      remove(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID);
      player.getPersistentData().remove("EMPEROR_CROWN_CROWNED");
      player.getPersistentData().remove("EMPEROR_CROWN_UNTIL");
   }

   private static boolean crowned(LivingEntity entity) {
      return entity.getPersistentData().getLong("EMPEROR_CROWN_UNTIL") > entity.level().getGameTime();
   }

   private static void add(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation modifier, double amount) {
      AttributeInstance instance = entity.getAttribute(attribute);
      if (instance != null && instance.getModifier(modifier) == null) {
         instance.addTransientModifier(new AttributeModifier(modifier, amount, Operation.ADD_VALUE));
      }
   }

   private static void remove(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation modifier) {
      AttributeInstance instance = entity.getAttribute(attribute);
      if (instance != null) {
         instance.removeModifier(modifier);
      }
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level().isClientSide()) {
         return;
      }
      if (crowned(entity)) {
         boolean crown = AuthoritySupport.atCrown(entity);
         event.setAmount(event.getAmount() * (crown ? 0.88F : 0.93F));
         if (crown && entity.invulnerableTime <= 10 && entity.level() instanceof ServerLevel level) {
            FxHandler.playAtHead(level, "crown_guard", entity);
         }
         return;
      }
      if (entity instanceof ServerPlayer player
         && (player.getPersistentData().contains("EMPEROR_CROWN_UNTIL") || player.getPersistentData().contains("EMPEROR_CROWN_CROWNED"))) {
         strip(player);
      }
   }

   @SubscribeEvent
   public static void onFall(LivingFallEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level().isClientSide()) {
         return;
      }
      if (!crowned(entity)) {
         return;
      }
      if (AuthoritySupport.atCrown(entity)) {
         event.setDamageMultiplier(0.0F);
      }
   }
}
