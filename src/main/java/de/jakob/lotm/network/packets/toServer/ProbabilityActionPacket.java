package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.ProbabilityAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ProbabilityActionPacket(int kind, int amount, String pathway, int sequence) implements CustomPacketPayload {
    public static final Type<ProbabilityActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "probability_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ProbabilityActionPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.kind());
                buf.writeVarInt(packet.amount());
                buf.writeUtf(packet.pathway());
                buf.writeVarInt(packet.sequence());
            },
            buf -> new ProbabilityActionPacket(buf.readVarInt(), buf.readVarInt(), buf.readUtf(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ProbabilityActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!BeyonderData.isBeyonder(player) || !"wheel_of_fortune".equals(BeyonderData.getPathway(player))) return;
            if (BeyonderData.getSequence(player) > 0) return;
            Ability ability = LOTMCraft.abilityHandler.getById("probability_ability");
            if (!(ability instanceof ProbabilityAbility probability) || !probability.hasAbility(player, false)) return;
            probability.grant(player, packet.kind(), packet.amount(), packet.pathway(), packet.sequence());
        });
    }
}
