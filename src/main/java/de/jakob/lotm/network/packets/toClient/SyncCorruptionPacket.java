package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.ClientCorruptionCache;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

public record SyncCorruptionPacket(Map<String, Integer> permanent, Map<String, Float> temporary, String beneficialPathway, boolean immune, boolean spiritVision, Map<String, Integer> nonAdjChars) implements CustomPacketPayload {
    public static final Type<SyncCorruptionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_corruption"));
    private static final StreamCodec<ByteBuf, Map<String, Integer>> PERMANENT_CODEC = ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT);
    private static final StreamCodec<ByteBuf, Map<String, Float>> TEMPORARY_CODEC = ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.FLOAT);
    public static final StreamCodec<ByteBuf, SyncCorruptionPacket> STREAM_CODEC = StreamCodec.composite(
            PERMANENT_CODEC, SyncCorruptionPacket::permanent,
            TEMPORARY_CODEC, SyncCorruptionPacket::temporary,
            ByteBufCodecs.STRING_UTF8, SyncCorruptionPacket::beneficialPathway,
            ByteBufCodecs.BOOL, SyncCorruptionPacket::immune,
            ByteBufCodecs.BOOL, SyncCorruptionPacket::spiritVision,
            PERMANENT_CODEC, SyncCorruptionPacket::nonAdjChars,
            SyncCorruptionPacket::new
    );
    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {return TYPE;}
    public static void handle(SyncCorruptionPacket packet, IPayloadContext context) {context.enqueueWork(() -> {if (context.flow().isClientbound()) ClientCorruptionCache.update(packet.permanent(), packet.temporary(), packet.beneficialPathway(), packet.immune(), packet.spiritVision(), packet.nonAdjChars());});}
}