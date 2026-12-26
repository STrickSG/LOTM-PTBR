package de.jakob.lotm.util;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SPECTATOR_NO_PAUSE_ON_LOST_FOCUS = BUILDER
            .comment("If true, the pause menu does not open when the game window loses focus while you are in spectator mode.")
            .define("spectator_no_pause_on_lost_focus", true);

    public static final ModConfigSpec.BooleanValue PORTRAIT_HUD = BUILDER
            .comment("If true, the status panel shows your portrait with health, hunger and armor. Set to false for the old status panel.")
            .define("portrait_hud", true);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
