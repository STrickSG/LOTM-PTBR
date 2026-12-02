package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class CosmeticRewardComponent {
    private boolean effectDisabled = false;
    /** Per effect/cosmetic id: explicitly worn (true) or taken off (false). Missing = default (worn if owned). */
    private final Map<String, Boolean> choices = new HashMap<>();
    /** All-access players: also apply the pathway conditions of what they wear. */
    private boolean strictConditions = false;

    public boolean isEffectEnabled() {
        return !effectDisabled;
    }

    public void setEffectEnabled(boolean enabled) {
        this.effectDisabled = !enabled;
    }

    @Nullable
    public Boolean getChoice(String id) {
        return choices.get(id);
    }

    public void setChoice(String id, boolean worn) {
        choices.put(id, worn);
    }

    public boolean isStrictConditions() {
        return strictConditions;
    }

    public void setStrictConditions(boolean strict) {
        this.strictConditions = strict;
    }

    public static final IAttachmentSerializer<CompoundTag, CosmeticRewardComponent> SERIALIZER =
            new IAttachmentSerializer<>() {
                @Override
                public CosmeticRewardComponent read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider lookup) {
                    CosmeticRewardComponent component = new CosmeticRewardComponent();
                    component.effectDisabled = tag.getBoolean("effectDisabled");
                    component.strictConditions = tag.getBoolean("strictConditions");
                    CompoundTag choices = tag.getCompound("choices");
                    for (String id : choices.getAllKeys()) component.choices.put(id, choices.getBoolean(id));
                    return component;
                }

                @Override
                public CompoundTag write(CosmeticRewardComponent component, HolderLookup.Provider lookup) {
                    CompoundTag tag = new CompoundTag();
                    tag.putBoolean("effectDisabled", component.effectDisabled);
                    tag.putBoolean("strictConditions", component.strictConditions);
                    CompoundTag choices = new CompoundTag();
                    component.choices.forEach(choices::putBoolean);
                    tag.put("choices", choices);
                    return tag;
                }
            };
}
