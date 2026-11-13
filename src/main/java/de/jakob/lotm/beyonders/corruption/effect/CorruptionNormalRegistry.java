package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.beyonders.corruption.effect.*;
import de.jakob.lotm.beyonders.corruption.effect.abyss.AbyssNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.black_emperor.BlackEmperorNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.death.DeathNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.demoness.DemonessNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.door.DoorNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.error.ErrorNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.fool.FoolNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.hanged_man.HangedManNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.justiciar.JusticiarNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.mother.MotherNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.red_priest.RedPriestNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.sun.SunNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.tyrant.TyrantNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.visonary.VisionaryNormalEffects;
import de.jakob.lotm.beyonders.corruption.effect.darkness.DarknessNormalEffects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CorruptionNormalRegistry {
    private static final Map<String, List<CorruptionEffectProvider>> PROVIDERS = new HashMap<>();
    static {
        register(new ErrorNormalEffects());
        register(new FoolNormalEffects());
        register(new DoorNormalEffects());
        register(new VisionaryNormalEffects());
        register(new SunNormalEffects());
        register(new TyrantNormalEffects());
        register(new DarknessNormalEffects());
        register(new DeathNormalEffects());
        register(new DemonessNormalEffects());
        register(new RedPriestNormalEffects());
        register(new MotherNormalEffects());
        register(new AbyssNormalEffects());
        register(new BlackEmperorNormalEffects());
        register(new JusticiarNormalEffects());
        register(new HangedManNormalEffects());
    }
    private CorruptionNormalRegistry() {}
    public static void register(CorruptionEffectProvider provider) {PROVIDERS.computeIfAbsent(provider.getPathway(), k -> new ArrayList<>()).add(provider);}
    public static List<CorruptionEffectProvider> get(String pathway) {return PROVIDERS.getOrDefault(pathway, List.of());}
}