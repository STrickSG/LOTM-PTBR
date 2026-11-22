package de.jakob.lotm.beyonders.permanentWounds;

import java.util.Locale;

public enum MentalInjuryType {
    PARANOIA,
    HALLUCINATIONS,
    DEPRESSION,
    INSOMNIA,
    MANIA,
    DEMENTIA;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MentalInjuryType byId(String id) {
        for (MentalInjuryType type : values()) {
            if (type.id().equals(id)) return type;
        }
        return null;
    }
}
