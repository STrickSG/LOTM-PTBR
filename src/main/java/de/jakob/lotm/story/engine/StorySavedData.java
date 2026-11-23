package de.jakob.lotm.story.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.Map;

public final class StorySavedData extends SavedData {

    private static final String NAME = "lotmcraft_story";

    private final Map<String, StoryProgress> progress = new LinkedHashMap<>();
    private @Nullable String selectedStory;
    private final Set<String> worldSetupDone = new HashSet<>();
    /** "storyId|pathId" of walkways that are already built. */
    private final Set<String> pathsDone = new HashSet<>();
    private final Map<String, Map<String, GlobalPos>> locations = new LinkedHashMap<>();

    public static StorySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(StorySavedData::new, StorySavedData::load), NAME);
    }

    private static String key(String storyId, String groupKey) {
        return storyId + "|" + groupKey;
    }

    public @Nullable StoryProgress find(String storyId, String groupKey) {
        return progress.get(key(storyId, groupKey));
    }

    public StoryProgress getOrCreate(String storyId, String groupKey) {
        return progress.computeIfAbsent(key(storyId, groupKey), k -> {
            setDirty();
            return new StoryProgress(storyId, groupKey);
        });
    }

    public void remove(StoryProgress p) {
        progress.remove(key(p.storyId(), p.groupKey()));
        setDirty();
    }

    public Collection<StoryProgress> all() {
        return progress.values();
    }

    public @Nullable String selectedStory() {
        return selectedStory;
    }

    public void setSelectedStory(@Nullable String id) {
        this.selectedStory = id;
        setDirty();
    }

    public @Nullable GlobalPos location(String storyId, String id) {
        Map<String, GlobalPos> map = locations.get(storyId);
        return map == null ? null : map.get(id);
    }

    public Map<String, GlobalPos> locations(String storyId) {
        return locations.computeIfAbsent(storyId, k -> new LinkedHashMap<>());
    }

    public void setLocation(String storyId, String id, GlobalPos pos) {
        locations(storyId).put(id, pos);
        setDirty();
    }

    public void forgetLocation(String storyId, String id) {
        locations(storyId).keySet().removeIf(k -> k.equals(id) || k.startsWith(id + "."));
        setDirty();
    }

    public boolean isPathDone(String storyId, String pathId) {
        return pathsDone.contains(storyId + "|" + pathId);
    }

    public void setPathDone(String storyId, String pathId, boolean done) {
        if (done) pathsDone.add(storyId + "|" + pathId); else pathsDone.remove(storyId + "|" + pathId);
        setDirty();
    }

    private final Map<java.util.UUID, net.minecraft.nbt.ListTag> keptItems = new LinkedHashMap<>();

    public @Nullable net.minecraft.nbt.ListTag keptItems(java.util.UUID player) {
        return keptItems.get(player);
    }

    public void setKeptItems(java.util.UUID player, @Nullable net.minecraft.nbt.ListTag items) {
        if (items == null) keptItems.remove(player); else keptItems.put(player, items);
        setDirty();
    }

    private final Map<java.util.UUID, net.minecraft.nbt.ListTag> itemLedger = new LinkedHashMap<>();

    public net.minecraft.nbt.ListTag itemLedger(java.util.UUID player) {
        return itemLedger.computeIfAbsent(player, k -> new net.minecraft.nbt.ListTag());
    }

    private final Map<String, int[]> pathLines = new LinkedHashMap<>();

    public void setPathLine(String storyId, String pathId, int[] xz) {
        pathLines.put(storyId + "|" + pathId, xz);
        setDirty();
    }

    public @Nullable int[] pathLine(String storyId, String pathId) {
        return pathLines.get(storyId + "|" + pathId);
    }

    private final Map<String, CompoundTag> npcOrders = new LinkedHashMap<>();

    public @Nullable CompoundTag npcOrder(String tag) {
        return npcOrders.get(tag);
    }

    public void setNpcOrder(String tag, @Nullable CompoundTag order) {
        if (order == null) npcOrders.remove(tag); else npcOrders.put(tag, order);
        setDirty();
    }

    public boolean isWorldSetupDone(String storyId) {
        return worldSetupDone.contains(storyId);
    }

    public void setWorldSetupDone(String storyId, boolean done) {
        if (done) worldSetupDone.add(storyId); else worldSetupDone.remove(storyId);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (selectedStory != null) tag.putString("Selected", selectedStory);
        ListTag list = new ListTag();
        progress.values().forEach(p -> list.add(p.save()));
        tag.put("Progress", list);
        ListTag setup = new ListTag();
        worldSetupDone.forEach(id -> setup.add(StringTag.valueOf(id)));
        tag.put("WorldSetup", setup);
        ListTag pathList = new ListTag();
        pathsDone.forEach(id -> pathList.add(StringTag.valueOf(id)));
        tag.put("PathsDone", pathList);
        CompoundTag locs = new CompoundTag();
        locations.forEach((story, map) -> {
            CompoundTag storyTag = new CompoundTag();
            map.forEach((id, pos) -> {
                CompoundTag p = new CompoundTag();
                p.putString("Dim", pos.dimension().location().toString());
                p.putInt("X", pos.pos().getX());
                p.putInt("Y", pos.pos().getY());
                p.putInt("Z", pos.pos().getZ());
                storyTag.put(id, p);
            });
            locs.put(story, storyTag);
        });
        tag.put("Locations", locs);
        CompoundTag lines = new CompoundTag();
        pathLines.forEach((k, v) -> lines.putIntArray(k, v));
        tag.put("PathLines", lines);
        CompoundTag orders = new CompoundTag();
        npcOrders.forEach(orders::put);
        tag.put("NpcOrders", orders);
        CompoundTag kept = new CompoundTag();
        keptItems.forEach((uuid, items) -> kept.put(uuid.toString(), items));
        tag.put("KeptItems", kept);
        CompoundTag ledger = new CompoundTag();
        itemLedger.forEach((uuid, items) -> { if (!items.isEmpty()) ledger.put(uuid.toString(), items); });
        tag.put("ItemLedger", ledger);
        return tag;
    }

    public static StorySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        StorySavedData data = new StorySavedData();
        data.selectedStory = tag.contains("Selected") ? tag.getString("Selected") : null;
        for (Tag t : tag.getList("Progress", Tag.TAG_COMPOUND)) {
            StoryProgress p = StoryProgress.load((CompoundTag) t);
            data.progress.put(key(p.storyId(), p.groupKey()), p);
        }
        ListTag setup = tag.getList("WorldSetup", Tag.TAG_STRING);
        for (int i = 0; i < setup.size(); i++) data.worldSetupDone.add(setup.getString(i));
        ListTag pathList = tag.getList("PathsDone", Tag.TAG_STRING);
        for (int i = 0; i < pathList.size(); i++) data.pathsDone.add(pathList.getString(i));
        CompoundTag lines = tag.getCompound("PathLines");
        for (String k : lines.getAllKeys()) data.pathLines.put(k, lines.getIntArray(k));
        CompoundTag kept = tag.getCompound("KeptItems");
        for (String k : kept.getAllKeys()) {
            try { data.keptItems.put(java.util.UUID.fromString(k), kept.getList(k, Tag.TAG_COMPOUND)); } catch (IllegalArgumentException ignored) {}
        }
        CompoundTag ledger = tag.getCompound("ItemLedger");
        for (String k : ledger.getAllKeys()) {
            try { data.itemLedger.put(java.util.UUID.fromString(k), ledger.getList(k, Tag.TAG_COMPOUND)); } catch (IllegalArgumentException ignored) {}
        }
        CompoundTag orders = tag.getCompound("NpcOrders");
        for (String k : orders.getAllKeys()) data.npcOrders.put(k, orders.getCompound(k));
        CompoundTag locs = tag.getCompound("Locations");
        for (String story : locs.getAllKeys()) {
            CompoundTag storyTag = locs.getCompound(story);
            Map<String, GlobalPos> map = data.locations(story);
            for (String id : storyTag.getAllKeys()) {
                CompoundTag p = storyTag.getCompound(id);
                ResourceLocation dim = ResourceLocation.tryParse(p.getString("Dim"));
                if (dim == null) continue;
                map.put(id, GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dim), new BlockPos(p.getInt("X"), p.getInt("Y"), p.getInt("Z"))));
            }
        }
        return data;
    }
}
