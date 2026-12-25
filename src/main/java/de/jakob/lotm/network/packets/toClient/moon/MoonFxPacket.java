package de.jakob.lotm.network.packets.toClient.moon;

import de.jakob.lotm.rendering.moon.MoonFxClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record MoonFxPacket(int kind, double x, double y, double z, float dx, float dy, float dz, float size, int color, int life, int follow)
   implements CustomPacketPayload {
   public static final Type<MoonFxPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_fx"));
   public static final StreamCodec<FriendlyByteBuf, MoonFxPacket> STREAM_CODEC = StreamCodec.of(
      (buf, p) -> {
         buf.writeVarInt(p.kind);
         buf.writeDouble(p.x);
         buf.writeDouble(p.y);
         buf.writeDouble(p.z);
         buf.writeFloat(p.dx);
         buf.writeFloat(p.dy);
         buf.writeFloat(p.dz);
         buf.writeFloat(p.size);
         buf.writeInt(p.color);
         buf.writeVarInt(p.life);
         buf.writeVarInt(p.follow + 1);
      },
      buf -> new MoonFxPacket(
         buf.readVarInt(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readInt(),
         buf.readVarInt(),
         buf.readVarInt() - 1
      )
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(MoonFxPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> MoonFxClient.add(packet));
   }
}
