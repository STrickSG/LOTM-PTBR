package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.BlessingAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BlessingActionPacket(int action, int kind, int sequence, int amount, String pathway) implements CustomPacketPayload {
    public static final int SAVE = 0;
    public static final int APPLY = 1;

    public static final Type<BlessingActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "blessing_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BlessingActionPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.action());
                buf.writeVarInt(packet.kind());
                buf.writeVarInt(packet.sequence());
                buf.writeVarInt(packet.amount());
                buf.writeUtf(packet.pathway());
            },
            buf -> new BlessingActionPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BlessingActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!BeyonderData.isBeyonder(player) || !"wheel_of_fortune".equals(BeyonderData.getPathway(player))) return;
            if (BeyonderData.getSequence(player) > 4) return;
            Ability ability = LOTMCraft.abilityHandler.getById("blessing_ability");
            if (!(ability instanceof BlessingAbility blessing) || !blessing.hasAbility(player, false)) return;
            if (packet.action() == SAVE) blessing.saveConfig(player, packet.kind(), packet.sequence());
            else if (packet.action() == APPLY) blessing.applyFromWheel(player, packet.kind(), packet.sequence(), packet.amount(), packet.pathway());
        });
    }
}
