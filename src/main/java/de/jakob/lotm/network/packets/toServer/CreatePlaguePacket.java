package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.PlagueAuthorityAbility;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** A plague designed in the Plague Authority menu; {@code values} follow {@code CustomPlague.Stat} order. */
public record CreatePlaguePacket(String name, List<Integer> values) implements CustomPacketPayload {

    public static final Type<CreatePlaguePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "create_plague"));

    public static final StreamCodec<FriendlyByteBuf, CreatePlaguePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CreatePlaguePacket::name,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), CreatePlaguePacket::values,
            CreatePlaguePacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CreatePlaguePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) PlagueAuthorityAbility.createPlague(player, packet.name(), packet.values());
        });
    }
}
