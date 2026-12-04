package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class ExtraCharacteristics {
    private ExtraCharacteristics() {}
    public static List<Integer> eligible(ServerPlayer player) {
        int own = BeyonderData.getSequence(player, false, true);
        int[] stacks = BeyonderData.getCharStacks(player);
        List<Integer> result = new ArrayList<>();
        for (int i = 1; i < LOTMCraft.NON_BEYONDER_SEQ && i < stacks.length; i++) {
            if (own >= i) continue;
            if (i == 1 && own == 0) continue;
            if (stacks[i] >= 1) result.add(i);
        }
        return result;
    }
    @Nullable
    public static Integer pick(ServerPlayer player) {
        return pick(player, false);
    }
    public static Integer pick(ServerPlayer player, boolean skipSeq1AtSeq0) {
        List<Integer> options = new ArrayList<>(eligible(player));
        if (skipSeq1AtSeq0 && BeyonderData.getSequence(player, false, true) == 0) {
            options.removeIf(s -> s == 1);
        }
        return options.isEmpty() ? null : options.get(player.getRandom().nextInt(options.size()));
    }
    public static void consume(ServerPlayer player, int sequence) {
        int[] stacks = BeyonderData.getCharStacks(player);
        BeyonderData.setCharStack(player, stacks[sequence] - 1, sequence, true);
    }
}