package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PendingAllyRemovalComponent extends SavedData {
    private static final String DATA_NAME = "lotmcraft_pending_ally_removals";
    public static final Factory<PendingAllyRemovalComponent> FACTORY = new Factory<>(PendingAllyRemovalComponent::new, PendingAllyRemovalComponent::load, null);

    private final Map<UUID, Set<UUID>> pending = new HashMap<>();

    public static PendingAllyRemovalComponent get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public void add(UUID player, UUID ally) {
        pending.computeIfAbsent(player, key -> new HashSet<>()).add(ally);
        setDirty();
    }

    public Set<UUID> take(UUID player) {
        Set<UUID> removed = pending.remove(player);
        if (removed == null) return Set.of();
        setDirty();
        return removed;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        for (Map.Entry<UUID, Set<UUID>> entry : pending.entrySet()) {
            ListTag list = new ListTag();
            for (UUID ally : entry.getValue()) list.add(StringTag.valueOf(ally.toString()));
            tag.put(entry.getKey().toString(), list);
        }
        return tag;
    }

    public static PendingAllyRemovalComponent load(CompoundTag tag, HolderLookup.Provider provider) {
        PendingAllyRemovalComponent data = new PendingAllyRemovalComponent();
        for (String key : tag.getAllKeys()) {
            Set<UUID> allies = new HashSet<>();
            for (Tag entry : tag.getList(key, Tag.TAG_STRING)) allies.add(UUID.fromString(entry.getAsString()));
            data.pending.put(UUID.fromString(key), allies);
        }
        return data;
    }
}
