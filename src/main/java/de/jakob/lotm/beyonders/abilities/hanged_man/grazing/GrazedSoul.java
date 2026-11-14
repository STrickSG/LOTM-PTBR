package de.jakob.lotm.beyonders.abilities.hanged_man.grazing;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GrazedSoul {

    public static final float MAX_DURABILITY = 100f;

    private final UUID id;
    private final String name;
    private final String pathway;
    private final int sequence;
    private final String mobType;
    private final boolean depraved;
    private final List<String> powers = new ArrayList<>();
    private boolean bound;
    private float spirituality;
    private float durability = MAX_DURABILITY;

    public GrazedSoul(UUID id, String name, String pathway, int sequence, String mobType, boolean depraved, float spirituality) {
        this.id = id;
        this.name = name;
        this.pathway = pathway;
        this.sequence = sequence;
        this.mobType = mobType;
        this.depraved = depraved;
        this.spirituality = spirituality;
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String pathway() {
        return pathway;
    }

    public int sequence() {
        return sequence;
    }

    public String mobType() {
        return mobType;
    }

    public boolean isMobSoul() {
        return !mobType.isEmpty();
    }

    public boolean isDepraved() {
        return depraved;
    }

    public float potency() {
        return depraved ? 0.75f : 0.5f;
    }

    public List<String> powers() {
        return powers;
    }

    public boolean isBound() {
        return bound;
    }

    public void bind(List<String> chosen) {
        powers.clear();
        powers.addAll(chosen);
        bound = true;
    }

    public float spirituality() {
        return spirituality;
    }

    public void setSpirituality(float spirituality) {
        this.spirituality = Math.max(0, spirituality);
    }

    public float durability() {
        return durability;
    }

    public void setDurability(float durability) {
        this.durability = Math.max(0, Math.min(MAX_DURABILITY, durability));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Name", name);
        tag.putString("Pathway", pathway);
        tag.putInt("Sequence", sequence);
        tag.putString("MobType", mobType);
        tag.putBoolean("Depraved", depraved);
        tag.putBoolean("Bound", bound);
        tag.putFloat("Spirituality", spirituality);
        tag.putFloat("Durability", durability);
        ListTag list = new ListTag();
        powers.forEach(power -> list.add(StringTag.valueOf(power)));
        tag.put("Powers", list);
        return tag;
    }

    public static GrazedSoul load(CompoundTag tag) {
        GrazedSoul soul = new GrazedSoul(tag.getUUID("Id"), tag.getString("Name"), tag.getString("Pathway"), tag.getInt("Sequence"),
                tag.getString("MobType"), tag.getBoolean("Depraved"), tag.getFloat("Spirituality"));
        soul.bound = tag.getBoolean("Bound");
        soul.durability = tag.getFloat("Durability");
        ListTag list = tag.getList("Powers", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) soul.powers.add(list.getString(i));
        return soul;
    }
}
