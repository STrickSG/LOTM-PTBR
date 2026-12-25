package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.Definitions;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ExchangeSubstitutePacket(String target) implements CustomPacketPayload {
   public static final Type<ExchangeSubstitutePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "exchange_substitute"));
   public static final StreamCodec<FriendlyByteBuf, ExchangeSubstitutePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, ExchangeSubstitutePacket::target, ExchangeSubstitutePacket::new
   );

   public static ExchangeSubstitutePacket of(UUID target) {
      return new ExchangeSubstitutePacket(target.toString());
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ExchangeSubstitutePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            UUID target;
            try {
               target = UUID.fromString(packet.target());
            } catch (IllegalArgumentException var5) {
               return;
            }

            Definitions.exchangeWith(player, target);
         }
      });
   }
}
