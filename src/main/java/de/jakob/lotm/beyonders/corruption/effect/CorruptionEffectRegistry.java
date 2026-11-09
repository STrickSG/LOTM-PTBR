package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.beyonders.corruption.effect.door.MinorDoorCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.abyss.MinorAbyssCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.darkness.*;
import de.jakob.lotm.beyonders.corruption.effect.death.MinorDeathCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.demoness.MinorDemonessCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.error.*;
import de.jakob.lotm.beyonders.corruption.effect.fool.MinorFoolCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.justiciar.MinorJusticiarCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.mother.MinorMotherCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.red_priest.MinorRedPriestCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.sun.MinorSunCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.tyrant.*;
import de.jakob.lotm.beyonders.corruption.effect.visonary.MinorVisionaryCorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune.MinorWheelOfFortuneCorruptionEffects;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class CorruptionEffectRegistry {
    private static final Map<String, CorruptionEffectProvider> PROVIDERS = new HashMap<>();
    static {
        register(new MinorErrorCorruptionEffects());
        register(new MinorFoolCorruptionEffects());
        register(new MinorDoorCorruptionEffects());
        register(new MinorVisionaryCorruptionEffects());
        register(new MinorSunCorruptionEffects());
        register(new MinorTyrantCorruptionEffects());
        register(new MinorDarknessCorruptionEffects());
        register(new MinorDeathCorruptionEffects());
        register(new MinorDemonessCorruptionEffects());
        register(new MinorRedPriestCorruptionEffects());
        register(new MinorWheelOfFortuneCorruptionEffects());
        register(new MinorMotherCorruptionEffects());
        register(new MinorAbyssCorruptionEffects());
        register(new MinorJusticiarCorruptionEffects());
    }
    private CorruptionEffectRegistry() {}
    public static void register(CorruptionEffectProvider provider) {PROVIDERS.put(provider.getPathway(), provider);}
    @Nullable
    public static CorruptionEffectProvider get(String pathway) {return PROVIDERS.get(pathway);}
}