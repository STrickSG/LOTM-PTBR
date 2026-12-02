package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.UnknownNullability;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class BestiaryData implements INBTSerializable<CompoundTag> {

    private final Map<String, Integer> kills = new LinkedHashMap<>();
    private final Map<String, Set<String>> seenDrops = new LinkedHashMap<>();

    public int kills(String entity) {
        return kills.getOrDefault(entity, 0);
    }

    public Map<String, Integer> allKills() {
        return kills;
    }

    public void addKill(String entity) {
        kills.merge(entity, 1, Integer::sum);
    }

    /** @return true if the item was new for this mob */
    public boolean addDrop(String entity, String item) {
        return seenDrops.computeIfAbsent(entity, k -> new LinkedHashSet<>()).add(item);
    }

    public Set<String> seenDrops(String entity) {
        return seenDrops.getOrDefault(entity, Set.of());
    }

    @Override
    public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        CompoundTag k = new CompoundTag();
        kills.forEach(k::putInt);
        tag.put("kills", k);
        CompoundTag d = new CompoundTag();
        seenDrops.forEach((entity, items) -> {
            ListTag list = new ListTag();
            items.forEach(i -> list.add(StringTag.valueOf(i)));
            d.put(entity, list);
        });
        tag.put("drops", d);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        kills.clear();
        seenDrops.clear();
        CompoundTag k = tag.getCompound("kills");
        for (String key : k.getAllKeys()) kills.put(key, k.getInt(key));
        CompoundTag d = tag.getCompound("drops");
        for (String key : d.getAllKeys()) {
            ListTag list = d.getList(key, Tag.TAG_STRING);
            Set<String> items = new LinkedHashSet<>();
            for (int i = 0; i < list.size(); i++) items.add(list.getString(i));
            seenDrops.put(key, items);
        }
    }
}
