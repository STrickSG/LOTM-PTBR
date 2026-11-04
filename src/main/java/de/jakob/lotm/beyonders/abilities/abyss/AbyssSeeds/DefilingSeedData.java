package de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class DefilingSeedData extends SavedData {
    private final Map<UUID, CompoundTag> seeds = new HashMap<>();

    public static final SavedData.Factory<DefilingSeedData> FACTORY = new SavedData.Factory<>(DefilingSeedData::new, DefilingSeedData::load, null);
    public static DefilingSeedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, "defiling_seeds");
    }
    public CompoundTag getSeeds(UUID identity) {
        CompoundTag t = seeds.get(identity);
        return t == null ? new CompoundTag() : t.copy();
    }
    public void setSeeds(UUID identity, CompoundTag tag) {
        if (tag.isEmpty()) seeds.remove(identity); else seeds.put(identity, tag.copy());
        setDirty();
    }
    public List<UUID> identities() {return new ArrayList<>(seeds.keySet());}
    @Override
    public @NotNull CompoundTag save(CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        CompoundTag all = new CompoundTag();
        seeds.forEach((id, t) -> all.put(id.toString(), t));
        tag.put("seeds", all);
        return tag;
    }
    public static DefilingSeedData load(CompoundTag tag, HolderLookup.Provider registries) {
        DefilingSeedData data = new DefilingSeedData();
        CompoundTag all = tag.getCompound("seeds");
        for (String key : all.getAllKeys()) try {data.seeds.put(UUID.fromString(key), all.getCompound(key));} catch (IllegalArgumentException ignored) {}
        return data;
    }
}