package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public abstract class ServingCorruptionEffects implements CorruptionEffectProvider {
    private final String pathway;
    private final CorruptionTier minimumTier;
    /** player -> master we allied them with. Instance-level so Sun and Hanged Man don't overwrite each other. */
    private final Map<UUID, UUID> allied = new ConcurrentHashMap<>();

    /** Serves from Normal (Sun). */
    protected ServingCorruptionEffects(String pathway) {this(pathway, CorruptionTier.NORMAL);}
    /** Serves from the given tier (Hanged Man: Minor). */
    protected ServingCorruptionEffects(String pathway, CorruptionTier minimumTier) {
        this.pathway = pathway;
        this.minimumTier = minimumTier;
    }
    @Override
    public String getPathway() {return pathway;}
    @Override
    public CorruptionTier minimumTier() {return minimumTier;}
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        if (HighestSequenceHelper.isHighest(player, pathway)) return;
        ServerPlayer master = findOnlineMaster(player, pathway);
        if (master == null || master == player) return;
        UUID previous = allied.get(player.getUUID());
        if (previous != null && !previous.equals(master.getUUID())) unally(player, previous);   // a higher master logged in
        allyWith(player, master);
    }
    protected void allyWith(ServerPlayer player, ServerPlayer master) {
        if (player.getData(ModAttachments.ALLY_COMPONENT).isAlly(master.getUUID())) return;
        AllyUtil.makeAllies(player, master, false);
        allied.put(player.getUUID(), master.getUUID());   // only alliances WE created get undone later
    }

    private void unally(ServerPlayer player, UUID masterId) {
        allied.remove(player.getUUID());
        ServerPlayer master = player.server.getPlayerList().getPlayer(masterId);
        // GUESSED NAME: use whatever AllyUtil calls "remove the alliance between these two"
        if (master != null) AllyUtil.removeAllies(player, master);
    }

    @Override
    public void reset(ServerPlayer player) {
        UUID masterId = allied.get(player.getUUID());
        if (masterId != null) unally(player, masterId);
    }

    private static ServerPlayer findOnlineMaster(ServerPlayer player, String pathway) {
        int highestSequence = HighestSequenceHelper.highestSequence(pathway);
        if (highestSequence == Integer.MAX_VALUE) return null;
        for (ServerPlayer candidate : player.server.getPlayerList().getPlayers()) {
            if (!BeyonderData.isBeyonder(candidate)) continue;
            if (!pathway.equals(BeyonderData.getPathway(candidate, true))) continue;
            if (BeyonderData.getSequence(candidate, false, true) == highestSequence) return candidate;
        }
        return null;
    }
    /** The tier from which a pathway's corruption serves its highest beyonder. */
    private static CorruptionTier requiredTier(String pathway) {
        return "hanged_man".equals(pathway) ? CorruptionTier.MINOR : CorruptionTier.NORMAL;
    }
    public static ServerPlayer redirectAnchorOwner(ServerPlayer owner, String pathway, CorruptionTier tier) {
        if (tier.level() < requiredTier(pathway).level()) return owner;
        if (HighestSequenceHelper.isHighest(owner, pathway)) return owner;
        ServerPlayer master = findOnlineMaster(owner, pathway);
        return master != null ? master : owner;
    }
}