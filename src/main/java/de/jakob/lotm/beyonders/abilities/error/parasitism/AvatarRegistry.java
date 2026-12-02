package de.jakob.lotm.beyonders.abilities.error.parasitism;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class AvatarRegistry extends SavedData {

    private static final String NAME = "lotmcraft_parasite_avatars";

    private final Map<UUID, LinkedHashMap<UUID, Record>> avatars = new HashMap<>();
    /** Characteristics owed to owners who were offline when their worm or avatar gave one back. */
    private final Map<UUID, List<Refund>> refunds = new HashMap<>();

    public static AvatarRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(AvatarRegistry::new, AvatarRegistry::load, null), NAME);
    }

    public record Refund(String pathway, int sequence) {}

    public static class Record {
        public UUID id;
        @Nullable public UUID hostId;
        public ParasiteStage stage = ParasiteStage.INITIAL;
        public String charPathway = ParasiteState.NONE;
        public int charSeq = ParasiteState.NO_SEQ;
        public String hostPathway = ParasiteState.NONE;
        public int hostSeq = ParasiteState.NO_SEQ;
        public String name = "";
        public String typeKey = "";
        public String dim = "minecraft:overworld";
        public double x, y, z;
        public ParasiteStage.Movement movement = ParasiteStage.Movement.FOLLOW;
        public ParasiteStage.Stance stance = ParasiteStage.Stance.DEFENSIVE;
        @Nullable public BlockPos moveTarget;
        public boolean pendingDeepen;
        public float progress;

        public boolean hasCharacteristic() {
            return !ParasiteState.NONE.equals(charPathway) && charSeq >= 1 && charSeq <= 9;
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", id);
            if (hostId != null) tag.putUUID("host", hostId);
            tag.putString("stage", stage.name());
            tag.putString("charPathway", charPathway);
            tag.putInt("charSeq", charSeq);
            tag.putString("hostPathway", hostPathway);
            tag.putInt("hostSeq", hostSeq);
            tag.putString("name", name);
            tag.putString("type", typeKey);
            tag.putString("dim", dim);
            tag.putDouble("x", x);
            tag.putDouble("y", y);
            tag.putDouble("z", z);
            tag.putString("movement", movement.name());
            tag.putString("stance", stance.name());
            if (moveTarget != null) tag.putLong("moveTarget", moveTarget.asLong());
            tag.putBoolean("pendingDeepen", pendingDeepen);
            return tag;
        }

        static Record load(CompoundTag tag) {
            Record record = new Record();
            record.id = tag.getUUID("id");
            record.hostId = tag.hasUUID("host") ? tag.getUUID("host") : null;
            record.stage = ParasiteStage.byName(tag.getString("stage"));
            record.charPathway = tag.getString("charPathway");
            record.charSeq = tag.getInt("charSeq");
            record.hostPathway = tag.getString("hostPathway");
            record.hostSeq = tag.getInt("hostSeq");
            record.name = tag.getString("name");
            record.typeKey = tag.getString("type");
            record.dim = tag.getString("dim");
            record.x = tag.getDouble("x");
            record.y = tag.getDouble("y");
            record.z = tag.getDouble("z");
            record.movement = ParasiteStage.Movement.byName(tag.getString("movement"));
            record.stance = ParasiteStage.Stance.byName(tag.getString("stance"));
            record.moveTarget = tag.contains("moveTarget") ? BlockPos.of(tag.getLong("moveTarget")) : null;
            record.pendingDeepen = tag.getBoolean("pendingDeepen");
            return record;
        }
    }

    public List<Record> of(UUID owner) {
        LinkedHashMap<UUID, Record> map = avatars.get(owner);
        return map == null ? List.of() : List.copyOf(map.values());
    }

    public int count(UUID owner) {
        LinkedHashMap<UUID, Record> map = avatars.get(owner);
        return map == null ? 0 : map.size();
    }

    @Nullable
    public Record get(@Nullable UUID owner, @Nullable UUID id) {
        if (owner == null || id == null) return null;
        LinkedHashMap<UUID, Record> map = avatars.get(owner);
        return map == null ? null : map.get(id);
    }

    public void put(UUID owner, Record record) {
        avatars.computeIfAbsent(owner, k -> new LinkedHashMap<>()).put(record.id, record);
        setDirty();
    }

    @Nullable
    public Record remove(UUID owner, UUID id) {
        LinkedHashMap<UUID, Record> map = avatars.get(owner);
        if (map == null) return null;
        Record removed = map.remove(id);
        if (map.isEmpty()) avatars.remove(owner);
        setDirty();
        return removed;
    }

    public Set<UUID> owners() {
        return Set.copyOf(avatars.keySet());
    }

    public void addRefund(UUID owner, Refund refund) {
        refunds.computeIfAbsent(owner, k -> new ArrayList<>()).add(refund);
        setDirty();
    }

    public List<Refund> takeRefunds(UUID owner) {
        List<Refund> list = refunds.remove(owner);
        if (list != null) setDirty();
        return list == null ? List.of() : list;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag owners = new ListTag();
        for (Map.Entry<UUID, LinkedHashMap<UUID, Record>> entry : avatars.entrySet()) {
            CompoundTag ownerTag = new CompoundTag();
            ownerTag.putUUID("owner", entry.getKey());
            ListTag list = new ListTag();
            for (Record record : entry.getValue().values()) list.add(record.save());
            ownerTag.put("avatars", list);
            owners.add(ownerTag);
        }
        tag.put("owners", owners);

        ListTag refundList = new ListTag();
        for (Map.Entry<UUID, List<Refund>> entry : refunds.entrySet()) {
            for (Refund refund : entry.getValue()) {
                CompoundTag refundTag = new CompoundTag();
                refundTag.putUUID("owner", entry.getKey());
                refundTag.putString("pathway", refund.pathway());
                refundTag.putInt("seq", refund.sequence());
                refundList.add(refundTag);
            }
        }
        tag.put("refunds", refundList);
        return tag;
    }

    public static AvatarRegistry load(CompoundTag tag, HolderLookup.Provider provider) {
        AvatarRegistry registry = new AvatarRegistry();
        ListTag owners = tag.getList("owners", Tag.TAG_COMPOUND);
        for (int i = 0; i < owners.size(); i++) {
            CompoundTag ownerTag = owners.getCompound(i);
            if (!ownerTag.hasUUID("owner")) continue;
            UUID owner = ownerTag.getUUID("owner");
            ListTag list = ownerTag.getList("avatars", Tag.TAG_COMPOUND);
            for (int j = 0; j < list.size(); j++) {
                CompoundTag recordTag = list.getCompound(j);
                if (!recordTag.hasUUID("id")) continue;
                Record record = Record.load(recordTag);
                registry.avatars.computeIfAbsent(owner, k -> new LinkedHashMap<>()).put(record.id, record);
            }
        }
        ListTag refundList = tag.getList("refunds", Tag.TAG_COMPOUND);
        for (int i = 0; i < refundList.size(); i++) {
            CompoundTag refundTag = refundList.getCompound(i);
            if (!refundTag.hasUUID("owner")) continue;
            registry.refunds.computeIfAbsent(refundTag.getUUID("owner"), k -> new ArrayList<>())
                    .add(new Refund(refundTag.getString("pathway"), refundTag.getInt("seq")));
        }
        return registry;
    }
}
