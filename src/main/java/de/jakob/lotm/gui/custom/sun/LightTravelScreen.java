package de.jakob.lotm.gui.custom.sun;

import com.mojang.blaze3d.platform.InputConstants;
import de.jakob.lotm.network.packets.toServer.LightTravelPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

public class LightTravelScreen extends AbstractContainerScreen<LightTravelMenu> {
    private static final int W = 220, H = 116;
    private static final int PAD = 8, ROWS = 6, ROW_H = 12, LIST_W = 100, LIST_Y = 34;
    private static final int RIGHT_X = PAD + LIST_W + 10, FIELD_W = W - RIGHT_X - PAD;

    private static final int PANEL = 0xE0101010, BORDER = 0xFF4A4A4A, LIST_BG = 0xFF000000;
    private static final int TEXT = 0xFFFFFFFF, MUTED = 0xFFA0A0A0;

    private final List<LightTravelMenu.Destination> destinations;
    private int scroll;
    private EditBox xBox, zBox;
    private String xText, zText;

    public LightTravelScreen(LightTravelMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.destinations = menu.destinations();
        this.imageWidth = W;
        this.imageHeight = H;
        xText = String.valueOf(inv.player.getBlockX());
        zText = String.valueOf(inv.player.getBlockZ());
    }

    @Override
    protected void init() {
        super.init();
        int fx = leftPos + RIGHT_X + 12;
        xBox = coordinate(fx, topPos + LIST_Y, xText);
        xBox.setResponder(s -> xText = s);
        zBox = coordinate(fx, topPos + LIST_Y + 22, zText);
        zBox.setResponder(s -> zText = s);
        addRenderableWidget(Button.builder(Component.translatable("ability.lotmcraft.light_travel.go"), b -> travelToCoordinates())
                .bounds(leftPos + RIGHT_X, topPos + LIST_Y + 46, FIELD_W, 20)
                .build());
    }

    private EditBox coordinate(int x, int y, String value) {
        EditBox b = new EditBox(font, x, y, FIELD_W - 12, 16, Component.empty());
        b.setMaxLength(9);
        b.setFilter(s -> s.matches("-?\\d*"));
        b.setValue(value);
        return addRenderableWidget(b);
    }

    @Override public boolean isPauseScreen() { return false; }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + W, y + H, PANEL);
        g.renderOutline(x, y, W, H, BORDER);
        g.drawString(font, title, x + PAD, y + PAD, TEXT, false);
        String range = menu.range() == Integer.MAX_VALUE ? "∞" : String.valueOf(menu.range());
        Component rangeText = Component.translatable("ability.lotmcraft.light_travel.range", range);
        g.drawString(font, rangeText, x + W - PAD - font.width(rangeText), y + PAD, MUTED, false);

        g.drawString(font, Component.translatable("ability.lotmcraft.light_travel.allies"), x + PAD, y + LIST_Y - 11, MUTED, false);
        int lx = x + PAD, ly = y + LIST_Y, lh = ROWS * ROW_H + 2;
        g.fill(lx, ly, lx + LIST_W, ly + lh, LIST_BG);
        g.renderOutline(lx, ly, LIST_W, lh, BORDER);
        if (destinations.isEmpty()) {
            Component none = Component.translatable("ability.lotmcraft.light_travel.no_allies");
            g.drawString(font, none, lx + (LIST_W - font.width(none)) / 2, ly + lh / 2 - 4, MUTED, false);
        }
        for (int i = 0; i < ROWS && scroll + i < destinations.size(); i++) {
            LightTravelMenu.Destination d = destinations.get(scroll + i);
            int ey = ly + 1 + i * ROW_H;
            if (inside(mx, my, lx + 1, ey, LIST_W - 2, ROW_H)) g.fill(lx + 1, ey, lx + LIST_W - 1, ey + ROW_H, 0x30FFFFFF);
            g.drawString(font, font.plainSubstrByWidth(d.name(), LIST_W - 8), lx + 4, ey + 2, TEXT, false);
        }

        g.drawString(font, "X", x + RIGHT_X, y + LIST_Y + 4, MUTED, false);
        g.drawString(font, "Z", x + RIGHT_X, y + LIST_Y + 26, MUTED, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int lx = leftPos + PAD, ly = topPos + LIST_Y;
        for (int i = 0; i < ROWS && scroll + i < destinations.size(); i++) {
            if (inside(mx, my, lx + 1, ly + 1 + i * ROW_H, LIST_W - 2, ROW_H)) {
                send(new LightTravelPayload(Optional.of(destinations.get(scroll + i).id()), 0, 0));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void travelToCoordinates() {
        send(new LightTravelPayload(Optional.empty(), parse(xText), parse(zText)));
    }

    private static int parse(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    private void send(LightTravelPayload payload) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_POWER_SELECT, 1.6f));
        PacketDistributor.sendToServer(payload);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Mth.clamp(scroll + (sy > 0 ? -1 : 1), 0, Math.max(0, destinations.size() - ROWS));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) && getFocused() instanceof EditBox) {
            travelToCoordinates();
            return true;
        }
        if (key != InputConstants.KEY_ESCAPE && getFocused() instanceof EditBox box) {
            box.keyPressed(key, scan, mods);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
