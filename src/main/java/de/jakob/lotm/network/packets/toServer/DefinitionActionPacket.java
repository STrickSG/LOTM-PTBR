package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionUtil;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DefinitionActionPacket(int mode, String target, String aspect, int action) implements CustomPacketPayload {
   public static final Type<DefinitionActionPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "definition_action"));
   public static final StreamCodec<FriendlyByteBuf, DefinitionActionPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      DefinitionActionPacket::mode,
      ByteBufCodecs.STRING_UTF8,
      DefinitionActionPacket::target,
      ByteBufCodecs.STRING_UTF8,
      DefinitionActionPacket::aspect,
      ByteBufCodecs.VAR_INT,
      DefinitionActionPacket::action,
      DefinitionActionPacket::new
   );

   public static DefinitionActionPacket of(int mode, UUID target, String aspect, int action) {
      return new DefinitionActionPacket(mode, target.toString(), aspect, action);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(DefinitionActionPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            UUID target;
            try {
               target = UUID.fromString(packet.target());
            } catch (IllegalArgumentException var5) {
               return;
            }

            DefinitionUtil.handleAction(player, packet.mode(), target, packet.aspect(), packet.action());
         }
      });
   }
}
