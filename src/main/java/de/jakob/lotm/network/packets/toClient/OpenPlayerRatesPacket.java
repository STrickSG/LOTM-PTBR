package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record OpenPlayerRatesPacket(UUID[] ids, String[] names, int[] luckChance, int[] misfortuneChance, int[] luckMult, int[] misfortuneMult, int[] luckBase, int[] misfortuneBase) implements CustomPacketPayload {
    public static final Type<OpenPlayerRatesPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_player_rates"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPlayerRatesPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.ids().length);
                for (int i = 0; i < packet.ids().length; i++) {
                    buf.writeUUID(packet.ids()[i]);
                    buf.writeUtf(packet.names()[i]);
                    buf.writeVarInt(packet.luckChance()[i]);
                    buf.writeVarInt(packet.misfortuneChance()[i]);
                    buf.writeVarInt(packet.luckMult()[i]);
                    buf.writeVarInt(packet.misfortuneMult()[i]);
                    buf.writeVarInt(packet.luckBase()[i]);
                    buf.writeVarInt(packet.misfortuneBase()[i]);
                }
            },
            buf -> {
                int count = buf.readVarInt();
                UUID[] ids = new UUID[count];
                String[] names = new String[count];
                int[] luckChance = new int[count];
                int[] misfortuneChance = new int[count];
                int[] luckMult = new int[count];
                int[] misfortuneMult = new int[count];
                int[] luckBase = new int[count];
                int[] misfortuneBase = new int[count];
                for (int i = 0; i < count; i++) {
                    ids[i] = buf.readUUID();
                    names[i] = buf.readUtf();
                    luckChance[i] = buf.readVarInt();
                    misfortuneChance[i] = buf.readVarInt();
                    luckMult[i] = buf.readVarInt();
                    misfortuneMult[i] = buf.readVarInt();
                    luckBase[i] = buf.readVarInt();
                    misfortuneBase[i] = buf.readVarInt();
                }
                return new OpenPlayerRatesPacket(ids, names, luckChance, misfortuneChance, luckMult, misfortuneMult, luckBase, misfortuneBase);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenPlayerRatesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) ClientHandler.openPlayerRates(packet);
        });
    }
}
