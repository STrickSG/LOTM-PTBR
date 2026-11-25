
package de.jakob.lotm.beyonders.abilities.abyss.evil;

import de.jakob.lotm.beyonders.abilities.abyss.MonarchOfTheSinfulAbility;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class CourtScreen extends Screen {

    private enum Page { SELECT, OPTIONS }

    private static final int PER_PAGE = 6;
    private static final int GOLD = 0xFFD700;
    private static final int PURPLE = 0x9932CC;
    private static final int GRAY = 0xCCCCCC;

    private final int mode;
    private final float stacks;
    private final boolean courtActive;
    private final List<CourtNetwork.Entry> entries;
    private final Set<String> selected = new LinkedHashSet<>();

    private Page page = Page.SELECT;
    private CourtNetwork.Entry target;
    private int pageIndex;

    public static void open(int mode, float stacks, List<CourtNetwork.Entry> entries, boolean courtActive) {
        Minecraft.getInstance().setScreen(new CourtScreen(mode, stacks, entries, courtActive));
    }
    private CourtScreen(int mode, float stacks, List<CourtNetwork.Entry> entries, boolean courtActive) {
        super(Component.literal(mode == CourtNetwork.SUMMON ? "Summon the Court" : "Punish the Court"));
        this.mode = mode;
        this.stacks = stacks;
        this.entries = entries;
        this.courtActive = courtActive;
    }
    @Override
    protected void init() {
        rebuild();
    }
    private Button add(int x, int y, int w, String text, String tooltip, Runnable action) {
        Button.Builder builder = Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20);
        if (tooltip != null && !tooltip.isEmpty()) builder.tooltip(Tooltip.create(Component.literal(tooltip)));
        return addRenderableWidget(builder.build());
    }
    private int pageCount() {
        return Math.max(1, (entries.size() + PER_PAGE - 1) / PER_PAGE);
    }
    private void rebuild() {
        clearWidgets();
        int cx = width / 2;
        int y = 62;
        if (courtActive) {
            add(cx - 120, 100, 240, "End Court", "Dismiss your court and return everyone to their original position.", this::confirmEndCourt);
            add(cx - 120, 130, 240, "Close", null, this::onClose);
            return;
        }
        if (entries.isEmpty()) {
            add(cx - 120, 130, 240, "Close", null, this::onClose);
            return;
        }
        if (page == Page.SELECT) {
            int start = pageIndex * PER_PAGE;
            int end = Math.min(entries.size(), start + PER_PAGE);
            for (int i = start; i < end; i++) {
                CourtNetwork.Entry e = entries.get(i);
                boolean on = selected.contains(e.uuid());
                String label = (mode == CourtNetwork.SUMMON && on ? "[x] " : "") + e.name() + " | Seq " + e.seq() + (e.pathway().isEmpty() ? "" : " (" + pretty(e.pathway()) + ")") + String.format(Locale.ROOT, " | %.2f", e.stacks());
                add(cx - 170, y, 340, label, null, () -> {
                    if (mode == CourtNetwork.SUMMON) if (!selected.remove(e.uuid())) selected.add(e.uuid());
                    else {
                        target = e;
                        page = Page.OPTIONS;
                    }
                    rebuild();
                });
                y += 22;
            }
            y = 62 + PER_PAGE * 22 + 4;
            Button prev = add(cx - 170, y, 20, "<", null, () -> {
                pageIndex--;
                rebuild();
            });
            Button next = add(cx + 150, y, 20, ">", null, () -> {
                pageIndex++;
                rebuild();
            });
            prev.active = pageIndex > 0;
            next.active = pageIndex < pageCount() - 1;
            y += 26;
            if (mode == CourtNetwork.SUMMON) {
                Button confirm = add(cx - 120, y, 240, "Summon the Court (" + selected.size() + ")", null, this::confirmSummon);
                confirm.active = !selected.isEmpty();
                y += 24;
            }
            add(cx - 120, y, 240, "Close", null, this::onClose);
        }
        else {
            MonarchOfTheSinfulAbility.Punishment[] options = MonarchOfTheSinfulAbility.Punishment.values();
            for (int i = 0; i < options.length; i++) {
                MonarchOfTheSinfulAbility.Punishment p = options[i];
                int index = i;
                Button b = add(cx - 140, y, 280, String.format(Locale.ROOT, "%s | costs %.1f", p.title, p.cost), p.description, () -> confirmPunish(index));
                b.active = stacks >= p.cost;
                y += 24;
            }
            add(cx - 140, y + 8, 280, "Back", null, () -> {
                page = Page.SELECT;
                rebuild();
            });
        }
    }
    private void confirmSummon() {
        if (selected.isEmpty()) return;
        PacketDistributor.sendToServer(new CourtNetwork.Action(CourtNetwork.SUMMON, -1, new ArrayList<>(selected)));
        onClose();
    }
    private void confirmPunish(int punishment) {
        if (target == null) return;
        PacketDistributor.sendToServer(new CourtNetwork.Action(CourtNetwork.PUNISH, punishment, List.of(target.uuid())));
        onClose();
    }
    private static String pretty(String pathway) {
        StringBuilder out = new StringBuilder();
        for (String part : pathway.split("_")) {
            if (part.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }
    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int cx = width / 2;
        if (courtActive) {
            g.drawCenteredString(font, "Your Court Is In Session", cx, 35, GOLD);
            g.drawCenteredString(font, "Dismiss the court whenever you wish.", cx, 65, GRAY);
            return;
        }
        if (entries.isEmpty()) {
            g.drawCenteredString(font, getTitle(), cx, 30, GOLD);
            g.drawCenteredString(font, "No sinners weaker than you are present.", cx, 85, PURPLE);
            g.drawCenteredString(font, "There is nobody available to summon or punish.", cx, 100, GRAY);
            return;
        }
        if (page == Page.OPTIONS && target != null) {
            g.drawCenteredString(font, "Punish " + target.name(), cx, 20, GOLD);
            g.drawCenteredString(font, "Choose the punishment. It is paid for with your evil stacks.", cx, 36, GRAY);
            g.drawCenteredString(font, String.format(Locale.ROOT, "Your evil stacks: %.2f", stacks), cx, 48, PURPLE);
            return;
        }
        g.drawCenteredString(font, getTitle(), cx, 20, GOLD);
        g.drawCenteredString(font,
                mode == CourtNetwork.SUMMON ? "Choose the sinners to call to your court" : "Choose a sinner to punish",
                cx, 36, GRAY);
        if (mode == CourtNetwork.PUNISH) {
            g.drawCenteredString(font, String.format(Locale.ROOT, "Your evil stacks: %.2f", stacks), cx, 48, PURPLE);
        }
        g.drawCenteredString(font, (pageIndex + 1) + " / " + pageCount(), cx, 62 + PER_PAGE * 22 + 10, GRAY);
    }
    private void confirmEndCourt() {
        PacketDistributor.sendToServer(new CourtNetwork.Action(CourtNetwork.END_COURT, -1, List.of()));
        onClose();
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
