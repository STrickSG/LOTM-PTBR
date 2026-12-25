package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.beyonders.acting.method.client.ClientActingState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncActingStatePacket(CompoundTag view) implements CustomPacketPayload {
   public static final Type<SyncActingStatePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sync_acting_state"));
   public static final StreamCodec<FriendlyByteBuf, SyncActingStatePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.COMPOUND_TAG, SyncActingStatePacket::view, SyncActingStatePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SyncActingStatePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientActingState.view = packet.view());
   }
}
