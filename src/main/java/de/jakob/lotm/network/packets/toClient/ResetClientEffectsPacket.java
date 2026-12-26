package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.rendering.*;
import de.jakob.lotm.rendering.moon.MoonHud;
import de.jakob.lotm.util.ClientBeyonderCache;
import de.jakob.lotm.util.data.AbilityWheelClientData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ResetClientEffectsPacket() implements CustomPacketPayload {
    public static final Type<ResetClientEffectsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "reset_client_effects"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ResetClientEffectsPacket> STREAM_CODEC =
            StreamCodec.unit(new ResetClientEffectsPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResetClientEffectsPacket payload, IPayloadContext context) {
        context.enqueueWork(ResetClientEffectsPacket::resetClientState);
    }

    /**
     * Clears every client-side ability cache. Also runs on disconnect (see ClientSessionReset), because the
     * server's logout reset packet never arrives once the connection is closing, which left passive icons
     * from one world showing in the next.
     */
    public static void resetClientState() {
        de.jakob.lotm.beyonders.abilities.core.ToggleAbility.clearClientCache();
        ClientBeyonderCache.clearCache();
        AbilityWheelClientData.clearCache();
        StatusPanelRenderer.clearCache();
        de.jakob.lotm.rendering.red_priest.RedPriestClient.clear();
        DecryptionOverlayRenderer.clearCache();
        ReplicationOverlayRenderer.clearCache();
        EyeOfDeathOverlayRenderer.clearCache();
        MarionettePanelRenderer.clearCache();
        SpectatingOverlayRenderer.clearCache();
        SpiritVisionOverlayRenderer.clearCache();
        TelepathyOverlayRenderer.clearCache();
        MoonHud.clearCache();
        DodgeIndicatorOverlay.clearCache();
    }
}