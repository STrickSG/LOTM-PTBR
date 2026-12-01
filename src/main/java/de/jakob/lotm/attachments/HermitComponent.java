package de.jakob.lotm.attachments;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class HermitComponent implements INBTSerializable<CompoundTag> {

    public static final StreamCodec<RegistryFriendlyByteBuf, HermitComponent> STREAM_CODEC = StreamCodec.of(
            (buf, c) -> {
                buf.writeVarInt(c.knowledge);
                buf.writeVarInt(c.symbols.size());
                c.symbols.forEach((k, v) -> {
                    buf.writeUtf(k);
                    buf.writeVarInt(v);
                });
                buf.writeVarInt(c.contracts.size());
                c.contracts.forEach(buf::writeUtf);
                buf.writeByte(c.stance);
                buf.writeLong(c.myopiaUntil);
                buf.writeByte(c.stars);
            },
            buf -> {
                HermitComponent c = new HermitComponent();
                c.knowledge = buf.readVarInt();
                int n = buf.readVarInt();
                for (int i = 0; i < n; i++) c.symbols.put(buf.readUtf(), buf.readVarInt());
                n = buf.readVarInt();
                for (int i = 0; i < n; i++) c.contracts.add(buf.readUtf());
                c.stance = buf.readByte();
                c.myopiaUntil = buf.readLong();
                c.stars = buf.readByte();
                return c;
            }
    );

    private int knowledge;
    private final Set<Integer> readBooks = new HashSet<>();
    private final Set<String> priedTypes = new HashSet<>();
    private final Set<String> studiedItems = new HashSet<>();
    private final Map<String, Integer> symbols = new HashMap<>();
    private final Map<String, Integer> insight = new HashMap<>();
    private final Set<String> contracts = new LinkedHashSet<>();
    private int stance;
    private long myopiaUntil;
    private long nextPursuit;
    private int stars;

    public int knowledge() { return knowledge; }
    public void setKnowledge(int value) { knowledge = Math.max(0, value); }

    public boolean markBookRead(int hash) { return readBooks.add(hash); }
    public boolean markPried(String type) { return priedTypes.add(type); }
    public boolean hasPried(String type) { return priedTypes.contains(type); }
    public boolean markStudied(String item) { return studiedItems.add(item); }

    public int symbols(String pathway) { return symbols.getOrDefault(pathway, 0); }
    public void addSymbols(String pathway, int amount) { symbols.merge(pathway, amount, Integer::sum); }
    public Map<String, Integer> symbols() { return symbols; }

    public int insight(String key) { return insight.getOrDefault(key, 0); }
    public void setInsight(String key, int value) { insight.put(key, value); }

    public Set<String> contracts() { return contracts; }

    public int stance() { return stance; }
    public void setStance(int stance) { this.stance = stance; }

    public long myopiaUntil() { return myopiaUntil; }
    public void setMyopiaUntil(long until) { myopiaUntil = until; }

    public long nextPursuit() { return nextPursuit; }
    public void setNextPursuit(long tick) { nextPursuit = tick; }

    public int stars() { return stars; }
    public void setStars(int stars) { this.stars = stars; }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("knowledge", knowledge);
        tag.put("read_books", new IntArrayTag(readBooks.stream().mapToInt(Integer::intValue).toArray()));
        tag.put("pried", strings(priedTypes));
        tag.put("studied", strings(studiedItems));
        tag.put("contracts", strings(contracts));
        CompoundTag sym = new CompoundTag();
        symbols.forEach(sym::putInt);
        tag.put("symbols", sym);
        CompoundTag ins = new CompoundTag();
        insight.forEach(ins::putInt);
        tag.put("insight", ins);
        tag.putInt("stance", stance);
        tag.putLong("myopia_until", myopiaUntil);
        tag.putLong("next_pursuit", nextPursuit);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        knowledge = tag.getInt("knowledge");
        readBooks.clear();
        for (int h : tag.getIntArray("read_books")) readBooks.add(h);
        read(tag.getList("pried", Tag.TAG_STRING), priedTypes);
        read(tag.getList("studied", Tag.TAG_STRING), studiedItems);
        read(tag.getList("contracts", Tag.TAG_STRING), contracts);
        symbols.clear();
        CompoundTag sym = tag.getCompound("symbols");
        for (String k : sym.getAllKeys()) symbols.put(k, sym.getInt(k));
        insight.clear();
        CompoundTag ins = tag.getCompound("insight");
        for (String k : ins.getAllKeys()) insight.put(k, ins.getInt(k));
        stance = tag.getInt("stance");
        myopiaUntil = tag.getLong("myopia_until");
        nextPursuit = tag.getLong("next_pursuit");
        stars = 0;
    }

    private static ListTag strings(Set<String> set) {
        ListTag list = new ListTag();
        set.forEach(s -> list.add(StringTag.valueOf(s)));
        return list;
    }

    private static void read(ListTag list, Set<String> into) {
        into.clear();
        for (int i = 0; i < list.size(); i++) into.add(list.getString(i));
    }
}
