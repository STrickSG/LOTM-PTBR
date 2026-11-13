
package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerPlayer;

public abstract class ServingCorruptionEffects implements CorruptionEffectProvider {
    private final String pathway;
    protected ServingCorruptionEffects(String pathway) {this.pathway = pathway;}
    @Override
    public String getPathway() {return pathway;}
    @Override
    public CorruptionTier minimumTier() {return CorruptionTier.NORMAL;}
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        if (HighestSequenceHelper.isHighest(player, pathway)) return;
        ServerPlayer master = findOnlineMaster(player, pathway);
        if (master == null || master == player) return;
        allyWith(player, master);
    }
    protected void allyWith(ServerPlayer player, ServerPlayer master) {
        if (player.getData(ModAttachments.ALLY_COMPONENT).isAlly(master.getUUID())) return;
        AllyUtil.makeAllies(player, master, false);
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
    public static ServerPlayer redirectAnchorOwner(ServerPlayer owner, String pathway, CorruptionTier tier) {
        if (tier.level() < CorruptionTier.NORMAL.level()) return owner;
        if (HighestSequenceHelper.isHighest(owner, pathway)) return owner;
        ServerPlayer master = findOnlineMaster(owner, pathway);
        return master != null ? master : owner;
    }
}
