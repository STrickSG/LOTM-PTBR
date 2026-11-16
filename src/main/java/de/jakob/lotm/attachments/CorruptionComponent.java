package de.jakob.lotm.attachments;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public class CorruptionComponent {

    public static final float METER_CAP = 100f;
    private static final float TIE_EPSILON = 0.0001f;

    private final Map<String, CorruptionTier> permanent = new LinkedHashMap<>();
    private final Map<String, Float> temporary = new LinkedHashMap<>();

    public record Conflict(String original, List<String> originalGroup, String foreign) {}

    private final Set<String> heldPathways = new LinkedHashSet<>();
    private final List<Conflict> conflicts = new ArrayList<>();

    public Set<String> getHeldPathways() { return Collections.unmodifiableSet(heldPathways); }
    public void addHeldPathway(String pathway) { heldPathways.add(pathway); }
    public void removeHeldPathway(String pathway) { heldPathways.remove(pathway); }
    public List<Conflict> getConflicts() { return Collections.unmodifiableList(conflicts); }
    public void addConflict(Conflict conflict) { conflicts.add(conflict); }
    public void removeConflict(Conflict conflict) { conflicts.remove(conflict); }

    //permanent

    public CorruptionTier getTier(String pathway) {
        return permanent.getOrDefault(pathway, CorruptionTier.NONE);
    }
    public void setTier(String pathway, CorruptionTier tier) {
        if (tier == CorruptionTier.NONE) permanent.remove(pathway);
        else permanent.put(pathway, tier);
    }
    public Map<String, CorruptionTier> getPermanent() {
        return Collections.unmodifiableMap(permanent);
    }
    public void replacePermanent(Map<String, CorruptionTier> data) {
        permanent.clear();
        data.forEach(this::setTier);
    }
    //temporary
    public void addTemporary(String pathway, float percent) {
        if (percent <= 0f) return;
        temporary.merge(pathway, percent, Float::sum);
    }
    public void reduceTemporary(String pathway, float percent) {
        if (percent <= 0f) return;
        Float current = temporary.get(pathway);
        if (current == null) return;
        float remaining = current - percent;
        if (remaining <= 0f) temporary.remove(pathway);
        else temporary.put(pathway, remaining);
    }
    public float getTemporary(String pathway) {return temporary.getOrDefault(pathway, 0f);}
    public Map<String, Float> getTemporaryView() {return Collections.unmodifiableMap(temporary);}
    public void replaceTemporary(Map<String, Float> data) {
        temporary.clear();
        temporary.putAll(data);
    }
    public void clearTemporary() {
        temporary.clear();
    }
    public void clearAll() {
        permanent.clear();
        temporary.clear();
    }
    public float getMeterValue() {
        float total = 0f;
        for (float v : temporary.values()) total += v;
        return total;
    }
    public boolean isMeterFull() {return getMeterValue() >= METER_CAP;}
    public List<String> getHighestTemporaryPathways() {
        float max = 0f;
        for (float v : temporary.values()) max = Math.max(max, v);
        List<String> result = new ArrayList<>();
        if (max <= 0f) return result;
        for (Map.Entry<String, Float> e : temporary.entrySet()) {
            if (Math.abs(e.getValue() - max) <= TIE_EPSILON) result.add(e.getKey());
        }
        return result;
    }
    //persistence
    public static final IAttachmentSerializer<CompoundTag, CorruptionComponent> SERIALIZER =
            new IAttachmentSerializer<>() {
                @Override
                public CorruptionComponent read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider lookup) {
                    CorruptionComponent component = new CorruptionComponent();
                    CompoundTag perm = tag.getCompound("permanent");
                    for (String key : perm.getAllKeys()) {
                        component.setTier(key, CorruptionTier.fromLevel(perm.getInt(key)));
                    }
                    CompoundTag temp = tag.getCompound("temporary");
                    for (String key : temp.getAllKeys()) {
                        component.addTemporary(key, temp.getFloat(key));
                    }
                    for (Tag t : tag.getList("held", Tag.TAG_STRING)) component.heldPathways.add(t.getAsString());
                    for (Tag t : tag.getList("conflicts", Tag.TAG_COMPOUND)) {
                        CompoundTag c = (CompoundTag) t;
                        List<String> group = new ArrayList<>();
                        for (Tag g : c.getList("group", Tag.TAG_STRING)) group.add(g.getAsString());
                        component.conflicts.add(new Conflict(c.getString("original"), group, c.getString("foreign")));
                    }
                    return component;
                }
                @Override
                public CompoundTag write(CorruptionComponent component, HolderLookup.Provider lookup) {
                    CompoundTag tag = new CompoundTag();
                    CompoundTag perm = new CompoundTag();
                    component.permanent.forEach((k, v) -> perm.putInt(k, v.level()));
                    tag.put("permanent", perm);
                    CompoundTag temp = new CompoundTag();
                    component.temporary.forEach(temp::putFloat);
                    tag.put("temporary", temp);
                    ListTag held = new ListTag();
                    component.heldPathways.forEach(h -> held.add(StringTag.valueOf(h)));
                    tag.put("held", held);
                    ListTag conflictList = new ListTag();
                    for (Conflict c : component.conflicts) {
                        CompoundTag ct = new CompoundTag();
                        ct.putString("original", c.original());
                        ct.putString("foreign", c.foreign());
                        ListTag group = new ListTag();
                        c.originalGroup().forEach(g -> group.add(StringTag.valueOf(g)));
                        ct.put("group", group);
                        conflictList.add(ct);
                    }
                    tag.put("conflicts", conflictList);
                    return tag;
                }
            };
}