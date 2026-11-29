package de.jakob.lotm.beyonders.corruption.ability;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CorruptionSnapshots {
    private record Snapshot(Map<String, CorruptionTier> permanent, Map<String, Float> temporary) {}
    private static final Map<UUID, Snapshot> snapshots = new ConcurrentHashMap<>();
    private CorruptionSnapshots() {}
    public static void save(LivingEntity owner) {
        CorruptionComponent c = CorruptionManager.get(owner);
        snapshots.put(owner.getUUID(), new Snapshot(new LinkedHashMap<>(c.getPermanent()), new LinkedHashMap<>(c.getRawTemporary())));
    }

    public static void restore(ServerPlayer owner) {
        Snapshot snap = snapshots.get(owner.getUUID());
        if (snap == null) return;
        CorruptionComponent c = CorruptionManager.get(owner);
        for (String pathway : new ArrayList<>(c.getPermanent().keySet())) {
            CorruptionTier target = snap.permanent().getOrDefault(pathway, CorruptionTier.NONE);
            if (target.level() < c.getTier(pathway).level() && c.canLower(pathway)) c.setTier(pathway, target);
        }
        c.clearTemporary();
        snap.temporary().forEach(c::addTemporary);
        CorruptionManager.sync(owner);
    }
}