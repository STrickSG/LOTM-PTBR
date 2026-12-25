package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.beyonders.permanentWounds.DiseaseType;
import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public record CustomPlague(String name, int[] values) {

    public static final int BUDGET = 28;
    public static final int MAX_PLAGUES = 5;
    public static final int MAX_NAME = 24;

    public enum Stat {
        DAMAGE(0, 5, 2),
        WEAKNESS(0, 3, 1),
        SLOWNESS(0, 3, 1),
        MINING_FATIGUE(0, 3, 1),
        BLINDNESS(0, 1, 2),
        NAUSEA(0, 1, 1),
        SPIRITUALITY_DRAIN(0, 5, 1),
        ARMOR_ROT(0, 3, 2),
        VIRULENCE(1, 5, 1),
        RADIUS(1, 5, 1),
        DURATION(1, 5, 1),
        INFECTION(0, 1, 2, DiseaseType.INFECTION),
        TETANUS(0, 1, 2, DiseaseType.TETANUS),
        COMMON_COLD(0, 1, 1, DiseaseType.COMMON_COLD),
        PNEUMONIA(0, 1, 3, DiseaseType.PNEUMONIA),
        FEVER(0, 1, 2, DiseaseType.FEVER),
        DYSENTERY(0, 1, 2, DiseaseType.DYSENTERY),
        BLACK_PLAGUE(0, 1, 5, DiseaseType.BLACK_PLAGUE);

        public final int min;
        public final int max;
        public final int cost;
        public final DiseaseType disease;

        Stat(int min, int max, int cost) {
            this(min, max, cost, null);
        }

        Stat(int min, int max, int cost, DiseaseType disease) {
            this.min = min;
            this.max = max;
            this.cost = cost;
            this.disease = disease;
        }

        public boolean wound() {
            return disease != null;
        }

        public String key() {
            return wound() ? "gui.lotmcraft.wounds.disease." + disease.id() : "gui.lotmcraft.plague_creator.stat." + name().toLowerCase(Locale.ROOT);
        }
    }

    public int get(Stat stat) {
        return stat.ordinal() < values.length ? values[stat.ordinal()] : stat.min;
    }

    public static int cost(int[] values) {
        int total = 0;
        for (Stat stat : Stat.values()) {
            int v = stat.ordinal() < values.length ? values[stat.ordinal()] : stat.min;
            total += (v - stat.min) * stat.cost;
        }
        return total;
    }

    public static CustomPlague validated(String name, List<Integer> raw, boolean wounds) {
        String trimmed = name == null ? "" : name.strip();
        if (trimmed.isEmpty()) return null;
        if (trimmed.length() > MAX_NAME) trimmed = trimmed.substring(0, MAX_NAME);
        trimmed = trimmed.replaceAll("[^\\p{L}\\p{N} '\\-]", "");
        if (trimmed.isBlank()) return null;
        int[] values = new int[Stat.values().length];
        for (Stat stat : Stat.values()) {
            int v = stat.ordinal() < raw.size() ? raw.get(stat.ordinal()) : stat.min;
            values[stat.ordinal()] = stat.wound() && !wounds ? stat.min : Math.max(stat.min, Math.min(stat.max, v));
        }
        if (cost(values) > BUDGET) return null;
        return new CustomPlague(trimmed, values);
    }

    public int radius() {
        return 20 + (get(Stat.RADIUS) - 1) * 20;
    }

    public int durationTicks() {
        return 20 * (30 + (get(Stat.DURATION) - 1) * 30);
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        tag.putIntArray("values", values);
        return tag;
    }

    public static CustomPlague fromTag(CompoundTag tag) {
        int[] stored = tag.getIntArray("values");
        int[] values = Arrays.copyOf(stored, Stat.values().length);
        for (Stat stat : Stat.values()) {
            if (stat.ordinal() >= stored.length) values[stat.ordinal()] = stat.min;
        }
        return new CustomPlague(tag.getString("name"), values);
    }
}
