
package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import de.jakob.lotm.util.playerMap.PlayerMap;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class PathwayConflicts {
    public enum Outcome { SAME_PATHWAY, IGNORED, FATAL, DIGESTION_REQUIRED, FIRST_NON_ADJACENT, MORE_NON_ADJACENT }
    private PathwayConflicts() {}
    public static boolean adjacent(String a, String b) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(a);
        return info != null && info.neighboringPathways() != null && Arrays.asList(info.neighboringPathways()).contains(b);
    }
    //deciding
    public static Outcome onCharacteristic(ServerPlayer player, String charPathway, int charSequence) {
        String own = BeyonderData.getPathway(player, true);
        if (!BeyonderData.isBeyonder(player) || charPathway.equals(own)) return Outcome.SAME_PATHWAY;
        //if (true) return Outcome.IGNORED; //uncomment to disable the feature
        CorruptionComponent component = CorruptionManager.get(player);
        String nonAdjacent = component.getNonAdjPathway();
        if (!nonAdjacent.isEmpty()) {
            if (charPathway.equals(nonAdjacent)) return BeyonderData.getDigestionProgress(player) < 1.0f ? Outcome.DIGESTION_REQUIRED : Outcome.MORE_NON_ADJACENT;
            if (adjacent(own, charPathway) && !adjacent(nonAdjacent, charPathway)) return Outcome.IGNORED;
            fatal(player, charPathway);
            return Outcome.FATAL;
        }
        if (adjacent(own, charPathway)) return Outcome.IGNORED;
        if (BeyonderData.getSequence(player, false, true) > 2) {         // Sequence 9-3 cannot take in a foreign pathway
            fatal(player, charPathway);
            return Outcome.FATAL;
        }
        return BeyonderData.getDigestionProgress(player) < 1.0f ? Outcome.DIGESTION_REQUIRED : Outcome.FIRST_NON_ADJACENT;
    }
    public static Outcome onPotion(ServerPlayer player, String potionPathway, int potionSequence) {return Outcome.SAME_PATHWAY;}
    // applying
    private static void fatal(ServerPlayer player, String charPathway) {
        CorruptionManager.setPermanentTier(player, charPathway, CorruptionTier.COMPLETE);
        if (player.isAlive()) CorruptionDeathHandler.killByCorruption(player, charPathway);
    }
    public static void startNonAdjacent(ServerPlayer player, String pathway, int charSequence) {
        CorruptionComponent component = CorruptionManager.get(player);
        String own = BeyonderData.getPathway(player, true);
        Set<String> majors = new LinkedHashSet<>();
        majors.add(own);
        majors.add(pathway);
        for (String earlier : BeyonderData.getPathwayHistory(player)) if (earlier != null && !earlier.isEmpty() && !earlier.equals(LOTMCraft.NON_BEYONDER_PATHWAY)) majors.add(earlier);
        majors.remove(LOTMCraft.NON_BEYONDER_PATHWAY);
        component.startNonAdj(pathway, charSequence, BeyonderData.getSequence(player, false, true), own, new ArrayList<>(majors));
        for (String major : majors) if (!component.getTier(major).isAbove(CorruptionTier.NORMAL)) component.setTier(major, CorruptionTier.MAJOR);
        CorruptionManager.sync(player);
        syncPlayerMap(player);
    }
    public static void addNonAdjacent(ServerPlayer player, int charSequence) {
        CorruptionManager.get(player).addNonAdj(charSequence);
        CorruptionManager.sync(player);
        syncPlayerMap(player);
    }
    public static void wipeNonAdjacent(ServerPlayer player) {
        CorruptionComponent component = CorruptionManager.get(player);
        if (!component.hasNonAdj()) return;
        for (String pathway : component.getNonAdjMajorPathways()) if (component.getTier(pathway) == CorruptionTier.MAJOR) component.setTier(pathway, CorruptionTier.NONE);
        component.clearNonAdj();
        CorruptionManager.sync(player);
        syncPlayerMap(player);
    }
    //validity
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        CorruptionComponent component = CorruptionManager.get(player);
        if (!component.hasNonAdj()) return;
        boolean regressedPast = BeyonderData.getSequence(player, false, true) > component.getAbsorbedAtSequence();
        boolean pathwayChanged = !BeyonderData.getPathway(player, true).equals(component.getOriginPathway());
        if (regressedPast || pathwayChanged) wipeNonAdjacent(player);
    }
    private static void syncPlayerMap(ServerPlayer player) {
        PlayerMap.get((net.minecraft.server.level.ServerLevel) player.level())
                .syncNonAdjCharacteristics(player);
    }
}
