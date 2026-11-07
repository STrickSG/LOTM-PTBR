package de.jakob.lotm.gui.custom.misfortune;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MisfortuneGiftingAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.MisfortuneGiftActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public class MisfortuneWheelScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/abilities/ability_wheel_background.png");
    private static final String[] MARKS = {"De", "Li", "Di", "Pr", "Ex", "Pu", "Fr", "Th"};
    private static final int SIZE = 200;
    private static final int RADIUS = SIZE / 2;
    private static final int SLOT = 26;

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

    private int[] slotPosition(int index, int cx, int cy) {
        double angle = Math.toRadians(index * (360.0 / choices.size()) - 90);
        int r = (int) (RADIUS * 0.68);
        return new int[]{cx + (int) (Math.cos(angle) * r), cy + (int) (Math.sin(angle) * r)};
    }

    private int slotAt(double mouseX, double mouseY) {
        int cx = width / 2, cy = height / 2;
        double dx = mouseX - cx, dy = mouseY - cy;
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance < 22 || distance > RADIUS) return -1;
        double angle = Math.toDegrees(Math.atan2(dy, dx)) + 90;
        if (angle < 0) angle += 360;
        double per = 360.0 / choices.size();
        return (int) (((angle + per / 2) % 360) / per);
    }

    private static String mark(int choice) {
        if (choice < 0) return "All";
        if (choice == MisfortuneGiftingAbility.EVENTS.length) return "Ul";
        if (choice > MisfortuneGiftingAbility.EVENTS.length) {
            String name = MisfortuneGiftingAbility.LUCK_EVENTS[choice - MisfortuneGiftingAbility.EVENTS.length - 1];
            return name.substring(0, 1).toUpperCase() + name.substring(1, 2);
        }
        return MARKS[choice];
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x50000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = width / 2, cy = height / 2;
        hovered = slotAt(mouseX, mouseY);

        RenderSystem.enableBlend();
        graphics.blit(BACKGROUND, cx - RADIUS, cy - RADIUS, 0, 0, SIZE, SIZE, SIZE, SIZE);

        for (int i = 0; i < choices.size(); i++) {
            int choice = choices.get(i);
            int[] pos = slotPosition(i, cx, cy);
            boolean isHovered = i == hovered;
            int size = isHovered ? SLOT + 4 : SLOT;
            int x = pos[0] - size / 2, y = pos[1] - size / 2;
            boolean prepared = choice >= 0 && (bits & (1 << choice)) != 0;
            int border = choice < 0 ? 0xFFE0AC5A : prepared ? 0xFF7FDBE8 : 0xFF3A5560;
            if (isHovered) graphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, 0x607FDBE8);
            graphics.fill(x, y, x + size, y + size, 0xD0101820);
            graphics.fill(x, y, x + size, y + 1, border);
            graphics.fill(x, y + size - 1, x + size, y + size, border);
            graphics.fill(x, y, x + 1, y + size, border);
            graphics.fill(x + size - 1, y, x + size, y + size, border);
            graphics.pose().pushPose();
            graphics.pose().translate(pos[0], pos[1] - 4, 0);
            graphics.pose().scale(0.7f, 0.7f, 1);
            graphics.drawCenteredString(font, mark(choice), 0, 0, 0xFFF4F8FA);
            graphics.pose().popPose();
        }
        RenderSystem.disableBlend();

        Component center = Component.translatable(together
                ? "gui.lotmcraft.misfortune_gift.together"
                : "gui.lotmcraft.misfortune_gift.separate");
        graphics.drawCenteredString(font, center, cx, cy - 4, 0xFFC0F6FC);
        if (hovered >= 0) {
            graphics.drawCenteredString(font, Component.translatable(MisfortuneGiftingAbility.nameKey(choices.get(hovered))), cx, cy + RADIUS + 8, 0xFFFFFFFF);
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
