package de.jakob.lotm.network.packets.toServer.moon;

import de.jakob.lotm.beyonders.abilities.moon.menu.MoonChoices;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record MoonChoicePacket(String kind, String key) implements CustomPacketPayload {
   public static final Type<MoonChoicePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_choice"));
   public static final StreamCodec<FriendlyByteBuf, MoonChoicePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, MoonChoicePacket::kind, ByteBufCodecs.STRING_UTF8, MoonChoicePacket::key, MoonChoicePacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(MoonChoicePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            MoonChoices.handle(player, packet.kind(), packet.key());
         }
      });
   }
}
