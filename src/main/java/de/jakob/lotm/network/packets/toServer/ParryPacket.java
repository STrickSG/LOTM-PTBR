package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.combat.ParryHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record ParryPacket() implements CustomPacketPayload {
   public static final Type<ParryPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "parry"));
   public static final StreamCodec<ByteBuf, ParryPacket> STREAM_CODEC = StreamCodec.unit(new ParryPacket());

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ParryPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            ParryHandler.parry(player);
         }
      });
   }
}
