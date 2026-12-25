package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.beyonders.abilities.white_tower.handlers.GrimoireHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record GrimoireActionPacket(int action, int index, String text, CompoundTag art) implements CustomPacketPayload {
   public static final Type<GrimoireActionPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "grimoire_action"));
   public static final StreamCodec<ByteBuf, GrimoireActionPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      GrimoireActionPacket::action,
      ByteBufCodecs.VAR_INT,
      GrimoireActionPacket::index,
      ByteBufCodecs.STRING_UTF8,
      GrimoireActionPacket::text,
      ByteBufCodecs.COMPOUND_TAG,
      GrimoireActionPacket::art,
      GrimoireActionPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(GrimoireActionPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            GrimoireHandler.handle(player, packet.action(), packet.index(), packet.text(), packet.art());
         }
      });
   }
}
