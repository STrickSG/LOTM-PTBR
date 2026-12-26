package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.moon.actives.BatScatterAbility;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SwitchScatterBatPacket() implements CustomPacketPayload {
   public static final Type<SwitchScatterBatPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "switch_scatter_bat"));
   public static final StreamCodec<ByteBuf, SwitchScatterBatPacket> STREAM_CODEC = StreamCodec.unit(new SwitchScatterBatPacket());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SwitchScatterBatPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            BatScatterAbility.switchBat(player);
         }
      });
   }
}
