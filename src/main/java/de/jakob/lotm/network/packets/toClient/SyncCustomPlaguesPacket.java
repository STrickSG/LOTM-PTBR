package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.PlagueAuthorityAbility;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record SyncCustomPlaguesPacket(List<String> names) implements CustomPacketPayload {

    public static final Type<SyncCustomPlaguesPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_custom_plagues"));

    public static final StreamCodec<FriendlyByteBuf, SyncCustomPlaguesPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SyncCustomPlaguesPacket::names,
            SyncCustomPlaguesPacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncCustomPlaguesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> PlagueAuthorityAbility.setClientPlagues(packet.names()));
    }
}
