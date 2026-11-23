package de.jakob.lotm.attachments;

import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazedSoul;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class GrazedSoulsComponent implements INBTSerializable<CompoundTag> {

    public static final StreamCodec<RegistryFriendlyByteBuf, GrazedSoulsComponent> STREAM_CODEC = StreamCodec.of(
            (buf, component) -> ByteBufCodecs.COMPOUND_TAG.encode(buf, component.write()),
            buf -> {
                GrazedSoulsComponent component = new GrazedSoulsComponent();
                component.read(ByteBufCodecs.COMPOUND_TAG.decode(buf));
                return component;
            });

    private final List<GrazedSoul> souls = new ArrayList<>();
    private final List<UUID> led = new ArrayList<>();

    public List<GrazedSoul> souls() {
        return Collections.unmodifiableList(souls);
    }

    public int size() {
        return souls.size();
    }

    public void add(GrazedSoul soul) {
        souls.add(soul);
    }

    public void remove(UUID id) {
        souls.removeIf(soul -> soul.id().equals(id));
        led.remove(id);
    }

    @Nullable
    public GrazedSoul get(UUID id) {
        for (GrazedSoul soul : souls) {
            if (soul.id().equals(id)) return soul;
        }
        return null;
    }

    @Nullable
    public GrazedSoul active() {
        return led.isEmpty() ? null : get(led.get(led.size() - 1));
    }

    public List<GrazedSoul> ledSouls() {
        List<GrazedSoul> result = new ArrayList<>();
        for (UUID id : led) {
            GrazedSoul soul = get(id);
            if (soul != null) result.add(soul);
        }
        return result;
    }

    public boolean isLed(UUID id) {
        return led.contains(id);
    }

    public int ledCount() {
        return led.size();
    }

    public List<UUID> lead(UUID id, int max) {
        List<UUID> displaced = new ArrayList<>();
        if (get(id) == null || led.contains(id)) return displaced;
        led.add(id);
        while (led.size() > Math.max(1, max)) displaced.add(led.remove(0));
        return displaced;
    }

    public List<UUID> trim(int max) {
        List<UUID> displaced = new ArrayList<>();
        while (led.size() > Math.max(1, max)) displaced.add(led.remove(0));
        return displaced;
    }

    public void unlead(UUID id) {
        led.remove(id);
    }

    public List<UUID> unleadAll() {
        List<UUID> displaced = new ArrayList<>(led);
        led.clear();
        return displaced;
    }

    private CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        souls.forEach(soul -> list.add(soul.save()));
        tag.put("Souls", list);
        ListTag ledList = new ListTag();
        led.forEach(id -> ledList.add(NbtUtils.createUUID(id)));
        tag.put("Led", ledList);
        return tag;
    }

    private void read(CompoundTag tag) {
        souls.clear();
        ListTag list = tag.getList("Souls", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) souls.add(GrazedSoul.load(list.getCompound(i)));
        led.clear();
        if (tag.contains("Led", Tag.TAG_LIST)) {
            ListTag ledList = tag.getList("Led", Tag.TAG_INT_ARRAY);
            for (Tag entry : ledList) led.add(NbtUtils.loadUUID(entry));
        } else if (tag.hasUUID("Active")) {
            led.add(tag.getUUID("Active"));
        }
        led.removeIf(id -> get(id) == null);
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        return write();
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        read(tag);
    }
}
