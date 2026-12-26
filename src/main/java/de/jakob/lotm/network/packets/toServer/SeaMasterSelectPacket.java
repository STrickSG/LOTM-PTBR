package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.tyrant.SeaMasterAbility;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SeaMasterSelectPacket(int mode, String id) implements CustomPacketPayload {
   public static final Type<SeaMasterSelectPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sea_master_select"));
   public static final StreamCodec<FriendlyByteBuf, SeaMasterSelectPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, SeaMasterSelectPacket::mode, ByteBufCodecs.STRING_UTF8, SeaMasterSelectPacket::id, SeaMasterSelectPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SeaMasterSelectPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            SeaMasterAbility.select(player, packet.mode(), packet.id());
         }
      });
   }
}
