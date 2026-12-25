package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenSeaReportsPacket(
   List<Integer> tabs,
   List<String> texts,
   List<Long> ages,
   List<Boolean> located,
   List<Integer> xs,
   List<Integer> zs,
   boolean kingdom,
   int centerX,
   int centerZ,
   int radius,
   int playerX,
   int playerZ
) implements CustomPacketPayload {
   public static final Type<OpenSeaReportsPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_sea_reports"));
   public static final StreamCodec<FriendlyByteBuf, OpenSeaReportsPacket> STREAM_CODEC = StreamCodec.of(OpenSeaReportsPacket::write, OpenSeaReportsPacket::read);

   private static void write(FriendlyByteBuf buf, OpenSeaReportsPacket packet) {
      buf.writeVarInt(packet.tabs.size());

      for (int i = 0; i < packet.tabs.size(); i++) {
         buf.writeVarInt(packet.tabs.get(i));
         buf.writeUtf(packet.texts.get(i));
         buf.writeVarLong(packet.ages.get(i));
         buf.writeBoolean(packet.located.get(i));
         buf.writeInt(packet.xs.get(i));
         buf.writeInt(packet.zs.get(i));
      }

      buf.writeBoolean(packet.kingdom);
      buf.writeInt(packet.centerX);
      buf.writeInt(packet.centerZ);
      buf.writeVarInt(packet.radius);
      buf.writeInt(packet.playerX);
      buf.writeInt(packet.playerZ);
   }

   private static OpenSeaReportsPacket read(FriendlyByteBuf buf) {
      int size = buf.readVarInt();
      List<Integer> tabs = new ArrayList<>();
      List<String> texts = new ArrayList<>();
      List<Long> ages = new ArrayList<>();
      List<Boolean> located = new ArrayList<>();
      List<Integer> xs = new ArrayList<>();
      List<Integer> zs = new ArrayList<>();

      for (int i = 0; i < size; i++) {
         tabs.add(buf.readVarInt());
         texts.add(buf.readUtf());
         ages.add(buf.readVarLong());
         located.add(buf.readBoolean());
         xs.add(buf.readInt());
         zs.add(buf.readInt());
      }

      return new OpenSeaReportsPacket(
         tabs, texts, ages, located, xs, zs, buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readInt(), buf.readInt()
      );
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenSeaReportsPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().getReceptionSide().isClient()) {
            ClientHandler.openSeaReports(packet);
         }
      });
   }
}
