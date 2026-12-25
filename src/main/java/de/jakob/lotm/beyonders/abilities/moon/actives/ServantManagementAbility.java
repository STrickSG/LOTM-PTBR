package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.servants.MoonServants;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class ServantManagementAbility extends Ability {
   public ServantManagementAbility(String id) {
      super(id, 1.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.hasOptimalDistance = false;
      this.doesNotIncreaseDigestion = true;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player) {
         MoonServants.openManagement(player);
      }
   }
}
