package de.jakob.lotm.beyonders.abilities.demoness.mirror;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public final class MirrorWorldData extends SavedData {

    private static final String NAME = "lotmcraft_mirror_world";

    private final Map<Integer, MirrorRoom> rooms = new HashMap<>();
    private final Map<Long, Integer> byCell = new HashMap<>();
    private final Map<String, Integer> byRealCell = new HashMap<>();
    private int nextId = 1;
    private int nextMaze;

    public static MirrorWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(MirrorWorldData::new, MirrorWorldData::load), NAME);
    }

    private static MirrorWorldData load(CompoundTag tag, HolderLookup.Provider provider) {
        MirrorWorldData data = new MirrorWorldData();
        data.nextId = Math.max(1, tag.getInt("next"));
        data.nextMaze = tag.getInt("maze");
        ListTag list = tag.getList("rooms", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) data.index(MirrorRoom.load(list.getCompound(i)));
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        tag.putInt("next", nextId);
        tag.putInt("maze", nextMaze);
        ListTag list = new ListTag();
        for (MirrorRoom room : rooms.values()) list.add(room.save());
        tag.put("rooms", list);
        return tag;
    }

    private void index(MirrorRoom room) {
        rooms.put(room.id, room);
        byCell.put(cellKey(room.cellX, room.cellZ), room.id);
        if (!room.virtual) byRealCell.put(realKey(room.dimension, MirrorWorld.realCellX(room.dimension, room.anchor), MirrorWorld.realCellZ(room.dimension, room.anchor)), room.id);
    }

    public static long cellKey(int cellX, int cellZ) {
        return ((long) cellX << 32) | (cellZ & 0xFFFFFFFFL);
    }

    public static String realKey(ResourceKey<Level> dimension, int cellX, int cellZ) {
        return dimension.location() + "|" + cellX + "|" + cellZ;
    }

    public MirrorRoom create(ResourceKey<Level> dimension, net.minecraft.core.BlockPos anchor, boolean virtual, int cellX, int cellZ,
                             net.minecraft.core.BlockPos origin) {
        MirrorRoom room = new MirrorRoom(nextId++, dimension, anchor.immutable(), virtual, cellX, cellZ, origin);
        if (!virtual) room.addMirror(anchor);
        index(room);
        setDirty();
        return room;
    }

    @Nullable
    public MirrorRoom room(int id) {
        return rooms.get(id);
    }

    @Nullable
    public MirrorRoom atCell(int cellX, int cellZ) {
        Integer id = byCell.get(cellKey(cellX, cellZ));
        return id == null ? null : rooms.get(id);
    }

    @Nullable
    public MirrorRoom forRealCell(ResourceKey<Level> dimension, int cellX, int cellZ) {
        Integer id = byRealCell.get(realKey(dimension, cellX, cellZ));
        return id == null ? null : rooms.get(id);
    }

    public boolean cellTaken(int cellX, int cellZ) {
        return byCell.containsKey(cellKey(cellX, cellZ));
    }

    public Collection<MirrorRoom> rooms() {
        return rooms.values();
    }

    public int nextMazeSlot() {
        setDirty();
        return nextMaze++;
    }
}
