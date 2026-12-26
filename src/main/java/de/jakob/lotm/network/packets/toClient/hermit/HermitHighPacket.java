package de.jakob.lotm.network.packets.toClient.hermit;

import de.jakob.lotm.rendering.hermit.HermitHighClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record HermitHighPacket(byte kind, int entity, int a, float f, double x, double y, double z, String text) implements CustomPacketPayload {
   public static final byte HIDE = 0;
   public static final byte INFORM = 1;
   public static final byte WARN = 2;
   public static final byte VISION = 3;
   public static final byte HIGHLIGHT = 4;
   public static final byte WEAK_POINT = 5;
   public static final byte COMPOSITE = 6;
   public static final byte HALLUCINATE = 7;
   public static final byte SENSATION = 8;
   public static final byte READOUT = 9;
   public static final byte ANCHOR = 10;
   public static final Type<HermitHighPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "hermit_high"));
   public static final StreamCodec<RegistryFriendlyByteBuf, HermitHighPacket> STREAM_CODEC = StreamCodec.of(
      (buf, p) -> {
         buf.writeByte(p.kind);
         buf.writeVarInt(p.entity);
         buf.writeInt(p.a);
         buf.writeFloat(p.f);
         buf.writeDouble(p.x);
         buf.writeDouble(p.y);
         buf.writeDouble(p.z);
         ByteBufCodecs.STRING_UTF8.encode(buf, p.text);
      },
      buf -> new HermitHighPacket(
         buf.readByte(),
         buf.readVarInt(),
         buf.readInt(),
         buf.readFloat(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readDouble(),
         (String)ByteBufCodecs.STRING_UTF8.decode(buf)
      )
   );

   public static HermitHighPacket entity(byte kind, int entity, int ticks) {
      return new HermitHighPacket(kind, entity, ticks, 0.0F, 0.0, 0.0, 0.0, "");
   }

   public static HermitHighPacket at(byte kind, Vec3 pos, int ticks, String text) {
      return new HermitHighPacket(kind, -1, ticks, 0.0F, pos.x, pos.y, pos.z, text == null ? "" : text);
   }

   public static HermitHighPacket vision(int tint, float seconds, String key) {
      return new HermitHighPacket((byte)3, -1, tint, seconds, 0.0, 0.0, 0.0, key == null ? "" : key);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(HermitHighPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            HermitHighClient.on(packet);
         }
      });
   }
}
