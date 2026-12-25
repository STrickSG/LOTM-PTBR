package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantVoice;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RhythmGameResultPacket(int hits, int total) implements CustomPacketPayload {
   public static final Type<RhythmGameResultPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "rhythm_game_result"));
   public static final StreamCodec<FriendlyByteBuf, RhythmGameResultPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, RhythmGameResultPacket::hits, ByteBufCodecs.VAR_INT, RhythmGameResultPacket::total, RhythmGameResultPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(RhythmGameResultPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            TyrantVoice.onResult(player, packet.hits(), packet.total());
         }
      });
   }
}
