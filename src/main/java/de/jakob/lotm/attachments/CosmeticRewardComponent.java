package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

public class CosmeticRewardComponent {
    private boolean effectDisabled = false;

    public boolean isEffectEnabled() {
        return !effectDisabled;
    }

    public void setEffectEnabled(boolean enabled) {
        this.effectDisabled = !enabled;
    }

    public static final IAttachmentSerializer<CompoundTag, CosmeticRewardComponent> SERIALIZER =
            new IAttachmentSerializer<>() {
                @Override
                public CosmeticRewardComponent read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider lookup) {
                    CosmeticRewardComponent component = new CosmeticRewardComponent();
                    component.effectDisabled = tag.getBoolean("effectDisabled");
                    return component;
                }

                @Override
                public CompoundTag write(CosmeticRewardComponent component, HolderLookup.Provider lookup) {
                    CompoundTag tag = new CompoundTag();
                    tag.putBoolean("effectDisabled", component.effectDisabled);
                    return tag;
                }
            };
}
