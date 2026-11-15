package de.jakob.lotm.gui.custom.fortune;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class FortuneButton extends Button {
    private int accent = FortuneGui.CYAN_DIM;
    private boolean selected;
    private boolean display;
    private float progress = -1f;
    private boolean alignLeft;

    public FortuneButton(int x, int y, int w, int h, Component message, OnPress onPress) {
        super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
    }

    public static FortuneButton display(int x, int y, int w, int h, Component message) {
        return new FortuneButton(x, y, w, h, message, b -> {
        }).asDisplay();
    }

    public FortuneButton accent(int accent) {
        this.accent = accent;
        return this;
    }

    public FortuneButton selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    public FortuneButton asDisplay() {
        this.display = true;
        return this;
    }

    public FortuneButton progress(float progress) {
        this.progress = progress;
        return this;
    }

    public FortuneButton alignLeft() {
        this.alignLeft = true;
        return this;
    }

    public FortuneButton tooltip(Component text) {
        setTooltip(Tooltip.create(text));
        return this;
    }

    public FortuneButton fullTextTooltip() {
        Font font = Minecraft.getInstance().font;
        if (!FortuneGui.fits(font, getMessage(), getWidth() - 8)) setTooltip(Tooltip.create(getMessage()));
        return this;
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        boolean hover = !display && active && isHoveredOrFocused();

        g.fill(x, y, x + w, y + h, display ? FortuneGui.WELL : 0xFF141C26);
        if (selected) g.fill(x + 1, y + 1, x + w - 1, y + h - 1, FortuneGui.alpha(accent, 0x38));
        if (hover) g.fill(x + 1, y + 1, x + w - 1, y + h - 1, FortuneGui.alpha(accent, 0x24));
        if (!display) g.fillGradient(x + 1, y + 1, x + w - 1, y + Math.max(2, h / 2), 0x16FFFFFF, 0x00FFFFFF);

        int border;
        if (!active && !display) border = 0xFF2A333C;
        else if (hover || selected) border = accent;
        else if (display) border = FortuneGui.alpha(accent, 0x60);
        else border = FortuneGui.alpha(accent, 0x90);
        g.renderOutline(x, y, w, h, border);
        if (selected) g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, accent);

        boolean bar = progress >= 0f;
        if (bar) FortuneGui.bar(g, x + 3, y + h - 4, w - 6, 2, progress, accent);

        int color;
        if (!active && !display) color = FortuneGui.TEXT_MUTED;
        else if (hover) color = 0xFFFFFFFF;
        else if (selected) color = FortuneGui.alpha(accent, 0xFF);
        else color = display ? FortuneGui.TEXT : 0xFFD5E4E8;
        int textY = y + (h - (bar ? 11 : 8)) / 2;
        if (alignLeft) FortuneGui.drawFitted(g, font, getMessage(), x + 6, textY, w - 10, color, false);
        else FortuneGui.drawFitted(g, font, getMessage(), x + w / 2 + 1, textY, w - 8, color, true);
    }

    @Override
    public void playDownSound(@NotNull SoundManager handler) {
        if (!display) super.playDownSound(handler);
    }
}
