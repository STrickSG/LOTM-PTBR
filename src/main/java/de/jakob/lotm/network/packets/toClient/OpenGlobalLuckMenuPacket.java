package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenGlobalLuckMenuPacket(int luck, int misfortune, int luckMult, int misfortuneMult, boolean multiply, int baseGain, int luckChance, int misfortuneChance) implements CustomPacketPayload {
    public static final Type<OpenGlobalLuckMenuPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_global_luck_menu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGlobalLuckMenuPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.luck());
                buf.writeVarInt(packet.misfortune());
                buf.writeVarInt(packet.luckMult());
                buf.writeVarInt(packet.misfortuneMult());
                buf.writeBoolean(packet.multiply());
                buf.writeVarInt(packet.baseGain());
                buf.writeVarInt(packet.luckChance());
                buf.writeVarInt(packet.misfortuneChance());
            },
            buf -> new OpenGlobalLuckMenuPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenGlobalLuckMenuPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) {
                ClientHandler.openGlobalLuckMenu(packet.luckMult(), packet.misfortuneMult(), packet.baseGain(), packet.luckChance(), packet.misfortuneChance());
            }
        });
    }
}
