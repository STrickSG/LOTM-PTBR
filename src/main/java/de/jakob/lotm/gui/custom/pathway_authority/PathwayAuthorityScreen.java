package de.jakob.lotm.gui.custom.pathway_authority;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.PathwayAuthority;
import de.jakob.lotm.beyonders.abilities.common.PathwayAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.PathwayAuthorityActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class PathwayAuthorityScreen extends Screen {
    private static final int WIDTH = 360;
    private static final int HEIGHT = 230;
    private static final int ROW = 20;
    private final String pathway;
    private final List<Entry> abilities = new ArrayList<>();
    private final List<Entry> shown = new ArrayList<>();
    private EditBox search;
    private int scroll;

    public PathwayAuthorityScreen(String pathway) {
        super(Component.translatable("gui.lotmcraft.pathway_authority.title"));
        this.pathway = pathway;
        for (Ability ability : LOTMCraft.abilityHandler.getAbilities()) {
            if (ability instanceof PathwayAuthorityAbility || !ability.getRequirements().containsKey(pathway)) continue;
            abilities.add(new Entry(ability.getId(), ability.getRequirements().get(pathway), Component.translatable("lotmcraft." + ability.getId())));
        }
        for (PassiveAbility passive : PassiveAbilityHandler.passiveAbilities) {
            if (!passive.getRequirements().containsKey(pathway)) continue;
            abilities.add(new Entry(passive.getId(), passive.getRequirements().get(pathway),
                    Component.translatable("ability.lotmcraft." + passive.getId()).append(" ").append(Component.translatable("gui.lotmcraft.pathway_authority.passive"))));
        }
        abilities.sort(Comparator.comparingInt((Entry entry) -> -entry.base()).thenComparing(Entry::id));
        shown.addAll(abilities);
    }

    private int left() {
        return this.width / 2 - WIDTH / 2;
    }

    private int top() {
        return this.height / 2 - HEIGHT / 2;
    }

    private int visibleRows() {
        return (HEIGHT - 52) / ROW;
    }

    @Override
    protected void init() {
        search = new EditBox(font, left() + 8, top() + 22, WIDTH - 16, 14, Component.empty());
        search.setResponder(text -> filter());
        addRenderableWidget(search);
    }

    private void filter() {
        String query = search.getValue().toLowerCase(Locale.ROOT);
        shown.clear();
        for (Entry entry : abilities) {
            if (query.isEmpty() || entry.name().getString().toLowerCase(Locale.ROOT).contains(query)) shown.add(entry);
        }
        scroll = 0;
    }

    private int toggleX() {
        return left() + WIDTH - 150;
    }

    private int minusX() {
        return left() + WIDTH - 72;
    }

    private int plusX() {
        return left() + WIDTH - 24;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int rowY = top() + 42;
        for (int i = scroll; i < shown.size() && i < scroll + visibleRows(); i++) {
            Entry entry = shown.get(i);
            if (mouseY >= rowY && mouseY < rowY + ROW - 2) {
                if (mouseX >= toggleX() && mouseX < toggleX() + 56) return !PathwayAuthority.canDisable(entry.id()) || send(entry, PathwayAuthority.TOGGLE);
                if (!PathwayAuthority.canDisable(entry.id())) return true;
                if (mouseX >= minusX() && mouseX < minusX() + 16) return send(entry, -1);
                if (mouseX >= plusX() && mouseX < plusX() + 16) return send(entry, 1);
            }
            rowY += ROW;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean send(Entry entry, int action) {
        PacketHandler.sendToServer(new PathwayAuthorityActionPacket(entry.id(), action));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(Math.max(0, shown.size() - visibleRows()), scroll - (int) Math.signum(scrollY)));
        return true;
    }

    private void button(GuiGraphics graphics, int x, int y, int w, String text, int color, boolean hovered) {
        graphics.fill(x, y, x + w, y + ROW - 2, hovered ? 0xFF505070 : 0xFF303048);
        graphics.drawCenteredString(font, text, x + w / 2, y + 5, color);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = left();
        int y = top();
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xD0101018);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title.copy().append(" - ").append(Component.translatable("lotm.pathway." + pathway)), x + 8, y + 8, 0xE0C070);
        int rowY = y + 42;
        for (int i = scroll; i < shown.size() && i < scroll + visibleRows(); i++) {
            Entry entry = shown.get(i);
            int base = entry.base();
            int shift = PathwayAuthority.canDisable(entry.id()) ? PathwayAuthority.shift(pathway, entry.id()) : 0;
            int effective = PathwayAuthority.effectiveSequence(base, shift);
            boolean locked = !PathwayAuthority.canDisable(entry.id());
            boolean disabled = !locked && PathwayAuthority.isDisabled(pathway, entry.id());
            boolean hoveredRow = mouseY >= rowY && mouseY < rowY + ROW - 2;
            String label = font.plainSubstrByWidth(entry.name().getString(), WIDTH - 170);
            graphics.drawString(font, label, x + 8, rowY + 5, disabled ? 0x777777 : 0xDDDDDD);
            String state = locked ? "gui.lotmcraft.pathway_authority.locked" : disabled ? "gui.lotmcraft.pathway_authority.off" : "gui.lotmcraft.pathway_authority.on";
            button(graphics, toggleX(), rowY, 56, Component.translatable(state).getString(),
                    locked ? 0x999999 : disabled ? 0xDD5555 : 0x66DD66, !locked && hoveredRow && mouseX >= toggleX() && mouseX < toggleX() + 56);
            if (!locked) button(graphics, minusX(), rowY, 16, "-", 0xFFFFFF, hoveredRow && mouseX >= minusX() && mouseX < minusX() + 16);
            String sequence = Component.translatable("gui.lotmcraft.pathway_authority.sequence", effective).getString();
            graphics.drawCenteredString(font, sequence, (minusX() + 16 + plusX()) / 2, rowY + 5, shift == 0 ? 0xBBBBBB : 0x88DDFF);
            if (!locked) button(graphics, plusX(), rowY, 16, "+", 0xFFFFFF, hoveredRow && mouseX >= plusX() && mouseX < plusX() + 16);
            rowY += ROW;
        }
        if (shown.size() > visibleRows()) {
            graphics.drawString(font, (scroll + 1) + "-" + Math.min(shown.size(), scroll + visibleRows()) + " / " + shown.size(), x + 8, y + HEIGHT - 10, 0x777777);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Entry(String id, int base, Component name) {}
}
