package de.jakob.lotm.story.client;

import de.jakob.lotm.story.network.StoryHistory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class StoryDocumentScreen extends Screen {

    private record Style(ResourceLocation paper, float aspect, int ink, int heading, float marginX, float marginTop, float marginBottom) {}

    private static Style style(String name) {
        return switch (name) {
            case "note" -> new Style(StoryUi.sprite("paper_note"), 0.82f, 0xFF3A2A1A, 0xFF5A3A1E, 0.13f, 0.14f, 0.12f);
            case "book" -> new Style(StoryUi.sprite("paper_book"), 0.74f, 0xFF2A1E12, 0xFF6B2A1A, 0.15f, 0.10f, 0.10f);
            case "file" -> new Style(StoryUi.sprite("paper_file"), 0.76f, 0xFF1F1F26, 0xFF7A1F1F, 0.12f, 0.17f, 0.09f);
            case "ledger" -> new Style(StoryUi.sprite("paper_ledger"), 0.78f, 0xFF1E2A22, 0xFF3A2A12, 0.16f, 0.11f, 0.09f);
            case "map" -> new Style(StoryUi.sprite("paper_map"), 1.12f, 0xFF3B2A16, 0xFF6B3A16, 0.12f, 0.13f, 0.12f);
            case "official" -> new Style(StoryUi.sprite("paper_official"), 0.74f, 0xFF1A1A2A, 0xFF7A1A1A, 0.13f, 0.15f, 0.14f);
            default -> new Style(StoryUi.sprite("paper_letter"), 0.74f, 0xFF2B2116, 0xFF4A2E14, 0.13f, 0.11f, 0.10f);
        };
    }

    private static final int LINE = 10;

    private final StoryHistory.Document doc;
    private final @Nullable Screen back;
    private final Style style;
    private final List<List<FormattedCharSequence>> pages = new ArrayList<>();
    private int page;
    private final long openedAt = System.currentTimeMillis();
    private StoryButton prev, next;

    public StoryDocumentScreen(StoryHistory.Document doc, @Nullable Screen back) {
        super(doc.title());
        this.doc = doc;
        this.back = back;
        this.style = style(doc.style());
    }

    private int paperH() { return Math.min(height - 44, 250); }
    private int paperW() { return Math.min(width - 20, Math.round(paperH() * style.aspect())); }
    private int paperX() { return (width - paperW()) / 2; }
    private int paperY() { return (height - paperH()) / 2 - 10; }
    private int textX() { return paperX() + Math.round(paperW() * style.marginX()); }
    private int textW() { return paperW() - 2 * Math.round(paperW() * style.marginX()); }
    private int textY() { return paperY() + Math.round(paperH() * style.marginTop()); }
    private int textH() { return paperH() - Math.round(paperH() * style.marginTop()) - Math.round(paperH() * style.marginBottom()); }

    @Override
    protected void init() {
        paginate();
        page = Math.min(page, pages.size() - 1);
        int by = paperY() + paperH() + 6;
        int cx = width / 2;
        prev = addRenderableWidget(new StoryButton(cx - 92, by, 22, 17, Component.literal("<"), null, () -> flip(-1)));
        next = addRenderableWidget(new StoryButton(cx + 70, by, 22, 17, Component.literal(">"), null, () -> flip(1)));
        addRenderableWidget(new StoryButton(cx - 40, by, 80, 17, CommonComponents.GUI_DONE, null, this::onClose));
        updateButtons();
        if (minecraft != null && minecraft.player != null && System.currentTimeMillis() - openedAt < 200) {
            minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.8f, 0.9f);
        }
    }

    private void paginate() {
        pages.clear();
        int perPage = Math.max(3, textH() / LINE);
        List<FormattedCharSequence> current = new ArrayList<>();
        int titleLines = font.split(doc.title(), Math.round(textW() / 1.15f)).size();
        int used = titleLines * 12 / LINE + 1;
        for (int i = 0; i < doc.pages().size(); i++) {
            if (i > 0 && !current.isEmpty()) {
                pages.add(current);
                current = new ArrayList<>();
                used = 0;
            }
            for (FormattedCharSequence seq : font.split(doc.pages().get(i), textW())) {
                if (used >= perPage) {
                    pages.add(current);
                    current = new ArrayList<>();
                    used = 0;
                }
                current.add(seq);
                used++;
            }
        }
        if (!doc.author().getString().isEmpty() && used + 2 > perPage) {
            pages.add(current);
            current = new ArrayList<>();
        }
        pages.add(current);
    }

    private void flip(int dir) {
        int n = Math.max(0, Math.min(pages.size() - 1, page + dir));
        if (n == page) return;
        page = n;
        updateButtons();
        if (minecraft != null && minecraft.player != null) minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.7f, 1.0f);
    }

    private void updateButtons() {
        if (prev != null) prev.visible = page > 0;
        if (next != null) next.visible = page < pages.size() - 1;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_PAGE_UP -> { flip(-1); return true; }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_PAGE_DOWN, GLFW.GLFW_KEY_SPACE -> {
                if (page < pages.size() - 1) flip(1); else onClose();
                return true;
            }
            default -> { return super.keyPressed(keyCode, scanCode, modifiers); }
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        flip(sy > 0 ? -1 : 1);
        return true;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        float open = StoryUi.ease((System.currentTimeMillis() - openedAt) / 300f);
        int lift = Math.round((1 - open) * 16);
        int x = paperX(), y = paperY() + lift, w = paperW(), h = paperH();
        g.fill(x + 4, y + 5, x + w + 4, y + h + 5, 0x55000000);
        g.blitSprite(style.paper(), x, y, w, h);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        float open = StoryUi.ease((System.currentTimeMillis() - openedAt) / 300f);
        int lift = Math.round((1 - open) * 16);
        int x = textX(), y = textY() + lift, w = textW();
        if (pages.isEmpty()) return;
        if (page == 0) {
            float s = 1.15f;
            List<FormattedCharSequence> title = font.split(doc.title(), Math.round(w / s));
            for (FormattedCharSequence seq : title) {
                g.pose().pushPose();
                g.pose().translate(x + (w - font.width(seq) * s) / 2f, y, 0);
                g.pose().scale(s, s, 1f);
                g.drawString(font, seq, 0, 0, style.heading(), false);
                g.pose().popPose();
                y += 12;
            }
            g.fill(x + w / 4, y + 2, x + w - w / 4, y + 3, (style.heading() & 0xFFFFFF) | 0x60000000);
            y += LINE - 2;
        }
        for (FormattedCharSequence seq : pages.get(page)) {
            g.drawString(font, seq, x, y, style.ink(), false);
            y += LINE;
        }
        if (page == pages.size() - 1 && !doc.author().getString().isEmpty()) {
            Component sig = Component.literal("— ").append(doc.author());
            List<FormattedCharSequence> sl = font.split(sig, w);
            y += 4;
            for (FormattedCharSequence seq : sl) {
                g.drawString(font, seq, x + w - font.width(seq), y, style.heading(), false);
                y += LINE;
            }
        }
        if (pages.size() > 1) {
            Component count = Component.literal((page + 1) + " / " + pages.size());
            StoryUi.text(g, font, count, width / 2 - font.width(count) / 2, paperY() + paperH() + 11 + 17, StoryUi.MUTED);
        }
    }
}
