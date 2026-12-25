package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record OpenImitationPacket() implements CustomPacketPayload {
   public static final Type<OpenImitationPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_imitation"));
   public static final StreamCodec<ByteBuf, OpenImitationPacket> STREAM_CODEC = StreamCodec.unit(new OpenImitationPacket());

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenImitationPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.openImitation();
         }
      });
   }
}
