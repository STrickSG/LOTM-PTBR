package de.jakob.lotm.network.packets.toClient.moon;

import de.jakob.lotm.rendering.moon.MoonFieldsClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record MoonFieldsPacket(List<MoonFieldsPacket.Entry> entries) implements CustomPacketPayload {
   public static final Type<MoonFieldsPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_fields"));
   public static final StreamCodec<FriendlyByteBuf, MoonFieldsPacket> STREAM_CODEC = StreamCodec.of(
      (buf, p) -> {
         buf.writeVarInt(p.entries.size());

         for (MoonFieldsPacket.Entry e : p.entries) {
            buf.writeVarInt(e.type);
            buf.writeDouble(e.x);
            buf.writeDouble(e.y);
            buf.writeDouble(e.z);
            buf.writeFloat(e.radius);
            buf.writeVarInt(e.follow + 1);
            buf.writeVarInt(e.owner + 1);
            buf.writeVarInt(e.ticksLeft);
         }
      },
      buf -> {
         int n = buf.readVarInt();
         List<MoonFieldsPacket.Entry> list = new ArrayList<>(n);

         for (int i = 0; i < n; i++) {
            list.add(
               new MoonFieldsPacket.Entry(
                  buf.readVarInt(),
                  buf.readDouble(),
                  buf.readDouble(),
                  buf.readDouble(),
                  buf.readFloat(),
                  buf.readVarInt() - 1,
                  buf.readVarInt() - 1,
                  buf.readVarInt()
               )
            );
         }

         return new MoonFieldsPacket(list);
      }
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(MoonFieldsPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> MoonFieldsClient.apply(packet.entries()));
   }

   public record Entry(int type, double x, double y, double z, float radius, int follow, int owner, int ticksLeft) {
   }
}
