package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncDistortionHidingPacket(List<Integer> ids) implements CustomPacketPayload {
   public static final Type<SyncDistortionHidingPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sync_distortion_hiding"));
   public static final StreamCodec<FriendlyByteBuf, SyncDistortionHidingPacket> STREAM_CODEC = StreamCodec.of(
      SyncDistortionHidingPacket::write, SyncDistortionHidingPacket::read
   );

   private static SyncDistortionHidingPacket read(FriendlyByteBuf buf) {
      int size = buf.readInt();
      ArrayList<Integer> ids = new ArrayList<>(size);

      for (int i = 0; i < size; i++) {
         ids.add(buf.readInt());
      }

      return new SyncDistortionHidingPacket(ids);
   }

   private static void write(FriendlyByteBuf buf, SyncDistortionHidingPacket packet) {
      buf.writeInt(packet.ids.size());

      for (int id : packet.ids) {
         buf.writeInt(id);
      }
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SyncDistortionHidingPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.setDistortionHidden(packet.ids);
         }
      });
   }
}
