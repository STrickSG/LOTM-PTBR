package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ObservationTracesPacket(List<ObservationTracesPacket.BlockMark> blocks, List<ObservationTracesPacket.Footprint> footprints)
   implements CustomPacketPayload {
   public static final Type<ObservationTracesPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "observation_traces"));
   public static final StreamCodec<ByteBuf, ObservationTracesPacket> STREAM_CODEC = StreamCodec.composite(
      ObservationTracesPacket.BlockMark.STREAM_CODEC.apply(ByteBufCodecs.list()),
      ObservationTracesPacket::blocks,
      ObservationTracesPacket.Footprint.STREAM_CODEC.apply(ByteBufCodecs.list()),
      ObservationTracesPacket::footprints,
      ObservationTracesPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(ObservationTracesPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.handleObservationTraces(packet));
   }

   public record BlockMark(BlockPos pos, byte kind, int age) {
      public static final StreamCodec<ByteBuf, ObservationTracesPacket.BlockMark> STREAM_CODEC = StreamCodec.composite(
         BlockPos.STREAM_CODEC,
         ObservationTracesPacket.BlockMark::pos,
         ByteBufCodecs.BYTE,
         ObservationTracesPacket.BlockMark::kind,
         ByteBufCodecs.VAR_INT,
         ObservationTracesPacket.BlockMark::age,
         ObservationTracesPacket.BlockMark::new
      );
   }

   public record Footprint(double x, double y, double z, float yaw, boolean left, int age) {
      public static final StreamCodec<ByteBuf, ObservationTracesPacket.Footprint> STREAM_CODEC = StreamCodec.composite(
         ByteBufCodecs.DOUBLE,
         ObservationTracesPacket.Footprint::x,
         ByteBufCodecs.DOUBLE,
         ObservationTracesPacket.Footprint::y,
         ByteBufCodecs.DOUBLE,
         ObservationTracesPacket.Footprint::z,
         ByteBufCodecs.FLOAT,
         ObservationTracesPacket.Footprint::yaw,
         ByteBufCodecs.BOOL,
         ObservationTracesPacket.Footprint::left,
         ByteBufCodecs.VAR_INT,
         ObservationTracesPacket.Footprint::age,
         ObservationTracesPacket.Footprint::new
      );
   }
}
