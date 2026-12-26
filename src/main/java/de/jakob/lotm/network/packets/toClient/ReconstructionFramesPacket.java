package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ReconstructionFramesPacket(double x, double y, double z, List<ReconstructionPacket.Ghost> ghosts) implements CustomPacketPayload {
   public static final Type<ReconstructionFramesPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "reconstruction_frames"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ReconstructionFramesPacket> STREAM_CODEC = StreamCodec.of((buf, packet) -> {
      buf.writeDouble(packet.x());
      buf.writeDouble(packet.y());
      buf.writeDouble(packet.z());
      ReconstructionPacket.writeGhosts(buf, packet.x(), packet.y(), packet.z(), packet.ghosts());
   }, buf -> {
      double x = buf.readDouble();
      double y = buf.readDouble();
      double z = buf.readDouble();
      return new ReconstructionFramesPacket(x, y, z, ReconstructionPacket.readGhosts(buf, x, y, z));
   });

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ReconstructionFramesPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.handleReconstructionFrames(packet));
   }
}
