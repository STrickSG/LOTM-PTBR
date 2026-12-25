package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.combat.BlockHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record BlockPacket() implements CustomPacketPayload {
   public static final Type<BlockPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "block"));
   public static final StreamCodec<ByteBuf, BlockPacket> STREAM_CODEC = StreamCodec.unit(new BlockPacket());

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(BlockPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            BlockHandler.block(player);
         }
      });
   }
}
