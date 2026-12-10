package de.jakob.lotm.beyonders.corruption.characteristic;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.HistoricalVoidComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.fool.HistoricalVoidSummoningAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.effect.cosmos.CosmosVeil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientCorruptionCache;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public final class ForeignCharacteristics {
    public enum Result { EATEN, BLOCKED }
    private ForeignCharacteristics() {}
    //reading (BeyonderData delegates here)
    public static Map<String, Integer> nonAdjChars(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return entity instanceof Player player && player.isLocalPlayer() ? ClientCorruptionCache.getNonAdjChars() : Collections.emptyMap();
        }
        return entity instanceof ServerPlayer player ? CorruptionManager.get(player).nonAdjChars() : Collections.emptyMap();
    }
    public static int grantedSequence(LivingEntity entity, Map<String, Integer> requirements) {
        int best = -1;
        for (Map.Entry<String, Integer> entry : nonAdjChars(entity).entrySet()) {
            String key = entry.getKey().startsWith("!") ? entry.getKey().substring(1) : entry.getKey();
            int split = key.lastIndexOf(':');
            if (split < 0) continue;
            Integer required = requirements.get(key.substring(0, split));
            int seq = Integer.parseInt(key.substring(split + 1));
            if (required != null && required == seq && (best == -1 || seq < best)) best = seq;
        }
        return best;
    }
    public static int strongestSequence(LivingEntity entity, String pathway, int minSeq, int maxSeq) {
        int best = -1;
        for (String raw : nonAdjChars(entity).keySet()) {
            String key = raw.startsWith("!") ? raw.substring(1) : raw;
            int split = key.lastIndexOf(':');
            if (split < 0 || !key.substring(0, split).equals(pathway)) continue;
            int seq = Integer.parseInt(key.substring(split + 1));
            if (seq >= minSeq && seq <= maxSeq && (best == -1 || seq < best)) best = seq;
        }
        return best;
    }
    public static boolean grantsAbility(LivingEntity entity, Map<String, Integer> requirements) {
        return grantedSequence(entity, requirements) >= 0;
    }
    public static boolean isBorrowingSequence(ServerPlayer player) {
        HistoricalVoidComponent data = player.getData(ModAttachments.HISTORICAL_VOID_COMPONENT.get());
        for (HistoricalVoidComponent.SummonInfo info : data.activeSummonTimes.values()) {
            if (info.type() == HistoricalVoidSummoningAbility.SummonType.SEQUENCE) return true;
        }
        return false;
    }
    public static boolean isFullyDigested(Player player) {
        return BeyonderData.getDigestionProgress(player) >= 1.0f;
    }
    //eating
    public static Result tryEat(ServerPlayer player, ItemStack stack, String pathway, int sequence) {
        if (!BeyonderData.isBeyonder(player) || sequence < 1) return Result.BLOCKED;
        if (isBorrowingSequence(player)) {
            say(player, Component.translatableWithFallback("lotmcraft.msg.foreign_characteristics.borrowed", "You cannot take this in while a Sequence is borrowed."));
            return Result.BLOCKED;
        }
        if (!isFullyDigested(player)) {
            return Result.BLOCKED;
        }

        if (sequence < BeyonderData.getSequence(player, false, true)) {
            return Result.BLOCKED;
        }

        PathwayConflicts.Outcome outcome = PathwayConflicts.onCharacteristic(player, pathway, sequence);
        switch (outcome) {
            case FATAL, IGNORED, SAME_PATHWAY, DIGESTION_REQUIRED -> { return Result.BLOCKED; }
            default -> PathwayConflicts.applyOutcome(player, outcome, pathway, sequence);
        }
        BeyonderData.setDigestionProgress(player, 0f);
        CorruptedCharacteristics.absorb(player, stack);
        say(player, switch (outcome) {
            case FIRST_NON_ADJACENT -> Component.translatableWithFallback("lotmcraft.msg.advancement_util.a_foreign_pathway_takes_root_in", "A foreign pathway takes root in you.");
            default -> Component.translatableWithFallback("lotmcraft.msg.advancement_util.the_foreign_pathway_deepens", "The foreign pathway deepens.");
        });
        return Result.EATEN;
    }

    private static void say(ServerPlayer player, net.minecraft.network.chat.MutableComponent text) {
        AbilityUtil.sendActionBar(player, text.withColor(0xa3a3ff));
    }


    //Beyonder Map text

    private static String stack(int[] row) {
        int[] shown = new int[10];
        for (int i = 0; i < 10 && i < row.length; i++) {
            shown[i] = Math.max(0, row[i] - 1);
        }
        return Arrays.toString(shown);
    }
    private static String heldAt(String[] history, String pathway) {
        List<Integer> held = new ArrayList<>();
        for (int i = history.length - 1; i >= 0; i--) if (pathway.equals(history[i])) held.add(i);   // 9 down to 0
        if (held.isEmpty()) return "never held";
        StringBuilder sb = new StringBuilder("Seq ");
        int start = held.get(0), previous = start;
        for (int i = 1; i <= held.size(); i++) {
            if (i < held.size() && held.get(i) == previous - 1) { previous = held.get(i); continue; }
            if (sb.length() > 4) sb.append(", ");
            sb.append(start == previous ? String.valueOf(start) : start + "-" + previous);
            if (i < held.size()) { start = held.get(i); previous = start; }
        }
        return sb.toString();
    }
    public static String describe(ServerPlayer player) {
        CorruptionComponent component = CorruptionManager.get(player);
        String[] history = BeyonderData.getPathwayHistory(player);
        String original = PathwayConflicts.originalPathway(history);
        String current = BeyonderData.getPathway(player, true);
        String nonAdj = component.hasNonAdj() ? component.getNonAdjPathway() : "";
        Set<String> hidden = CosmosVeil.hidden(player, component);
        Map<String, int[]> rows = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : component.adjChars().entrySet()) {
            int split = entry.getKey().lastIndexOf(':');
            rows.computeIfAbsent(entry.getKey().substring(0, split), k -> new int[11])[Integer.parseInt(entry.getKey().substring(split + 1))] += entry.getValue();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("\n--- Original pathway: ").append(original.isEmpty() ? "none" : original).append("\n");
        if (!original.isEmpty() && !original.equals(current)) {
            sb.append("--- Original adj char stack: ").append(stack(rows.getOrDefault(original, new int[11]))).append("\n");
        }
        List<String> order = new ArrayList<>();                                   // journey order, original excluded
        for (int i = history.length - 1; i >= 0; i--) {
            if (history[i] != null && !history[i].isEmpty() && !history[i].equals(original)
                    && !history[i].equals(nonAdj) && !order.contains(history[i])) order.add(history[i]);
        }
        for (String pathway : rows.keySet()) {
            if (!pathway.equals(original) && !pathway.equals(nonAdj) && !order.contains(pathway)) order.add(pathway);
        }
        if (order.isEmpty()) sb.append("--- Adj pathway: none\n");
        for (String pathway : order) {
            sb.append("--- Adj pathway: ").append(pathway).append(" (").append(heldAt(history, pathway)).append(")\n");
            sb.append("--- Adj char stack: ").append(stack(rows.getOrDefault(pathway, new int[11]))).append("\n");
        }
        if (component.hasNonAdj()) {
            sb.append("--- Non-adj pathway: ").append(component.getNonAdjPathway())
                    .append(" (taken in at Seq ").append(component.getAbsorbedAtSequence())
                    .append(", original pathway ").append(component.getOriginPathway()).append(")\n");
            sb.append("--- Non-adj char stack: ").append(stack(component.getNonAdjStacks())).append("\n");
        }
        Map<String, Float> points = component.getPermanentPoints();
        if (!points.isEmpty()) {
            StringBuilder perm = new StringBuilder();
            points.forEach((pathway, value) -> {
                if (hidden.contains(pathway)) return;
                perm.append(perm.length() > 0 ? ", " : "").append(pathway).append(" ").append(Math.round(value));
            });
            if (!perm.isEmpty()) sb.append("--- Permanent corruption (100 per tier): ").append(perm).append("\n");
        }
        return sb.toString();
    }
}