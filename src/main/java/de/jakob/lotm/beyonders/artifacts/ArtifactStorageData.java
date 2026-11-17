package de.jakob.lotm.beyonders.artifacts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

public class ArtifactStorageData extends SavedData {

    private final Set<BlockPos> containers = new HashSet<>();
    private final Set<BlockPos> formations = new HashSet<>();

    public static final SavedData.Factory<ArtifactStorageData> FACTORY =
            new SavedData.Factory<>(ArtifactStorageData::new, ArtifactStorageData::load, null);

    public static ArtifactStorageData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "artifact_storage");
    }

    public static ArtifactStorageData load(CompoundTag tag, HolderLookup.Provider registries) {
        ArtifactStorageData data = new ArtifactStorageData();
        for (long pos : tag.getLongArray("containers")) data.containers.add(BlockPos.of(pos));
        for (long pos : tag.getLongArray("formations")) data.formations.add(BlockPos.of(pos));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("containers", containers.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putLongArray("formations", formations.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }

    public Set<BlockPos> getContainers() {
        return Set.copyOf(containers);
    }

    public void add(BlockPos pos) {
        if (containers.add(pos.immutable())) setDirty();
    }

    public void remove(BlockPos pos) {
        if (containers.remove(pos)) setDirty();
    }

    public Set<BlockPos> getFormations() {
        return Set.copyOf(formations);
    }

    public void addFormation(BlockPos pos) {
        if (formations.add(pos.immutable())) setDirty();
    }

    public void removeFormation(BlockPos pos) {
        if (formations.remove(pos)) setDirty();
    }
}
