package de.jakob.lotm.gui.custom.brass;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Locale;

@OnlyIn(Dist.CLIENT)
public final class BrassUi {

    private BrassUi() {}

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "introspect/" + name);
    }

    public static final ResourceLocation FRAME = sprite("frame");
    public static final ResourceLocation INSET = sprite("panel_inset");
    public static final ResourceLocation DRAWER = sprite("drawer");
    public static final ResourceLocation NAMEPLATE = sprite("nameplate");
    public static final ResourceLocation DIVIDER = sprite("divider");
    public static final ResourceLocation COUNTER = sprite("counter_plate");
    public static final ResourceLocation SLOT = sprite("slot_idle");
    public static final ResourceLocation SLOT_HOVER = sprite("slot_hover");
    public static final ResourceLocation SLOT_EMPTY = sprite("slot_empty");
    public static final ResourceLocation SLOT_RING = sprite("slot_ring_mask");
    public static final ResourceLocation TAB_IDLE = sprite("tab_idle");
    public static final ResourceLocation TAB_HOVER = sprite("tab_hover");
    public static final ResourceLocation TAB_ACTIVE = sprite("tab_active");
    public static final ResourceLocation TAB_LOCKED = sprite("tab_locked");
    public static final ResourceLocation TAB_GLOW = sprite("tab_glow_mask");
    public static final ResourceLocation MINI_IDLE = sprite("mini_btn_idle");
    public static final ResourceLocation MINI_HOVER = sprite("mini_btn_hover");
    public static final ResourceLocation MINI_PRESSED = sprite("mini_btn_pressed");
    public static final ResourceLocation MINI_DISABLED = sprite("mini_btn_disabled");
    public static final ResourceLocation LEVER_ON = sprite("lever_on");
    public static final ResourceLocation LEVER_OFF = sprite("lever_off");
    public static final ResourceLocation SCROLL_RAIL = sprite("scroll_rail");
    public static final ResourceLocation SCROLL_KNOB = sprite("scroll_knob");
    public static final ResourceLocation SCROLL_KNOB_HOVER = sprite("scroll_knob_hover");
    public static final ResourceLocation ICON_QUESTS = sprite("icon_quests");
    public static final ResourceLocation ICON_ALLIES = sprite("icon_allies");

    public static final int TEXT_HEADING = 0xFFF4D58A;
    public static final int TEXT_NORMAL = 0xFFE8CF94;
    public static final int TEXT_BODY = 0xFFD8D0BC;
    public static final int TEXT_DIM = 0xFF8C8672;
    public static final int TEXT_GOLD = 0xFFFFD470;
    public static final int TEXT_LORE = 0xFFB8AE96;
    public static final int TEXT_GOOD = 0xFF8FD694;
    public static final int TEXT_BAD = 0xFFE07A6A;
    public static final int TEXT_ARCANE = 0xFFC79BFF;
    public static final int BRASS_RGB = 0xD9A94F;

    public static final int FRAME_BORDER = 12;

    private static boolean renderingPortrait;

    public static void reset() {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static void tint(int rgb, float alpha) {
        RenderSystem.setShaderColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, alpha);
    }

    public static void sprite(GuiGraphics g, ResourceLocation sprite, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blitSprite(sprite, x, y, w, h);
    }

    public static float time() {
        return (Util.getMillis() % 1_000_000L) / 50f;
    }

    public static float pulse(float speed, float min, float max) {
        float s = (Mth.sin(time() * speed) + 1f) / 2f;
        return min + (max - min) * s;
    }

    public static void vignette(GuiGraphics g, int width, int height) {
        g.fillGradient(0, 0, width, height / 2, 0x90000000, 0x60000000);
        g.fillGradient(0, height / 2, width, height, 0x60000000, 0xA0000000);
    }

    public static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 3, y + 4, x + w + 3, y + h + 4, 0x66000000);
        sprite(g, FRAME, x, y, w, h);
    }

    public static void inset(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, INSET, x, y, w, h);
    }

    public static void drawer(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, DRAWER, x, y, w, h);
    }

    public static void nameplate(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, NAMEPLATE, x, y, w, h);
    }

    public static void divider(GuiGraphics g, int x, int y, int w) {
        sprite(g, DIVIDER, x, y, w, 5);
    }

    public static void slot(GuiGraphics g, int x, int y, boolean hover) {
        sprite(g, hover ? SLOT_HOVER : SLOT, x, y, 18, 18);
    }

    public static void glowingSlot(GuiGraphics g, int x, int y, boolean hover, int rgb) {
        slot(g, x, y, hover);
        tint(rgb, pulse(0.12f, 0.45f, 0.9f));
        sprite(g, SLOT_RING, x, y, 18, 18);
        reset();
    }

    public static void counter(GuiGraphics g, Font font, int x, int y, int w, int h, Component text, int color) {
        sprite(g, COUNTER, x, y, w, h);
        g.drawString(font, text, x + (w - font.width(text)) / 2, y + (h - 8) / 2 + 1, color, true);
    }

    public static void heading(GuiGraphics g, Font font, Component text, int x, int y) {
        g.drawString(font, text.copy().withStyle(ChatFormatting.BOLD), x, y, TEXT_HEADING, true);
    }

    public static void section(GuiGraphics g, Font font, ResourceLocation icon, Component text, int x, int y, int right, int color) {
        int tx = x;
        if (icon != null) {
            sprite(g, icon, x, y - 1, 9, 9);
            tx += 12;
        }
        String raw = text.getString().strip();
        if (raw.endsWith(":")) text = Component.literal(raw.substring(0, raw.length() - 1));
        Component label = text.copy().withStyle(ChatFormatting.BOLD);
        g.drawString(font, label, tx, y, color, true);
        int lineX = tx + font.width(label) + 5;
        if (lineX < right) {
            g.fill(lineX, y + 4, right, y + 5, 0x55D9A94F);
            g.fill(right - 2, y + 3, right, y + 6, 0x99D9A94F);
        }
    }

    public static void diamond(GuiGraphics g, int cx, int cy, int color) {
        g.fill(cx, cy - 2, cx + 1, cy + 3, color);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, color);
        g.fill(cx - 2, cy, cx + 3, cy + 1, color);
    }

    public static void ornamentedCentered(GuiGraphics g, Font font, Component text, int cx, int y, int color) {
        int w = font.width(text);
        g.drawString(font, text, cx - w / 2, y, color, true);
        diamond(g, cx - w / 2 - 7, y + 3, 0xAAD9A94F);
        diamond(g, cx + w / 2 + 6, y + 3, 0xAAD9A94F);
    }

    public static void drawCenteredShadow(GuiGraphics g, Font font, Component text, int cx, int y, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y, color, true);
    }

    public static List<FormattedCharSequence> wrap(Font font, Component text, int width) {
        return font.split(text, width);
    }

    public static Component ellipsize(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        String s = text.getString();
        String dots = "…";
        while (!s.isEmpty() && font.width(s + dots) > maxWidth) s = s.substring(0, s.length() - 1);
        return Component.literal(s + dots).withStyle(text.getStyle());
    }

    public static void arrow(GuiGraphics g, int x, int y, int w, boolean ready) {
        int color = ready ? (0xFF000000 | 0x8FD694) : 0xFF8C7444;
        int shadow = 0xFF2A2116;
        int cy = y;
        g.fill(x + 1, cy - 1 + 1, x + w - 4 + 1, cy + 2 + 1, shadow);
        for (int i = 0; i < 5; i++) g.fill(x + w - 5 + i + 1, cy - 4 + i + 1, x + w - 4 + i + 1, cy + 5 - i + 1, shadow);
        g.fill(x, cy - 1, x + w - 4, cy + 2, color);
        for (int i = 0; i < 5; i++) g.fill(x + w - 5 + i, cy - 4 + i, x + w - 4 + i, cy + 5 - i, color);
        if (ready) {
            float a = pulse(0.2f, 0.15f, 0.45f);
            int glow = ((int) (a * 255) << 24) | 0x8FD694;
            g.fill(x - 1, cy - 3, x + w, cy + 4, glow);
        }
    }

    public static void ghostItem(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
        g.renderFakeItem(stack, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 220);
        g.fill(x, y, x + 16, y + 16, 0x88231C14);
        if (stack.getCount() > 1) {
            String count = String.valueOf(stack.getCount());
            g.drawString(font, count, x + 17 - font.width(count), y + 9, 0xFFFFFFFF, true);
        }
        g.pose().popPose();
    }

    public static int pathwayColor(String pathway) {
        PathwayInfos info = pathway == null ? null : BeyonderData.pathwayInfos.get(pathway);
        return info != null ? (info.color() & 0xFFFFFF) : BRASS_RGB;
    }

    public static boolean isKnownPathway(String pathway) {
        return pathway != null && BeyonderData.pathwayInfos.containsKey(pathway);
    }

    public static Component pathwayLine(String pathway, int sequence) {
        PathwayInfos info = pathway == null ? null : BeyonderData.pathwayInfos.get(pathway);
        if (info == null || sequence < 0 || sequence > 9) return Component.empty();
        String seqName = info.getSequenceName(sequence);
        if (seqName.isEmpty()) seqName = info.getName();
        return Component.literal(seqName + "  ·  ")
                .append(Component.translatable("lotm.sequence"))
                .append(" " + sequence);
    }

    public static boolean isRenderingPortrait() {
        return renderingPortrait;
    }

    public static void portrait(GuiGraphics g, LivingEntity entity, int x1, int y1, int x2, int y2, float mouseX, float mouseY) {
        if (entity == null) return;
        float size = Math.max(entity.getBbHeight(), entity.getBbWidth() * 1.2f);
        int scale = (int) Mth.clamp((y2 - y1) * 0.78f / Math.max(0.3f, size), 4, 120);
        portraitAt(g, entity, x1, y1, x2, y2, scale, mouseX, mouseY);
    }

    public static void portraitAt(GuiGraphics g, LivingEntity entity, int x1, int y1, int x2, int y2, int scale, float mouseX, float mouseY) {
        renderingPortrait = true;
        try {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, scale, 0.0625f, mouseX, mouseY, entity);
        } finally {
            renderingPortrait = false;
        }
    }

    public static void monogram(GuiGraphics g, Font font, String name, int x, int y, int w, int h, int rgb) {
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x30000000 | rgb);
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
        g.pose().pushPose();
        g.pose().translate(x + w / 2f, y + h / 2f, 0);
        g.pose().scale(2f, 2f, 1f);
        g.drawString(font, letter, -font.width(letter) / 2, -4, 0xFF000000 | rgb, true);
        g.pose().popPose();
    }
}
