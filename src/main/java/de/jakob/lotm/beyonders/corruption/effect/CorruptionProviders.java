package de.jakob.lotm.beyonders.corruption.effect;

import java.util.ArrayList;
import java.util.List;

public final class CorruptionProviders {

    private CorruptionProviders() {}

    public static List<CorruptionEffectProvider> all(String pathway) {
        return new ArrayList<>(CorruptionEffectRegistry.getAll(pathway));
    }
}