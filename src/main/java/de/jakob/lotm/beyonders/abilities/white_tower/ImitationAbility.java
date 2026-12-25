package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenImitationPacket;
import de.jakob.lotm.util.helper.CopiedAbilityHelper;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class ImitationAbility extends Ability {
   public ImitationAbility(String id) {
      super(id, 1.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
      this.doesNotIncreaseDigestion = true;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 6));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player) {
         player.syncData(ModAttachments.KNOWLEDGE);
         CopiedAbilityHelper.syncToClient(player);
         PacketHandler.sendToPlayer(player, new OpenImitationPacket());
      }
   }
}
