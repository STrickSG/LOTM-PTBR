package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gui.custom.command.CommandMenuData;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CommandMenuDataPacket(boolean open, int tab, CommandMenuData data) implements CustomPacketPayload {

    public static final Type<CommandMenuDataPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "command_menu_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CommandMenuDataPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CommandMenuDataPacket::open,
            ByteBufCodecs.VAR_INT.map(i -> i - 1, i -> i + 1), CommandMenuDataPacket::tab,
            CommandMenuData.STREAM_CODEC, CommandMenuDataPacket::data,
            CommandMenuDataPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CommandMenuDataPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ClientHandler.handleCommandMenuData(packet.open(), packet.tab(), packet.data()));
    }
}
