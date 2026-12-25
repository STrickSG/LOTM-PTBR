package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.tyrant.MatterAuthorityAbility;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CreateMatterPacket(ResourceLocation item, int count) implements CustomPacketPayload {
   public static final Type<CreateMatterPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "create_matter"));
   public static final StreamCodec<FriendlyByteBuf, CreateMatterPacket> STREAM_CODEC = StreamCodec.composite(
      ResourceLocation.STREAM_CODEC, CreateMatterPacket::item, ByteBufCodecs.VAR_INT, CreateMatterPacket::count, CreateMatterPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(CreateMatterPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            MatterAuthorityAbility.create(player, packet.item(), packet.count());
         }
      });
   }
}
