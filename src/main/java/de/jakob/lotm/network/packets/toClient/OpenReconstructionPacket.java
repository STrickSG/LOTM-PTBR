package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record OpenReconstructionPacket(int max) implements CustomPacketPayload {
   public static final Type<OpenReconstructionPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_reconstruction"));
   public static final StreamCodec<ByteBuf, OpenReconstructionPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, OpenReconstructionPacket::max, OpenReconstructionPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenReconstructionPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.openReconstruction(packet.max());
         }
      });
   }
}
