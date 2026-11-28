package de.jakob.lotm.beyonders.abilities.demoness.mirror;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class MirrorRoom {

    public static final int HALF = 20;
    public static final int BELOW = 6;
    public static final int ABOVE = 14;
    public static final int MAX_MIRRORS = 48;

    public final int id;
    public final ResourceKey<Level> dimension;
    public BlockPos anchor;
    public boolean virtual;
    public final int cellX;
    public final int cellZ;
    public final BlockPos origin;
    public boolean built;
    public final List<BlockPos> mirrors = new ArrayList<>();
    public final List<Integer> links = new ArrayList<>();

    public MirrorRoom(int id, ResourceKey<Level> dimension, BlockPos anchor, boolean virtual, int cellX, int cellZ, BlockPos origin) {
        this.id = id;
        this.dimension = dimension;
        this.anchor = anchor;
        this.virtual = virtual;
        this.cellX = cellX;
        this.cellZ = cellZ;
        this.origin = origin;
    }

    public BlockPos toRoom(BlockPos real) {
        return new BlockPos(origin.getX() - (real.getX() - anchor.getX()), origin.getY() + (real.getY() - anchor.getY()), origin.getZ() + (real.getZ() - anchor.getZ()));
    }

    public Vec3 toRoom(Vec3 real) {
        return new Vec3(origin.getX() + 1 - (real.x - anchor.getX()), origin.getY() + (real.y - anchor.getY()), origin.getZ() + (real.z - anchor.getZ()));
    }

    public BlockPos toReal(BlockPos room) {
        return new BlockPos(anchor.getX() - (room.getX() - origin.getX()), anchor.getY() + (room.getY() - origin.getY()), anchor.getZ() + (room.getZ() - origin.getZ()));
    }

    public Vec3 toReal(Vec3 room) {
        return new Vec3(anchor.getX() + 1 - (room.x - origin.getX()), anchor.getY() + (room.y - origin.getY()), anchor.getZ() + (room.z - origin.getZ()));
    }

    public boolean contains(BlockPos roomPos, int margin) {
        return Math.abs(roomPos.getX() - origin.getX()) <= HALF + margin && Math.abs(roomPos.getZ() - origin.getZ()) <= HALF + margin
                && roomPos.getY() >= origin.getY() - BELOW - margin && roomPos.getY() <= origin.getY() + ABOVE + margin;
    }

    public boolean containsReal(BlockPos real) {
        return Math.abs(real.getX() - anchor.getX()) <= HALF && Math.abs(real.getZ() - anchor.getZ()) <= HALF
                && real.getY() >= anchor.getY() - BELOW && real.getY() <= anchor.getY() + ABOVE;
    }

    public void addMirror(BlockPos real) {
        if (mirrors.contains(real) || mirrors.size() >= MAX_MIRRORS) return;
        mirrors.add(real.immutable());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        tag.putString("dim", dimension.location().toString());
        tag.putLong("anchor", anchor.asLong());
        tag.putBoolean("virtual", virtual);
        tag.putInt("cx", cellX);
        tag.putInt("cz", cellZ);
        tag.putLong("origin", origin.asLong());
        tag.putBoolean("built", built);
        ListTag mirrorList = new ListTag();
        for (BlockPos mirror : mirrors) mirrorList.add(LongTag.valueOf(mirror.asLong()));
        tag.put("mirrors", mirrorList);
        tag.putIntArray("links", links);
        return tag;
    }

    public static MirrorRoom load(CompoundTag tag) {
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dim")));
        MirrorRoom room = new MirrorRoom(tag.getInt("id"), dim, BlockPos.of(tag.getLong("anchor")), tag.getBoolean("virtual"),
                tag.getInt("cx"), tag.getInt("cz"), BlockPos.of(tag.getLong("origin")));
        room.built = tag.getBoolean("built");
        ListTag mirrorList = tag.getList("mirrors", Tag.TAG_LONG);
        for (int i = 0; i < mirrorList.size(); i++) room.mirrors.add(BlockPos.of(((LongTag) mirrorList.get(i)).getAsLong()));
        for (int link : tag.getIntArray("links")) room.links.add(link);
        return room;
    }
}
