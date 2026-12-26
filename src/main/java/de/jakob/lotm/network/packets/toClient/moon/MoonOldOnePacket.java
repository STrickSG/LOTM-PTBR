package de.jakob.lotm.network.packets.toClient.moon;

import de.jakob.lotm.rendering.moon.MoonOldOneClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record MoonOldOnePacket(int phase, double x, double y, double z, float dirX, float dirZ, int ticks) implements CustomPacketPayload {
   public static final int CALL = 0;
   public static final int ARRIVED = 1;
   public static final int BROKEN = 2;
   public static final Type<MoonOldOnePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_old_one"));
   public static final StreamCodec<FriendlyByteBuf, MoonOldOnePacket> STREAM_CODEC = StreamCodec.of((buf, p) -> {
      buf.writeVarInt(p.phase);
      buf.writeDouble(p.x);
      buf.writeDouble(p.y);
      buf.writeDouble(p.z);
      buf.writeFloat(p.dirX);
      buf.writeFloat(p.dirZ);
      buf.writeVarInt(p.ticks);
   }, buf -> new MoonOldOnePacket(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readVarInt()));

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(MoonOldOnePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> MoonOldOneClient.apply(packet));
   }
}
