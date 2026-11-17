package de.jakob.lotm.attachments;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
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

    //non-adjacent characteristics (see PathwayConflicts)

    private String nonAdjPathway = "";
    private final int[] nonAdjStacks = new int[11];
    private int nonAdjPivot = 10;
    private int absorbedAtSequence = 10;
    private String originPathway = "";
    private final List<String> nonAdjMajorPathways = new ArrayList<>();

    public boolean hasNonAdj() { return !nonAdjPathway.isEmpty(); }
    public String getNonAdjPathway() { return nonAdjPathway; }
    public int[] getNonAdjStacks() { return nonAdjStacks.clone(); }
    public int getNonAdjPivot() { return nonAdjPivot; }
    public int getAbsorbedAtSequence() { return absorbedAtSequence; }
    public String getOriginPathway() { return originPathway; }
    public List<String> getNonAdjMajorPathways() { return Collections.unmodifiableList(nonAdjMajorPathways); }

    public void startNonAdj(String pathway, int charSequence, int ownSequence, String origin, List<String> majorPathways) {
        clearNonAdj();
        nonAdjPathway = pathway;
        nonAdjStacks[charSequence] = 1;
        nonAdjPivot = charSequence;
        absorbedAtSequence = ownSequence;
        originPathway = origin;
        nonAdjMajorPathways.addAll(majorPathways);
    }
    public void addNonAdj(int charSequence) {if (hasNonAdj() && charSequence >= 0 && charSequence <= 10) nonAdjStacks[charSequence]++;}
    public void clearNonAdj() {
        nonAdjPathway = "";
        java.util.Arrays.fill(nonAdjStacks, 0);
        nonAdjPivot = 10;
        absorbedAtSequence = 10;
        originPathway = "";
        nonAdjMajorPathways.clear();
    }
    public Map<String, Integer> nonAdjChars() {
        Map<String, Integer> chars = new LinkedHashMap<>();
        if (hasNonAdj()) {
            for (int s = 0; s < nonAdjStacks.length; s++) if (nonAdjStacks[s] > 0) chars.put(nonAdjPathway + ":" + s, nonAdjStacks[s]);
        }
        for (Map.Entry<String, int[]> entry : adjStacks.entrySet()) {
            for (int s = 0; s < entry.getValue().length; s++) if (entry.getValue()[s] > 0) chars.put(entry.getKey() + ":" + s, entry.getValue()[s]);
        }
        return chars;
    }
    public Map<String, Integer> adjChars() {
        Map<String, Integer> chars = new LinkedHashMap<>();
        for (Map.Entry<String, int[]> entry : adjStacks.entrySet()) {
            for (int s = 0; s < entry.getValue().length; s++) if (entry.getValue()[s] > 0) chars.put(entry.getKey() + ":" + s, entry.getValue()[s]);
        }
        return chars;
    }
    public float permanentMeter() {
        if (!hasNonAdj()) return 0f;
        float total = 0f;
        for (int s = 0; s < nonAdjStacks.length; s++) {
            int count = nonAdjStacks[s];
            if (count == 0) continue;
            if (s == nonAdjPivot) total += (count - 1) * 100f;
            else total += count * (float) Math.min(100.0, 100.0 * Math.pow(0.5, s - nonAdjPivot));
        }
        return total;
    }
    private Map<String, Float> effectiveTemporary() {
        Map<String, Float> merged = new LinkedHashMap<>(temporary);
        float floor = permanentMeter();
        if (floor > 0f) merged.merge(nonAdjPathway, floor, Float::sum);
        adjFloors().forEach((pathway, amount) -> merged.merge(pathway, amount, Float::sum));
        return merged;
    }
    public Map<String, Float> getRawTemporary() {
        return Collections.unmodifiableMap(temporary);
    }
    //locks: corruption that cannot be lowered
    public CorruptionTier lockedFloor(String pathway) {return hasNonAdj() && nonAdjMajorPathways.contains(pathway) ? CorruptionTier.MAJOR : CorruptionTier.NONE;}
    public boolean canLower(String pathway) {return getTier(pathway).level() > lockedFloor(pathway).level();}
    //adjacent characteristics of an EARLIER pathway
    private final Map<String, int[]> adjStacks = new LinkedHashMap<>();
    private int adjSwitchSeq = 10;
    private String adjOrigin = "";

    public boolean hasAdj() { return !adjStacks.isEmpty(); }
    public String getAdjOrigin() { return adjOrigin; }

    public void addAdj(String pathway, int sequence, int switchSequence, String origin) {
        if (adjStacks.isEmpty()) {
            adjSwitchSeq = switchSequence;
            adjOrigin = origin;
        }
        adjStacks.computeIfAbsent(pathway, k -> new int[11])[sequence]++;
    }
    public void clearAdj() {
        adjStacks.clear();
        adjSwitchSeq = 10;
        adjOrigin = "";
    }
    private Map<String, Float> adjFloors() {
        Map<String, Float> floors = new LinkedHashMap<>();
        for (Map.Entry<String, int[]> entry : adjStacks.entrySet()) {
            float total = 0f;
            for (int s = 0; s < entry.getValue().length; s++) if (entry.getValue()[s] > 0) total += entry.getValue()[s] * (float) Math.min(100.0, 100.0 * Math.pow(0.5, s - adjSwitchSeq));
            if (total > 0f) floors.put(entry.getKey(), total);
        }
        return floors;
    }
    public Set<String> getHeldPathways() {
        Set<String> all = new LinkedHashSet<>(heldPathways);
        if (hasNonAdj()) all.add(nonAdjPathway);
        return Collections.unmodifiableSet(all);
    }
    public void addHeldPathway(String pathway) { heldPathways.add(pathway); }
    public void removeHeldPathway(String pathway) { heldPathways.remove(pathway); }
    public List<Conflict> getConflicts() { return Collections.unmodifiableList(conflicts); }
    public void addConflict(Conflict conflict) { conflicts.add(conflict); }
    public void removeConflict(Conflict conflict) { conflicts.remove(conflict); }
    //permanent
    public CorruptionTier getTier(String pathway) {return permanent.getOrDefault(pathway, CorruptionTier.NONE);}
    public void setTier(String pathway, CorruptionTier tier) {
        if (tier == CorruptionTier.NONE) permanent.remove(pathway);
        else permanent.put(pathway, tier);
    }
    public Map<String, CorruptionTier> getPermanent() {return Collections.unmodifiableMap(permanent);}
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
    public float getTemporary(String pathway) {return effectiveTemporary().getOrDefault(pathway, 0f);}
    public Map<String, Float> getTemporaryView() {return Collections.unmodifiableMap(effectiveTemporary());}
    public void replaceTemporary(Map<String, Float> data) {
        temporary.clear();
        temporary.putAll(data);
    }
    public void clearTemporary() {temporary.clear();}
    public void clearAll() {
        permanent.clear();
        temporary.clear();
        clearNonAdj();
        clearAdj();
    }
    public float getMeterValue() {
        float total = 0f;
        for (float v : effectiveTemporary().values()) total += v;
        return total;
    }
    public boolean isMeterFull() {return getMeterValue() >= METER_CAP;}
    public List<String> getHighestTemporaryPathways() {
        float max = 0f;
        Map<String, Float> effective = effectiveTemporary();
        for (float v : effective.values()) max = Math.max(max, v);
        List<String> result = new ArrayList<>();
        if (max <= 0f) return result;
        for (Map.Entry<String, Float> e : effective.entrySet()) if (Math.abs(e.getValue() - max) <= TIE_EPSILON) result.add(e.getKey());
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
                    CompoundTag na = tag.getCompound("nonAdj");
                    component.nonAdjPathway = na.getString("pathway");
                    int[] savedStacks = na.getIntArray("stacks");
                    System.arraycopy(savedStacks, 0, component.nonAdjStacks, 0, Math.min(savedStacks.length, 11));
                    component.nonAdjPivot = na.contains("pivot") ? na.getInt("pivot") : 10;
                    component.absorbedAtSequence = na.contains("absorbedAt") ? na.getInt("absorbedAt") : 10;
                    component.originPathway = na.getString("origin");
                    for (Tag t : na.getList("majors", Tag.TAG_STRING)) component.nonAdjMajorPathways.add(t.getAsString());
                    CompoundTag adj = tag.getCompound("adj");
                    for (String key : adj.getAllKeys()) {
                        component.adjStacks.put(key, java.util.Arrays.copyOf(adj.getIntArray(key), 11));
                    }
                    component.adjSwitchSeq = tag.contains("adjSwitch") ? tag.getInt("adjSwitch") : 10;
                    component.adjOrigin = tag.getString("adjOrigin");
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
                    CompoundTag na = new CompoundTag();
                    na.putString("pathway", component.nonAdjPathway);
                    na.put("stacks", new IntArrayTag(component.nonAdjStacks));
                    na.putInt("pivot", component.nonAdjPivot);
                    na.putInt("absorbedAt", component.absorbedAtSequence);
                    na.putString("origin", component.originPathway);
                    ListTag majors = new ListTag();
                    component.nonAdjMajorPathways.forEach(m -> majors.add(StringTag.valueOf(m)));
                    na.put("majors", majors);
                    tag.put("nonAdj", na);
                    CompoundTag adj = new CompoundTag();
                    component.adjStacks.forEach((k, v) -> adj.put(k, new IntArrayTag(v)));
                    tag.put("adj", adj);
                    tag.putInt("adjSwitch", component.adjSwitchSeq);
                    tag.putString("adjOrigin", component.adjOrigin);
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