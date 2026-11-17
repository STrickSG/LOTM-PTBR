package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;


public final class StackCorruptionBonus {
    private StackCorruptionBonus() {}
    public static float bonus(LivingEntity player, String pathway) {
        int own = BeyonderData.getSequence(player, false, true);
        int[] stacks = BeyonderData.getCharStacks(player);
        String[] history = BeyonderData.getPathwayHistory(player);
        String current = BeyonderData.getPathway(player, true);
        float total = 0f;
        for (int s = 2; s < stacks.length && s <= 9; s++) {
            if (s < own || stacks[s] <= 1) continue;
            String stackPathway = history[s] != null && !history[s].isEmpty() ? history[s] : current;
            if (stackPathway.equals(pathway)) total += (float) Math.pow(0.5, s - own);
        }
        return total;
    }
}