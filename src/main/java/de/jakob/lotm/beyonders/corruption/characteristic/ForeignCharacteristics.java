package de.jakob.lotm.beyonders.corruption.characteristic;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.PathwayConflicts;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientCorruptionCache;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

public final class ForeignCharacteristics {
    public enum Result { EATEN, BLOCKED }
    private ForeignCharacteristics() {}
    //reading
    public static Map<String, Integer> nonAdjChars(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return entity instanceof Player player && player.isLocalPlayer()
                    ? ClientCorruptionCache.getNonAdjChars() : Collections.emptyMap();
        }
        return entity instanceof ServerPlayer player ? CorruptionManager.get(player).nonAdjChars() : Collections.emptyMap();
    }
    public static boolean grantsAbility(LivingEntity entity, Map<String, Integer> requirements) {
        for (Map.Entry<String, Integer> entry : nonAdjChars(entity).entrySet()) {
            int split = entry.getKey().lastIndexOf(':');
            if (split < 0) continue;
            Integer required = requirements.get(entry.getKey().substring(0, split));
            if (required != null && required == Integer.parseInt(entry.getKey().substring(split + 1))) return true;
        }
        return false;
    }
    //eating
    public static Result tryEat(ServerPlayer player, ItemStack stack, String pathway, int sequence) {
        if (!BeyonderData.isBeyonder(player) || sequence < 1) return Result.BLOCKED;
        if (sequence < BeyonderData.getSequence(player, false, true)) {
            return Result.BLOCKED;
        }
        PathwayConflicts.Outcome outcome = PathwayConflicts.onCharacteristic(player, pathway, sequence);
        switch (outcome) {
            case FATAL, IGNORED, SAME_PATHWAY -> { return Result.BLOCKED; }
            case DIGESTION_REQUIRED -> { say(player, "You must be fully digested."); return Result.BLOCKED; }
            case FIRST_NON_ADJACENT -> PathwayConflicts.startNonAdjacent(player, pathway, sequence);
            case MORE_NON_ADJACENT -> PathwayConflicts.addNonAdjacent(player, sequence);
        }
        BeyonderData.setDigestionProgress(player, 0f);
        CorruptedCharacteristics.absorb(player, stack);
        if (CorruptionManager.get(player).isMeterFull()) {
            CorruptionManager.awardPermanentTier(player);
            return Result.EATEN;
        }
        say(player, outcome == PathwayConflicts.Outcome.FIRST_NON_ADJACENT ? "A foreign pathway takes root in you." : "The foreign pathway deepens.");
        return Result.EATEN;
    }
    private static void say(ServerPlayer player, String text) {AbilityUtil.sendActionBar(player, Component.literal(text).withColor(0xa3a3ff));}
    //Beyonder Map text
    public static String describe(ServerPlayer player) {
        CorruptionComponent component = CorruptionManager.get(player);
        if (!component.hasNonAdj()) return "--- Non-adj char stack: none\n";
        StringBuilder sb = new StringBuilder();
        sb.append("\n--- Non-adj pathway: ").append(component.getNonAdjPathway())
                .append(" (taken in at Seq ").append(component.getAbsorbedAtSequence())
                .append(", original pathway ").append(component.getOriginPathway()).append(")\n");
        sb.append("--- Non-adj char stack: ").append(Arrays.toString(Arrays.copyOfRange(component.getNonAdjStacks(), 0, 10))).append("\n");
        sb.append("--- Conflict corruption (Major): ").append(String.join(", ", component.getNonAdjMajorPathways())).append("\n");
        sb.append("--- Permanent meter: ").append(Math.round(component.permanentMeter())).append("%\n");
        return sb.toString();
    }
    public static int getNonAdjCount(LivingEntity entity, String pathway, int sequence) {
        String key = pathway + ":" + sequence;
        return nonAdjChars(entity).getOrDefault(key, 0);
    }
}