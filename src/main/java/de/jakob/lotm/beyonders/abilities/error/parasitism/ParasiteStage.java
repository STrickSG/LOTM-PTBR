package de.jakob.lotm.beyonders.abilities.error.parasitism;

public enum ParasiteStage {
    INITIAL,
    TRANSFORMING,
    DEEP;

    public static ParasiteStage byName(String name) {
        for (ParasiteStage stage : values()) {
            if (stage.name().equalsIgnoreCase(name)) return stage;
        }
        return INITIAL;
    }

    public enum Movement {
        FOLLOW, STAY, MOVE_TO;

        public static Movement byName(String name) {
            for (Movement movement : values()) {
                if (movement.name().equalsIgnoreCase(name)) return movement;
            }
            return FOLLOW;
        }
    }

    public enum Stance {
        DEFENSIVE, AGGRESSIVE, PASSIVE;

        public static Stance byName(String name) {
            for (Stance stance : values()) {
                if (stance.name().equalsIgnoreCase(name)) return stance;
            }
            return DEFENSIVE;
        }

        public Stance next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }
}
