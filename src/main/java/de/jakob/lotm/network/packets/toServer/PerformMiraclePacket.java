package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.fool.MiracleCreationAbility;
import de.jakob.lotm.beyonders.abilities.fool.miracle_creation.MiracleHandler;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PerformMiraclePacket(String miracle) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PerformMiraclePacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "perform_miracle"));

    public static final StreamCodec<FriendlyByteBuf, PerformMiraclePacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, PerformMiraclePacket::miracle,
                    PerformMiraclePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PerformMiraclePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if(!(context.player() instanceof ServerPlayer serverPlayer)) {
                return;
            }
            if(!LOTMCraft.abilityHandler.getById("miracle_creation_ability").hasAbility(serverPlayer, false))
                return;
            if(!PendingSelectionRequests.consume(serverPlayer, MiracleCreationAbility.MIRACLE_SELECTION, packet.miracle()))
                return;
            MiracleHandler.performMiracle(packet.miracle(), serverPlayer.serverLevel(), context.player());
        });
    }
}
