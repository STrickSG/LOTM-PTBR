package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ParticleBatchPacket(ParticleOptions particle, int count, float speed, double x, double y, double z, float[] points) implements CustomPacketPayload {
   public static final Type<ParticleBatchPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "particle_batch"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ParticleBatchPacket> STREAM_CODEC = StreamCodec.of((buf, packet) -> {
      ParticleTypes.STREAM_CODEC.encode(buf, packet.particle());
      buf.writeVarInt(packet.count());
      buf.writeFloat(packet.speed());
      buf.writeDouble(packet.x());
      buf.writeDouble(packet.y());
      buf.writeDouble(packet.z());
      buf.writeVarInt(packet.points().length);

      for (float value : packet.points()) {
         buf.writeFloat(value);
      }
   }, buf -> {
      ParticleOptions particle = (ParticleOptions)ParticleTypes.STREAM_CODEC.decode(buf);
      int count = buf.readVarInt();
      float speed = buf.readFloat();
      double x = buf.readDouble();
      double y = buf.readDouble();
      double z = buf.readDouble();
      float[] points = new float[buf.readVarInt()];

      for (int i = 0; i < points.length; i++) {
         points[i] = buf.readFloat();
      }

      return new ParticleBatchPacket(particle, count, speed, x, y, z, points);
   });

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ParticleBatchPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.handleParticleBatch(packet);
         }
      });
   }
}
