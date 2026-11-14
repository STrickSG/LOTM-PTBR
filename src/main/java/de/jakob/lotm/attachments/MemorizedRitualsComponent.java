package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class MemorizedRitualsComponent implements INBTSerializable<CompoundTag> {
    public static final StreamCodec<RegistryFriendlyByteBuf, MemorizedRitualsComponent> STREAM_CODEC =
            StreamCodec.of(
                    (buf, component) -> {
                        buf.writeVarInt(component.rituals.size());
                        component.rituals.forEach(buf::writeResourceLocation);
                    },
                    buf -> {
                        MemorizedRitualsComponent component = new MemorizedRitualsComponent();
                        int size = buf.readVarInt();
                        for (int i = 0; i < size; i++) component.rituals.add(buf.readResourceLocation());
                        return component;
                    }
            );

    private final Set<ResourceLocation> rituals = new LinkedHashSet<>();

    public boolean memorize(ResourceLocation id) {
        return rituals.add(id);
    }

    public boolean hasMemorized(ResourceLocation id) {
        return rituals.contains(id);
    }

    public Set<ResourceLocation> getRituals() {
        return Collections.unmodifiableSet(rituals);
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        rituals.forEach(id -> list.add(StringTag.valueOf(id.toString())));
        tag.put("rituals", list);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        rituals.clear();
        ListTag list = tag.getList("rituals", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
            if (id != null) rituals.add(id);
        }
    }
}
