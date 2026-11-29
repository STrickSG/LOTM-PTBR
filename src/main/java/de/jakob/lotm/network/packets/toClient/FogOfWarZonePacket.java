package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rendering.red_priest.FogOfWarClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/** Keeps a Fog of War zone alive on the client; {@code ticks == 0} ends it. {@code friendly} = the viewer is on the caster's side. */
public record FogOfWarZonePacket(int casterId, float radius, boolean friendly, int ticks) implements CustomPacketPayload {

    public static final Type<FogOfWarZonePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "fog_of_war_zone"));

    public static final StreamCodec<FriendlyByteBuf, FogOfWarZonePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FogOfWarZonePacket::casterId,
            ByteBufCodecs.FLOAT, FogOfWarZonePacket::radius,
            ByteBufCodecs.BOOL, FogOfWarZonePacket::friendly,
            ByteBufCodecs.VAR_INT, FogOfWarZonePacket::ticks,
            FogOfWarZonePacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FogOfWarZonePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> FogOfWarClient.apply(packet.casterId(), packet.radius(), packet.friendly(), packet.ticks()));
    }
}
