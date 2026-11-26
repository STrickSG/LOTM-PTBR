package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class ContractSavedData extends SavedData {
    public final Map<UUID, Contract> active = new LinkedHashMap<>();
    private final Map<UUID, Integer> sequences = new HashMap<>();
    private final Map<UUID, Contract> owed = new HashMap<>();
    private final Map<UUID, Integer> orderPoints = new HashMap<>();
    private final Map<UUID, Long> sealedUntil = new HashMap<>();
    private final Map<UUID, long[]> empowered = new HashMap<>();
    private final Set<UUID> breakers = new HashSet<>();

    public static ContractSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(ContractSavedData::new, ContractSavedData::load, null), "contractnotary_data");
    }

    public int getSequence(UUID id) { return sequences.getOrDefault(id, 9); }
    public void setSequence(UUID id, int seq) { Integer old = sequences.put(id, seq); if (old == null || old != seq) setDirty(); }

    public void owePenalty(UUID id, Contract c) { owed.put(id, c); setDirty(); }
    public Contract takeOwedPenalty(UUID id) { Contract c = owed.remove(id); if (c != null) setDirty(); return c; }

    public void addOrderPoints(UUID id, int points) { orderPoints.merge(id, points, Integer::sum); setDirty(); }
    public int orderPoints(UUID id) { return orderPoints.getOrDefault(id, 0); }
    public int totalOrderPoints() { return orderPoints.values().stream().mapToInt(Integer::intValue).sum(); }

    public void seal(UUID id, long until) { sealedUntil.merge(id, until, Math::max); setDirty(); }
    public boolean isSealed(UUID id, long now) { return sealedUntil.getOrDefault(id, 0L) > now; }
    public boolean hasSealRecord(UUID id) { return sealedUntil.containsKey(id); }
    public void clearSeal(UUID id) { if (sealedUntil.remove(id) != null) setDirty(); }

    public void markBreaker(UUID id) { if (breakers.add(id)) setDirty(); }
    public void clearBreaker(UUID id) { if (breakers.remove(id)) setDirty(); }
    public boolean isBreaker(UUID id) { return breakers.contains(id); }
    public Set<UUID> breakers() { return Collections.unmodifiableSet(breakers); }

    public void setEmpowered(UUID id, long until, int level) { empowered.put(id, new long[]{until, level}); setDirty(); }
    public int empowermentLevel(UUID id, long now) {
        long[] e = empowered.get(id);
        return e != null && e[0] > now ? (int) e[1] : 0;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        active.values().forEach(c -> list.add(c.save()));
        tag.put("active", list);
        CompoundTag s = new CompoundTag(); sequences.forEach((k, v) -> s.putInt(k.toString(), v)); tag.put("sequences", s);
        CompoundTag d = new CompoundTag(); owed.forEach((k, v) -> d.put(k.toString(), v.save())); tag.put("owed", d);
        CompoundTag o = new CompoundTag(); orderPoints.forEach((k, v) -> o.putInt(k.toString(), v)); tag.put("order", o);
        CompoundTag l = new CompoundTag(); sealedUntil.forEach((k, v) -> l.putLong(k.toString(), v)); tag.put("sealed", l);
        CompoundTag e = new CompoundTag(); empowered.forEach((k, v) -> e.putLongArray(k.toString(), v)); tag.put("empowered", e);
        ListTag br = new ListTag(); breakers.forEach(u -> br.add(net.minecraft.nbt.NbtUtils.createUUID(u))); tag.put("breakers", br);
        return tag;
    }

    public static ContractSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        ContractSavedData data = new ContractSavedData();
        for (Tag t : tag.getList("active", Tag.TAG_COMPOUND)) {
            Contract c = Contract.load((CompoundTag) t);
            if (c != null) data.active.put(c.id, c);
        }
        CompoundTag s = tag.getCompound("sequences"); for (String k : s.getAllKeys()) data.sequences.put(UUID.fromString(k), s.getInt(k));
        CompoundTag d = tag.getCompound("owed");
        for (String k : d.getAllKeys()) { Contract c = Contract.load(d.getCompound(k)); if (c != null) data.owed.put(UUID.fromString(k), c); }
        CompoundTag o = tag.getCompound("order"); for (String k : o.getAllKeys()) data.orderPoints.put(UUID.fromString(k), o.getInt(k));
        CompoundTag l = tag.getCompound("sealed"); for (String k : l.getAllKeys()) data.sealedUntil.put(UUID.fromString(k), l.getLong(k));
        CompoundTag e = tag.getCompound("empowered"); for (String k : e.getAllKeys()) data.empowered.put(UUID.fromString(k), e.getLongArray(k));
        for (Tag t : tag.getList("breakers", Tag.TAG_INT_ARRAY)) data.breakers.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
        return data;
    }
}
