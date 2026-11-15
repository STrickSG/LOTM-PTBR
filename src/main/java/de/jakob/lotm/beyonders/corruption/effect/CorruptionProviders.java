package de.jakob.lotm.beyonders.corruption.effect;

import java.util.ArrayList;
import java.util.List;

public final class CorruptionProviders {

    private CorruptionProviders() {}

    public static List<CorruptionEffectProvider> all(String pathway) {
        List<CorruptionEffectProvider> result = new ArrayList<>();
        CorruptionEffectProvider minor = CorruptionEffectRegistry.get(pathway);
        if (minor != null) result.add(minor);
        result.addAll(CorruptionNormalRegistry.get(pathway));
        result.addAll(CorruptionMajorRegistry.get(pathway));
        return result;
    }
}