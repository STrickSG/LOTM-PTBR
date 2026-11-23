package de.jakob.lotm.story.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public class StoryButton extends AbstractButton {

    private final Runnable onPress;
    private final @Nullable String badge;
    public float appear = 1f;

    public StoryButton(int x, int y, int w, int h, Component text, @Nullable String badge, Runnable onPress) {
        super(x, y, w, h, text);
        this.onPress = onPress;
        this.badge = badge;
    }

    @Override
    public void onPress() {
        onPress.run();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (appear <= 0.01f) return;
        Font font = Minecraft.getInstance().font;
        boolean hot = active && (isHoveredOrFocused());
        int offset = Math.round((1 - StoryUi.ease(appear)) * 8);
        int x = getX() + offset;
        g.setColor(1f, 1f, 1f, appear);
        g.blitSprite(!active ? StoryUi.BUTTON_DISABLED : hot ? StoryUi.BUTTON_HOVER : StoryUi.BUTTON, x, getY(), width, height);
        g.setColor(1f, 1f, 1f, 1f);
        int color = StoryUi.alpha(!active ? StoryUi.MUTED : hot ? StoryUi.GOLD : StoryUi.PARCHMENT, appear);
        int ty = getY() + (height - 8) / 2;
        if (badge != null) {
            int bx = x + 6;
            StoryUi.text(g, font, Component.literal(badge), bx, ty, StoryUi.alpha(hot ? StoryUi.GOLD : StoryUi.GOLD_DIM, appear));
            int tx = bx + font.width(badge) + 6;
            g.fill(tx - 4, getY() + 3, tx - 3, getY() + height - 3, StoryUi.alpha(0x60B08D57, appear));
            Component text = Component.literal(font.substrByWidth(getMessage(), width - (tx - x) - 6).getString());
            StoryUi.text(g, font, text, tx + (hot ? 1 : 0), ty, color);
        } else {
            StoryUi.text(g, font, getMessage(), x + (width - font.width(getMessage())) / 2, ty, color);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
