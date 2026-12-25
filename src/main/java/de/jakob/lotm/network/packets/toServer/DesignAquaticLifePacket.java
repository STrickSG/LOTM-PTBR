package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.tyrant.handler.AquaticLife;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DesignAquaticLifePacket(ResourceLocation entity, String pathway, boolean remove) implements CustomPacketPayload {
   public static final Type<DesignAquaticLifePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "design_aquatic_life"));
   public static final StreamCodec<FriendlyByteBuf, DesignAquaticLifePacket> STREAM_CODEC = StreamCodec.composite(
      ResourceLocation.STREAM_CODEC,
      DesignAquaticLifePacket::entity,
      ByteBufCodecs.STRING_UTF8,
      DesignAquaticLifePacket::pathway,
      ByteBufCodecs.BOOL,
      DesignAquaticLifePacket::remove,
      DesignAquaticLifePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(DesignAquaticLifePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            AquaticLife.edit(player, packet.entity(), packet.pathway(), packet.remove());
         }
      });
   }
}
