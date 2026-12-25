package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.tyrant.handler.NaturalCalamities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ConfigureCalamityPacket(int index, int action) implements CustomPacketPayload {
   public static final Type<ConfigureCalamityPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "configure_calamity"));
   public static final StreamCodec<FriendlyByteBuf, ConfigureCalamityPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, ConfigureCalamityPacket::index, ByteBufCodecs.VAR_INT, ConfigureCalamityPacket::action, ConfigureCalamityPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ConfigureCalamityPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            NaturalCalamities.configure(player, packet.index(), packet.action());
         }
      });
   }
}
