package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class PathwayConflicts {
    public enum Outcome { SAME_PATHWAY, ADJACENT_ALLOWED, CONFLICT_STARTED, FATAL, DIGESTION_REQUIRED }
    private PathwayConflicts() {}
    public static boolean adjacent(String a, String b) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(a);
        return info != null && info.neighboringPathways() != null && Arrays.asList(info.neighboringPathways()).contains(b);
    }

    //entry points
    public static Outcome onCharacteristic(ServerPlayer player, String charPathway) {
        String own = BeyonderData.getPathway(player, true);
        if (!BeyonderData.isBeyonder(player) || charPathway.equals(own)) return Outcome.SAME_PATHWAY;
        int sequence = BeyonderData.getSequence(player, false, true);
        if (sequence > 2) {
            makeComplete(player, own, charPathway);
            return Outcome.FATAL;
        }
        if (BeyonderData.getDigestionProgress(player) < 1.0f) return Outcome.DIGESTION_REQUIRED;
        if (!CorruptionManager.get(player).getConflicts().isEmpty()) {
            makeComplete(player, own, charPathway);
            return Outcome.FATAL;
        }
        if (adjacent(own, charPathway)) return Outcome.ADJACENT_ALLOWED;
        startConflict(player, own, charPathway);
        return Outcome.CONFLICT_STARTED;
    }
    public static Outcome onPotion(ServerPlayer player, String potionPathway, int potionSequence) {
        if (!BeyonderData.isBeyonder(player)) return Outcome.SAME_PATHWAY;
        if (potionSequence != BeyonderData.getSequence(player, false, true) - 1) return Outcome.SAME_PATHWAY;
        return onCharacteristic(player, potionPathway);
    }
    //effects
    private static void makeComplete(ServerPlayer player, String own, String foreign) {
        CorruptionManager.setPermanentTier(player, foreign, CorruptionTier.COMPLETE);
        if (player.isAlive()) CorruptionManager.setPermanentTier(player, own, CorruptionTier.COMPLETE);
    }
    private static void startConflict(ServerPlayer player, String own, String foreign) {
        CorruptionComponent component = CorruptionManager.get(player);

        Set<String> group = mapPathways(player);
        group.remove(foreign);
        group.add(own);
        component.addConflict(new CorruptionComponent.Conflict(own, new ArrayList<>(group), foreign));
        component.addHeldPathway(foreign);
        raiseToMajor(player, own);
        raiseToMajor(player, foreign);
    }
    private static void raiseToMajor(ServerPlayer player, String pathway) {
        if (CorruptionManager.get(player).getTier(pathway).isAbove(CorruptionTier.NORMAL)) return;
        CorruptionManager.setPermanentTier(player, pathway, CorruptionTier.MAJOR);
    }
    //resolution
    public static Set<String> mapPathways(ServerPlayer player) {
        Set<String> set = new LinkedHashSet<>();
        String current = BeyonderData.getPathway(player, true);
        if (!current.isEmpty() && !current.equals(LOTMCraft.NON_BEYONDER_PATHWAY)) set.add(current);
        for (String entry : BeyonderData.getPathwayHistory(player)) {
            if (entry != null && !entry.isEmpty()) set.add(entry);
        }
        set.addAll(CorruptionManager.get(player).getHeldPathways());
        return set;
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        CorruptionComponent component = CorruptionManager.get(player);
        if (component.getConflicts().isEmpty()) return;

        Set<String> held = mapPathways(player);
        boolean changed = false;
        for (CorruptionComponent.Conflict conflict : new ArrayList<>(component.getConflicts())) {
            boolean foreignGone = !held.contains(conflict.foreign());
            boolean originalGone = conflict.originalGroup().stream().noneMatch(held::contains);
            if (!foreignGone && !originalGone) continue;
            component.removeConflict(conflict);
            component.removeHeldPathway(conflict.foreign());
            component.setTier(conflict.original(), CorruptionTier.NONE);
            component.setTier(conflict.foreign(), CorruptionTier.NONE);
            changed = true;
        }
        if (changed) CorruptionManager.sync(player);
    }
}