package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rendering.mother.DeathDiceOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record DeathTrialPacket(int targetId, String targetName, int kind, int result, int rollTicks) implements CustomPacketPayload {

    public static final Type<DeathTrialPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "death_trial"));

    public static final StreamCodec<FriendlyByteBuf, DeathTrialPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DeathTrialPacket::targetId,
            ByteBufCodecs.STRING_UTF8, DeathTrialPacket::targetName,
            ByteBufCodecs.VAR_INT, DeathTrialPacket::kind,
            ByteBufCodecs.VAR_INT, DeathTrialPacket::result,
            ByteBufCodecs.VAR_INT, DeathTrialPacket::rollTicks,
            DeathTrialPacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DeathTrialPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> DeathDiceOverlay.push(packet.targetName(), packet.kind(), packet.result(), packet.rollTicks()));
    }
}
