package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gui.custom.manufacturing.ManufacturingMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SyncManufacturingOptionsPacket(int containerId, List<String> options) implements CustomPacketPayload {
    public static final Type<SyncManufacturingOptionsPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_manufacturing_options"));

    public static final StreamCodec<ByteBuf, SyncManufacturingOptionsPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncManufacturingOptionsPacket::containerId,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.collection(ArrayList::new)), SyncManufacturingOptionsPacket::options,
            SyncManufacturingOptionsPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncManufacturingOptionsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof ManufacturingMenu menu && menu.containerId == packet.containerId()) {
                menu.setOptions(packet.options());
            }
        });
    }
}
