package de.jakob.lotm.gui.custom.introspect;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.network.chat.Component;


public final class CorruptionEffectText {

    private CorruptionEffectText() {}
    public static Component negative(String pathway, CorruptionTier tier) {
        return Component.literal("None");
    }
    public static Component beneficial(String pathway, CorruptionTier tier) {
        return Component.literal("None");
    }
    public static boolean canGrantBeneficial(String pathway) {
        return true;
    }
}