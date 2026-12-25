package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncNavigationPacket(boolean active, BlockPos target) implements CustomPacketPayload {
   public static final Type<SyncNavigationPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sync_navigation"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SyncNavigationPacket> STREAM_CODEC = StreamCodec.of((buf, packet) -> {
      buf.writeBoolean(packet.active());
      buf.writeBlockPos(packet.target());
   }, buf -> new SyncNavigationPacket(buf.readBoolean(), buf.readBlockPos()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SyncNavigationPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().getReceptionSide().isClient()) {
            ClientHandler.handleNavigation(packet.active(), packet.target());
         }
      });
   }
}
