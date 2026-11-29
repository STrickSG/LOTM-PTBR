package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.PlayableMythicalCreatures;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MythicalCreatureChoicePacket(boolean accept) implements CustomPacketPayload {
    public static final Type<MythicalCreatureChoicePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mythical_creature_choice"));

    public static final StreamCodec<FriendlyByteBuf, MythicalCreatureChoicePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, MythicalCreatureChoicePacket::accept,
            MythicalCreatureChoicePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MythicalCreatureChoicePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                PlayableMythicalCreatures.onChoice(player, packet.accept());
            }
        });
    }
}
