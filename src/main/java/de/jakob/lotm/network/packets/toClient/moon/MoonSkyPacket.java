package de.jakob.lotm.network.packets.toClient.moon;

import de.jakob.lotm.rendering.moon.MoonSkyClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record MoonSkyPacket(int phase, int tint) implements CustomPacketPayload {
   public static final Type<MoonSkyPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_sky"));
   public static final StreamCodec<FriendlyByteBuf, MoonSkyPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, MoonSkyPacket::phase, ByteBufCodecs.INT, MoonSkyPacket::tint, MoonSkyPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(MoonSkyPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> MoonSkyClient.apply(packet.phase(), packet.tint()));
   }
}
