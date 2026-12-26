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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
                buf.writeVarInt(c.reenactments.size());
                c.reenactments.forEach(buf::writeUtf);
                buf.writeVarInt(c.chargesUsed.size());
                c.chargesUsed.forEach((k, v) -> {
                    buf.writeUtf(k);
                    buf.writeVarInt(v);
                });
                buf.writeVarLong(c.chargeDay);
                buf.writeUtf(c.bloodSpell);
                buf.writeVarInt(c.borrowed.size());
                c.borrowed.forEach(buf::writeUtf);
                buf.writeUtf(c.fused);
                buf.writeVarInt(c.entropy);
                buf.writeByte(c.flags);
                buf.writeVarInt(c.backups.size());
                for (Backup b : c.backups) b.write(buf);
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
                n = buf.readVarInt();
                for (int i = 0; i < n; i++) c.reenactments.add(buf.readUtf());
                n = buf.readVarInt();
                for (int i = 0; i < n; i++) c.chargesUsed.put(buf.readUtf(), buf.readVarInt());
                c.chargeDay = buf.readVarLong();
                c.bloodSpell = buf.readUtf();
                n = buf.readVarInt();
                for (int i = 0; i < n; i++) c.borrowed.add(buf.readUtf());
                c.fused = buf.readUtf();
                c.entropy = buf.readVarInt();
                c.flags = buf.readByte();
                n = buf.readVarInt();
                for (int i = 0; i < n; i++) c.backups.add(Backup.read(buf));
                return c;
            }
    );

    public static final byte FLAG_EYES_CLOSED = 1;
    public static final byte FLAG_FORESIGHT = 2;
    public static final byte FLAG_ACTIVATED_BACKUP = 4;
    public static final byte FLAG_INFORMATIZED = 8;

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
    private final Set<String> reenactments = new LinkedHashSet<>();
    private final Map<String, Integer> chargesUsed = new HashMap<>();
    private long chargeDay = -1;
    private String bloodSpell = "";
    private final List<String> borrowed = new ArrayList<>();
    private String fused = "";
    private final Map<String, Integer> witnessed = new HashMap<>();
    private int entropy;
    private long entropyDecay;
    private byte flags;
    private final List<Backup> backups = new ArrayList<>();
    private long lastConsult;
    private long hiddenRevivalDay = -1;
    private final Map<UUID, Byte> indoctrination = new HashMap<>();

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

    public Set<String> reenactments() { return reenactments; }
    public boolean knows(String reenactment) { return reenactments.contains(reenactment); }

    public int chargesUsed(String id, long day) { return day != chargeDay ? 0 : chargesUsed.getOrDefault(id, 0); }
    public void useCharge(String id, long day) {
        if (day != chargeDay) {
            chargesUsed.clear();
            chargeDay = day;
        }
        chargesUsed.merge(id, 1, Integer::sum);
    }
    public void refundCharge(String id, long day) {
        if (day != chargeDay) return;
        chargesUsed.computeIfPresent(id, (k, v) -> v <= 1 ? null : v - 1);
    }

    public String bloodSpell() { return bloodSpell; }
    public void setBloodSpell(String blood) { bloodSpell = blood == null ? "" : blood; }

    public List<String> borrowed() { return borrowed; }

    public String fused() { return fused; }
    public void setFused(String fused) { this.fused = fused == null ? "" : fused; }

    public int witnessed(String ability) { return witnessed.getOrDefault(ability, 0); }
    public void witness(String ability) { witnessed.merge(ability, 1, Integer::sum); }
    public Map<String, Integer> witnessedMap() { return witnessed; }

    public int entropy() { return entropy; }
    public void setEntropy(int entropy) { this.entropy = Math.max(0, entropy); }
    public long entropyDecay() { return entropyDecay; }
    public void setEntropyDecay(long tick) { entropyDecay = tick; }

    public boolean flag(byte flag) { return (flags & flag) != 0; }
    public void setFlag(byte flag, boolean on) { flags = (byte) (on ? flags | flag : flags & ~flag); }

    public List<Backup> backups() { return backups; }

    public long lastConsult() { return lastConsult; }
    public void setLastConsult(long day) { lastConsult = day; }

    public long hiddenRevivalDay() { return hiddenRevivalDay; }
    public void setHiddenRevivalDay(long day) { hiddenRevivalDay = day; }

    public Map<UUID, Byte> indoctrination() { return indoctrination; }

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
        tag.put("reenactments", strings(reenactments));
        CompoundTag charges = new CompoundTag();
        chargesUsed.forEach(charges::putInt);
        tag.put("charges", charges);
        tag.putLong("charge_day", chargeDay);
        tag.putString("blood", bloodSpell);
        ListTag bor = new ListTag();
        borrowed.forEach(s -> bor.add(StringTag.valueOf(s)));
        tag.put("borrowed", bor);
        tag.putString("fused", fused);
        CompoundTag wit = new CompoundTag();
        witnessed.forEach(wit::putInt);
        tag.put("witnessed", wit);
        tag.putInt("entropy", entropy);
        tag.putLong("entropy_decay", entropyDecay);
        tag.putByte("flags", (byte) (flags & ~FLAG_FORESIGHT & ~FLAG_INFORMATIZED));
        ListTag bk = new ListTag();
        backups.forEach(b -> bk.add(b.save()));
        tag.put("backups", bk);
        tag.putLong("last_consult", lastConsult);
        tag.putLong("hidden_revival", hiddenRevivalDay);
        CompoundTag ind = new CompoundTag();
        indoctrination.forEach((k, v) -> ind.putByte(k.toString(), v));
        tag.put("indoctrination", ind);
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
        read(tag.getList("reenactments", Tag.TAG_STRING), reenactments);
        chargesUsed.clear();
        CompoundTag charges = tag.getCompound("charges");
        for (String k : charges.getAllKeys()) chargesUsed.put(k, charges.getInt(k));
        chargeDay = tag.contains("charge_day") ? tag.getLong("charge_day") : -1;
        bloodSpell = tag.getString("blood");
        borrowed.clear();
        ListTag bor = tag.getList("borrowed", Tag.TAG_STRING);
        for (int i = 0; i < bor.size(); i++) borrowed.add(bor.getString(i));
        fused = tag.getString("fused");
        witnessed.clear();
        CompoundTag wit = tag.getCompound("witnessed");
        for (String k : wit.getAllKeys()) witnessed.put(k, wit.getInt(k));
        entropy = tag.getInt("entropy");
        entropyDecay = tag.getLong("entropy_decay");
        flags = tag.getByte("flags");
        backups.clear();
        ListTag bk = tag.getList("backups", Tag.TAG_COMPOUND);
        for (int i = 0; i < bk.size(); i++) backups.add(Backup.load(bk.getCompound(i)));
        lastConsult = tag.getLong("last_consult");
        hiddenRevivalDay = tag.contains("hidden_revival") ? tag.getLong("hidden_revival") : -1;
        indoctrination.clear();
        CompoundTag ind = tag.getCompound("indoctrination");
        for (String k : ind.getAllKeys()) {
            try {
                indoctrination.put(UUID.fromString(k), ind.getByte(k));
            } catch (IllegalArgumentException ignored) {
            }
        }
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

    public record Backup(String dimension, double x, double y, double z, float health, long tick) {
        void write(RegistryFriendlyByteBuf buf) {
            buf.writeUtf(dimension);
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            buf.writeFloat(health);
            buf.writeVarLong(tick);
        }

        static Backup read(RegistryFriendlyByteBuf buf) {
            return new Backup(buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readVarLong());
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("dim", dimension);
            t.putDouble("x", x);
            t.putDouble("y", y);
            t.putDouble("z", z);
            t.putFloat("hp", health);
            t.putLong("tick", tick);
            return t;
        }

        static Backup load(CompoundTag t) {
            return new Backup(t.getString("dim"), t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("hp"), t.getLong("tick"));
        }
    }
}
