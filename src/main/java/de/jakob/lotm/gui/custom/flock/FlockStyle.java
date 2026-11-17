package de.jakob.lotm.gui.custom.flock;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazedSoul;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

final class FlockStyle {

    static final ResourceLocation PANEL = tex("flock_panel");
    static final ResourceLocation CARD = tex("soul_card");
    static final ResourceLocation WISP = tex("soul_wisp");
    static final ResourceLocation SIGIL = tex("sigil");
    static final ResourceLocation CROOK = tex("crook");

    static final int TEXT = 0xFFE8DCEA;
    static final int DIM = 0xFF8C7C94;
    static final int CRIMSON = 0xFFD8344A;
    static final int VIOLET = 0xFFB98CFF;
    static final int BLOOD = 0xFF7A0C1C;

    private FlockStyle() {
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/hanged_man/" + name + ".png");
    }

    static void shroud(GuiGraphics g, int width, int height, float alpha) {
        int a = (int) (Mth.clamp(alpha, 0, 1) * 200);
        g.fillGradient(0, 0, width, height / 2, (a << 24) | 0x05020A, (a << 24) | 0x12040C);
        g.fillGradient(0, height / 2, width, height, (a << 24) | 0x12040C, (a << 24) | 0x05020A);
    }

    static void tinted(GuiGraphics g, ResourceLocation tex, int x, int y, int w, int h, int texW, int texH, int rgb, float alpha) {
        RenderSystem.enableBlend();
        g.setColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, alpha);
        g.blit(tex, x, y, w, h, 0, 0, texW, texH, texW, texH);
        g.setColor(1, 1, 1, 1);
    }

    static void bar(GuiGraphics g, int x, int y, int w, int h, float fill, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF2A0E18);
        g.fill(x, y, x + w, y + h, 0xFF0C060C);
        int fw = Math.round(w * Mth.clamp(fill, 0, 1));
        if (fw > 0) g.fillGradient(x, y, x + fw, y + h, color, darken(color));
    }

    static int darken(int argb) {
        int r = ((argb >> 16) & 0xFF) / 2, gr = ((argb >> 8) & 0xFF) / 2, b = (argb & 0xFF) / 2;
        return (argb & 0xFF000000) | (r << 16) | (gr << 8) | b;
    }

    static boolean button(GuiGraphics g, Font font, int x, int y, int w, int h, Component label, int mouseX, int mouseY, boolean enabled) {
        boolean hover = enabled && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int rim = !enabled ? 0xFF3A2A3A : hover ? 0xFFE8506A : 0xFF8A2238;
        g.fill(x, y, x + w, y + h, rim);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, hover ? 0xFF4A0E1E : 0xFF26101C, hover ? 0xFF2A0610 : 0xFF140810);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, enabled ? (hover ? 0xFFFFF0F4 : TEXT) : DIM);
        return hover;
    }

    static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static boolean isPassive(String power) {
        return power.startsWith(GrazingHandler.PASSIVE_PREFIX);
    }

    @Nullable
    static PassiveAbility passive(String power) {
        String id = power.substring(GrazingHandler.PASSIVE_PREFIX.length());
        for (PassiveAbility passive : PassiveAbilityHandler.passiveAbilities) {
            if (passive.getId().equals(id)) return passive;
        }
        return null;
    }

    @Nullable
    static ResourceLocation icon(String power) {
        if (isPassive(power)) {
            PassiveAbility passive = passive(power);
            return passive == null ? null : passive.getTexture();
        }
        Ability ability = LOTMCraft.abilityHandler.getById(power);
        return ability == null ? null : ability.getTextureLocation();
    }

    static Component name(String power) {
        if (isPassive(power)) {
            PassiveAbility passive = passive(power);
            return passive == null ? Component.literal(power) : passive.getName();
        }
        Ability ability = LOTMCraft.abilityHandler.getById(power);
        return ability == null ? Component.literal(power) : ability.getName();
    }

    @Nullable
    static Component description(String power) {
        if (isPassive(power)) {
            PassiveAbility passive = passive(power);
            return passive == null ? null : passive.getDescription();
        }
        Ability ability = LOTMCraft.abilityHandler.getById(power);
        return ability == null ? null : ability.getDescription();
    }

    static void icon(GuiGraphics g, String power, int x, int y, int size) {
        ResourceLocation tex = icon(power);
        if (tex == null) return;
        RenderSystem.enableBlend();
        g.blit(tex, x, y, size, size, 0, 0, 32, 32, 32, 32);
    }

    static Component pathwayLine(GrazedSoul soul) {
        if (soul.isMobSoul()) return Component.translatable("gui.lotmcraft.flock.beast_soul");
        return Component.translatable("gui.lotmcraft.flock.pathway_line",
                Component.translatable("lotm.pathway." + soul.pathway()), soul.sequence());
    }
}
