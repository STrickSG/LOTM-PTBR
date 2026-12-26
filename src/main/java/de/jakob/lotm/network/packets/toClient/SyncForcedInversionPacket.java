package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.util.ClientCorruptionCache;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncForcedInversionPacket(int durationTicks) implements CustomPacketPayload {
   public static final Type<SyncForcedInversionPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sync_forced_inversion"));
   public static final StreamCodec<ByteBuf, SyncForcedInversionPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, SyncForcedInversionPacket::durationTicks, SyncForcedInversionPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SyncForcedInversionPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientCorruptionCache.invertControlsForced(packet.durationTicks());
         }
      });
   }
}
