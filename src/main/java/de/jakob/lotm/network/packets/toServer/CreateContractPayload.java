package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.ContractManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record CreateContractPayload(UUID partyA, UUID partyB, int actionId, long seconds, String itemA, String itemB,
                                    int penaltyId, boolean unless, BlockPos pos) implements CustomPacketPayload {
    public static final Type<CreateContractPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "create_contract"));
    public static final StreamCodec<FriendlyByteBuf, CreateContractPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUUID(p.partyA); buf.writeUUID(p.partyB);
                buf.writeVarInt(p.actionId); buf.writeVarLong(p.seconds);
                buf.writeUtf(p.itemA, 256); buf.writeUtf(p.itemB, 256);
                buf.writeVarInt(p.penaltyId); buf.writeBoolean(p.unless); buf.writeBlockPos(p.pos);
            },
            buf -> new CreateContractPayload(buf.readUUID(), buf.readUUID(), buf.readVarInt(), buf.readVarLong(),
                    buf.readUtf(256), buf.readUtf(256), buf.readVarInt(), buf.readBoolean(), buf.readBlockPos()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(CreateContractPayload packet, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer sp) ContractManager.handleCreateRequest(sp, packet);
    }
}
