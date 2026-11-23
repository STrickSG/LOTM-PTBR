package de.jakob.lotm.gui.custom.brass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class BrassButton extends Button {

    private int textColor = BrassUi.TEXT_NORMAL;
    private int glowRgb = -1;
    private boolean highlighted;
    private ResourceLocation icon;

    public BrassButton(int x, int y, int w, int h, Component label, OnPress onPress) {
        super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
    }

    public BrassButton textColor(int argb) {
        this.textColor = argb;
        return this;
    }

    public BrassButton glow(int rgb) {
        this.glowRgb = rgb;
        return this;
    }

    public BrassButton highlighted(boolean highlighted) {
        this.highlighted = highlighted;
        return this;
    }

    public BrassButton icon(ResourceLocation icon) {
        this.icon = icon;
        return this;
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        boolean hover = isHoveredOrFocused();

        ResourceLocation spr;
        if (!this.active) spr = BrassUi.TAB_LOCKED;
        else if (highlighted) spr = BrassUi.TAB_ACTIVE;
        else if (hover) spr = BrassUi.TAB_HOVER;
        else spr = BrassUi.TAB_IDLE;
        BrassUi.sprite(g, spr, x, y, w, h);

        if (this.active && glowRgb >= 0 && (highlighted || hover)) {
            BrassUi.tint(glowRgb, highlighted ? BrassUi.pulse(0.15f, 0.45f, 0.85f) : 0.45f);
            BrassUi.sprite(g, BrassUi.TAB_GLOW, x, y, w, h);
            BrassUi.reset();
        }

        int color;
        if (!this.active) color = 0xFF6E6C78;
        else if (hover) color = glowRgb >= 0 ? (0xFF000000 | brighten(glowRgb)) : 0xFFFFFFFF;
        else color = textColor;

        Component msg = BrassUi.ellipsize(font, getMessage(), w - (icon != null ? 22 : 8));
        int textW = font.width(msg) + (icon != null ? 12 : 0);
        int tx = x + (w - textW) / 2;
        int ty = y + (h - 8) / 2;
        if (icon != null) {
            BrassUi.sprite(g, icon, tx, y + (h - 9) / 2, 9, 9);
            tx += 12;
        }
        g.drawString(font, msg, tx, ty, color, true);
    }

    private static int brighten(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 0xFF) + 50);
        int gr = Math.min(255, ((rgb >> 8) & 0xFF) + 50);
        int b = Math.min(255, (rgb & 0xFF) + 50);
        return (r << 16) | (gr << 8) | b;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Mini extends Button {
        private final int color;

        public Mini(int x, int y, int size, Component label, int color, OnPress onPress) {
            super(x, y, size, size, label, onPress, DEFAULT_NARRATION);
            this.color = color;
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            ResourceLocation spr;
            if (!this.active) spr = BrassUi.MINI_DISABLED;
            else if (isHovered() && Minecraft.getInstance().mouseHandler.isLeftPressed()) spr = BrassUi.MINI_PRESSED;
            else if (isHoveredOrFocused()) spr = BrassUi.MINI_HOVER;
            else spr = BrassUi.MINI_IDLE;
            BrassUi.sprite(g, spr, getX(), getY(), getWidth(), getHeight());
            int tw = font.width(getMessage());
            int c = isHoveredOrFocused() ? 0xFFFFFFFF : color;
            g.drawString(font, getMessage(), getX() + (getWidth() - tw) / 2 + 1, getY() + (getHeight() - 8) / 2 + 1, c, true);
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class Lever extends Button {
        public interface Listener { void onToggle(boolean value); }

        private boolean on;
        private final Listener listener;

        public Lever(int x, int y, int w, Component label, boolean on, Listener listener) {
            super(x, y, w, 16, label, b -> {}, DEFAULT_NARRATION);
            this.on = on;
            this.listener = listener;
        }

        public boolean isOn() {
            return on;
        }

        public void setOn(boolean on) {
            this.on = on;
        }

        @Override
        public void onPress() {
            on = !on;
            listener.onToggle(on);
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            BrassUi.sprite(g, on ? BrassUi.LEVER_ON : BrassUi.LEVER_OFF, getX() + getWidth() - 24, getY(), 24, 16);
            int color = isHoveredOrFocused() ? 0xFFFFFFFF : (on ? BrassUi.TEXT_GOOD : BrassUi.TEXT_DIM);
            g.drawString(font, getMessage(), getX() + getWidth() - 27 - font.width(getMessage()), getY() + 4, color, true);
        }
    }
}
