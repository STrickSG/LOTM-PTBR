package de.jakob.lotm.beyonders.abilities.paragon.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class MythicalArtData extends SavedData {
    private static final String NAME = "lotmcraft_mythical_art";

    public record Art(String dimension, BlockPos pos, String emotion, String creator, int facing) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("dimension", dimension);
            tag.putLong("pos", pos.asLong());
            tag.putString("emotion", emotion);
            tag.putString("creator", creator);
            tag.putInt("facing", facing);
            return tag;
        }

        static Art load(CompoundTag tag) {
            return new Art(tag.getString("dimension"), BlockPos.of(tag.getLong("pos")), tag.getString("emotion"), tag.getString("creator"), tag.getInt("facing"));
        }

        public String key() {
            return dimension + "|" + pos.asLong();
        }
    }

    public final Map<String, Art> noteBlocks = new LinkedHashMap<>();
    public final Map<String, Art> jukeboxes = new LinkedHashMap<>();
    public final Map<UUID, Art> doors = new LinkedHashMap<>();

    public static MythicalArtData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(MythicalArtData::new, MythicalArtData::load, null), NAME);
    }

    private static MythicalArtData load(CompoundTag tag, HolderLookup.Provider provider) {
        MythicalArtData data = new MythicalArtData();
        for (Tag entry : tag.getList("notes", Tag.TAG_COMPOUND)) {
            Art art = Art.load((CompoundTag) entry);
            data.noteBlocks.put(art.key(), art);
        }
        for (Tag entry : tag.getList("jukeboxes", Tag.TAG_COMPOUND)) {
            Art art = Art.load((CompoundTag) entry);
            data.jukeboxes.put(art.key(), art);
        }
        for (Tag entry : tag.getList("doors", Tag.TAG_COMPOUND)) {
            CompoundTag compound = (CompoundTag) entry;
            data.doors.put(compound.getUUID("id"), Art.load(compound));
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        ListTag notes = new ListTag();
        for (Art art : noteBlocks.values()) notes.add(art.save());
        ListTag boxes = new ListTag();
        for (Art art : jukeboxes.values()) boxes.add(art.save());
        ListTag doorList = new ListTag();
        for (Map.Entry<UUID, Art> entry : doors.entrySet()) {
            CompoundTag compound = entry.getValue().save();
            compound.putUUID("id", entry.getKey());
            doorList.add(compound);
        }
        tag.put("notes", notes);
        tag.put("jukeboxes", boxes);
        tag.put("doors", doorList);
        return tag;
    }
}
