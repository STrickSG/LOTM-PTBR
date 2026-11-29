package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RigidLockPacket(int ticks) implements CustomPacketPayload {
    public static final Type<RigidLockPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "rigid_lock"));

    public static final StreamCodec<FriendlyByteBuf, RigidLockPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RigidLockPacket::ticks,
            RigidLockPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RigidLockPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) ClientHandler.rigidLock(packet.ticks());
        });
    }
}
