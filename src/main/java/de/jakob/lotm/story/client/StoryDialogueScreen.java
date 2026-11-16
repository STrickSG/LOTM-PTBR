package de.jakob.lotm.story.client;

import de.jakob.lotm.story.network.StoryNetwork;
import de.jakob.lotm.story.network.StoryView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class StoryDialogueScreen extends Screen {

    private static final int MS_PER_CHAR = 18;
    private static final int PANEL_HEIGHT = 74;

    private record Page(Component speaker, Component text, int choiceToken) {}

    private final List<Page> pages = new ArrayList<>();
    private final List<StoryButton> choiceButtons = new ArrayList<>();
    private int index;
    private long pageStart = System.currentTimeMillis();
    private long buttonsShownAt;
    private final long openedAt = System.currentTimeMillis();
    private boolean buttonsShown;

    public StoryDialogueScreen() {
        super(Component.translatable("story.lotmcraft.dialogue"));
    }

    public void addPages(Component speaker, List<Component> lines) {
        for (Component line : lines) pages.add(new Page(speaker, line, -1));
    }

    public void addChoice(int token) {
        StoryView.ChoiceView choice = StoryClient.choice(token);
        if (choice == null) return;
        List<Component> lines = choice.lines().isEmpty() ? List.of(Component.empty()) : choice.lines();
        for (int i = 0; i < lines.size(); i++) {
            pages.add(new Page(choice.speaker(), lines.get(i), i == lines.size() - 1 ? token : -1));
        }
    }

    private Page current() {
        return index < pages.size() ? pages.get(index) : null;
    }

    private int panelWidth() { return Math.min(width - 40, 400); }
    private int panelX() { return (width - panelWidth()) / 2; }
    private int panelY() { return height - PANEL_HEIGHT - 18; }

    @Override
    protected void init() {
        buttonsShown = false;
        clearWidgets();
        choiceButtons.clear();
        if (isRevealed()) showChoiceButtons();
    }

    private void showChoiceButtons() {
        Page page = current();
        if (page == null || page.choiceToken() < 0 || buttonsShown) return;
        StoryView.ChoiceView choice = StoryClient.choice(page.choiceToken());
        if (choice == null) return;
        buttonsShown = true;
        buttonsShownAt = System.currentTimeMillis();
        int count = choice.options().size();
        int top = Math.round(height * 0.07f) + 6;
        int available = panelY() - 14 - top;
        int pitch = 22;
        int columns = 1;
        if (count * pitch > available) pitch = Math.max(18, available / count);
        if (count * pitch > available) {
            columns = 2;
            pitch = Math.min(22, Math.max(18, available / ((count + 1) / 2)));
        }
        int rows = (count + columns - 1) / columns;
        int buttonH = pitch - 3;
        int w;
        if (columns == 1) {
            w = Math.min(panelWidth() - 60, 280);
            for (StoryView.OptionView o : choice.options()) w = Math.max(w, Math.min(panelWidth() - 20, font.width(o.text()) + 34));
        } else {
            w = (panelWidth() - 6) / 2;
        }
        int totalW = columns * w + (columns - 1) * 6;
        int x0 = (width - totalW) / 2;
        int y0 = panelY() - 10 - rows * pitch;
        for (int i = 0; i < count; i++) {
            StoryView.OptionView option = choice.options().get(i);
            final int optionIndex = option.index();
            int col = columns == 1 ? 0 : i / rows;
            int row = columns == 1 ? i : i % rows;
            StoryButton button = new StoryButton(x0 + col * (w + 6), y0 + row * pitch, w, buttonH, option.text(), String.valueOf(i + 1),
                    () -> choose(page.choiceToken(), optionIndex));
            button.active = option.available();
            button.appear = 0f;
            if (!option.available()) button.setTooltip(Tooltip.create(Component.translatable("story.lotmcraft.choice.unavailable")));
            choiceButtons.add(button);
            addRenderableWidget(button);
        }
    }

    private int visibleChars() {
        return (int) ((System.currentTimeMillis() - pageStart) / MS_PER_CHAR);
    }

    private boolean isRevealed() {
        Page page = current();
        return page == null || visibleChars() >= page.text().getString().length();
    }

    private void advance() {
        Page page = current();
        if (page == null) { onClose(); return; }
        if (!isRevealed()) {
            pageStart = 0;
            showChoiceButtons();
            return;
        }
        if (page.choiceToken() >= 0 && StoryClient.choice(page.choiceToken()) != null) return;
        nextPage();
    }

    private void nextPage() {
        index++;
        pageStart = System.currentTimeMillis();
        buttonsShown = false;
        clearWidgets();
        choiceButtons.clear();
        if (current() == null) onClose();
    }

    private void choose(int token, int option) {
        PacketDistributor.sendToServer(new StoryNetwork.Choose(token, option));
        nextPage();
    }

    @Override
    public void tick() {
        Page page = current();
        if (page == null) return;
        if (page.choiceToken() >= 0 && StoryClient.choice(page.choiceToken()) == null) {
            nextPage(); // somebody else in the group already decided
            return;
        }
        if (isRevealed()) showChoiceButtons();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        advance();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            advance();
            return true;
        }
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
            int i = keyCode - GLFW.GLFW_KEY_1;
            if (i < choiceButtons.size() && choiceButtons.get(i).active) {
                choiceButtons.get(i).onPress();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float open = StoryUi.ease((System.currentTimeMillis() - openedAt) / 300f);
        g.fillGradient(0, height / 3, width, height, 0x00000000, StoryUi.alpha(0xC0000000, open));
        int bar = Math.round(height * 0.07f * open);
        g.fill(0, 0, width, bar, 0xF0000000);
        g.fill(0, height - bar, width, height, 0xF0000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < choiceButtons.size(); i++) {
            choiceButtons.get(i).appear = Mth.clamp((now - buttonsShownAt - i * 70) / 220f, 0f, 1f);
        }
        super.render(g, mouseX, mouseY, partialTick);
        Page page = current();
        if (page == null) return;

        float open = StoryUi.ease((now - openedAt) / 260f);
        int x = panelX(), w = panelWidth();
        int y = panelY() + Math.round((1 - open) * 20);
        StoryUi.panel(g, x, y, w, PANEL_HEIGHT);

        String speaker = page.speaker().getString();
        boolean inner = speaker.equals("You");
        if (!speaker.isEmpty()) {
            int sw = font.width(page.speaker()) + 16;
            g.blitSprite(StoryUi.NAMEPLATE, x + 12, y - 9, sw, 15);
            StoryUi.text(g, font, page.speaker(), x + 20, y - 5, StoryUi.GOLD);
        }

        int remaining = visibleChars();
        int ty = y + 13;
        int color = inner ? 0xFFC8BFAE : StoryUi.PARCHMENT;
        for (FormattedCharSequence line : font.split(page.text(), w - 28)) {
            if (remaining <= 0 || ty > y + PANEL_HEIGHT - 16) break;
            StoryUi.text(g, font, truncate(line, remaining), x + 14, ty, color);
            remaining -= length(line);
            ty += font.lineHeight + 3;
        }

        int dots = Math.min(pages.size(), 12);
        int start = Math.max(0, Math.min(index - dots / 2, pages.size() - dots));
        int dx = x + (w - dots * 6) / 2;
        for (int i = 0; i < dots; i++) {
            int p = start + i;
            int c = p == index ? StoryUi.GOLD : p < index ? StoryUi.GOLD_DIM : 0xFF4A4352;
            g.fill(dx + i * 6, y + PANEL_HEIGHT - 9, dx + i * 6 + 3, y + PANEL_HEIGHT - 6, c);
        }

        if (isRevealed() && page.choiceToken() < 0) {
            int bob = (int) Math.round(Math.sin(now / 180.0) * 1.5);
            g.blitSprite(StoryUi.ARROW, x + w - 20, y + PANEL_HEIGHT - 13 + bob, 7, 4);
        }
    }

    private static int length(FormattedCharSequence seq) {
        int[] n = {0};
        seq.accept((pos, style, cp) -> { n[0]++; return true; });
        return n[0];
    }

    private static FormattedCharSequence truncate(FormattedCharSequence seq, int max) {
        return sink -> {
            int[] n = {0};
            return seq.accept((pos, style, cp) -> n[0]++ < max && sink.accept(pos, style, cp));
        };
    }
}
