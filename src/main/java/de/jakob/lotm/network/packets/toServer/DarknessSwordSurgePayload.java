package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.darkness.SwordOfDarknessAbility;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DarknessSwordSurgePayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DarknessSwordSurgePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "darkness_sword_surge"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DarknessSwordSurgePayload> STREAM_CODEC =
            StreamCodec.unit(new DarknessSwordSurgePayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DarknessSwordSurgePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) SwordOfDarknessAbility.surge(player);
        });
    }
}
