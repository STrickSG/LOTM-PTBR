package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.faction.ClientFactions;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record SyncFactionsPacket(List<SyncFactionsPacket.Entry> factions) implements CustomPacketPayload {
   public static final Type<SyncFactionsPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "sync_factions"));
   public static final StreamCodec<ByteBuf, SyncFactionsPacket> STREAM_CODEC = StreamCodec.composite(
      SyncFactionsPacket.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncFactionsPacket::factions, SyncFactionsPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(SyncFactionsPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientFactions.set(packet.factions()));
   }

   public record Entry(String id, List<String> pathways, List<String> enemies, List<String> allies) {
      public static final StreamCodec<ByteBuf, SyncFactionsPacket.Entry> STREAM_CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8,
         SyncFactionsPacket.Entry::id,
         ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
         SyncFactionsPacket.Entry::pathways,
         ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
         SyncFactionsPacket.Entry::enemies,
         ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
         SyncFactionsPacket.Entry::allies,
         SyncFactionsPacket.Entry::new
      );
   }
}
