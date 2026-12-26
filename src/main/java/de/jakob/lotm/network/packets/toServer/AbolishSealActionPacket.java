package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.black_emperor.AbolitionAbility;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AbolishSealActionPacket(String target) implements CustomPacketPayload {
   public static final Type<AbolishSealActionPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "abolish_seal_action"));
   public static final StreamCodec<FriendlyByteBuf, AbolishSealActionPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, AbolishSealActionPacket::target, AbolishSealActionPacket::new
   );

   public static AbolishSealActionPacket of(UUID target) {
      return new AbolishSealActionPacket(target.toString());
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(AbolishSealActionPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            UUID target;
            try {
               target = UUID.fromString(packet.target());
            } catch (IllegalArgumentException var5) {
               return;
            }

            AbolitionAbility.dispelSeal(player, target);
         }
      });
   }
}
