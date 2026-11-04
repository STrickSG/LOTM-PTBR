package de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class ColdBloodedSeedData extends SavedData {
    private final Map<UUID, CompoundTag> seeds = new HashMap<>();

    public static final SavedData.Factory<ColdBloodedSeedData> FACTORY = new SavedData.Factory<>(ColdBloodedSeedData::new, ColdBloodedSeedData::load, null);
    public static ColdBloodedSeedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, "cold_blooded_seeds");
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
    public static ColdBloodedSeedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ColdBloodedSeedData data = new ColdBloodedSeedData();
        CompoundTag all = tag.getCompound("seeds");
        for (String key : all.getAllKeys()) try {data.seeds.put(UUID.fromString(key), all.getCompound(key));} catch (IllegalArgumentException ignored) {}
        return data;
    }
}