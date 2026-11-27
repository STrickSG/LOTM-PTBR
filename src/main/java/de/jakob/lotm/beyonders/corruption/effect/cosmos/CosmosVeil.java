package de.jakob.lotm.beyonders.corruption.effect.cosmos;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class CosmosVeil {

    public static final String PATHWAY = "cosmos";
    private static final int REVEAL_SEQUENCE = 2;
    private static final String SEEN_KEY = "lotm_cosmos_seen";

    private CosmosVeil() {}

    /** Give someone Cosmos (what your command should call). */
    public static void grant(ServerPlayer player) {
        CorruptionManager.setPermanentTier(player, PATHWAY, CorruptionTier.MINOR);
    }

    public static boolean holds(CorruptionComponent component) {
        return component.getTier(PATHWAY) != CorruptionTier.NONE;
    }

    private static boolean revealed(ServerPlayer player) {
        return BeyonderData.isBeyonder(player) && BeyonderData.getSequence(player, false, true) <= REVEAL_SEQUENCE;
    }

    /** True while the full veil (Cosmos held, below Sequence 2) is hiding other corruption from this player. */
    public static boolean veiled(ServerPlayer player, CorruptionComponent component) {
        return holds(component) && !revealed(player);
    }

    /** Pathways that must not be sent to this player right now (empty once the veil lifts). */
    public static Set<String> hidden(ServerPlayer player, CorruptionComponent component) {
        if (revealed(player)) return Set.of();
        if (!holds(component)) {
            forget(player);                 // Cosmos is gone: a future one starts fresh
            return Set.of(PATHWAY);         // but progress towards it stays secret
        }
        Set<String> seen = seen(player, component);
        Set<String> hidden = new HashSet<>();
        hidden.add(PATHWAY);
        for (String pathway : component.getPermanent().keySet()) if (!seen.contains(pathway)) hidden.add(pathway);
        for (String pathway : component.getTemporaryView().keySet()) if (!seen.contains(pathway)) hidden.add(pathway);
        return hidden;
    }

    public static boolean isHidden(ServerPlayer player, String pathway) {
        return hidden(player, CorruptionManager.get(player)).contains(pathway);
    }

    /** Forget what the player could see (called when Cosmos is lost). */
    public static void forget(ServerPlayer player) {
        player.getPersistentData().remove(SEEN_KEY);
    }

    /** What the player could already see when the veil first fell. Taken once, the first time it is needed. */
    private static Set<String> seen(ServerPlayer player, CorruptionComponent component) {
        CompoundTag data = player.getPersistentData();
        Set<String> seen = new HashSet<>();
        if (data.contains(SEEN_KEY, Tag.TAG_LIST)) {
            ListTag list = data.getList(SEEN_KEY, Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) seen.add(list.getString(i));
            return seen;
        }
        for (Map.Entry<String, CorruptionTier> entry : component.getPermanent().entrySet()) {
            if (entry.getValue() != CorruptionTier.NONE && !PATHWAY.equals(entry.getKey())) seen.add(entry.getKey());
        }
        for (String pathway : component.getTemporaryView().keySet()) {
            if (!PATHWAY.equals(pathway)) seen.add(pathway);
        }
        ListTag list = new ListTag();
        for (String pathway : seen) list.add(StringTag.valueOf(pathway));
        data.put(SEEN_KEY, list);
        return seen;
    }
}