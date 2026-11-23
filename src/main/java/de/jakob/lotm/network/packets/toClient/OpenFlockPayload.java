package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gui.custom.flock.FlockScreens;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;
import java.util.UUID;

public record OpenFlockPayload(int mode, Optional<UUID> soul) implements CustomPacketPayload {

    public static final int MODE_WHEEL = 0;
    public static final int MODE_MANAGE = 1;
    public static final int MODE_BIND = 2;

    public OpenFlockPayload(int mode, UUID soul) {
        this(mode, Optional.ofNullable(soul));
    }

    public static final Type<OpenFlockPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_flock"));

    public static final StreamCodec<ByteBuf, OpenFlockPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenFlockPayload::mode,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), OpenFlockPayload::soul,
            OpenFlockPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenFlockPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> FlockScreens.open(payload.mode(), payload.soul().orElse(null)));
    }
}
