package de.jakob.lotm.beyonders.abilities.sun.notarization.net;

import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.Contract;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record ConfirmData(int actionId, String nameA, String nameB, String itemA, String itemB, long seconds,
                          String notary, int remainingTicks, int penaltyId, boolean unless, boolean holy, BlockPos pos) {

    public static ConfirmData from(Contract c, long now) {
        return new ConfirmData(c.action.getId(), c.nameA, c.nameB, c.itemA == null ? "" : c.itemA.toString(),
                c.itemB == null ? "" : c.itemB.toString(), c.seconds, c.notaryName,
                (int) Math.max(0, c.confirmDeadline - now), c.penalty.getId(), c.unless, c.holy,
                c.pos == null ? BlockPos.ZERO : c.pos);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(actionId);
        buf.writeUtf(nameA, 64);
        buf.writeUtf(nameB, 64);
        buf.writeUtf(itemA, 256);
        buf.writeUtf(itemB, 256);
        buf.writeVarLong(seconds);
        buf.writeUtf(notary, 64);
        buf.writeVarInt(remainingTicks);
        buf.writeVarInt(penaltyId);
        buf.writeBoolean(unless);
        buf.writeBoolean(holy);
        buf.writeBlockPos(pos);
    }

    public static ConfirmData read(FriendlyByteBuf buf) {
        return new ConfirmData(buf.readVarInt(), buf.readUtf(64), buf.readUtf(64), buf.readUtf(256), buf.readUtf(256),
                buf.readVarLong(), buf.readUtf(64), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(),
                buf.readBlockPos());
    }
}
