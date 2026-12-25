package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.attachments.AbilityWheelComponent;
import de.jakob.lotm.attachments.EntityControllingComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SeaKingdomData;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.SeaKingdom;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityBarHelper;
import de.jakob.lotm.util.helper.AbilityWheelHelper;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class StormIncarnationAbility extends PassiveAbility {
   public static final String ID = "storm_incarnation_ability";
   private static final int RANGE_MULTIPLIER = 3;

   public StormIncarnationAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 2));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   public static boolean active(LivingEntity entity) {
      return "tyrant".equals(BeyonderData.getPathway(entity, true)) && BeyonderData.getSequence(entity, false, true) <= 2;
   }

   public static int range(LivingEntity entity, int radius) {
      if (entity.level() instanceof ServerLevel && active(entity)) {
         SeaKingdomData.Kingdom kingdom = SeaKingdom.ownKingdom(entity);
         if (kingdom == null && SeaKingdom.extended(entity)) {
            kingdom = SeaKingdom.of(((ServerLevel)entity.level()).getServer(), entity.getUUID());
         }

         return kingdom != null ? Math.max(radius * 3, kingdom.radius * 2) : radius * 3;
      } else {
         return radius;
      }
   }

   public static void keepOwnAbilities(ServerPlayer player) {
      EntityControllingComponent component = (EntityControllingComponent)player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
      if (component.isControlling()) {
         component.setCanUseOwnAbilities(true);
         component.setControlledEntityPathway(BeyonderData.getPathway(player, true));
         component.setControlledEntitySequence(BeyonderData.getSequence(player, false, true));
         if (component.getSavedWheel() != null) {
            ((AbilityWheelComponent)player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT)).copyFrom(component.getSavedWheel());
            AbilityWheelHelper.syncToClient(player);
         }

         AbilityBarHelper.setAbilities(player, component.getAbilityBarAbilities());
         ControllingUtils.syncControllingData(player);
      }
   }
}
