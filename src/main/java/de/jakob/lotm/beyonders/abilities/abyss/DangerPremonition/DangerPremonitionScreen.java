package de.jakob.lotm.beyonders.abilities.abyss.DangerPremonition;

import de.jakob.lotm.beyonders.abilities.abyss.DevilWorship.DevilWorshipAbility;
import de.jakob.lotm.network.packets.toClient.DangerPremonitionPacket;
import de.jakob.lotm.network.packets.toClient.DangerPremonitionPacket.ProfileEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.List;


public class DangerPremonitionScreen extends Screen {
    // palette
    private static final int DIM = 0xB0000000;
    private static final int COVER_EDGE = 0xFF241408;
    private static final int COVER = 0xFF3A2212;
    private static final int SPINE = 0xFF4A2C16;
    private static final int PAGE_LEFT = 0xFFE9DDBB;
    private static final int PAGE_RIGHT = 0xFFE4D6AF;
    private static final int INK = 0xFF2B1D0E;
    private static final int INK_FADED = 0xFF8A7A60;
    private static final int INK_RED = 0xFF8B1A1A;
    private static final int HOVER_WASH = 0x22000000;
    private static final int SELECT_WASH = 0x2E8B1A1A;
    private static final int BAR_BACK = 0x33000000;

    private static final int ROW_H = 24;
    private static final int SCROLL_STEP = 14;

    private List<ProfileEntry> entries;
    private String selectedUuid = null;
    private float scroll = 0f;

    // layout
    private int bookX, bookY, bookW, bookH;
    private int pageY, pageH, pageW, leftX, rightX;
    private int listX, listW, listTop, listBottom;

    private int[] echoBounds = null;
    private String echoUuid = null;

    public static void open(List<ProfileEntry> entries) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DangerPremonitionScreen screen) {
            screen.refresh(entries);
        } else {
            mc.setScreen(new DangerPremonitionScreen(entries));
        }
    }

    private DangerPremonitionScreen(List<ProfileEntry> entries) {
        super(Component.translatableWithFallback("ability.lotmcraft.divination.danger_premonition", "Danger Premonition"));
        this.entries = entries;
    }

    private void refresh(List<ProfileEntry> newEntries) {
        this.entries = newEntries;
        if (selectedUuid != null && selected() == null) selectedUuid = null;
        clampScroll();
    }

    private ProfileEntry selected() {
        if (selectedUuid == null) return null;
        for (ProfileEntry e : entries) if (e.uuid().equals(selectedUuid)) return e;
        return null;
    }

    @Override
    protected void init() {
        layout();
    }

    private void layout() {
        bookW = Math.min(width - 16, 400);
        bookH = Math.min(height - 16, 240);
        bookX = (width - bookW) / 2;
        bookY = (height - bookH) / 2;
        int cover = 6, spine = 8;
        pageW = (bookW - cover * 2 - spine) / 2;
        leftX = bookX + cover;
        rightX = leftX + pageW + spine;
        pageY = bookY + cover;
        pageH = bookH - cover * 2;
        listX = leftX + 10;
        listW = pageW - 22;
        listTop = pageY + 32;
        listBottom = pageY + pageH - 10;
        clampScroll();
    }

    private int maxScroll() {
        return Math.max(0, entries.size() * ROW_H - (listBottom - listTop));
    }

    private void clampScroll() {
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
    }

    //input
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (float) (scrollY * SCROLL_STEP);
        clampScroll();
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);

        if (echoBounds != null && echoUuid != null && mx >= echoBounds[0] && mx <= echoBounds[2] && my >= echoBounds[1] && my <= echoBounds[3]) {
            PacketDistributor.sendToServer(new DangerPremonitionPacket.ArmEcho(echoUuid));
            onClose();
            return true;
        }

        if (mx >= listX && mx <= listX + listW && my >= listTop && my <= listBottom) {
            int index = (int) ((my - listTop + scroll) / ROW_H);
            if (index >= 0 && index < entries.size()) {
                ProfileEntry e = entries.get(index);
                if (!e.pending()) selectedUuid = e.uuid();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
    //render
    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        layout();
        g.fill(0, 0, width, height, DIM);
        drawBook(g);
        drawLeftPage(g, mouseX, mouseY);
        drawRightPage(g, mouseX, mouseY);
    }

    private void drawBook(GuiGraphics g) {
        g.fill(bookX, bookY, bookX + bookW, bookY + bookH, COVER_EDGE);
        g.fill(bookX + 2, bookY + 2, bookX + bookW - 2, bookY + bookH - 2, COVER);
        g.fill(leftX, pageY, leftX + pageW, pageY + pageH, PAGE_LEFT);
        g.fill(rightX, pageY, rightX + pageW, pageY + pageH, PAGE_RIGHT);
        g.fill(leftX + pageW, pageY, rightX, pageY + pageH, SPINE);
        for (int i = 0; i < 9; i++) {
            int alpha = (int) (0x48 * (1f - i / 9f));
            int color = alpha << 24;
            g.fill(leftX + pageW - 1 - i, pageY, leftX + pageW - i, pageY + pageH, color);
            g.fill(rightX + i, pageY, rightX + i + 1, pageY + pageH, color);
        }
    }

    private void drawLeftPage(GuiGraphics g, int mouseX, int mouseY) {
        centered(g, de.jakob.lotm.util.LotmText.t("ability.lotmcraft.divination.danger_premonition", "Danger Premonition"), leftX + pageW / 2, pageY + 10, INK_RED);
        g.fill(leftX + 14, pageY + 22, leftX + pageW - 14, pageY + 23, INK_FADED);
        if (entries.isEmpty()) {
            int y = listTop + 10;
            for (FormattedCharSequence line : font.split(Component.translatableWithFallback("lotmcraft.msg.danger_premonition_screen.no_one_has_drawn_your_attention", "No one has drawn your attention yet."), listW)) {
                int w = font.width(line);
                g.drawString(font, line, listX + (listW - w) / 2, y, INK_FADED, false);
                y += 11;
            }
            return;
        }
        g.enableScissor(listX, listTop, listX + listW, listBottom);
        for (int i = 0; i < entries.size(); i++) {
            ProfileEntry e = entries.get(i);
            int y = listTop + i * ROW_H - (int) scroll;
            if (y + ROW_H < listTop || y > listBottom) continue;
            boolean isSelected = e.uuid().equals(selectedUuid);
            boolean hovered = !e.pending() && mouseX >= listX && mouseX <= listX + listW && mouseY >= Math.max(y, listTop) && mouseY <= Math.min(y + ROW_H, listBottom) && mouseY >= y && mouseY < y + ROW_H;
            if (isSelected) {
                g.fill(listX, y, listX + listW, y + ROW_H - 2, SELECT_WASH);
                g.fill(listX, y, listX + 2, y + ROW_H - 2, INK_RED);
            } else if (hovered) {
                g.fill(listX, y, listX + listW, y + ROW_H - 2, HOVER_WASH);
            }
            int nameColor = e.pending() ? INK_FADED : INK;
            g.drawString(font, de.jakob.lotm.util.LotmText.tr(e.name()), listX + 6, y + 3, nameColor, false);

            String sub = e.pending() ? de.jakob.lotm.util.LotmText.f("lotmcraft.msg.danger_premonition_screen.logging", "logging %s%%", Math.round(e.startFraction() * 100)) : de.jakob.lotm.util.LotmText.f("lotmcraft.msg.danger_premonition_screen.stage", "Stage %s", e.stage());
            g.drawString(font, sub, listX + 6, y + 13, INK_FADED, false);
            float fraction = e.pending() ? e.startFraction() : e.stageFraction();
            int bx1 = listX + 6, bx2 = listX + listW - 6, by = y + ROW_H - 4;
            g.fill(bx1, by, bx2, by + 1, BAR_BACK);
            g.fill(bx1, by, bx1 + Math.round((bx2 - bx1) * fraction), by + 1, INK_RED);
        }
        g.disableScissor();
        // scrollbar
        int max = maxScroll();
        if (max > 0) {
            int trackX = listX + listW + 3, trackH = listBottom - listTop;
            g.fill(trackX, listTop, trackX + 2, listBottom, BAR_BACK);
            int thumbH = Math.max(12, trackH * trackH / (trackH + max));
            int thumbY = listTop + Math.round((trackH - thumbH) * (scroll / max));
            g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, INK_RED);
        }
    }

    private void drawRightPage(GuiGraphics g, int mouseX, int mouseY) {
        echoBounds = null;
        echoUuid = null;
        int cx = rightX + pageW / 2;
        ProfileEntry e = selected();
        if (e == null) {
            int y = pageY + pageH / 2 - 10;
            for (FormattedCharSequence line : font.split(Component.translatableWithFallback("lotmcraft.msg.danger_premonition_screen.choose_a_name_from_the_left", "Choose a name from the left page."), pageW - 30)) {
                g.drawString(font, line, cx - font.width(line) / 2, y, INK_FADED, false);
                y += 11;
            }
            return;
        }
        centered(g, de.jakob.lotm.util.LotmText.tr(e.name()), cx, pageY + 10, INK_RED);
        centered(g, de.jakob.lotm.util.LotmText.f("lotmcraft.msg.danger_premonition_screen.stage", "Stage %s", e.stage()), cx, pageY + 22, INK_FADED);

        int barX1 = rightX + 22, barX2 = rightX + pageW - 22, barY = pageY + 34;
        g.fill(barX1, barY, barX2, barY + 3, BAR_BACK);
        g.fill(barX1, barY, barX1 + Math.round((barX2 - barX1) * e.stageFraction()), barY + 3, INK_RED);
        g.fill(rightX + 14, pageY + 42, rightX + pageW - 14, pageY + 43, INK_FADED);

        int textX = rightX + 14;
        int textW = pageW - 28;
        int y = pageY + 50;

        y = entry(g, textX, y, textW, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.direction", "Direction"), e.direction().isEmpty() ? "?" : de.jakob.lotm.util.LotmText.tr(e.direction()), true, 0);
        y = entry(g, textX, y, textW, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.pathway", "Pathway"), e.pathway().isEmpty() ? "" : DevilWorshipAbility.prettyPathway(e.pathway()), e.stage() >= 1, 1);
        y = entry(g, textX, y, textW, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.sequence", "Sequence"), e.sequence() < 0 ? "" : String.valueOf(e.sequence()), e.stage() >= 2, 2);
        y = entry(g, textX, y, textW, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.name", "Name"), e.stage() >= 3 ? e.name() : "", e.stage() >= 3, 3);
        String coords = e.coords().isEmpty() ? "" : de.jakob.lotm.util.LotmText.f("lotmcraft.msg.danger_premonition_screen.coords", "%s (every %s min)", e.coords(), e.updateMinutes());
        y = entry(g, textX, y, textW, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.coordinates", "Coordinates"), coords, e.stage() >= 4, 4);
        y = entry(g, textX, y, textW, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.allies", "Allies"), e.allies().isEmpty() ? de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.none_known", "none known") : String.join(", ", e.allies()), e.stage() >= 6, 6);
        entry(g, textX, y, textW, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.anchors", "Anchors"), e.anchors().isEmpty() ? de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.none_known", "none known") : String.join(", ", e.anchors()), e.stage() >= 7, 7);

        int echoY = pageY + pageH - 18;
        if (e.echoUnlocked()) {
            boolean ready = e.echoCooldownSecs() <= 0;
            String text = ready ? de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.echo_ready", "~ Echo of Corruption ~") : de.jakob.lotm.util.LotmText.f("lotmcraft.msg.danger_premonition_screen.echo_cooldown", "~ Echo of Corruption (%sm %ss) ~", e.echoCooldownSecs() / 60, e.echoCooldownSecs() % 60);
            int w = font.width(text);
            int x = cx - w / 2;
            boolean hovered = ready && mouseX >= x && mouseX <= x + w && mouseY >= echoY && mouseY <= echoY + 10;
            int color = ready ? INK_RED : INK_FADED;
            g.drawString(font, text, x, echoY, color, false);
            if (hovered) g.fill(x, echoY + 10, x + w, echoY + 11, INK_RED);
            if (ready) {
                echoBounds = new int[]{x, echoY, x + w, echoY + 10};
                echoUuid = e.uuid();
            }
        } else {
            centered(g, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.danger_premonition_screen.echo_locked", "Echo of Corruption: ??? (stage 5)"), cx, echoY, INK_FADED);
        }
    }
    private int entry(GuiGraphics g, int x, int y, int maxW, String label, String value, boolean unlocked, int stage) {
        String text = unlocked ? label + ": " + value : de.jakob.lotm.util.LotmText.f("lotmcraft.msg.danger_premonition_screen.locked", "%s: ???  (stage %s)", label, stage);
        int color = unlocked ? INK : INK_FADED;
        for (FormattedCharSequence line : font.split(Component.literal(text), maxW)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y + 3;
    }
    private void centered(GuiGraphics g, String text, int cx, int y, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y, color, false);
    }
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    @Override
    public void renderBackground(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }
}