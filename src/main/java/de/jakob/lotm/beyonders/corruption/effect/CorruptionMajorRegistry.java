package de.jakob.lotm.beyonders.corruption.effect;


import de.jakob.lotm.beyonders.corruption.effect.darkness.DarknessMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.death.DeathMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.demoness.DemonessMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.door.DoorMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.fool.FoolMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.hanged_man.HangedManMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.justiciar.JusticiarMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.mother.MotherMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.sun.SunMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.tyrant.TyrantMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.visonary.VisionaryMajorEffects;
import de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune.WheelOfFortuneMajorEffects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CorruptionMajorRegistry {

    private static final Map<String, List<CorruptionEffectProvider>> PROVIDERS = new HashMap<>();

    static {
        register(new SunMajorEffects());
        register(new DarknessMajorEffects());
        register(new MotherMajorEffects());
        //register(new ErrorMajorEffects());
        register(new DemonessMajorEffects());
        register(new FoolMajorEffects());
        register(new JusticiarMajorEffects());
        register(new DoorMajorEffects());
        register(new DeathMajorEffects());
        register(new TyrantMajorEffects());
        register(new HangedManMajorEffects());
        register(new WheelOfFortuneMajorEffects());
        register(new VisionaryMajorEffects());
        // Black Emperor: N/A.
    }

    private CorruptionMajorRegistry() {}

    public static void register(CorruptionEffectProvider provider) {
        PROVIDERS.computeIfAbsent(provider.getPathway(), k -> new ArrayList<>()).add(provider);
    }

    public static List<CorruptionEffectProvider> get(String pathway) {
        return PROVIDERS.getOrDefault(pathway, List.of());
    }
}