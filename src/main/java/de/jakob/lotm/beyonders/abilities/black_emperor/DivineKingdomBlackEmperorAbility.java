package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.FalseLawHeaven;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class DivineKingdomBlackEmperorAbility extends Ability {
   public DivineKingdomBlackEmperorAbility(String id) {
      super(id, 120.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = false;
      this.canBeShared = false;
      this.canBeUsedByNPC = false;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 0);
   }

   @Override
   protected float getSpiritualityCost() {
      return 20000.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      FalseLawHeaven.cast(level, entity, this);
   }
}
