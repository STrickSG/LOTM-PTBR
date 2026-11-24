package de.jakob.lotm.gui.custom.sun;

import com.mojang.blaze3d.platform.InputConstants;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.toServer.LightTravelPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

public class LightTravelScreen extends AbstractContainerScreen<LightTravelMenu> {
    private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/notarization/confirm_bg.png");
    private static final ResourceLocation WIDGETS = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/notarization/widgets.png");
    private static final int W = 256, H = 128;
    private static final int ROWS = 5, ROW_H = 11, LIST_W = 118, LIST_Y = 40;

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
        xBox = coordinate(leftPos + 158, topPos + 42, xText);
        xBox.setResponder(s -> xText = s);
        zBox = coordinate(leftPos + 158, topPos + 62, zText);
        zBox.setResponder(s -> zText = s);
    }

    private EditBox coordinate(int x, int y, String value) {
        EditBox b = new EditBox(font, x, y, 84, 13, Component.empty());
        b.setMaxLength(9);
        b.setFilter(s -> s.matches("-?\\d*"));
        b.setValue(value);
        b.setTextColor(0xFFF4E4B8);
        return addRenderableWidget(b);
    }

    @Override public boolean isPauseScreen() { return false; }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(BG, x, y, 0, 0, W, H, 256, 128);
        g.drawString(font, title, x + (W - font.width(title)) / 2, y + 11, 0xFFE9A0, true);

        g.drawString(font, Component.translatable("ability.lotmcraft.light_travel.allies"), x + 12, y + LIST_Y - 10, 0x5A3510, false);
        int h = ROWS * ROW_H + 2;
        g.fill(x + 12, y + LIST_Y, x + 12 + LIST_W, y + LIST_Y + h, 0x772A1806);
        g.renderOutline(x + 12, y + LIST_Y, LIST_W, h, 0xFF8A5A12);
        if (destinations.isEmpty()) {
            Component none = Component.translatable("ability.lotmcraft.light_travel.no_allies");
            g.drawString(font, none, x + 12 + (LIST_W - font.width(none)) / 2, y + LIST_Y + h / 2 - 4, 0xB89A60, false);
        }
        for (int i = 0; i < ROWS && scroll + i < destinations.size(); i++) {
            LightTravelMenu.Destination d = destinations.get(scroll + i);
            int ey = y + LIST_Y + 1 + i * ROW_H;
            boolean hov = inside(mx, my, x + 13, ey, LIST_W - 2, ROW_H);
            if (hov) g.fill(x + 13, ey, x + 11 + LIST_W, ey + ROW_H, 0x44FFFFFF);
            g.drawString(font, font.plainSubstrByWidth(d.name(), LIST_W - 8), x + 16, ey + 2, 0xF4E4B8, false);
        }

        g.drawString(font, "X", x + 146, y + 45, 0x3B2A14, false);
        g.drawString(font, "Z", x + 146, y + 65, 0x3B2A14, false);
        String range = menu.range() == Integer.MAX_VALUE ? "∞" : String.valueOf(menu.range());
        g.drawString(font, Component.translatable("ability.lotmcraft.light_travel.range", range), x + 146, y + 30, 0x5A3510, false);
        boolean hov = inside(mx, my, x + 146, y + 84, 96, 16);
        drawButton(g, x + 146, y + 84, 96, Component.translatable("ability.lotmcraft.light_travel.go"), hov);
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, Component label, boolean hover) {
        int v = hover ? 16 : 0;
        g.blit(WIDGETS, x, y, 0, v, 4, 16, 256, 64);
        g.blit(WIDGETS, x + 4, y, w - 8, 16, 4, v, 56, 16, 256, 64);
        g.blit(WIDGETS, x + w - 4, y, 60, v, 4, 16, 256, 64);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 4, 0x3B1E00, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button) && getFocused() instanceof EditBox) return true;
        int x = leftPos, y = topPos;
        for (int i = 0; i < ROWS && scroll + i < destinations.size(); i++) {
            if (inside(mx, my, x + 13, y + LIST_Y + 1 + i * ROW_H, LIST_W - 2, ROW_H)) {
                send(new LightTravelPayload(Optional.of(destinations.get(scroll + i).id()), 0, 0));
                return true;
            }
        }
        if (inside(mx, my, x + 146, y + 84, 96, 16)) {
            send(new LightTravelPayload(Optional.empty(), parse(xText), parse(zText)));
            return true;
        }
        return false;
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
        if (key != InputConstants.KEY_ESCAPE && getFocused() instanceof EditBox box) {
            box.keyPressed(key, scan, mods);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
