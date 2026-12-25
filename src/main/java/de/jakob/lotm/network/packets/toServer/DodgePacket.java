package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.combat.DodgeHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record DodgePacket(float strafe, float forward) implements CustomPacketPayload {
   public static final Type<DodgePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "dodge"));
   public static final StreamCodec<ByteBuf, DodgePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.FLOAT, DodgePacket::strafe, ByteBufCodecs.FLOAT, DodgePacket::forward, DodgePacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(DodgePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            DodgeHandler.dodge(player, packet.strafe(), packet.forward());
         }
      });
   }
}
