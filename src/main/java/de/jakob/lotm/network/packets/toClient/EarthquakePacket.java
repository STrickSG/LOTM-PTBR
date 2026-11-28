package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rendering.quake.EarthquakeClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record EarthquakePacket(double x, double y, double z, float radius, int duration, float intensity, long seed) implements CustomPacketPayload {

    public static final Type<EarthquakePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "earthquake"));

    public static final StreamCodec<FriendlyByteBuf, EarthquakePacket> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeFloat(p.radius);
                buf.writeVarInt(p.duration);
                buf.writeFloat(p.intensity);
                buf.writeLong(p.seed);
            },
            buf -> new EarthquakePacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readVarInt(), buf.readFloat(), buf.readLong()));

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EarthquakePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> EarthquakeClient.start(packet.x(), packet.y(), packet.z(), packet.radius(), packet.duration(), packet.intensity(), packet.seed()));
    }
}
