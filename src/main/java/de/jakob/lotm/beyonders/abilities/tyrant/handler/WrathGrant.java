package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityWheelComponent;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityWheelHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class WrathGrant {
   public static final int DURATION = 600;
   private static final long RAGE_BLOCK_MILLIS = 3600000L;
   private static final float COST_FACTOR = 1.5F;
   private static final float CORRUPTION = 25.0F;
   private static final float SANITY = 0.3F;
   private static final String END = "lotm_wrath_grant_end";
   private static final String RAGE_BLOCK = "lotm_wrath_rage_block";
   private static final Map<UUID, List<String>> ADDED = new ConcurrentHashMap<>();

   private WrathGrant() {
   }

   public static boolean canReceive(LivingEntity entity) {
      String pathway = BeyonderData.getPathway(entity, true);
      int sequence = BeyonderData.getSequence(entity, false, true);
      return BeyonderData.isBeyonder(entity) && sequence > 0 && !LOTMCraft.abilityHandler.getByPathwayAndSequenceExact(pathway, sequence - 1).isEmpty();
   }

   public static void grant(LivingEntity target) {
      String pathway = BeyonderData.getPathway(target, true);
      int sequence = BeyonderData.getSequence(target, false, true);
      List<String> ids = new ArrayList<>();

      for (Ability ability : LOTMCraft.abilityHandler.getByPathwayAndSequenceExactOrdered(pathway, sequence - 1)) {
         ids.add(ability.getId());
      }

      revoke(target);
      target.setData(ModAttachments.WRATH_GRANTED_ABILITIES, ids);
      target.getPersistentData().putLong("lotm_wrath_grant_end", target.level().getGameTime() + 600L);
      if (target instanceof ServerPlayer player) {
         List<String> added = new ArrayList<>();

         for (String id : ids) {
            if (!((AbilityWheelComponent)player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT)).getAbilities().contains(id)) {
               AbilityWheelHelper.addAbility(player, id);
               added.add(id);
            }
         }

         ADDED.put(player.getUUID(), added);
      }

      CorruptionComponent corruption = CorruptionManager.get(target);
      corruption.addTemporary(pathway, 25.0F);
      if (corruption.isMeterFull()) {
         CorruptionManager.awardPermanentTier(target);
      } else {
         CorruptionManager.sync(target);
      }

      ((SanityComponent)target.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(0.3F, target);
   }

   public static void grantAll(LivingEntity target, List<String> ids, int duration) {
      revoke(target);
      target.setData(ModAttachments.WRATH_GRANTED_ABILITIES, new ArrayList<>(ids));
      target.getPersistentData().putLong("lotm_wrath_grant_end", target.level().getGameTime() + duration);
   }

   public static void revoke(LivingEntity target) {
      if (target.hasData(ModAttachments.WRATH_GRANTED_ABILITIES) && !((List)target.getData(ModAttachments.WRATH_GRANTED_ABILITIES)).isEmpty()) {
         target.setData(ModAttachments.WRATH_GRANTED_ABILITIES, List.of());
      }

      target.getPersistentData().remove("lotm_wrath_grant_end");
      List<String> added = ADDED.remove(target.getUUID());
      if (added != null && target instanceof ServerPlayer player) {
         for (String id : added) {
            AbilityWheelHelper.removeAbility(player, id);
         }
      }
   }

   public static boolean grants(LivingEntity entity, String abilityId) {
      return entity.hasData(ModAttachments.WRATH_GRANTED_ABILITIES) && ((List)entity.getData(ModAttachments.WRATH_GRANTED_ABILITIES)).contains(abilityId);
   }

   public static float cost(LivingEntity entity, Ability ability, float cost) {
      if (!grants(entity, ability.getId())) {
         return cost;
      } else {
         Integer required = ability.getRequirements().get(BeyonderData.getPathway(entity, true));
         return required == null ? cost : ability.spiritualityCost(required) * 1.5F;
      }
   }

   public static boolean affordable(LivingEntity entity, Ability ability) {
      return grants(entity, ability.getId()) && !entity.hasInfiniteMaterials() ? BeyonderData.getSpirituality(entity) >= cost(entity, ability, 0.0F) : true;
   }

   public static void blockRage(LivingEntity entity) {
      blockRage(entity, 3600000L);
   }

   public static void blockRage(LivingEntity entity, long millis) {
      long until = System.currentTimeMillis() + millis;
      if (entity.getPersistentData().getLong("lotm_wrath_rage_block") < until) {
         entity.getPersistentData().putLong("lotm_wrath_rage_block", until);
      }
   }

   public static boolean rageBlocked(LivingEntity entity) {
      return entity.getPersistentData().getLong("lotm_wrath_rage_block") > System.currentTimeMillis();
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide || entity.tickCount % 10 != 0) return;
      if (!entity.getPersistentData().contains("lotm_wrath_grant_end")) {
         if (entity.hasData(ModAttachments.WRATH_GRANTED_ABILITIES) && !((List)entity.getData(ModAttachments.WRATH_GRANTED_ABILITIES)).isEmpty()) {
            revoke(entity);
         }
         return;
      }
      if (entity.level().getGameTime() >= entity.getPersistentData().getLong("lotm_wrath_grant_end")) {
         revoke(entity);
      }
   }
}
