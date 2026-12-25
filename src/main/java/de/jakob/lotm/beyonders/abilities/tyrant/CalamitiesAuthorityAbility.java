package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.NaturalCalamities;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class CalamitiesAuthorityAbility extends Ability {
   public CalamitiesAuthorityAbility(String id) {
      super(id, 1.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = true;
      this.canBeImitated = false;
      this.canBeShared = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player) {
         NaturalCalamities.open(player);
      }
   }
}
