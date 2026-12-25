package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.potion.MoonLabMenu;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class MedicinalConcoctionAbility extends Ability {
   public MedicinalConcoctionAbility(String id) {
      super(id, 1.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.hasOptimalDistance = false;
      this.doesNotIncreaseDigestion = true;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 9));
   }

   @Override
   protected float getSpiritualityCost() {
      return 5.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player) {
         MoonLabMenu.open(player, false);
      }
   }
}
