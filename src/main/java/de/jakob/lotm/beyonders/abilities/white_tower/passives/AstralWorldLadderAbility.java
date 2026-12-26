package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class AstralWorldLadderAbility extends PassiveAbility {
   public static final String ID = "astral_world_ladder_ability";
   public static final double RADIUS = 64.0;
   public static final float FACTOR = 0.5F;
   public static final Set<String> ALLEGIANCE = Set.of(
      "proxy_ability", "order_proxy_ability", "sacrifice_ability", "hanged_sacrifice_ability", "blessing_ability", "blessings_of_wind_ability"
   );

   public AstralWorldLadderAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 0));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   private static boolean interfered(LivingEntity entity) {
      if (entity.level() instanceof ServerLevel level) {
         for (ServerPlayer holder : level.players()) {
            if (holder != entity
               && !(holder.distanceToSqr(entity) > 4096.0)
               && !AllyUtil.areAllies(holder, entity)
               && WhiteTowerUtil.has(holder, "astral_world_ladder_ability")) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static float factor(LivingEntity entity, Ability ability) {
      return ALLEGIANCE.contains(ability.getId()) && interfered(entity) ? 0.5F : 1.0F;
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity == null || entity.level().isClientSide || !ALLEGIANCE.contains(event.getAbility().getId())) {
         return;
      }
      if ((!BeyonderData.isBeyonder(entity) || BeyonderData.getSequence(entity) >= 2) && interfered(entity)) {
         event.setCanceled(true);
         AbilityUtil.sendActionBar(
            entity,
            Component.translatable("ability.lotmcraft.astral_world_ladder.failed", event.getAbility().getName())
               .withStyle(ChatFormatting.GRAY)
         );
      }
   }
}
