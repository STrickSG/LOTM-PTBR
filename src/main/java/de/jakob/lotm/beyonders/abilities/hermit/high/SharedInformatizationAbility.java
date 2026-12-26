package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class SharedInformatizationAbility extends Ability {
   private static final int TICKS = 400;

   public SharedInformatizationAbility(String id) {
      super(id, 45.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.canBeImitated = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 600.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel serverLevel)) return;
      List<ServerPlayer> allies = serverLevel.players()
         .stream()
         .filter(p -> p != entity && p.isAlive() && p.distanceToSqr(entity) <= 64.0 && Reenactments.isAlly(entity, p))
         .sorted(Comparator.comparingDouble(p -> p.distanceToSqr(entity)))
         .limit(4L)
         .toList();
      if (allies.isEmpty()) {
         HermitUtil.warn(entity, "lotm.hermit.shared_informatization.none");
         if (entity instanceof Player p) {
            AbilityUtil.refund(p, this);
         }
         return;
      }
      InformatizationAbility.enterTimed(serverLevel, entity, 400);

      for (ServerPlayer ally : allies) {
         InformatizationAbility.enterTimed(serverLevel, ally, 400);
         HermitUtil.message(ally, "lotm.hermit.shared_informatization.joined", entity.getDisplayName());
      }

      HermitUtil.message(entity, "lotm.hermit.shared_informatization.cast", allies.size());
   }
}
