package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import de.jakob.lotm.events.custom.TargetEntityEvent;
import de.jakob.lotm.events.custom.TargetNonLivingEntityEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber
public class RedefineTargetAbility extends PassiveAbility {
   public static final String ID = "redefine_target_ability";
   private static final double REDIRECT_CHANCE = 0.4;
   private static final double LONELY_CHANCE = 0.3;
   private static final double PLAYER_SHARE = 0.3;
   private static final double AOE_SKIP_CHANCE = 0.69;
   private static final double NEARBY_RADIUS = 32.0;
   private static final Random RANDOM = new Random();

   public RedefineTargetAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 1);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   @SubscribeEvent
   public static void onTarget(TargetEntityEvent event) {
      LivingEntity redirected = redirect(event.getTargetEntity(), event.getSourceEntity());
      if (redirected != null) {
         event.setTargetEntity(redirected);
      }
   }

   @SubscribeEvent
   public static void onTargetNonLiving(TargetNonLivingEntityEvent event) {
      if (event.getTargetEntity() instanceof LivingEntity emperor) {
         LivingEntity redirected = redirect(emperor, event.getSourceEntity());
         if (redirected != null) {
            event.setTargetEntity(redirected);
         }
      }
   }

   public static boolean skipsAoe(LivingEntity player, LivingEntity entity) {
      if (entity == null || player == entity) {
         return false;
      } else if (!(entity instanceof Player) && !BeyonderData.isBeyonder(entity)) {
         return false;
      } else if (RANDOM.nextDouble() >= 0.69) {
         return false;
      } else {
         return !ErrorUtil.hasPassive(entity, "redefine_target_ability") ? false : player == null || !AllyUtil.areAllies(player, entity);
      }
   }

   private static LivingEntity redirect(LivingEntity emperor, LivingEntity source) {
      if (emperor == null || emperor.level().isClientSide()) {
         return null;
      } else if (source == null || source == emperor) {
         return null;
      } else if (!ErrorUtil.hasPassive(emperor, "redefine_target_ability")) {
         return null;
      } else if (emperor.level() instanceof ServerLevel level) {
         if (AllyUtil.areAllies(source, emperor)) {
            return null;
         } else {
            LivingEntity other = otherPlayer(level, emperor, source);
            if (RANDOM.nextDouble() >= (other == null ? 0.3 : 0.4)) {
               return null;
            } else if (RANDOM.nextDouble() < 0.3) {
               return source;
            } else {
               return other != null ? other : source;
            }
         }
      } else {
         return null;
      }
   }

   private static LivingEntity otherPlayer(ServerLevel level, LivingEntity emperor, LivingEntity source) {
      List<LivingEntity> candidates = new ArrayList<>();

      for (LivingEntity other : AbilityUtil.getNearbyEntities(emperor, level, emperor.position(), 32.0)) {
         if (other instanceof ServerPlayer && other != emperor && other != source) {
            candidates.add(other);
         }
      }

      return candidates.isEmpty() ? null : candidates.get(RANDOM.nextInt(candidates.size()));
   }
}
