package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.sun.LightTravelAbility;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;
import java.util.UUID;

public record LightTravelPayload(Optional<UUID> target, int x, int z) implements CustomPacketPayload {
    public static final Type<LightTravelPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "light_travel"));
    public static final StreamCodec<FriendlyByteBuf, LightTravelPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeOptional(p.target, (b, u) -> b.writeUUID(u));
                buf.writeVarInt(p.x);
                buf.writeVarInt(p.z);
            },
            buf -> new LightTravelPayload(buf.readOptional(b -> b.readUUID()), buf.readVarInt(), buf.readVarInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(LightTravelPayload packet, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer sp) context.enqueueWork(() -> LightTravelAbility.travel(sp, packet));
    }
}
