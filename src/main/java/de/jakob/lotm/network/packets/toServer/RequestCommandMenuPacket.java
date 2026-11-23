package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gui.custom.command.CommandMenuService;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestCommandMenuPacket(int tab) implements CustomPacketPayload {

    public static final Type<RequestCommandMenuPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "request_command_menu"));

    public static final StreamCodec<ByteBuf, RequestCommandMenuPacket> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(i -> new RequestCommandMenuPacket(i - 1), p -> p.tab() + 1);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestCommandMenuPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                CommandMenuService.open(player, packet.tab());
            }
        });
    }
}
