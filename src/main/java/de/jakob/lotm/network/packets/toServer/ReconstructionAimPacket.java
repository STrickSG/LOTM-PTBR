package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.white_tower.ReconstructionAbility;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record ReconstructionAimPacket(Optional<UUID> ghost, int time) implements CustomPacketPayload {
   public static final Type<ReconstructionAimPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "reconstruction_aim"));
   public static final StreamCodec<ByteBuf, ReconstructionAimPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC),
      ReconstructionAimPacket::ghost,
      ByteBufCodecs.VAR_INT,
      ReconstructionAimPacket::time,
      ReconstructionAimPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ReconstructionAimPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            ReconstructionAbility.aim(player, packet.ghost().orElse(null), packet.time());
         }
      });
   }
}
