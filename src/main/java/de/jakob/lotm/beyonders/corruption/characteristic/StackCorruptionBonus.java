package de.jakob.lotm.beyonders.corruption.characteristic;

import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;

public final class StackCorruptionBonus {
    private StackCorruptionBonus() {}
    public static float bonus(LivingEntity player, String pathway) {
        int own = BeyonderData.getSequence(player, false, true);
        int[] stacks = BeyonderData.getCharStacks(player);
        String[] history = BeyonderData.getPathwayHistory(player);
        String current = BeyonderData.getPathway(player, true);
        int matchingStacks = 0;
        for (int s = 2; s < stacks.length && s <= 9; s++) {
            if (s < own || stacks[s] <= 1) continue;
            String stackPathway = history[s] != null && !history[s].isEmpty() ? history[s] : current;
            if (stackPathway.equals(pathway)) matchingStacks++;
        }
        return switch (matchingStacks) {
            case 0 -> 0f;
            case 1 -> 0.05f;
            case 2 -> 0.15f;
            case 3 -> 0.30f;
            default -> 0.50f;
        };
    }
}