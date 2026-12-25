package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionUtil;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenDefinitionScreenPacket;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class DefinitionWorldAbility extends SelectableAbility {
   public DefinitionWorldAbility(String id) {
      super(id, 150.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
      this.canBeImitated = false;
      this.canBeUsedByNPC = false;
   }

   public static void clearServerState() {
      DefinitionUtil.clearServerState();
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 0);
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.definition_world.wide", "ability.lotmcraft.definition_world.limited", "ability.lotmcraft.definition_world.attribute"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (!level.isClientSide() && entity instanceof ServerPlayer player) {
         int mode = switch (selectedAbility) {
            case 1 -> 2;
            case 2 -> 4;
            default -> 1;
         };
         PacketHandler.sendToPlayer(player, new OpenDefinitionScreenPacket(DefinitionUtil.view(player, mode, player)));

         AuthoritySupport.bar(player, switch (selectedAbility) {
            case 1 -> "lotm.black_emperor.definition_world.place_is_yours";
            case 2 -> "lotm.black_emperor.definition_world.attributes_are_yours";
            default -> "lotm.black_emperor.definition_world.laws_are_yours";
         });
      }
   }
}
