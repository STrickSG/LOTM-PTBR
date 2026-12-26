package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.faction.MemberCommand;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record CommandMembersPacket() implements CustomPacketPayload {
   public static final Type<CommandMembersPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "faction_command_members"));
   public static final StreamCodec<ByteBuf, CommandMembersPacket> STREAM_CODEC = StreamCodec.unit(new CommandMembersPacket());

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(CommandMembersPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.player() instanceof ServerPlayer player) {
            MemberCommand.command(player);
         }
      });
   }
}
