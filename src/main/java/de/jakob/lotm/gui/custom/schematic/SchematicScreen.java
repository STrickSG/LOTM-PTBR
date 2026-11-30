package de.jakob.lotm.gui.custom.schematic;

import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicData;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicHandler;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicPlacement;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.SchematicActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SchematicScreen extends Screen {
    private static final int ROW = 18;
    private static final int PANEL = 150;
    private final int hand;
    private int scroll;

    public SchematicScreen(int hand) {
        super(Component.translatable("gui.lotmcraft.schematic.title"));
        this.hand = hand;
    }

    private ItemStack stack() {
        if (minecraft == null || minecraft.player == null) return ItemStack.EMPTY;
        return minecraft.player.getItemInHand(hand == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
    }

    private void send(int action, int value) {
        PacketHandler.sendToServer(new SchematicActionPacket(hand, action, value));
    }

    private int left() {
        return this.width / 2 - 190;
    }

    private int top() {
        return this.height / 2 - 110;
    }

    @Override
    protected void init() {
        int x = left() + 8;
        int y = top() + 46;
        int w = PANEL - 16;
        int half = (w - 4) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.schematic.rotate_cw"), b -> send(SchematicHandler.ROTATE_CW, 0)).bounds(x, y, half, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.schematic.rotate_ccw"), b -> send(SchematicHandler.ROTATE_CCW, 0)).bounds(x + half + 4, y, half, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.schematic.mirror"), b -> send(SchematicHandler.MIRROR, 0)).bounds(x, y, w, 20).build());
        y += 24;
        int third = (w - 8) / 3;
        Direction[][] rows = {{Direction.WEST, Direction.DOWN, Direction.NORTH}, {Direction.EAST, Direction.UP, Direction.SOUTH}};
        String[][] labels = {{"-X", "-Y", "-Z"}, {"+X", "+Y", "+Z"}};
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 3; c++) {
                Direction direction = rows[r][c];
                addRenderableWidget(Button.builder(Component.literal(labels[r][c]), b -> send(SchematicHandler.MOVE, direction.get3DDataValue()))
                        .bounds(x + c * (third + 4), y, third, 20).build());
            }
            y += 24;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.schematic.move_here"), b -> send(SchematicHandler.MOVE_HERE, 0)).bounds(x, y, w, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.schematic.remove"), b -> send(SchematicHandler.REMOVE, 0)).bounds(x, y, w, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.schematic.build"), b -> {
            send(SchematicHandler.BUILD, 0);
            onClose();
        }).bounds(x, y, w, 20).build());
    }

    private int have(Item item) {
        if (minecraft == null || minecraft.player == null) return 0;
        if (minecraft.player.isCreative()) return Integer.MAX_VALUE;
        int count = 0;
        for (ItemStack stack : minecraft.player.getInventory().items) {
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private int visibleRows() {
        return (220 - 40) / ROW;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        SchematicData data = stack().get(ModDataComponents.SCHEMATIC_DATA);
        int total = data == null ? 0 : data.materials().size();
        scroll = Math.max(0, Math.min(Math.max(0, total - visibleRows()), scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ItemStack stack = stack();
        if (!stack.is(ModItems.PARAGON_SCHEMATIC.get())) {
            onClose();
            return;
        }
        int x = left();
        int y = top();
        graphics.fill(x, y, x + 380, y + 220, 0xD0101018);
        graphics.fill(x + PANEL, y + 4, x + PANEL + 1, y + 216, 0x60FFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
        SchematicData data = stack.get(ModDataComponents.SCHEMATIC_DATA);
        SchematicPlacement placement = stack.get(ModDataComponents.SCHEMATIC_PLACEMENT);
        graphics.drawString(font, title, x + 8, y + 8, 0xE0C070);
        if (data != null) {
            graphics.drawString(font, Component.translatable("gui.lotmcraft.schematic.size", data.sizeX(), data.sizeY(), data.sizeZ()), x + 8, y + 20, 0xBBBBBB);
        }
        Component where = placement == null ? Component.translatable("gui.lotmcraft.schematic.not_placed")
                : Component.translatable("gui.lotmcraft.schematic.at", placement.anchor().getX(), placement.anchor().getY(), placement.anchor().getZ(),
                placement.rotation() * 90, placement.mirror() ? "M" : "-");
        graphics.drawString(font, where, x + 8, y + 31, placement == null ? 0xAA6666 : 0x88DDFF);
        int listX = x + PANEL + 8;
        graphics.drawString(font, Component.translatable("gui.lotmcraft.schematic.materials"), listX, y + 8, 0xE0C070);
        graphics.drawString(font, Component.translatable("gui.lotmcraft.schematic.columns"), listX + 150, y + 8, 0x888888);
        if (data == null) return;
        List<Map.Entry<Item, Integer>> rows = new ArrayList<>(data.materials().entrySet());
        int rowY = y + 24;
        for (int i = scroll; i < rows.size() && i < scroll + visibleRows(); i++) {
            Map.Entry<Item, Integer> entry = rows.get(i);
            int have = have(entry.getKey());
            boolean enough = have >= entry.getValue();
            graphics.renderItem(new ItemStack(entry.getKey()), listX, rowY);
            String name = font.plainSubstrByWidth(entry.getKey().getDescription().getString(), 128);
            graphics.drawString(font, name, listX + 20, rowY + 4, 0xDDDDDD);
            graphics.drawString(font, String.valueOf(entry.getValue()), listX + 150, rowY + 4, 0xDDDDDD);
            String haveText = have == Integer.MAX_VALUE ? "∞" : String.valueOf(have);
            graphics.drawString(font, haveText, listX + 185, rowY + 4, enough ? 0x66DD66 : 0xDD5555);
            rowY += ROW;
        }
        if (rows.size() > visibleRows()) {
            graphics.drawString(font, (scroll + 1) + "-" + Math.min(rows.size(), scroll + visibleRows()) + " / " + rows.size(), listX, y + 206, 0x777777);
        }
        if (rows.isEmpty()) graphics.renderItem(new ItemStack(Items.BARRIER), listX, rowY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
