package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.MultiplierModifierComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ChaosSea {
   public static final int GRANT_TICKS = 3600;
   public static final int AUTHORITY_COOLDOWN = 72000;
   private static final long AFTERMATH_MILLIS = 7200000L;
   private static final float CORRUPTION = 10.0F;
   private static final double WEAKNESS = -0.8;
   private static final float MODIFIER = 0.1F;
   private static final String WEAK_FROM = "lotm_chaos_sea_weak_from";
   private static final String WEAK_UNTIL = "lotm_chaos_sea_weak_until";
   private static final String MODIFIER_ID = "chaos_sea";
   private static final List<Holder<Attribute>> STATS = List.of(
      Attributes.ATTACK_DAMAGE,
      Attributes.ATTACK_SPEED,
      Attributes.ARMOR,
      Attributes.ARMOR_TOUGHNESS,
      Attributes.MOVEMENT_SPEED,
      Attributes.MAX_HEALTH,
      Attributes.KNOCKBACK_RESISTANCE
   );

   private ChaosSea() {
   }

   public static List<String> pathways() {
      List<String> pathways = new ArrayList<>();
      pathways.add("tyrant");
      PathwayInfos info = BeyonderData.pathwayInfos.get("tyrant");
      if (info != null) {
         pathways.addAll(Arrays.asList(info.neighboringPathways()));
      }

      return pathways;
   }

   public static List<String> abilities(LivingEntity entity) {
      Set<String> ids = new LinkedHashSet<>();
      String own = BeyonderData.getPathway(entity);

      for (String pathway : pathways()) {
         if (!pathway.equals(own)) {
            for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequenceOrderedBySequence(pathway, 0)) {
               ids.add(ability.getId());
            }
         }
      }

      return new ArrayList<>(ids);
   }

   public static void corrupt(LivingEntity entity) {
      CorruptionComponent corruption = CorruptionManager.get(entity);

      for (String pathway : pathways()) {
         corruption.addTemporary(pathway, 10.0F);
      }

      if (corruption.isMeterFull()) {
         CorruptionManager.awardPermanentTier(entity);
      } else {
         CorruptionManager.sync(entity);
      }
   }

   public static void plunge(LivingEntity entity) {
      WrathGrant.grantAll(entity, abilities(entity), 3600);
      long now = System.currentTimeMillis();
      long from = now + 180000L;
      WrathGrant.blockRage(entity, 7380000L);
      entity.getPersistentData().putLong("lotm_chaos_sea_weak_from", from);
      entity.getPersistentData().putLong("lotm_chaos_sea_weak_until", from + 7200000L);
   }

   public static boolean exhausted(LivingEntity entity) {
      return entity.getPersistentData().getLong("lotm_chaos_sea_weak_until") > System.currentTimeMillis();
   }

   private static ResourceLocation statId(Holder<Attribute> attribute) {
      return ResourceLocation.fromNamespaceAndPath("lotmcraft", "chaos_sea_" + attribute.unwrapKey().map(key -> key.location().getPath()).orElse("stat"));
   }

   private static void weaken(LivingEntity entity) {
      for (Holder<Attribute> stat : STATS) {
         AttributeInstance instance = entity.getAttribute(stat);
         if (instance != null && !instance.hasModifier(statId(stat))) {
            instance.addTransientModifier(new AttributeModifier(statId(stat), -0.8, Operation.ADD_MULTIPLIED_TOTAL));
         }
      }

      if (entity.getHealth() > entity.getMaxHealth()) {
         entity.setHealth(entity.getMaxHealth());
      }

      MultiplierModifierComponent component = (MultiplierModifierComponent)entity.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT);
      if (!component.modifiers.containsKey("chaos_sea")) {
         BeyonderData.addModifier(entity, "chaos_sea", 0.1F);
      }
   }

   private static void recover(LivingEntity entity) {
      for (Holder<Attribute> stat : STATS) {
         AttributeInstance instance = entity.getAttribute(stat);
         if (instance != null) {
            instance.removeModifier(statId(stat));
         }
      }

      MultiplierModifierComponent component = (MultiplierModifierComponent)entity.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT);

      while (component.modifiers.containsKey("chaos_sea")) {
         BeyonderData.removeModifier(entity, "chaos_sea");
      }
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide || entity.tickCount % 20 != 0) {
         return;
      }
      if (!entity.getPersistentData().contains("lotm_chaos_sea_weak_until")) {
         return;
      }
      long now = System.currentTimeMillis();
      long until = entity.getPersistentData().getLong("lotm_chaos_sea_weak_until");
      if (now >= until) {
         entity.getPersistentData().remove("lotm_chaos_sea_weak_from");
         entity.getPersistentData().remove("lotm_chaos_sea_weak_until");
         recover(entity);
         entity.sendSystemMessage(Component.translatable("ability.lotmcraft.water_authority.chaos_sea_recovered"));
         return;
      }
      if (now >= entity.getPersistentData().getLong("lotm_chaos_sea_weak_from")) {
         weaken(entity);
      }
   }
}
