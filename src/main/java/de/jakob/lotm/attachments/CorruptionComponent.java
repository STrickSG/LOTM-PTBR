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
    private int nonAdjFloor = 0;
    public int getNonAdjFloor() { return nonAdjFloor; }
    public void setNonAdjFloor(int level) { nonAdjFloor = level; }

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
    public void addNonAdj(int charSequence) {
        if (hasNonAdj() && charSequence >= 0 && charSequence <= 10) {
            nonAdjStacks[charSequence]++;
            if (charSequence < nonAdjPivot) nonAdjPivot = charSequence;
        }
    }
    public void clearNonAdj() {
        nonAdjPathway = "";
        java.util.Arrays.fill(nonAdjStacks, 0);
        nonAdjPivot = 10;
        absorbedAtSequence = 10;
        originPathway = "";
        nonAdjMajorPathways.clear();
        nonAdjFloor = 0;
    }
    public boolean removeNonAdj(int seq) {
        if (!hasNonAdj() || seq < 0 || seq > 10 || nonAdjStacks[seq] <= 0) return false;
        nonAdjStacks[seq]--;
        nonAdjPivot = 10;
        for (int i = 0; i < nonAdjStacks.length; i++) {
            if (nonAdjStacks[i] > 0) {
                nonAdjPivot = i;
                break;
            }
        }
        return true;
    }
    public boolean nonAdjEmpty() {
        for (int n : nonAdjStacks) if (n > 0) return false;
        return true;
    }
    public Map<String, Integer> nonAdjChars() {
        Map<String, Integer> chars = new LinkedHashMap<>(adjChars());
        if (hasNonAdj()) {
            for (int s = 0; s < nonAdjStacks.length; s++) {
                if (nonAdjStacks[s] > 0) chars.put("!" + nonAdjPathway + ":" + s, nonAdjStacks[s]);   // "!" marks the non-adjacent row
            }
        }
        return chars;
    }
    public CharRecord peekLockingRecord() {
        CharRecord best = null;
        for (CharRecord r : records) {
            if (r.pathway().equals("sun") || (r.lock() <= 0 && r.pct() <= 0)) continue;
            if (best == null || r.charSeq() < best.charSeq()) best = r;
        }
        return best;
    }
    public boolean hasLockingRecord(String pathway) {
        for (CharRecord r : records) {
            if (r.pathway().equals(pathway) && (r.lock() > 0 || r.pct() > 0)) return true;
        }
        return false;
    }
    public void removeRecord(CharRecord target) {
        for (int i = 0; i < records.size(); i++) {
            CharRecord r = records.get(i);
            if (!r.equals(target)) continue;
            if (r.count() > 1) records.set(i, new CharRecord(r.pathway(), r.charSeq(), r.count() - 1, r.eatenAt(), r.kind(), r.pct(), r.lock()));
            else records.remove(i);
            return;
        }
    }
    public Map<String, Integer> adjChars() {
        Map<String, Integer> chars = new LinkedHashMap<>();
        for (CharRecord r : records) chars.merge(r.pathway() + ":" + r.charSeq(), r.count(), Integer::sum);
        return chars;
    }
    public boolean hasAdj() { return !records.isEmpty(); }
    public float permanentMeter() {
        if (!hasNonAdj()) return 0f;
        float total = 0f;
        for (int s = 0; s < nonAdjStacks.length; s++) {
            int count = nonAdjStacks[s];
            if (count == 0) continue;
            if (s == nonAdjPivot) {
                total += (count - 1) * 100f;
            } else {
                total += count * (float) Math.min(100.0, 100.0 * Math.pow(0.5, s - nonAdjPivot));
            }
        }
        return total;
    }
    private Map<String, Float> effectiveTemporary() {
        Map<String, Float> merged = new LinkedHashMap<>(temporary);
        permanentContribution().forEach((pathway, amount) -> merged.merge(pathway, amount, Float::sum));
        return merged;
    }
    public Map<String, Float> getPermanentPoints() {
        Map<String, Float> points = new LinkedHashMap<>();
        Set<String> pathways = new LinkedHashSet<>();
        for (CharRecord r : records) pathways.add(r.pathway());
        if (hasNonAdj()) { pathways.add(nonAdjPathway); pathways.addAll(nonAdjMajorPathways); }
        for (String pathway : pathways) {
            float total = lockedFloor(pathway).level() * 100f;
            for (CharRecord r : records) if (r.pathway().equals(pathway)) total += r.pct() * r.count();
            if (hasNonAdj() && pathway.equals(nonAdjPathway)) total += permanentMeter();
            if (total > 0f) points.put(pathway, total);
        }
        return points;
    }
    private Map<String, Float> permanentContribution() {
        Map<String, Float> contribution = new LinkedHashMap<>();
        getPermanentPoints().forEach((pathway, points) -> {
            float shown = points - 100f * getTier(pathway).level();
            if (shown > 0f) contribution.put(pathway, shown);
        });
        return contribution;
    }
    public Map<String, Float> getRawTemporary() {
        return Collections.unmodifiableMap(temporary);
    }

    //locks: corruption that cannot be lowered
    public CorruptionTier lockedFloor(String pathway) {
        int level = hasNonAdj() && nonAdjMajorPathways.contains(pathway) ? nonAdjFloor : 0;
        for (CharRecord r : records) {
            if (r.pathway().equals(pathway)) level = Math.max(level, r.lock());
        }
        return CorruptionTier.fromLevel(level);
    }
    public boolean canLower(String pathway) {
        return getTier(pathway).level() > lockedFloor(pathway).level();
    }

    //characteristics of OTHER pathways (your journey)
    public record CharRecord(String pathway, int charSeq, int count, int eatenAt, int kind, float pct, int lock) {}
    private final List<CharRecord> records = new ArrayList<>();
    private String stackPathway = "";
    private int lastSequence = 10;
    public String getStackPathway() { return stackPathway; }
    public void setStackPathway(String pathway) { stackPathway = pathway; }
    public int getLastSequence() { return lastSequence; }
    public void setLastSequence(int sequence) { lastSequence = sequence; }
    public boolean hasSwitchedRow(String pathway) {
        for (CharRecord r : records) if (r.kind() == 0 && r.pathway().equals(pathway)) return true;
        return false;
    }
    public void moveToSwitched(String pathway, int[] stacks) {
        for (int i = 0; i < records.size(); i++) {
            CharRecord r = records.get(i);
            if (r.kind() == 2 && r.pathway().equals(pathway)) records.set(i, new CharRecord(r.pathway(), r.charSeq(), r.count(), r.eatenAt(), 0, r.pct(), r.lock()));
        }
    }
    public int[] takeSwitched(String pathway) {
        int[] counts = null;
        List<CharRecord> kept = new ArrayList<>();
        for (CharRecord r : records) {
            if (r.pct() > 0f || r.lock() > 0) {
                kept.add(new CharRecord(r.pathway(), r.charSeq(), r.count(), r.eatenAt(), 2, r.pct(), r.lock()));
            } else {
                if (counts == null) counts = new int[11];
                counts[r.charSeq()] += r.count();
            }
        }
        records.clear();
        records.addAll(kept);
        return counts;
    }

    public void addEaten(String pathway, int charSequence, int eatenAtSequence, int kind, float pct, int lock) {
        records.add(new CharRecord(pathway, charSequence, 1, eatenAtSequence, kind, pct, lock));
    }
    public boolean releaseMajorLocks() {
        boolean any = false;
        for (int i = 0; i < records.size(); i++) {
            CharRecord r = records.get(i);
            if (r.lock() == 3) {
                records.set(i, new CharRecord(r.pathway(), r.charSeq(), r.count(), r.eatenAt(), r.kind(), r.pct(), 0));
                any = true;
            }
        }
        return any;
    }
    public List<CharRecord> purgeEatenBefore(int newSequence) {
        List<CharRecord> removed = new ArrayList<>();
        records.removeIf(r -> {
            if (r.eatenAt() < newSequence) { removed.add(r); return true; }
            return false;
        });
        return removed;
    }

    public void clearAdj() {
        records.clear();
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
    public float getTemporary(String pathway) {
        return effectiveTemporary().getOrDefault(pathway, 0f);
    }
    public Map<String, Float> getTemporaryView() {
        return Collections.unmodifiableMap(effectiveTemporary());
    }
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
        clearNonAdj();
        clearAdj();
        stackPathway = "";
        lastSequence = 10;
    }
    public float getMeterValue() {
        float total = 0f;
        for (float v : effectiveTemporary().values()) total += v;
        return total;
    }
    public boolean isMeterFull() {
        return getMeterValue() >= METER_CAP;
    }
    public List<String> getHighestTemporaryPathways() {
        float max = 0f;
        Map<String, Float> effective = effectiveTemporary();
        for (float v : effective.values()) max = Math.max(max, v);
        List<String> result = new ArrayList<>();
        if (max <= 0f) return result;
        for (Map.Entry<String, Float> e : effective.entrySet()) {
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
                    CompoundTag na = tag.getCompound("nonAdj");
                    component.nonAdjFloor = na.contains("floor") ? na.getInt("floor") : 3;
                    component.nonAdjPathway = na.getString("pathway");
                    int[] savedStacks = na.getIntArray("stacks");
                    System.arraycopy(savedStacks, 0, component.nonAdjStacks, 0, Math.min(savedStacks.length, 11));
                    component.nonAdjPivot = na.contains("pivot") ? na.getInt("pivot") : 10;
                    component.absorbedAtSequence = na.contains("absorbedAt") ? na.getInt("absorbedAt") : 10;
                    component.originPathway = na.getString("origin");
                    for (Tag t : na.getList("majors", Tag.TAG_STRING)) component.nonAdjMajorPathways.add(t.getAsString());
                    component.stackPathway = tag.getString("stackPathway");
                    component.lastSequence = tag.contains("lastSequence") ? tag.getInt("lastSequence") : 10;
                    for (Tag t : tag.getList("records", Tag.TAG_COMPOUND)) {
                        CompoundTag r = (CompoundTag) t;
                        component.records.add(new CharRecord(r.getString("pathway"), r.getInt("charSeq"), r.getInt("count"),
                                r.getInt("eatenAt"), r.getInt("kind"), r.getFloat("pct"), r.getInt("lock")));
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
                    CompoundTag na = new CompoundTag();
                    na.putString("pathway", component.nonAdjPathway);
                    na.put("stacks", new IntArrayTag(component.nonAdjStacks));
                    na.putInt("pivot", component.nonAdjPivot);
                    na.putInt("absorbedAt", component.absorbedAtSequence);
                    na.putString("origin", component.originPathway);
                    ListTag majors = new ListTag();
                    component.nonAdjMajorPathways.forEach(m -> majors.add(StringTag.valueOf(m)));
                    na.put("majors", majors);
                    na.putInt("floor", component.nonAdjFloor);
                    tag.put("nonAdj", na);
                    tag.putString("stackPathway", component.stackPathway);
                    tag.putInt("lastSequence", component.lastSequence);
                    ListTag recordList = new ListTag();
                    for (CharRecord r : component.records) {
                        CompoundTag rt = new CompoundTag();
                        rt.putString("pathway", r.pathway());
                        rt.putInt("charSeq", r.charSeq());
                        rt.putInt("count", r.count());
                        rt.putInt("eatenAt", r.eatenAt());
                        rt.putInt("kind", r.kind());
                        rt.putFloat("pct", r.pct());
                        rt.putInt("lock", r.lock());
                        recordList.add(rt);
                    }
                    tag.put("records", recordList);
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