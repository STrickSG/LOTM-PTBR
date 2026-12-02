package de.jakob.lotm.beyonders.corruption.characteristic;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.cosmos.CosmosVeil;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class PathwayConflicts {

    public enum Outcome { SAME_PATHWAY, IGNORED, FATAL, DIGESTION_REQUIRED, FIRST_NON_ADJACENT, MORE_NON_ADJACENT, ADJACENT }

    private record Gain(float pct, int lock) {}
    private static final Gain NO_GAIN = new Gain(0f, 0);

    private PathwayConflicts() {}
    public static boolean adjacent(String a, String b) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(a);

        return info != null && info.neighboringPathways() != null && Arrays.asList(info.neighboringPathways()).contains(b);
    }
    //the journey
    public static String originalPathway(String[] history) {
        for (int i = history.length - 1; i >= 0; i--) {
            if (history[i] != null && !history[i].isEmpty()) return history[i];
        }
        return "";
    }
    private static boolean inHistory(String[] history, String pathway) {
        for (String entry : history) if (pathway.equals(entry)) return true;
        return false;
    }
    public static boolean matchesHistory(ServerPlayer player, String pathway, int charSeq) {
        String[] history = BeyonderData.getPathwayHistory(player);
        if (charSeq >= 0 && charSeq < history.length && pathway.equals(history[charSeq])) return true;
        return originalPathway(history).isEmpty() && pathway.equals(BeyonderData.getPathway(player, true));
    }
    private static Gain gain(ServerPlayer player, String pathway, int charSeq) {
        String[] history = BeyonderData.getPathwayHistory(player);
        int ownSequence = BeyonderData.getSequence(player, false, true);
        if (ownSequence == 0) return NO_GAIN;

        if (pathway.equals(originalPathway(history)) && originalPathway(history).equals(BeyonderData.getPathway(player, true))
                && history[Math.min(Math.max(charSeq, 0), history.length - 1)] == null) {
            return NO_GAIN;
        }
        if (charSeq >= 0 && charSeq < history.length && pathway.equals(history[charSeq])) return NO_GAIN;
        int reference = -1;
        for (int i = Math.min(charSeq, history.length) - 1; i >= 0; i--) {
            if (pathway.equals(history[i])) { reference = i; break; }
        }
        if (reference < 0) return new Gain(0f, CorruptionTier.MAJOR.level());
        int steps = charSeq - reference;
        if (steps <= 1) return new Gain(0f, CorruptionTier.MINOR.level());
        return new Gain((float) (100.0 * Math.pow(0.5, steps - 1)), 0);
    }
    //deciding
    public static Outcome onCharacteristic(ServerPlayer player, String charPathway, int charSequence) {
        if (!BeyonderData.isBeyonder(player)) return Outcome.SAME_PATHWAY;
        String own = BeyonderData.getPathway(player, true);
        CorruptionComponent component = CorruptionManager.get(player);
        String nonAdjacent = component.getNonAdjPathway();

        // a char of the non-adj pathway is always "more non-adj", even when it is also your own pathway
        if (!nonAdjacent.isEmpty() && charPathway.equals(nonAdjacent)) {
            return BeyonderData.getDigestionProgress(player) < 1.0f ? Outcome.DIGESTION_REQUIRED : Outcome.MORE_NON_ADJACENT;
        }
        if (charPathway.equals(own)) return Outcome.SAME_PATHWAY;

        if (!nonAdjacent.isEmpty()) {
            if (!adjacent(own, charPathway) || adjacent(nonAdjacent, charPathway)) {
                fatal(player, charPathway);
                return Outcome.FATAL;
            }
        }
        if (adjacent(own, charPathway)) {
            return BeyonderData.getDigestionProgress(player) < 1.0f ? Outcome.DIGESTION_REQUIRED : Outcome.ADJACENT;
        }
        if (BeyonderData.getSequence(player, false, true) > 2) {         // non-adjacent below Sequence 2
            fatal(player, charPathway);
            return Outcome.FATAL;
        }
        return BeyonderData.getDigestionProgress(player) < 1.0f ? Outcome.DIGESTION_REQUIRED : Outcome.FIRST_NON_ADJACENT;
    }
    public static boolean onOwnCharacteristic(ServerPlayer player, String pathway, int charSequence) {
        if (matchesHistory(player, pathway, charSequence)) return false;
        Gain gain = gain(player, pathway, charSequence);
        CorruptionManager.get(player).addEaten(pathway, charSequence, BeyonderData.getSequence(player, false, true), 2, gain.pct(), gain.lock());
        CorruptionManager.sync(player);
        applyLock(player, pathway, gain.lock());
        return true;
    }
    public static Outcome onPotion(ServerPlayer player, String potionPathway, int potionSequence) {
        String own = BeyonderData.getPathway(player, true);
        int ownSequence = BeyonderData.getSequence(player, false, true);
        if (!BeyonderData.isBeyonder(player)) {
            return Outcome.SAME_PATHWAY;
        }
        // Digestion is not a gate for potions: low digestion only raises the failure chance (AdvancementUtil.calculateFailureChance)
        if (potionPathway.equals(own)) {
            return Outcome.SAME_PATHWAY;
        }

        boolean isAdjacent = adjacent(own, potionPathway);
        if (isAdjacent) {
            return Outcome.SAME_PATHWAY;
        }
        if (potionSequence != ownSequence - 1) {
            return Outcome.SAME_PATHWAY;
        }

        CorruptionComponent component = CorruptionManager.get(player);
        String nonAdjacent = component.getNonAdjPathway();

        Outcome result;

        if (!nonAdjacent.isEmpty()) {
            if (potionPathway.equals(nonAdjacent)) {
                result = Outcome.MORE_NON_ADJACENT;
            } else {
                fatal(player, potionPathway);
                result = Outcome.FATAL;
            }
        } else {
            result = Outcome.FIRST_NON_ADJACENT;
        }
        return result;
    }
    //applying
    public static void applyOutcome(ServerPlayer player, Outcome outcome, String pathway, int charSequence) {
        int ownSequence = BeyonderData.getSequence(player, false, true);
        CorruptionComponent component = CorruptionManager.get(player);
        switch (outcome) {
            case FIRST_NON_ADJACENT -> startNonAdjacent(player, pathway, charSequence);
            case MORE_NON_ADJACENT -> addNonAdjacent(player, charSequence);
            case ADJACENT -> {
                Gain gain = gain(player, pathway, charSequence);
                int kind = adjacent(BeyonderData.getPathway(player, true), pathway) || component.hasSwitchedRow(pathway) ? 0 : 1;
                component.addEaten(pathway, charSequence, ownSequence, kind, gain.pct(), gain.lock());
                CorruptionManager.sync(player);
                applyLock(player, pathway, gain.lock());
            }
            default -> { }
        }
    }
    private static void applyLock(ServerPlayer player, String pathway, int lock) {
        if (lock <= 0) return;
        CorruptionTier tier = CorruptionTier.fromLevel(lock);
        if (tier.isAbove(CorruptionManager.get(player).getTier(pathway))) {
            CorruptionManager.setPermanentTier(player, pathway, tier);
        }
    }
    public static void updateNonAdjacentOrigin(ServerPlayer player) {
        CorruptionComponent component = CorruptionManager.get(player);

        if (!component.hasNonAdj()) return;
        CorruptionManager.sync(player);
    }
    private static void fatal(ServerPlayer player, String charPathway) {
        CorruptionManager.setPermanentTier(player, charPathway, CorruptionTier.COMPLETE);
        if (player.isAlive()) CorruptionDeathHandler.killByCorruption(player, charPathway);
    }
    private static void startNonAdjacent(ServerPlayer player, String pathway, int charSequence) {
        CorruptionComponent component = CorruptionManager.get(player);
        String own = BeyonderData.getPathway(player, true);

        Set<String> majors = new LinkedHashSet<>();
        majors.add(own);
        majors.add(pathway);
        for (String earlier : BeyonderData.getPathwayHistory(player)) {
            if (earlier != null && !earlier.isEmpty() && !earlier.equals(LOTMCraft.NON_BEYONDER_PATHWAY)) majors.add(earlier);
        }
        majors.remove(LOTMCraft.NON_BEYONDER_PATHWAY);
        component.startNonAdj(pathway, charSequence, BeyonderData.getSequence(player, false, true), own, new ArrayList<>(majors));
        refreshNonAdjTier(player);
        CorruptionManager.sync(player);
        BeyonderData.playerMap.syncNonAdjCharacteristics(player);
    }
    private static void addNonAdjacent(ServerPlayer player, int charSequence) {
        CorruptionComponent component = CorruptionManager.get(player);
        component.addNonAdj(charSequence);
        refreshNonAdjTier(player);
        BeyonderData.playerMap.syncNonAdjCharacteristics(player);
        if (component.isMeterFull()) CorruptionManager.awardPermanentTier(player);
    }
    public static void wipeNonAdjacent(ServerPlayer player) {
        CorruptionComponent component = CorruptionManager.get(player);
        if (!component.hasNonAdj()) return;

        for (String pathway : component.getNonAdjMajorPathways()) {
            CorruptionTier t = component.getTier(pathway);
            if (t == CorruptionTier.MAJOR || t == CorruptionTier.NORMAL) component.setTier(pathway, CorruptionTier.NONE);
        }
        component.clearNonAdj();
        CorruptionManager.sync(player);
        BeyonderData.playerMap.syncNonAdjCharacteristics(player);
    }
    private static int topNonAdjSeq(CorruptionComponent c) {
        int[] s = c.getNonAdjStacks();
        for (int i = 0; s != null && i < Math.min(s.length, 10); i++) if (s[i] > 0) return i;
        return -1;
    }

    private static CorruptionTier floorFor(int top, int ownSeq) {
        if (top < 0) return CorruptionTier.NONE;
        return top == ownSeq + 1 ? CorruptionTier.NORMAL : CorruptionTier.MAJOR;
    }

    public static void refreshNonAdjTier(ServerPlayer player) {
        CorruptionComponent component = CorruptionManager.get(player);
        CorruptionTier floor = floorFor(topNonAdjSeq(component), BeyonderData.getSequence(player, false, true));
        if (floor == CorruptionTier.NONE) return;
        CorruptionTier old = CorruptionTier.fromLevel(component.getNonAdjFloor());
        component.setNonAdjFloor(floor.level());
        for (String pathway : component.getNonAdjMajorPathways()) {
            CorruptionTier current = component.getTier(pathway);
            if (current == CorruptionTier.COMPLETE) continue;
            boolean raise = floor.isAbove(current);
            boolean drop = current == old && old.isAbove(floor);
            if (raise || drop) CorruptionManager.setPermanentTier(player, pathway, floor);
        }
        CorruptionManager.sync(player);
    }

    //per second
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!BeyonderData.isBeyonder(player)) return;
        CorruptionComponent component = CorruptionManager.get(player);
        int sequence = BeyonderData.getSequence(player, false, true);
        int last = component.getLastSequence();
        if (sequence > last) loseCharsAbove(player, component, sequence);
        if (sequence != last && CosmosVeil.holds(component)) CorruptionManager.sync(player);
        if (sequence != last && component.hasNonAdj()) refreshNonAdjTier(player);
        component.setLastSequence(sequence);
        if (sequence == 0 && component.releaseMajorLocks()) CorruptionManager.sync(player);
        if (!component.hasNonAdj()) return;
        String now = BeyonderData.getPathway(player, true);
        boolean regressedPast = sequence > component.getAbsorbedAtSequence();
        boolean validPathway = now.equals(component.getOriginPathway()) || now.equals(component.getNonAdjPathway());
        if (regressedPast || !validPathway) wipeNonAdjacent(player);
    }
    private static void loseCharsAbove(ServerPlayer player, CorruptionComponent component, int newSequence) {
        List<CorruptionComponent.CharRecord> removed = component.purgeEatenBefore(newSequence);
        if (removed.isEmpty()) return;
        CorruptionManager.sync(player);
    }
    private static final Set<UUID> NON_ADJ_ADVANCEMENTS = ConcurrentHashMap.newKeySet();

    public static void markNonAdjAdvancement(ServerPlayer player) {
        NON_ADJ_ADVANCEMENTS.add(player.getUUID());
    }

    public static boolean isNonAdjAdvancement(ServerPlayer player) {
        return NON_ADJ_ADVANCEMENTS.contains(player.getUUID());
    }

    public static void clearNonAdjAdvancement(ServerPlayer player) {
        NON_ADJ_ADVANCEMENTS.remove(player.getUUID());
    }
}