package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rendering.red_priest.RedPriestClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record RedPriestMarkPacket(int kind, int entityId, float a, float b, int ticks, long time) implements CustomPacketPayload {

    public static final int WEAK_SPOT = 0;
    public static final int WEAK_CLEAR = 1;
    public static final int WEAK_HIT = 2;
    public static final int CULL_RESET = 3;
    public static final int WAR_TARGET = 4;
    public static final int CULL_HIT = 5;

    public static final Type<RedPriestMarkPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "red_priest_mark"));

    public static final StreamCodec<FriendlyByteBuf, RedPriestMarkPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RedPriestMarkPacket::kind,
            ByteBufCodecs.VAR_INT, RedPriestMarkPacket::entityId,
            ByteBufCodecs.FLOAT, RedPriestMarkPacket::a,
            ByteBufCodecs.FLOAT, RedPriestMarkPacket::b,
            ByteBufCodecs.VAR_INT, RedPriestMarkPacket::ticks,
            ByteBufCodecs.VAR_LONG, RedPriestMarkPacket::time,
            RedPriestMarkPacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RedPriestMarkPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> RedPriestClient.apply(packet));
    }
}
