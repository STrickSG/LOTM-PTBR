package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.white_tower.ReconstructionAbility;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record ReconstructionStartPacket(int ticks) implements CustomPacketPayload {
   public static final Type<ReconstructionStartPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "reconstruction_start"));
   public static final StreamCodec<ByteBuf, ReconstructionStartPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, ReconstructionStartPacket::ticks, ReconstructionStartPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ReconstructionStartPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (!(context.player() instanceof ServerPlayer player)) {
            return;
         }
         if (LOTMCraft.abilityHandler.getById("reconstruction_ability") instanceof ReconstructionAbility ability) {
            ability.start(player, packet.ticks());
         }
      });
   }
}
