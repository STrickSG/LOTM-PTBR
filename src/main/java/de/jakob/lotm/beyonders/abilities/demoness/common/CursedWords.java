package de.jakob.lotm.beyonders.abilities.demoness.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CursedWords extends SavedData {

    private static final String NAME = "lotmcraft_cursed_words";

    public record Word(UUID owner, int sequence) {
    }

    private final Map<String, Map<Long, Word>> signs = new HashMap<>();

    public static CursedWords get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(CursedWords::new, CursedWords::load), NAME);
    }

    private static CursedWords load(CompoundTag tag, HolderLookup.Provider provider) {
        CursedWords data = new CursedWords();
        ListTag list = tag.getList("signs", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            data.signs.computeIfAbsent(entry.getString("dim"), k -> new HashMap<>())
                    .put(entry.getLong("pos"), new Word(entry.getUUID("owner"), entry.getInt("seq")));
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        ListTag list = new ListTag();
        signs.forEach((dim, map) -> map.forEach((pos, word) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("dim", dim);
            entry.putLong("pos", pos);
            entry.putUUID("owner", word.owner());
            entry.putInt("seq", word.sequence());
            list.add(entry);
        }));
        tag.put("signs", list);
        return tag;
    }

    public void put(String dimension, BlockPos pos, Word word) {
        signs.computeIfAbsent(dimension, k -> new HashMap<>()).put(pos.asLong(), word);
        setDirty();
    }

    @Nullable
    public Word at(String dimension, BlockPos pos) {
        Map<Long, Word> map = signs.get(dimension);
        return map == null ? null : map.get(pos.asLong());
    }

    public void remove(String dimension, BlockPos pos) {
        Map<Long, Word> map = signs.get(dimension);
        if (map != null && map.remove(pos.asLong()) != null) setDirty();
    }

    public Map<Long, Word> in(String dimension) {
        return signs.getOrDefault(dimension, Map.of());
    }
}
