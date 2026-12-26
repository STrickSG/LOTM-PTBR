package de.jakob.lotm.gui.custom.misfortune;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MisfortuneGiftingAbility;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.MisfortuneGiftActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MisfortuneWheelScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/abilities/ability_wheel_background.png");
    private static final String[] MARKS = {"De", "Li", "Di", "Pr", "Ex", "Pu", "Fr", "Th"};
    private static final int SLOT = 22;
    private static final int SPACING = SLOT + 5;
    private static final int MIN_RADIUS = 62;
    private static final int MAX_RADIUS = 96;
    private static final int CORE = 24;

    private final List<Integer> choices = new ArrayList<>();
    private final int bits;
    private final boolean together;
    private int hovered = -1;

    public MisfortuneWheelScreen(int bits, boolean together) {
        super(Component.translatable("gui.lotmcraft.misfortune_gift.wheel"));
        this.bits = bits;
        this.together = together;
        choices.add(-1);
        for (int i = 0; i < MisfortuneGiftingAbility.EVENTS.length; i++) choices.add(i);
        choices.add(MisfortuneGiftingAbility.EVENTS.length);
        for (int i = 0; i < MisfortuneGiftingAbility.LUCK_EVENTS.length; i++) {
            int index = MisfortuneGiftingAbility.EVENTS.length + 1 + i;
            if ((bits & (1 << index)) != 0) choices.add(index);
        }
    }

    private int radius() {
        int wanted = (int) Math.ceil(choices.size() * SPACING / (Math.PI * 2));
        int fit = height / 2 - SLOT / 2 - 30;
        return Math.max(CORE + SLOT, Math.min(Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, wanted)), fit));
    }

    private double slotAngle(int index) {
        return Math.toRadians(index * (360.0 / choices.size()) - 90);
    }

    private int[] slotPosition(int index, int cx, int cy) {
        double angle = slotAngle(index);
        int r = radius();
        return new int[]{cx + (int) Math.round(Math.cos(angle) * r), cy + (int) Math.round(Math.sin(angle) * r)};
    }

    private int slotAt(double mouseX, double mouseY) {
        int cx = width / 2, cy = height / 2;
        double dx = mouseX - cx, dy = mouseY - cy;
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance < CORE || distance > radius() + SLOT / 2 + 8) return -1;
        double angle = Math.toDegrees(Math.atan2(dy, dx)) + 90;
        if (angle < 0) angle += 360;
        double per = 360.0 / choices.size();
        return (int) (((angle + per / 2) % 360) / per);
    }

    private static String mark(int choice) {
        if (choice < 0) return de.jakob.lotm.util.LotmText.t("lotmcraft.text.all", "All");
        if (choice == MisfortuneGiftingAbility.EVENTS.length) return "Ul";
        if (choice > MisfortuneGiftingAbility.EVENTS.length) {
            String name = MisfortuneGiftingAbility.LUCK_EVENTS[choice - MisfortuneGiftingAbility.EVENTS.length - 1];
            return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1, 2);
        }
        return MARKS[choice];
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, width, height, 0x60050810, 0x90000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = width / 2, cy = height / 2;
        int r = radius();
        hovered = slotAt(mouseX, mouseY);

        RenderSystem.enableBlend();
        int size = (r + SLOT / 2 + 14) * 2;
        graphics.blit(BACKGROUND, cx - size / 2, cy - size / 2, 0, 0, size, size, size, size);
        FortuneGui.ring(graphics, cx, cy, r + SLOT / 2 + 6, FortuneGui.alpha(FortuneGui.GOLD_DIM, 0xC0));
        FortuneGui.ring(graphics, cx, cy, r, FortuneGui.alpha(FortuneGui.CYAN_DIM, 0x50));

        if (hovered >= 0) {
            double angle = slotAngle(hovered);
            for (int d = CORE + 4; d < r - SLOT / 2 - 2; d += 4) {
                int px = cx + (int) Math.round(Math.cos(angle) * d);
                int py = cy + (int) Math.round(Math.sin(angle) * d);
                graphics.fill(px, py, px + 2, py + 2, FortuneGui.alpha(FortuneGui.GOLD, 0xC0));
            }
        }

        FortuneGui.disc(graphics, cx, cy, CORE, 0xE80C1219);
        FortuneGui.ring(graphics, cx, cy, CORE, FortuneGui.GOLD_DIM);
        FortuneGui.ring(graphics, cx, cy, CORE - 3, FortuneGui.alpha(FortuneGui.GOLD_DIM, 0x60));

        for (int i = 0; i < choices.size(); i++) {
            int choice = choices.get(i);
            int[] pos = slotPosition(i, cx, cy);
            boolean isHovered = i == hovered;
            int slot = isHovered ? SLOT + 4 : SLOT;
            int x = pos[0] - slot / 2, y = pos[1] - slot / 2;
            boolean prepared = choice >= 0 && (bits & (1 << choice)) != 0;
            int border = choice < 0 ? FortuneGui.GOLD : prepared ? 0xFF7FDBE8 : 0xFF3A5560;
            if (isHovered) {
                graphics.fill(x - 3, y - 3, x + slot + 3, y + slot + 3, FortuneGui.alpha(border, 0x30));
                graphics.fill(x - 1, y - 1, x + slot + 1, y + slot + 1, FortuneGui.alpha(border, 0x60));
            }
            graphics.fillGradient(x, y, x + slot, y + slot, 0xF0182230, 0xF00A0F16);
            graphics.renderOutline(x, y, slot, slot, isHovered ? 0xFFFFFFFF : border);
            if (prepared || choice < 0) graphics.fill(x + 2, y + slot - 3, x + slot - 2, y + slot - 2, FortuneGui.alpha(border, 0xA0));
            int text = choice < 0 ? FortuneGui.GOLD : prepared ? FortuneGui.TEXT : FortuneGui.TEXT_MUTED;
            if (isHovered) text = 0xFFFFFFFF;
            String label = mark(choice);
            float scale = font.width(label) > slot - 4 ? (slot - 4) / (float) font.width(label) : 1f;
            graphics.pose().pushPose();
            graphics.pose().translate(pos[0], pos[1] - 4 * scale, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.drawCenteredString(font, label, 0, 0, text);
            graphics.pose().popPose();
        }
        RenderSystem.disableBlend();

        int top = cy - r - SLOT / 2 - 22;
        if (top > 2) graphics.drawCenteredString(font, title, cx, top, FortuneGui.GOLD);

        Component center = Component.translatable(together
                ? "gui.lotmcraft.misfortune_gift.together"
                : "gui.lotmcraft.misfortune_gift.separate");
        float centerScale = Math.min(1f, (CORE * 2 - 8) / (float) Math.max(1, font.width(center)));
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy - 4 * centerScale, 0);
        graphics.pose().scale(centerScale, centerScale, 1);
        graphics.drawCenteredString(font, center, 0, 0, FortuneGui.CYAN);
        graphics.pose().popPose();

        if (hovered >= 0) {
            Component name = Component.translatable(MisfortuneGiftingAbility.nameKey(choices.get(hovered)));
            int w = font.width(name) + 16;
            int y = cy + r + SLOT / 2 + 12;
            int x = cx - w / 2;
            FortuneGui.well(graphics, x, y, w, 16, FortuneGui.GOLD);
            graphics.drawCenteredString(font, name, cx + 1, y + 4, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int slot = slotAt(mouseX, mouseY);
            if (slot >= 0) {
                PacketHandler.sendToServer(new MisfortuneGiftActionPacket(MisfortuneGiftActionPacket.APPLY, 0, false, choices.get(slot), 0, new int[0]));
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
