package de.jakob.lotm.gui.custom.introspect;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public final class CorruptionEffectText {

    private CorruptionEffectText() {}
    public static Component negative(String pathway, CorruptionTier tier) {
        String key = "lotm.corruption." + pathway + "." + tier.name().toLowerCase(Locale.ROOT);
        return I18n.exists(key) ? Component.translatable(key) : Component.translatableWithFallback("lotmcraft.msg.corruption_effect_text.none", "None");
    }
    public static Component beneficial(String pathway, CorruptionTier tier) {
        return Component.translatableWithFallback("lotmcraft.msg.corruption_effect_text.none", "None");
    }
    public static boolean canGrantBeneficial(String pathway) {
        return true;
    }
}