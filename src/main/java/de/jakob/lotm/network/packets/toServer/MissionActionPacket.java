package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.faction.FactionMissions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record MissionActionPacket(int npcId, long boardPos, int action, String missionId) implements CustomPacketPayload {
   public static final Type<MissionActionPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "mission_action"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MissionActionPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      MissionActionPacket::npcId,
      ByteBufCodecs.VAR_LONG,
      MissionActionPacket::boardPos,
      ByteBufCodecs.VAR_INT,
      MissionActionPacket::action,
      ByteBufCodecs.STRING_UTF8,
      MissionActionPacket::missionId,
      MissionActionPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(MissionActionPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            FactionMissions.Action[] var4 = FactionMissions.Action.values();
            if (packet.action() >= 0 && packet.action() < var4.length) {
               FactionMissions.act(player, new FactionMissions.Source(packet.npcId(), packet.boardPos()), var4[packet.action()], packet.missionId());
            }
         }
      });
   }
}
