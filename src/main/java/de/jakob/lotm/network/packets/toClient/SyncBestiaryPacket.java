package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.gui.custom.guide.bestiary.ClientBestiary;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Kills per mob ("k") and, for slain mobs only, every item they can drop ("d"). */
public record SyncBestiaryPacket(CompoundTag data) implements CustomPacketPayload {

    public static final Type<SyncBestiaryPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_bestiary"));

    public static final StreamCodec<ByteBuf, SyncBestiaryPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, SyncBestiaryPacket::data, SyncBestiaryPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncBestiaryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ClientBestiary.accept(packet.data()));
    }
}
