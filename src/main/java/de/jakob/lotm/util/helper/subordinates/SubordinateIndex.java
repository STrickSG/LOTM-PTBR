package de.jakob.lotm.util.helper.subordinates;

import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

import java.util.*;

public class SubordinateIndex extends SavedData {

    private static final String DATA_NAME = "lotm_subordinates";

    public static final class Entry {
        public UUID controller;
        public String name;
        public String typeId;
        public String dimension;
        public BlockPos pos;
        public String pathway;
        public int sequence;
        public float health;
        public float maxHealth;
        public boolean followMode;
        public boolean shouldAttack;

        Entry() {}

        void update(LivingEntity entity, SubordinateComponent component) {
            this.name = entity.getDisplayName().getString();
            this.typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
            this.dimension = entity.level().dimension().location().toString();
            this.pos = entity.blockPosition();
            boolean beyonder = BeyonderData.isBeyonder(entity);
            this.pathway = beyonder ? BeyonderData.getPathway(entity) : "";
            this.sequence = beyonder ? BeyonderData.getSequence(entity) : -1;
            this.health = entity.getHealth();
            this.maxHealth = entity.getMaxHealth();
            this.followMode = component.isFollowMode();
            this.shouldAttack = component.shouldAttack();
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("controller", controller);
            tag.putString("name", name);
            tag.putString("type", typeId);
            tag.putString("dim", dimension);
            tag.putLong("pos", pos.asLong());
            tag.putString("pathway", pathway);
            tag.putInt("seq", sequence);
            tag.putFloat("hp", health);
            tag.putFloat("maxHp", maxHealth);
            tag.putBoolean("follow", followMode);
            tag.putBoolean("attack", shouldAttack);
            return tag;
        }

        static Entry load(CompoundTag tag) {
            Entry entry = new Entry();
            entry.controller = tag.getUUID("controller");
            entry.name = tag.getString("name");
            entry.typeId = tag.getString("type");
            entry.dimension = tag.getString("dim");
            entry.pos = BlockPos.of(tag.getLong("pos"));
            entry.pathway = tag.getString("pathway");
            entry.sequence = tag.getInt("seq");
            entry.health = tag.getFloat("hp");
            entry.maxHealth = tag.getFloat("maxHp");
            entry.followMode = tag.getBoolean("follow");
            entry.shouldAttack = tag.getBoolean("attack");
            return entry;
        }
    }

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();
    private final Set<UUID> pendingRelease = new HashSet<>();

    public static SubordinateIndex get(MinecraftServer server) {
        DimensionDataStorage storage = server.overworld().getDataStorage();
        return storage.computeIfAbsent(new Factory<>(SubordinateIndex::new, SubordinateIndex::load), DATA_NAME);
    }

    public void update(LivingEntity entity, SubordinateComponent component) {
        UUID controller;
        try {
            controller = UUID.fromString(component.getControllerUUID());
        } catch (IllegalArgumentException e) {
            return;
        }
        Entry entry = entries.computeIfAbsent(entity.getUUID(), id -> new Entry());
        entry.controller = controller;
        entry.update(entity, component);
        setDirty();
    }

    public void remove(UUID entity) {
        if (entries.remove(entity) != null) setDirty();
    }

    public Entry getEntry(UUID entity) {
        return entries.get(entity);
    }

    public Map<UUID, Entry> forController(UUID controller) {
        Map<UUID, Entry> result = new LinkedHashMap<>();
        for (Map.Entry<UUID, Entry> e : entries.entrySet()) {
            if (controller.equals(e.getValue().controller)) result.put(e.getKey(), e.getValue());
        }
        return result;
    }

    public Map<UUID, Entry> all() {
        return Collections.unmodifiableMap(entries);
    }

    public void markPendingRelease(UUID entity) {
        pendingRelease.add(entity);
        entries.remove(entity);
        setDirty();
    }

    public boolean consumePendingRelease(UUID entity) {
        if (pendingRelease.remove(entity)) {
            setDirty();
            return true;
        }
        return false;
    }

    public void clearPendingRelease(UUID entity) {
        if (pendingRelease.remove(entity)) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Entry> e : entries.entrySet()) {
            CompoundTag entryTag = e.getValue().save();
            entryTag.putUUID("id", e.getKey());
            list.add(entryTag);
        }
        tag.put("entries", list);
        ListTag pending = new ListTag();
        for (UUID id : pendingRelease) {
            CompoundTag idTag = new CompoundTag();
            idTag.putUUID("id", id);
            pending.add(idTag);
        }
        tag.put("pendingRelease", pending);
        return tag;
    }

    public static SubordinateIndex load(CompoundTag tag, HolderLookup.Provider registries) {
        SubordinateIndex index = new SubordinateIndex();
        for (Tag t : tag.getList("entries", Tag.TAG_COMPOUND)) {
            CompoundTag entryTag = (CompoundTag) t;
            if (!entryTag.hasUUID("id") || !entryTag.hasUUID("controller")) continue;
            index.entries.put(entryTag.getUUID("id"), Entry.load(entryTag));
        }
        for (Tag t : tag.getList("pendingRelease", Tag.TAG_COMPOUND)) {
            CompoundTag idTag = (CompoundTag) t;
            if (idTag.hasUUID("id")) index.pendingRelease.add(idTag.getUUID("id"));
        }
        return index;
    }
}
