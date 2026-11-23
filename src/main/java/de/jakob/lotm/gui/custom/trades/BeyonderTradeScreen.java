package de.jakob.lotm.gui.custom.trades;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.gui.custom.brass.BrassButton;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.ExecuteBeyonderTradePacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class BeyonderTradeScreen extends AbstractContainerScreen<BeyonderTradeMenu> {

    private static final int WIDTH = 200;
    private static final int SIDE = 12;
    private static final int LIST_TOP = 50;
    private static final int ROW_H = 26;
    private static final int ROW_STEP = 28;

    private static final int SLOT_A_DX = 6;
    private static final int SLOT_B_DX = 32;
    private static final int ARROW_DX = 56;
    private static final int ARROW_W = 20;
    private static final int RESULT_DX = 82;
    private static final int BUTTON_W = 58;

    private final List<BeyonderNPCEntity.TradeEntry> trades;
    private final List<BrassButton> tradeButtons = new ArrayList<>();

    private int accent = BrassUi.BRASS_RGB;
    private Component npcName;
    private Component pathwayLine = Component.empty();

    public BeyonderTradeScreen(BeyonderTradeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);

        this.trades = menu.getNpc() != null ? menu.getNpc().getCurrentTrades() : List.of();

        int rows = Math.max(1, trades.size());
        this.imageWidth = WIDTH;
        this.imageHeight = LIST_TOP + rows * ROW_STEP + 2 + 16 + 76 + 14;
    }

    private int cardX() { return SIDE; }
    private int cardW() { return WIDTH - SIDE * 2; }
    private int cardY(int index) { return LIST_TOP + index * ROW_STEP; }
    private int inventoryLabelTop() { return LIST_TOP + Math.max(1, trades.size()) * ROW_STEP + 2; }
    private int inventoryTop() { return inventoryLabelTop() + 16; }

    @Override
    protected void init() {
        super.init();

        BeyonderNPCEntity npc = menu.getNpc();
        this.npcName = npc != null ? npc.getDisplayName() : this.title;
        if (npc != null && BeyonderData.isBeyonder(npc)) {
            String pathway = BeyonderData.getPathway(npc);
            int seq = BeyonderData.getSequence(npc);
            this.accent = BrassUi.pathwayColor(pathway);
            this.pathwayLine = BrassUi.pathwayLine(pathway, seq);
        }

        repositionSlots();

        tradeButtons.clear();
        for (int i = 0; i < trades.size(); i++) {
            final int tradeIndex = i;
            int bx = leftPos + cardX() + cardW() - BUTTON_W - 5;
            int by = topPos + cardY(i) + (ROW_H - 18) / 2;
            BrassButton button = new BrassButton(bx, by, BUTTON_W, 18,
                    Component.translatable("lotm.accept"), b -> onConfirmTrade(tradeIndex))
                    .glow(0x6FD67A);
            tradeButtons.add(this.addRenderableWidget(button));
        }
        updateButtons();
    }

    private void repositionSlots() {
        int inputSlotCount = menu.getInputSlotsContainer().getContainerSize();
        int invTop = inventoryTop();
        int invLeft = (WIDTH - 9 * 18) / 2 + 1;

        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (i < inputSlotCount) {
                int tradeIndex = i / 2;
                boolean isSlotB = (i % 2) == 1;
                int x = cardX() + (isSlotB ? SLOT_B_DX : SLOT_A_DX) + 1;
                int y = cardY(tradeIndex) + (ROW_H - 18) / 2 + 1;
                setSlotPosition(slot, x, y);
            } else {
                int rel = i - inputSlotCount;
                if (rel < 27) {
                    setSlotPosition(slot, invLeft + (rel % 9) * 18, invTop + (rel / 9) * 18);
                } else {
                    setSlotPosition(slot, invLeft + (rel - 27) * 18, invTop + 58);
                }
            }
        }
    }

    private static void setSlotPosition(Slot slot, int x, int y) {
        try {
            var xField = Slot.class.getDeclaredField("x");
            var yField = Slot.class.getDeclaredField("y");
            xField.setAccessible(true);
            yField.setAccessible(true);
            xField.setInt(slot, x);
            yField.setInt(slot, y);
        } catch (Exception ignored) {}
    }

    private boolean isReady(int index) {
        BeyonderNPCEntity.TradeEntry trade = trades.get(index);
        ItemStack a = menu.getInputSlotsContainer().getItem(BeyonderTradeMenu.getInputSlotAIndex(index));
        ItemStack b = menu.getInputSlotsContainer().getItem(BeyonderTradeMenu.getInputSlotBIndex(index));
        return matches(a, trade.costA()) && matches(b, trade.costB());
    }

    private static boolean matches(ItemStack provided, ItemStack cost) {
        if (cost.isEmpty()) return true;
        return !provided.isEmpty() && ItemStack.isSameItemSameComponents(provided, cost) && provided.getCount() >= cost.getCount();
    }

    private void updateButtons() {
        for (int i = 0; i < tradeButtons.size(); i++) {
            boolean ready = isReady(i);
            BrassButton button = tradeButtons.get(i);
            button.active = ready;
            button.highlighted(ready);
            button.textColor(ready ? BrassUi.TEXT_GOOD : BrassUi.TEXT_NORMAL);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void onConfirmTrade(int tradeIndex) {
        PacketHandler.sendToServer(new ExecuteBeyonderTradePacket(menu.getNpcEntityId(), tradeIndex));
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        BrassUi.vignette(g, this.width, this.height);
        renderBg(g, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        BrassUi.frame(g, x, y, imageWidth, imageHeight);

        int plateW = imageWidth - SIDE * 2 - 8;
        int plateX = x + (imageWidth - plateW) / 2;
        BrassUi.nameplate(g, plateX, y + 12, plateW, 22);
        Component name = BrassUi.ellipsize(this.font, npcName, plateW - 22);
        BrassUi.drawCenteredShadow(g, this.font, name, x + imageWidth / 2, y + 19, BrassUi.TEXT_GOLD);
        Component sub = pathwayLine.getString().isEmpty()
                ? this.title.copy().withStyle(ChatFormatting.ITALIC)
                : BrassUi.ellipsize(this.font, pathwayLine, plateW - 20);
        BrassUi.ornamentedCentered(g, this.font, sub, x + imageWidth / 2, y + 37,
                pathwayLine.getString().isEmpty() ? BrassUi.TEXT_DIM : 0xFF000000 | accent);

        if (trades.isEmpty()) {
            int cy = y + cardY(0);
            BrassUi.inset(g, x + cardX(), cy, cardW(), ROW_H);
            BrassUi.drawCenteredShadow(g, this.font, Component.literal("—").withStyle(ChatFormatting.ITALIC),
                    x + imageWidth / 2, cy + 9, BrassUi.TEXT_DIM);
        }
        for (int i = 0; i < trades.size(); i++) {
            BeyonderNPCEntity.TradeEntry trade = trades.get(i);
            int cx = x + cardX(), cy = y + cardY(i);
            boolean ready = isReady(i);
            boolean hoverCard = mouseX >= cx && mouseX < cx + cardW() && mouseY >= cy && mouseY < cy + ROW_H;

            BrassUi.drawer(g, cx, cy, cardW(), ROW_H);
            if (hoverCard) g.fill(cx + 3, cy + 3, cx + cardW() - 3, cy + ROW_H - 3, 0x14FFFFFF);
            if (ready) g.fill(cx + 3, cy + ROW_H - 4, cx + cardW() - 3, cy + ROW_H - 3, 0xAA8FD694);

            int sy = cy + (ROW_H - 18) / 2;
            BrassUi.slot(g, cx + SLOT_A_DX, sy, false);
            if (!trade.costB().isEmpty()) {
                g.drawString(this.font, "+", cx + SLOT_A_DX + 20, sy + 5, BrassUi.TEXT_DIM, true);
                BrassUi.slot(g, cx + SLOT_B_DX, sy, false);
            }

            BrassUi.arrow(g, cx + ARROW_DX, sy + 8, ARROW_W, ready);
            BrassUi.glowingSlot(g, cx + RESULT_DX, sy, false, ready ? 0x8FD694 : accent);
        }

        int labelY = y + inventoryLabelTop();
        BrassUi.section(g, this.font, null, this.playerInventoryTitle, x + SIDE + 4, labelY + 3, x + imageWidth - SIDE - 4, BrassUi.TEXT_HEADING);

        int inputSlots = menu.getInputSlotsContainer().getContainerSize();
        for (int i = inputSlots; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            BrassUi.slot(g, x + slot.x - 1, y + slot.y - 1, false);
        }
        BrassUi.reset();
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        ItemStack tooltip = ItemStack.EMPTY;
        for (int i = 0; i < trades.size(); i++) {
            BeyonderNPCEntity.TradeEntry trade = trades.get(i);
            int cx = leftPos + cardX(), cy = topPos + cardY(i);
            int sy = cy + (ROW_H - 18) / 2 + 1;

            ItemStack result = trade.result();
            int rx = cx + RESULT_DX + 1;
            if (!result.isEmpty()) {
                g.renderItem(result, rx, sy);
                g.renderItemDecorations(this.font, result, rx, sy);
                if (inBox(mouseX, mouseY, rx, sy)) tooltip = result;
            }

            if (menu.getInputSlotsContainer().getItem(BeyonderTradeMenu.getInputSlotAIndex(i)).isEmpty() && !trade.costA().isEmpty()) {
                int ax = cx + SLOT_A_DX + 1;
                BrassUi.ghostItem(g, this.font, trade.costA(), ax, sy);
                if (inBox(mouseX, mouseY, ax, sy)) tooltip = trade.costA();
            }
            if (!trade.costB().isEmpty() && menu.getInputSlotsContainer().getItem(BeyonderTradeMenu.getInputSlotBIndex(i)).isEmpty()) {
                int bx = cx + SLOT_B_DX + 1;
                BrassUi.ghostItem(g, this.font, trade.costB(), bx, sy);
                if (inBox(mouseX, mouseY, bx, sy)) tooltip = trade.costB();
            }
        }

        if (!tooltip.isEmpty() && menu.getCarried().isEmpty()) {
            g.renderTooltip(this.font, tooltip, mouseX, mouseY);
        } else {
            this.renderTooltip(g, mouseX, mouseY);
        }
    }

    private static boolean inBox(int mouseX, int mouseY, int x, int y) {
        return mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17;
    }
}
