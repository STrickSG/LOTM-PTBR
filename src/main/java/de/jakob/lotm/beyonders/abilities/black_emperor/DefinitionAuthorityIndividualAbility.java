package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionUtil;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenDefinitionScreenPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class DefinitionAuthorityIndividualAbility extends Ability {
   private static final int RANGE = 24;

   public DefinitionAuthorityIndividualAbility(String id) {
      super(id, 10.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
      this.canBeUsedByNPC = false;
      this.canBeImitated = false;
      this.doesNotIncreaseDigestion = false;
   }

   public static void clearServerState() {
      DefinitionUtil.clearServerState();
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 1);
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level.isClientSide() || !(entity instanceof ServerPlayer player)) {
         return;
      }

      LivingEntity target = AbilityUtil.getTargetEntity(player, AuthoritySupport.reach(player, 24), 3.0F, false, true);
      if (player.isShiftKeyDown()) {
         target = player;
      }

      if (target == null) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority_individual.invalid_target");
         return;
      }

      if (target != player && !target.isAlive()) {
         target = player;
      }

      if (target != player) {
         if (!AbilityUtil.mayTarget(player, target)) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority_individual.you_may_not_define_that");
            return;
         }

         if (AuthoritySupport.resists(player, target)) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority_individual.their_definition_was_written_before");
            return;
         }
      }

      PacketHandler.sendToPlayer(player, new OpenDefinitionScreenPacket(DefinitionUtil.view(player, 0, target)));
      if (target != player) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority_individual.defining", target.getName().getString());
      }
   }
}
