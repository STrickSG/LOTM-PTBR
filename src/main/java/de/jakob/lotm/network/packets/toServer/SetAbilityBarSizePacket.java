package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.util.helper.AbilityBarHelper;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetAbilityBarSizePacket(int size) implements CustomPacketPayload {
   public static final Type<SetAbilityBarSizePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "set_ability_bar_size"));
   public static final StreamCodec<ByteBuf, SetAbilityBarSizePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, SetAbilityBarSizePacket::size, SetAbilityBarSizePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SetAbilityBarSizePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = (ServerPlayer)context.player();
         AbilityBarHelper.setSize(player, packet.size());
      });
   }
}
