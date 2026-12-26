package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenSubAbilityWheelPacket(String abilityId, int picked) implements CustomPacketPayload {
   public static final Type<OpenSubAbilityWheelPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_sub_ability_wheel"));
   public static final StreamCodec<FriendlyByteBuf, OpenSubAbilityWheelPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, OpenSubAbilityWheelPacket::abilityId, ByteBufCodecs.INT, OpenSubAbilityWheelPacket::picked, OpenSubAbilityWheelPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenSubAbilityWheelPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.openSubAbilityWheel(packet.abilityId(), packet.picked());
         }
      });
   }
}
