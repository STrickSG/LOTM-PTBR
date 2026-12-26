package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ReconstructionPacket(
   double x,
   double y,
   double z,
   double radius,
   int duration,
   List<ReconstructionPacket.Ghost> ghosts,
   List<ReconstructionPacket.Mark> blocks,
   List<ReconstructionPacket.Cast> casts,
   List<ReconstructionPacket.Hit> hits,
   List<ReconstructionPacket.Death> deaths,
   List<ReconstructionPacket.Fx> effects
) implements CustomPacketPayload {
   private static final double SCALE = 128.0;
   private static final int DATA_END = 255;
   public static final Type<ReconstructionPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "reconstruction"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ReconstructionPacket> STREAM_CODEC = StreamCodec.of(
      (buf, packet) -> {
         buf.writeDouble(packet.x());
         buf.writeDouble(packet.y());
         buf.writeDouble(packet.z());
         buf.writeDouble(packet.radius());
         buf.writeVarInt(packet.duration());
         writeGhosts(buf, packet.x(), packet.y(), packet.z(), packet.ghosts());
         buf.writeVarInt(packet.blocks().size());

         for (ReconstructionPacket.Mark mark : packet.blocks()) {
            buf.writeBlockPos(mark.pos());
            buf.writeByte(mark.kind());
            buf.writeVarInt(mark.t());
            buf.writeUtf(mark.who());
         }

         buf.writeVarInt(packet.casts().size());

         for (ReconstructionPacket.Cast cast : packet.casts()) {
            buf.writeDouble(cast.x());
            buf.writeDouble(cast.y());
            buf.writeDouble(cast.z());
            buf.writeUtf(cast.ability());
            buf.writeInt(cast.color());
            buf.writeVarInt(cast.t());
            buf.writeUtf(cast.who());
         }

         buf.writeVarInt(packet.hits().size());

         for (ReconstructionPacket.Hit hit : packet.hits()) {
            buf.writeVarInt(hit.t());
            buf.writeBoolean(hit.attacker() != null);
            if (hit.attacker() != null) {
               UUIDUtil.STREAM_CODEC.encode(buf, hit.attacker());
            }

            UUIDUtil.STREAM_CODEC.encode(buf, hit.victim());
            buf.writeDouble(hit.x());
            buf.writeDouble(hit.y());
            buf.writeDouble(hit.z());
            buf.writeFloat(hit.amount());
         }

         buf.writeVarInt(packet.deaths().size());

         for (ReconstructionPacket.Death death : packet.deaths()) {
            buf.writeVarInt(death.t());
            UUIDUtil.STREAM_CODEC.encode(buf, death.victim());
            buf.writeDouble(death.x());
            buf.writeDouble(death.y());
            buf.writeDouble(death.z());
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, death.message());
         }

         buf.writeVarInt(packet.effects().size());

         for (ReconstructionPacket.Fx fx : packet.effects()) {
            buf.writeVarInt(fx.t());
            PlayPhotonBlockEffectPacket.STREAM_CODEC.encode(buf, fx.packet());
         }
      },
      buf -> {
         double x = buf.readDouble();
         double y = buf.readDouble();
         double z = buf.readDouble();
         double radius = buf.readDouble();
         int duration = buf.readVarInt();
         List<ReconstructionPacket.Ghost> ghosts = readGhosts(buf, x, y, z);
         int size = buf.readVarInt();
         List<ReconstructionPacket.Mark> blocks = new ArrayList<>(size);

         for (int i = 0; i < size; i++) {
            blocks.add(new ReconstructionPacket.Mark(buf.readBlockPos(), buf.readByte(), buf.readVarInt(), buf.readUtf()));
         }

         size = buf.readVarInt();
         List<ReconstructionPacket.Cast> casts = new ArrayList<>(size);

         for (int i = 0; i < size; i++) {
            casts.add(
               new ReconstructionPacket.Cast(
                  buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readUtf(), buf.readInt(), buf.readVarInt(), buf.readUtf()
               )
            );
         }

         size = buf.readVarInt();
         List<ReconstructionPacket.Hit> hits = new ArrayList<>(size);

         for (int i = 0; i < size; i++) {
            int t = buf.readVarInt();
            UUID attacker = buf.readBoolean() ? (UUID)UUIDUtil.STREAM_CODEC.decode(buf) : null;
            hits.add(
               new ReconstructionPacket.Hit(
                  t, attacker, (UUID)UUIDUtil.STREAM_CODEC.decode(buf), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()
               )
            );
         }

         size = buf.readVarInt();
         List<ReconstructionPacket.Death> deaths = new ArrayList<>(size);

         for (int i = 0; i < size; i++) {
            deaths.add(
               new ReconstructionPacket.Death(
                  buf.readVarInt(),
                  (UUID)UUIDUtil.STREAM_CODEC.decode(buf),
                  buf.readDouble(),
                  buf.readDouble(),
                  buf.readDouble(),
                  (Component)ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf)
               )
            );
         }

         size = buf.readVarInt();
         List<ReconstructionPacket.Fx> effects = new ArrayList<>(size);

         for (int i = 0; i < size; i++) {
            effects.add(new ReconstructionPacket.Fx(buf.readVarInt(), (PlayPhotonBlockEffectPacket)PlayPhotonBlockEffectPacket.STREAM_CODEC.decode(buf)));
         }

         return new ReconstructionPacket(x, y, z, radius, duration, ghosts, blocks, casts, hits, deaths, effects);
      }
   );

   public static void writeGhosts(RegistryFriendlyByteBuf buf, double x, double y, double z, List<ReconstructionPacket.Ghost> ghosts) {
      buf.writeVarInt(ghosts.size());

      for (ReconstructionPacket.Ghost ghost : ghosts) {
         UUIDUtil.STREAM_CODEC.encode(buf, ghost.uuid());
         buf.writeUtf(ghost.type());
         buf.writeUtf(ghost.name());
         buf.writeBoolean(ghost.player());
         buf.writeBoolean(ghost.ability());

         for (DataValue<?> value : ghost.data()) {
            value.write(buf);
         }

         buf.writeByte(255);
         buf.writeVarInt(ghost.frames().size());
         int previous = 0;

         for (ReconstructionPacket.Frame frame : ghost.frames()) {
            buf.writeVarInt(Math.max(0, frame.t() - previous));
            previous = Math.max(previous, frame.t());
            buf.writeShort(offset(frame.x() - x));
            buf.writeShort(offset(frame.y() - y));
            buf.writeShort(offset(frame.z() - z));
            buf.writeByte(pack(frame.yaw()));
            buf.writeByte(pack(frame.head()));
            buf.writeByte(pack(frame.body()));
            buf.writeByte(pack(frame.pitch()));
         }
      }
   }

   public static List<ReconstructionPacket.Ghost> readGhosts(RegistryFriendlyByteBuf buf, double x, double y, double z) {
      int size = buf.readVarInt();
      List<ReconstructionPacket.Ghost> ghosts = new ArrayList<>(size);

      for (int i = 0; i < size; i++) {
         UUID uuid = (UUID)UUIDUtil.STREAM_CODEC.decode(buf);
         String type = buf.readUtf();
         String name = buf.readUtf();
         boolean player = buf.readBoolean();
         boolean ability = buf.readBoolean();
         List<DataValue<?>> data = new ArrayList<>();

         int id;
         while ((id = buf.readUnsignedByte()) != 255) {
            data.add(DataValue.read(buf, id));
         }

         int count = buf.readVarInt();
         List<ReconstructionPacket.Frame> frames = new ArrayList<>(count);
         int t = 0;

         for (int j = 0; j < count; j++) {
            t += buf.readVarInt();
            frames.add(
               new ReconstructionPacket.Frame(
                  t,
                  x + buf.readShort() / 128.0,
                  y + buf.readShort() / 128.0,
                  z + buf.readShort() / 128.0,
                  unpack(buf.readByte()),
                  unpack(buf.readByte()),
                  unpack(buf.readByte()),
                  unpack(buf.readByte())
               )
            );
         }

         ghosts.add(new ReconstructionPacket.Ghost(uuid, type, name, player, ability, data, frames));
      }

      return ghosts;
   }

   private static short offset(double value) {
      return (short)Math.clamp(Math.round(value * 128.0), -32768, 32767);
   }

   private static byte pack(float degrees) {
      return (byte)Mth.floor(degrees * 256.0F / 360.0F);
   }

   private static float unpack(byte packed) {
      return packed * 360.0F / 256.0F;
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ReconstructionPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.handleReconstruction(packet));
   }

   public record Cast(double x, double y, double z, String ability, int color, int t, String who) {
   }

   public record Death(int t, UUID victim, double x, double y, double z, Component message) {
   }

   public record Frame(int t, double x, double y, double z, float yaw, float head, float body, float pitch) {
   }

   public record Fx(int t, PlayPhotonBlockEffectPacket packet) {
   }

   public record Ghost(UUID uuid, String type, String name, boolean player, boolean ability, List<DataValue<?>> data, List<ReconstructionPacket.Frame> frames) {
   }

   public record Hit(int t, UUID attacker, UUID victim, double x, double y, double z, float amount) {
   }

   public record Mark(BlockPos pos, byte kind, int t, String who) {
   }
}
