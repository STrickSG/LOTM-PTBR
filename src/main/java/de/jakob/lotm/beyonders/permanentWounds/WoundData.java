package de.jakob.lotm.beyonders.permanentWounds;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WoundData {
    public static final Codec<WoundData> CODEC = CompoundTag.CODEC.xmap(WoundData::load, WoundData::save);
    public static final StreamCodec<ByteBuf, WoundData> STREAM_CODEC = ByteBufCodecs.COMPOUND_TAG.map(WoundData::load, WoundData::save);
    public static final float MAX_MENTAL_HEALTH = 1f;

    public enum Severity {
        MINOR(0xFFB5D98A), MODERATE(0xFFE8D36A), SEVERE(0xFFE8A04A), DANGEROUS(0xFFE0603A), CRITICAL(0xFFC0242A);

        public final int color;

        Severity(int color) {
            this.color = color;
        }

        public String key() {
            return "gui.lotmcraft.wounds.severity." + name().toLowerCase(Locale.ROOT);
        }

        public static Severity parse(String name) {
            try {
                return valueOf(name.toUpperCase(Locale.ROOT));
            }
            catch (IllegalArgumentException exception) {
                return MINOR;
            }
        }
    }

    public enum BodyPart {
        HEAD(0.10f, true), TORSO(0.30f, true), LEFT_ARM(0.15f, false), RIGHT_ARM(0.15f, false), LEFT_LEG(0.15f, false), RIGHT_LEG(0.15f, false);

        public final float share;
        public final boolean vital;

        BodyPart(float share, boolean vital) {
            this.share = share;
            this.vital = vital;
        }

        public String key() {
            return "gui.lotmcraft.wounds.part." + name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Organ {
        BRAIN(BodyPart.HEAD, Severity.CRITICAL), HEART(BodyPart.TORSO, Severity.CRITICAL), LUNGS(BodyPart.TORSO, Severity.DANGEROUS),
        LIVER(BodyPart.TORSO, Severity.SEVERE), KIDNEYS(BodyPart.TORSO, Severity.SEVERE), STOMACH(BodyPart.TORSO, Severity.MODERATE);

        public final BodyPart part;
        public final Severity baseSeverity;

        Organ(BodyPart part, Severity baseSeverity) {
            this.part = part;
            this.baseSeverity = baseSeverity;
        }

        public String key() {
            return "gui.lotmcraft.wounds.organ." + name().toLowerCase(Locale.ROOT);
        }
    }

    public record Injury(String type, BodyPart part, Organ organ, Severity severity, boolean internal, float healed, boolean started) {
        public static Injury create(String type, BodyPart part, Organ organ, Severity severity) {
            InjuryType known = InjuryType.byId(type);
            boolean internal = organ != null || (known != null && known.internal);
            return new Injury(type, organ != null ? organ.part : part, organ, severity, internal, 0f, known == null || known.healsNaturally(severity));
        }

        public InjuryType kind() {
            return InjuryType.byId(type);
        }

        public float capacityLoss() {
            InjuryType kind = kind();
            return kind == null ? 0.5f * (severity.ordinal() + 1) * 0.05f : kind.capacityLoss(severity);
        }

        public int healTicks() {
            InjuryType kind = kind();
            return kind == null ? InjuryType.BRUISE.healTicks(severity) * 2 : kind.healTicks(severity);
        }

        public Injury withHealed(float value) {
            return new Injury(type, part, organ, severity, internal, value, started);
        }

        public Injury withStarted() {
            return new Injury(type, part, organ, severity, internal, healed, true);
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", type);
            tag.putString("part", part.name());
            if (organ != null) tag.putString("organ", organ.name());
            tag.putString("severity", severity.name());
            tag.putBoolean("internal", internal);
            tag.putFloat("healed", healed);
            tag.putBoolean("started", started);
            return tag;
        }

        public static Injury load(CompoundTag tag) {
            Organ organ = tag.contains("organ") ? Organ.valueOf(tag.getString("organ")) : null;
            BodyPart part = organ != null ? organ.part : BodyPart.valueOf(tag.getString("part"));
            return new Injury(tag.getString("type"), part, organ, Severity.parse(tag.getString("severity")), tag.getBoolean("internal") || organ != null, tag.getFloat("healed"),
                    !tag.contains("started") || tag.getBoolean("started"));
        }

        public String key() {
            return "gui.lotmcraft.wounds.injury." + type;
        }
    }

    public record Disease(String type, int incubation, Severity severity) {
        public boolean active() {
            return incubation <= 0;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", type);
            tag.putInt("incubation", incubation);
            tag.putString("severity", severity.name());
            return tag;
        }

        public static Disease load(CompoundTag tag) {
            return new Disease(tag.getString("type"), tag.getInt("incubation"), Severity.parse(tag.getString("severity")));
        }

        public String key() {
            return "gui.lotmcraft.wounds.disease." + type;
        }
    }

    public record MentalInjury(String type, Severity severity) {
        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", type);
            tag.putString("severity", severity.name());
            return tag;
        }

        public static MentalInjury load(CompoundTag tag) {
            return new MentalInjury(tag.getString("type"), Severity.parse(tag.getString("severity")));
        }

        public String key() {
            return "gui.lotmcraft.wounds.mental_injury." + type;
        }
    }

    private final Map<BodyPart, Float> health = new EnumMap<>(BodyPart.class);
    private final List<Injury> injuries = new ArrayList<>();
    private final List<Disease> diseases = new ArrayList<>();
    private final List<MentalInjury> mentalInjuries = new ArrayList<>();
    private float mentalHealth = MAX_MENTAL_HEALTH;

    public WoundData() {
        for (BodyPart part : BodyPart.values()) health.put(part, 1f);
    }

    public float health(BodyPart part) {
        return health.getOrDefault(part, 1f);
    }

    public void setHealth(BodyPart part, float fraction) {
        health.put(part, Math.max(0f, Math.min(capacity(part), fraction)));
    }

    public float capacity(BodyPart part) {
        float capacity = 1f;
        for (Injury injury : injuries) {
            if (injury.part == part) capacity -= injury.capacityLoss();
        }
        return Math.max(0f, capacity);
    }

    public boolean severed(BodyPart part) {
        for (Injury injury : injuries) {
            if (injury.part == part && InjuryType.SEVERED.id().equals(injury.type)) return true;
        }
        return false;
    }

    public void clampHealth() {
        for (BodyPart part : BodyPart.values()) setHealth(part, health(part));
    }

    public float lostCapacity() {
        float worstVital = 0f;
        float lost = 0f;
        for (BodyPart part : BodyPart.values()) {
            float missing = 1f - capacity(part);
            if (part.vital) {
                lost += part.share * missing;
                if (missing > worstVital) {
                    lost -= part.share * missing;
                    lost += part.share * worstVital;
                    worstVital = missing;
                }
            } else {
                lost += 2f * part.share * missing;
            }
        }
        return Math.min(0.8f, lost + worstVital);
    }

    public List<Injury> injuries() {
        return injuries;
    }

    public List<Injury> injuries(BodyPart part) {
        List<Injury> result = new ArrayList<>();
        for (Injury injury : injuries) if (injury.part == part) result.add(injury);
        return result;
    }

    public List<Disease> diseases() {
        return diseases;
    }

    public List<MentalInjury> mentalInjuries() {
        return mentalInjuries;
    }

    public float mentalHealth() {
        return mentalHealth;
    }

    public void setMentalHealth(float value) {
        mentalHealth = Math.max(0f, Math.min(MAX_MENTAL_HEALTH, value));
    }

    public WoundData copy() {
        return load(save());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        CompoundTag parts = new CompoundTag();
        for (Map.Entry<BodyPart, Float> entry : health.entrySet()) parts.putFloat(entry.getKey().name(), entry.getValue());
        tag.put("health", parts);
        ListTag injuryList = new ListTag();
        for (Injury injury : injuries) injuryList.add(injury.save());
        tag.put("injuries", injuryList);
        ListTag diseaseList = new ListTag();
        for (Disease disease : diseases) diseaseList.add(disease.save());
        tag.put("diseases", diseaseList);
        ListTag mentalList = new ListTag();
        for (MentalInjury injury : mentalInjuries) mentalList.add(injury.save());
        tag.put("mental_injuries", mentalList);
        tag.putFloat("mental_health", mentalHealth);
        return tag;
    }

    public static WoundData load(CompoundTag tag) {
        WoundData data = new WoundData();
        CompoundTag parts = tag.getCompound("health");
        for (BodyPart part : BodyPart.values()) {
            if (parts.contains(part.name())) data.setHealth(part, parts.getFloat(part.name()));
        }
        for (Tag entry : tag.getList("injuries", Tag.TAG_COMPOUND)) data.injuries.add(Injury.load((CompoundTag) entry));
        for (Tag entry : tag.getList("diseases", Tag.TAG_COMPOUND)) data.diseases.add(Disease.load((CompoundTag) entry));
        for (Tag entry : tag.getList("mental_injuries", Tag.TAG_COMPOUND)) data.mentalInjuries.add(MentalInjury.load((CompoundTag) entry));
        data.mentalHealth = tag.contains("mental_health") ? tag.getFloat("mental_health") : MAX_MENTAL_HEALTH;
        return data;
    }
}
