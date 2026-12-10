package de.jakob.lotm.beyonders.abilities.abyss.evil;

import de.jakob.lotm.beyonders.abilities.abyss.MonarchOfTheSinfulAbility;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CourtScreen extends Screen {

    private enum Page { WRITE, OPTIONS }

    private static final class Guest {
        final String name;
        final long born;
        Guest(String name, long born) {
            this.name = name;
            this.born = born;
        }
    }

    // layout
    private static final int PAPER_W = 260;
    private static final int GAP = 16;
    private static final int SIDE_W = 170;
    private static final int PAPER_TOP = 24;
    private static final int LINE_HEIGHT = 12;
    private static final int FIRST_LINE_OFFSET = 34;
    private static final int PER_COLUMN = 8;
    // paper colors
    private static final int PAPER_COLOR = 0xFFEADFC0;
    private static final int PAPER_BORDER = 0xFF8B7355;
    private static final int INK = 0xFF2B1B0E;
    private static final int FAINT_INK = 0xFF9C8B6A;
    // text on the black background
    private static final int GRAY = 0xCCCCCC;
    private static final int PURPLE = 0x9932CC;

    private final int mode;
    private final float stacks;
    private final boolean courtActive;
    private final List<Guest> guests = new ArrayList<>();
    private Page page = Page.WRITE;
    private EditBox nameBox;
    private String draft = "";
    private long ticks = 0;

    public static void open(int mode, float stacks, boolean courtActive) {
        Minecraft.getInstance().setScreen(new CourtScreen(mode, stacks, courtActive));
    }

    private CourtScreen(int mode, float stacks, boolean courtActive) {
        super((mode == CourtNetwork.SUMMON ? Component.translatableWithFallback("lotmcraft.msg.court_screen.guest_list", "Guest List") : Component.translatableWithFallback("lotmcraft.msg.court_screen.the_accused", "The Accused")));
        this.mode = mode;
        this.stacks = stacks;
        this.courtActive = courtActive;
    }

    //geometry

    private int maxGuests() {
        return mode == CourtNetwork.SUMMON ? CourtNetwork.MAX_NAMES : 1;
    }

    private int rows() {
        return Math.min(maxGuests(), PER_COLUMN);
    }

    private int columns() {
        return (maxGuests() + PER_COLUMN - 1) / PER_COLUMN;
    }

    private int paperHeight() {
        return FIRST_LINE_OFFSET + rows() * LINE_HEIGHT + 10;
    }

    private int groupLeft() {
        return (width - (PAPER_W + GAP + SIDE_W)) / 2;
    }

    private int paperX() {
        return groupLeft();
    }

    private int sideX() {
        return groupLeft() + PAPER_W + GAP;
    }

    private int colWidth() {
        return (PAPER_W - 24) / columns();
    }

    private int columnLeft(int index) {
        return paperX() + 12 + (index / PER_COLUMN) * colWidth();
    }

    private int lineY(int index) {
        return PAPER_TOP + FIRST_LINE_OFFSET + (index % PER_COLUMN) * LINE_HEIGHT;
    }

    //widgets

    @Override
    protected void init() {
        rebuild();
    }

    @Override
    public void tick() {
        ticks++;
    }

    private Button add(int x, int y, int w, String text, String tooltip, Runnable action) {
        Button.Builder builder = Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20);
        if (tooltip != null && !tooltip.isEmpty()) builder.tooltip(Tooltip.create(Component.literal(tooltip)));
        return addRenderableWidget(builder.build());
    }
    private void rebuild() {
        clearWidgets();
        nameBox = null;
        int sx = sideX();
        int y = PAPER_TOP + 8;
        if (page == Page.WRITE) {
            nameBox = new EditBox(font, sx, y, SIDE_W, 20, Component.translatableWithFallback("lotmcraft.msg.court_screen.full_name", "Full name"));
            nameBox.setMaxLength(CourtNetwork.MAX_NAME_LENGTH);
            nameBox.setFilter(s -> s.matches("[A-Za-z0-9_]*"));
            nameBox.setHint(Component.translatableWithFallback("lotmcraft.msg.court_screen.type_their_full_name", "Type their full name..."));
            nameBox.setValue(draft);
            nameBox.setResponder(s -> draft = s);
            addRenderableWidget(nameBox);
            setInitialFocus(nameBox);
            y += 24;
            Button write = add(sx, y, SIDE_W, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.write_it_down", "Write it down"), de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.write_the_name", "Write the name onto the paper"), this::addName);
            write.active = guests.size() < maxGuests();
            y += 30;
            if (mode == CourtNetwork.SUMMON) {
                Button send = add(sx, y, SIDE_W, de.jakob.lotm.util.LotmText.f("lotmcraft.msg.court_screen.send", "Send the invitations (%s)", guests.size()), null, this::confirmSummon);
                send.active = !guests.isEmpty();
                y += 24;
            }
            if (mode == CourtNetwork.SUMMON && courtActive) {
                add(sx, y, SIDE_W, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.end_early", "End your court early"), de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.send_home", "Send every guest home now"), this::endCourt);
                y += 24;
            }
            add(sx, y, SIDE_W, de.jakob.lotm.util.LotmText.t("gui.lotmcraft.close", "Close"), null, this::onClose);
        } else {
            MonarchOfTheSinfulAbility.Punishment[] options = MonarchOfTheSinfulAbility.Punishment.values();
            for (int i = 0; i < options.length; i++) {
                MonarchOfTheSinfulAbility.Punishment p = options[i];
                int index = i;
                Button b = add(sx, y, SIDE_W, String.format(Locale.ROOT, "%s (%.1f)", de.jakob.lotm.util.LotmText.t(p.key(), p.title), p.cost),
                        de.jakob.lotm.util.LotmText.t(p.key() + ".description", p.description) + de.jakob.lotm.util.LotmText.f("lotmcraft.msg.court_screen.costs", " Costs %s of your evil stacks.", String.format(Locale.ROOT, "%.1f", p.cost)),
                        () -> confirmPunish(index));
                b.active = stacks >= p.cost;
                y += 24;
            }
            add(sx, y + 6, SIDE_W, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.cross_out", "Cross the name out"), null, this::backToWriting);
        }
    }

    //actions
    private void addName() {
        String name = draft.trim();
        if (name.isEmpty() || guests.size() >= maxGuests()) return;
        boolean duplicate = guests.stream().anyMatch(g -> g.name.equalsIgnoreCase(name));
        if (!duplicate) guests.add(new Guest(name, ticks));
        draft = "";
        if (mode == CourtNetwork.PUNISH && !guests.isEmpty()) page = Page.OPTIONS;
        rebuild();
    }
    private void strikeOut(int index) {
        if (index < 0 || index >= guests.size()) return;
        guests.remove(index);
        rebuild();
    }
    private void confirmSummon() {
        if (guests.isEmpty()) return;
        PacketDistributor.sendToServer(new CourtNetwork.Action(CourtNetwork.SUMMON, -1, names()));
        onClose();
    }
    private void endCourt() {
        PacketDistributor.sendToServer(new CourtNetwork.Action(CourtNetwork.END, -1, List.of()));
        onClose();
    }
    private void confirmPunish(int punishmentIndex) {
        if (guests.isEmpty()) return;
        PacketDistributor.sendToServer(new CourtNetwork.Action(CourtNetwork.PUNISH, punishmentIndex, names()));
        onClose();
    }
    private void backToWriting() {
        guests.clear();
        page = Page.WRITE;
        rebuild();
    }
    private List<String> names() {
        List<String> out = new ArrayList<>();
        for (Guest g : guests) out.add(g.name);
        return out;
    }
    //input
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (page == Page.WRITE && nameBox != null && nameBox.isFocused() && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            addName();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (page == Page.WRITE && button == 0) {
            int index = hoveredGuest((int) mouseX, (int) mouseY);
            if (index >= 0) {
                strikeOut(index);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    private int hoveredGuest(int mouseX, int mouseY) {
        for (int i = 0; i < guests.size(); i++) {
            int left = columnLeft(i);
            if (mouseX >= left && mouseX < left + colWidth()
                    && mouseY >= lineY(i) - 1 && mouseY < lineY(i) + LINE_HEIGHT - 1) return i;
        }
        return -1;
    }
    // render
    private void inkText(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x, y, color, false);   // no shadow: it is ink on paper
    }
    private void inkCentered(GuiGraphics g, Component text, int cx, int y, int color) {
        inkText(g, text, cx - font.width(text) / 2, y, color);
    }
    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        String hint = page == Page.OPTIONS
                ? de.jakob.lotm.util.LotmText.f("lotmcraft.msg.court_screen.hint_options", "Choose their punishment  |  your evil stacks: %s", String.format(Locale.ROOT, "%.2f", stacks))
                : mode == CourtNetwork.SUMMON ? (courtActive ? de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.hint_session", "Your court is in session. Invite more guests, or end it early") : de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.hint_guests", "Write down the full name of each guest")): de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.hint_accused", "Write down the full name of the one to be punished");
        g.drawCenteredString(font, hint, width / 2, 8, page == Page.OPTIONS ? PURPLE : GRAY);
        drawPaper(g, mouseX, mouseY, partialTick);
    }
    private void drawPaper(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int px = paperX();
        int py = PAPER_TOP;
        int ph = paperHeight();
        int pcx = px + PAPER_W / 2;
        g.fill(px + 3, py + 3, px + PAPER_W + 3, py + ph + 3, 0x66000000);   // shadow
        g.fill(px, py, px + PAPER_W, py + ph, PAPER_COLOR);
        g.renderOutline(px, py, PAPER_W, ph, PAPER_BORDER);
        Component title = Component.literal(getTitle().getString()).withStyle(ChatFormatting.BOLD);
        inkCentered(g, title, pcx, py + 10, INK);
        g.fill(pcx - 52, py + 22, pcx + 52, py + 23, INK);
        // faint ruled lines, one per slot
        for (int i = 0; i < maxGuests(); i++) {
            int left = columnLeft(i);
            int ly = lineY(i);
            g.fill(left + 2, ly + LINE_HEIGHT - 3, left + colWidth() - 4, ly + LINE_HEIGHT - 2, 0x33806040);
        }
        if (columns() > 1) {   // fold line between the columns
            int mid = px + 12 + colWidth();
            g.fill(mid - 1, py + FIRST_LINE_OFFSET - 2, mid, py + ph - 8, 0x33806040);
        }

        if (guests.isEmpty()) {
            inkText(g, Component.translatableWithFallback("lotmcraft.msg.court_screen.no_one_yet", "(no one yet)").withStyle(ChatFormatting.ITALIC), columnLeft(0) + 4, lineY(0), FAINT_INK);
            return;
        }
        int hovered = page == Page.WRITE ? hoveredGuest(mouseX, mouseY) : -1;
        float now = ticks + partialTick;
        for (int i = 0; i < guests.size(); i++) {
            Guest guest = guests.get(i);
            String line = (mode == CourtNetwork.SUMMON ? (i + 1) + ".  " : "") + guest.name;
            int visible = Math.min(line.length(), (int) ((now - guest.born) * 1.6f) + 1);
            int x = columnLeft(i) + 4;
            inkText(g, Component.literal(line.substring(0, Math.max(0, visible))), x, lineY(i), i == hovered ? FAINT_INK : INK);
            if (i == hovered) {   // click to strike out
                g.fill(x - 2, lineY(i) + 4, x + 2 + font.width(line), lineY(i) + 5, INK);
            }
        }
        if (hovered >= 0) {
            g.drawCenteredString(font, de.jakob.lotm.util.LotmText.t("lotmcraft.msg.court_screen.strike_hint", "Click a name to strike it out"), pcx, py + ph + 6, GRAY);
        }
    }
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    @Override
    public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF000000);
    }
}