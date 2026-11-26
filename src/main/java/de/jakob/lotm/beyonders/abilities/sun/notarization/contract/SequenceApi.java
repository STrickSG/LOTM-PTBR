package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;

public final class SequenceApi {
    private SequenceApi() {}

    public static ToIntFunction<ServerPlayer> sequenceGetter = p -> {
        int seq = de.jakob.lotm.util.BeyonderData.isBeyonder(p) ? de.jakob.lotm.util.BeyonderData.getSequence(p) : 9;
        ContractSavedData.get(p.server).setSequence(p.getUUID(), seq);
        return seq;
    };

    public static BiPredicate<ServerPlayer, ServerPlayer> allyCheck = de.jakob.lotm.util.helper.AllyUtil::areAllies;

    public static int sequenceOf(ServerPlayer p) { return sequenceGetter.applyAsInt(p); }

    public static int sequenceOf(MinecraftServer server, UUID id, int fallback) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) return sequenceOf(p);
        int saved = ContractSavedData.get(server).getSequence(id);
        return saved != 9 ? saved : fallback;
    }
}
