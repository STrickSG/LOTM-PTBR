package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.faction.CallForHelp;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record CallForHelpPacket() implements CustomPacketPayload {
   public static final Type<CallForHelpPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "faction_call_for_help"));
   public static final StreamCodec<ByteBuf, CallForHelpPacket> STREAM_CODEC = StreamCodec.unit(new CallForHelpPacket());

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(CallForHelpPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            CallForHelp.call(player);
         }
      });
   }
}
