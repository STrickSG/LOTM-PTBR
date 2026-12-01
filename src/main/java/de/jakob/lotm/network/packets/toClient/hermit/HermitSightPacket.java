package de.jakob.lotm.network.packets.toClient.hermit;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record HermitSightPacket(byte kind, double x, double y, double z, float radius, int duration, List<UUID> members)
        implements CustomPacketPayload {

    public static final byte SCRYING = 0;
    public static final byte VOICE = 1;
    public static final byte WARNING = 2;

    public static final Type<HermitSightPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hermit_sight"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HermitSightPacket> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeByte(p.kind);
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeFloat(p.radius);
                buf.writeVarInt(p.duration);
                buf.writeVarInt(p.members.size());
                p.members.forEach(id -> UUIDUtil.STREAM_CODEC.encode(buf, id));
            },
            buf -> {
                byte kind = buf.readByte();
                double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
                float radius = buf.readFloat();
                int duration = buf.readVarInt();
                int n = buf.readVarInt();
                List<UUID> members = new ArrayList<>(n);
                for (int i = 0; i < n; i++) members.add(UUIDUtil.STREAM_CODEC.decode(buf));
                return new HermitSightPacket(kind, x, y, z, radius, duration, members);
            });

    public static HermitSightPacket at(byte kind, net.minecraft.world.phys.Vec3 pos, float radius, int duration) {
        return new HermitSightPacket(kind, pos.x, pos.y, pos.z, radius, duration, List.of());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HermitSightPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) de.jakob.lotm.rendering.hermit.HermitClient.onSight(packet);
        });
    }
}
