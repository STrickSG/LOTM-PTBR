package de.jakob.lotm.attachments;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CorruptionComponent {

    public static final float METER_CAP = 100f;
    private static final float TIE_EPSILON = 0.0001f;

    private final Map<String, CorruptionTier> permanent = new LinkedHashMap<>();
    private final Map<String, Float> temporary = new LinkedHashMap<>();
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
        return temporary.getOrDefault(pathway, 0f);
    }
    public Map<String, Float> getTemporaryView() {
        return Collections.unmodifiableMap(temporary);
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
    }
    public float getMeterValue() {
        float total = 0f;
        for (float v : temporary.values()) total += v;
        return total;
    }
    public boolean isMeterFull() {
        return getMeterValue() >= METER_CAP;
    }
    public List<String> getHighestTemporaryPathways() {
        float max = 0f;
        for (float v : temporary.values()) max = Math.max(max, v);
        List<String> result = new ArrayList<>();
        if (max <= 0f) return result;
        for (Map.Entry<String, Float> e : temporary.entrySet()) if (Math.abs(e.getValue() - max) <= TIE_EPSILON) result.add(e.getKey());
        return result;
    }
    //persistence
    public static final IAttachmentSerializer<CompoundTag, CorruptionComponent> SERIALIZER =
            new IAttachmentSerializer<>() {
                @Override
                public @NotNull CorruptionComponent read(@NotNull IAttachmentHolder holder, CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
                    CorruptionComponent component = new CorruptionComponent();
                    CompoundTag perm = tag.getCompound("permanent");
                    for (String key : perm.getAllKeys()) component.setTier(key, CorruptionTier.fromLevel(perm.getInt(key)));
                    CompoundTag temp = tag.getCompound("temporary");
                    for (String key : temp.getAllKeys()) component.addTemporary(key, temp.getFloat(key));
                    return component;
                }
                @Override
                public CompoundTag write(CorruptionComponent component, HolderLookup.@NotNull Provider lookup) {
                    CompoundTag tag = new CompoundTag();
                    CompoundTag perm = new CompoundTag();
                    component.permanent.forEach((k, v) -> perm.putInt(k, v.level()));
                    tag.put("permanent", perm);
                    CompoundTag temp = new CompoundTag();
                    component.temporary.forEach(temp::putFloat);
                    tag.put("temporary", temp);
                    return tag;
                }
            };
}