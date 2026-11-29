package de.jakob.lotm.beyonders.permanentWounds;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

import java.util.List;
import java.util.Locale;

public enum DiseaseType {
    INFECTION(120, 0f, 0, 600, 0.5f, List.of(MobEffects.WEAKNESS, MobEffects.HUNGER)),
    TETANUS(300, 0f, 0, 900, 0f, List.of(MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN)),
    COMMON_COLD(180, 0.05f, 600, 0, 0f, List.of(MobEffects.WEAKNESS)),
    PNEUMONIA(300, 0.02f, 0, 900, 0.5f, List.of(MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN)),
    FEVER(60, 0.08f, 900, 0, 0f, List.of(MobEffects.WEAKNESS, MobEffects.HUNGER, MobEffects.CONFUSION)),
    DYSENTERY(90, 0.05f, 0, 600, 0.5f, List.of(MobEffects.HUNGER, MobEffects.POISON)),
    BLACK_PLAGUE(120, 0.15f, 0, 300, 1f, List.of(MobEffects.WITHER, MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN)),
    DEMONIC_DISEASE(10, 0f, 0, 0, 0f, List.of(MobEffects.WEAKNESS)),
    FLESH_ROT(5, 0f, 0, 0, 0f, List.of(MobEffects.WEAKNESS, MobEffects.HUNGER));

    public final int incubation;
    public final float contagion;
    public final int recovery;
    public final int worsening;
    public final float damage;
    public final List<Holder<MobEffect>> effects;

    DiseaseType(int incubation, float contagion, int recovery, int worsening, float damage, List<Holder<MobEffect>> effects) {
        this.incubation = incubation;
        this.contagion = contagion;
        this.recovery = recovery;
        this.worsening = worsening;
        this.damage = damage;
        this.effects = effects;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static DiseaseType byId(String id) {
        for (DiseaseType type : values()) {
            if (type.id().equals(id)) return type;
        }
        return null;
    }
}
