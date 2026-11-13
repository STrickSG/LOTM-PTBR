package de.jakob.lotm.beyonders.corruption.effect.door;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class DoorNormalEffects implements CorruptionEffectProvider {

    private static final double RADIUS = 10.0;
    private static final int SECONDS_BEFORE_DRAIN = 120;
    private static final float DRAIN_PER_SECOND = 0.01f;

    private static final Map<UUID, Vec3> anchor = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> seconds = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "door"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public float corruptionGainBonus(ServerPlayer player, CorruptionTier tier) { return 0.10f; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        UUID id = player.getUUID();
        Vec3 here = player.position();
        Vec3 spot = anchor.get(id);
        if (spot == null || here.distanceTo(spot) > RADIUS) {
            anchor.put(id, here);
            seconds.put(id, 0);
            return;
        }
        int staying = seconds.merge(id, 1, Integer::sum);
        if (staying >= SECONDS_BEFORE_DRAIN) player.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSyncIgnoreSequence(-DRAIN_PER_SECOND, player);
    }
}
