package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.tyrant.WaterMasteryAbility;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record LubricateZonePacket(double x, double y, double z, float radius, int ticks, UUID owner) implements CustomPacketPayload {
    public static final Type<LubricateZonePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "lubricate_zone"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LubricateZonePacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeDouble(packet.x());
                buf.writeDouble(packet.y());
                buf.writeDouble(packet.z());
                buf.writeFloat(packet.radius());
                buf.writeVarInt(packet.ticks());
                UUIDUtil.STREAM_CODEC.encode(buf, packet.owner());
            },
            buf -> new LubricateZonePacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readVarInt(), UUIDUtil.STREAM_CODEC.decode(buf))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LubricateZonePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!context.flow().getReceptionSide().isClient() || context.player() == null) return;
            long until = context.player().level().getGameTime() + packet.ticks();
            WaterMasteryAbility.addClientSlick(new Vec3(packet.x(), packet.y(), packet.z()), packet.radius(), until, packet.owner());
        });
    }
}
