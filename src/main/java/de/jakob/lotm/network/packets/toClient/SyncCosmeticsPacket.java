package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rendering.cosmetics.ClientCosmetics;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public record SyncCosmeticsPacket(UUID player, List<String> cosmetics) implements CustomPacketPayload {

    public static final Type<SyncCosmeticsPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_cosmetics"));

    public static final StreamCodec<FriendlyByteBuf, SyncCosmeticsPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncCosmeticsPacket::player,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(32)), SyncCosmeticsPacket::cosmetics,
            SyncCosmeticsPacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncCosmeticsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ClientCosmetics.set(packet.player(), packet.cosmetics()));
    }
}
