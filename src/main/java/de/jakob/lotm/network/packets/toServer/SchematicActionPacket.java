package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SchematicActionPacket(int hand, int action, int value) implements CustomPacketPayload {
    public static final Type<SchematicActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "schematic_action"));

    public static final StreamCodec<FriendlyByteBuf, SchematicActionPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SchematicActionPacket::hand,
            ByteBufCodecs.VAR_INT, SchematicActionPacket::action,
            ByteBufCodecs.VAR_INT, SchematicActionPacket::value,
            SchematicActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SchematicActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) SchematicHandler.action(player, packet.hand(), packet.action(), packet.value());
        });
    }
}
