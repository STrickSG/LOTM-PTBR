package de.jakob.lotm.story.client;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class StoryUi {

    private StoryUi() {}

    public static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "story/" + name);
    }

    public static final ResourceLocation PANEL = sprite("panel");
    public static final ResourceLocation HUD = sprite("hud");
    public static final ResourceLocation NAMEPLATE = sprite("nameplate");
    public static final ResourceLocation BUTTON = sprite("button");
    public static final ResourceLocation BUTTON_HOVER = sprite("button_hover");
    public static final ResourceLocation BUTTON_DISABLED = sprite("button_disabled");
    public static final ResourceLocation DIVIDER = sprite("divider");
    public static final ResourceLocation SELECT = sprite("select");
    public static final ResourceLocation BAR_BACK = sprite("bar_back");
    public static final ResourceLocation BAR_FILL = sprite("bar_fill");
    public static final ResourceLocation BAR_DONE = sprite("bar_done");
    public static final ResourceLocation ICON_QUEST = sprite("icon_quest");
    public static final ResourceLocation ICON_BOX = sprite("icon_box");
    public static final ResourceLocation ICON_CHECK = sprite("icon_check");
    public static final ResourceLocation ICON_FAILED = sprite("icon_failed");
    public static final ResourceLocation ICON_TIMER = sprite("icon_timer");
    public static final ResourceLocation ICON_DECISION = sprite("icon_decision");
    public static final ResourceLocation ICON_CHAPTER = sprite("icon_chapter");
    public static final ResourceLocation ARROW = sprite("arrow");

    public static final int GOLD = 0xFFE3C58B;
    public static final int GOLD_DIM = 0xFFB08D57;
    public static final int PARCHMENT = 0xFFEDE3CF;
    public static final int TEXT = 0xFFCFC5B2;
    public static final int MUTED = 0xFF8F8676;
    public static final int DONE = 0xFF94CF8A;
    public static final int FAILED = 0xFFD9786F;
    public static final int DECISION = 0xFFD7AEF2;

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.blitSprite(PANEL, x, y, w, h);
    }

    public static void divider(GuiGraphics g, int x, int y, int w) {
        g.blitSprite(DIVIDER, x, y, w, 5);
    }

    public static void icon(GuiGraphics g, ResourceLocation icon, int x, int y) {
        g.blitSprite(icon, x, y, 9, 9);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int progress, int target) {
        g.blitSprite(BAR_BACK, x, y, w, 3);
        float f = target <= 0 ? 0 : Mth.clamp(progress / (float) target, 0f, 1f);
        int fw = Math.round((w) * f);
        if (fw > 0) g.blitSprite(f >= 1f ? BAR_DONE : BAR_FILL, x, y, fw, 3);
    }

    public static String time(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    public static void text(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        if (invisible(color)) return;
        int shadow = shadow(color);
        if (!invisible(shadow)) g.drawString(font, text, x + 1, y + 1, shadow, false);
        g.drawString(font, text, x, y, color, false);
    }

    public static void text(GuiGraphics g, Font font, net.minecraft.util.FormattedCharSequence text, int x, int y, int color) {
        if (invisible(color)) return;
        int shadow = shadow(color);
        if (!invisible(shadow)) g.drawString(font, text, x + 1, y + 1, shadow, false);
        g.drawString(font, text, x, y, color, false);
    }

    private static boolean invisible(int argb) {
        return (argb >>> 24) < 4;
    }

    private static int shadow(int color) {
        return ((0x88 * (color >>> 24) / 255) << 24) | 0x0A0810;
    }

    public static float ease(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    public static int alpha(int argb, float alpha) {
        int a = Math.round(((argb >>> 24) & 0xFF) * Mth.clamp(alpha, 0f, 1f));
        return (Math.max(a, 4) << 24) | (argb & 0xFFFFFF);
    }
}
