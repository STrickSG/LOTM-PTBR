package de.jakob.lotm.rendering.demoness;

import de.jakob.lotm.beyonders.abilities.demoness.common.CustomPlague;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.CreatePlaguePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class PlagueCreatorScreen extends Screen {

    private static final int ROW = 18;
    private static final int BASE_WIDTH = 260;
    private static final int WOUND_WIDTH = 190;
    private static final int ACCENT = 0xFF9DB04A;
    /** Name box sits at top+22..38, the points line at top+44, stat rows start below it. */
    private static final int STATS_Y = 58;

    private final int budget;
    private final int slotsLeft;
    private final boolean wounds;
    private final List<CustomPlague.Stat> baseStats = new ArrayList<>();
    private final List<CustomPlague.Stat> woundStats = new ArrayList<>();
    private int panelWidth;
    private final int[] values = new int[CustomPlague.Stat.values().length];
    private EditBox name;
    private Button create;
    private int top;
    private int left;

    public PlagueCreatorScreen(int budget, int slotsLeft, boolean wounds) {
        super(Component.translatable("gui.lotmcraft.plague_creator.title"));
        this.budget = budget;
        this.slotsLeft = slotsLeft;
        this.wounds = wounds;
        for (CustomPlague.Stat stat : CustomPlague.Stat.values()) {
            if (!stat.wound()) baseStats.add(stat);
            else if (wounds) woundStats.add(stat);
        }
        this.panelWidth = BASE_WIDTH + (woundStats.isEmpty() ? 0 : WOUND_WIDTH);
        for (CustomPlague.Stat stat : CustomPlague.Stat.values()) values[stat.ordinal()] = stat.min;
    }

    @Override
    protected void init() {
        int rows = Math.max(baseStats.size(), woundStats.size());
        int height = STATS_Y + 34 + rows * ROW;
        left = (width - panelWidth) / 2;
        top = Math.max(8, (this.height - height) / 2);
        name = new EditBox(font, left + 10, top + 22, panelWidth - 20, 16, Component.translatable("gui.lotmcraft.plague_creator.name"));
        name.setMaxLength(CustomPlague.MAX_NAME);
        name.setHint(Component.translatable("gui.lotmcraft.plague_creator.name_hint"));
        addRenderableWidget(name);
        setInitialFocus(name);

        for (int i = 0; i < baseStats.size(); i++) {
            CustomPlague.Stat stat = baseStats.get(i);
            int y = top + STATS_Y + i * ROW;
            addRenderableWidget(Button.builder(Component.literal("-"), b -> change(stat, -1)).bounds(left + BASE_WIDTH - 70, y, 16, 14).build());
            addRenderableWidget(Button.builder(Component.literal("+"), b -> change(stat, 1)).bounds(left + BASE_WIDTH - 26, y, 16, 14).build());
        }
        for (int i = 0; i < woundStats.size(); i++) {
            CustomPlague.Stat stat = woundStats.get(i);
            int y = top + STATS_Y + i * ROW;
            addRenderableWidget(Button.builder(Component.literal("\u00b1"), b -> change(stat, values[stat.ordinal()] > stat.min ? -1 : 1))
                    .bounds(left + panelWidth - 26, y, 16, 14).build());
        }
        int buttonsY = top + STATS_Y + 6 + rows * ROW;
        create = addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.plague_creator.create"), b -> submit())
                .bounds(left + 10, buttonsY, panelWidth / 2 - 15, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(left + panelWidth / 2 + 5, buttonsY, panelWidth / 2 - 15, 20).build());
    }

    private void change(CustomPlague.Stat stat, int delta) {
        int current = values[stat.ordinal()];
        int next = Math.max(stat.min, Math.min(stat.max, current + delta));
        values[stat.ordinal()] = next;
        if (CustomPlague.cost(values) > budget) values[stat.ordinal()] = current;
    }

    private void submit() {
        if (name.getValue().isBlank()) return;
        List<Integer> list = new ArrayList<>();
        for (int value : values) list.add(value);
        PacketHandler.sendToServer(new CreatePlaguePacket(name.getValue(), list));
        onClose();
    }

    @Override
    public void tick() {
        super.tick();
        if (create != null) create.active = !name.getValue().isBlank();
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int bottom = top + STATS_Y + 34 + Math.max(baseStats.size(), woundStats.size()) * ROW;
        graphics.fill(left - 2, top - 2, left + panelWidth + 2, bottom + 2, 0xE0101408);
        graphics.fill(left, top, left + panelWidth, bottom, 0xF01A2010);
        graphics.fill(left, top, left + panelWidth, top + 1, ACCENT);
        if (!woundStats.isEmpty()) graphics.fill(left + BASE_WIDTH, top + STATS_Y - 4, left + BASE_WIDTH + 1, bottom - 30, 0x809DB04A);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, left + panelWidth / 2, top + 8, ACCENT);
        int spent = CustomPlague.cost(values);
        graphics.drawString(font, Component.translatable("gui.lotmcraft.plague_creator.budget", budget - spent, budget, slotsLeft),
                left + 10, top + 44, 0xFFB8C28A, false);
        for (int i = 0; i < baseStats.size(); i++) {
            CustomPlague.Stat stat = baseStats.get(i);
            int y = top + STATS_Y + i * ROW;
            graphics.drawString(font, Component.translatable(stat.key()), left + 10, y + 3, 0xFFDDE5C0, false);
            String value = String.valueOf(values[stat.ordinal()]);
            graphics.drawCenteredString(font, value, left + BASE_WIDTH - 40, y + 3, values[stat.ordinal()] > stat.min ? ACCENT : 0xFF8A9070);
        }
        for (int i = 0; i < woundStats.size(); i++) {
            CustomPlague.Stat stat = woundStats.get(i);
            int y = top + STATS_Y + i * ROW;
            boolean on = values[stat.ordinal()] > stat.min;
            graphics.drawString(font, Component.translatable(stat.key()).append(" (" + stat.cost + ")"), left + BASE_WIDTH + 10, y + 3, on ? ACCENT : 0xFF8A9070, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
