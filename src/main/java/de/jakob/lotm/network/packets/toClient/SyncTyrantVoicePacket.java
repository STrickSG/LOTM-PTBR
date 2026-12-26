package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncTyrantVoicePacket(int voice) implements CustomPacketPayload {
   public static final Type<SyncTyrantVoicePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sync_tyrant_voice"));
   public static final StreamCodec<FriendlyByteBuf, SyncTyrantVoicePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, SyncTyrantVoicePacket::voice, SyncTyrantVoicePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SyncTyrantVoicePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().getReceptionSide().isClient()) {
            ClientHandler.setTyrantVoice(packet.voice());
         }
      });
   }
}
