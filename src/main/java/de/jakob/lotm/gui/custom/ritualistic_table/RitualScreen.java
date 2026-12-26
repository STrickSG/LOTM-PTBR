package de.jakob.lotm.gui.custom.ritualistic_table;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.RitualPrepareMemorizedPacket;
import de.jakob.lotm.network.packets.toServer.RitualSaveLinesPacket;
import de.jakob.lotm.network.packets.toServer.RitualStartPacket;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.rituals.RitualMemory;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RitualScreen extends AbstractContainerScreen<RitualMenu> {
    private static final ResourceLocation GUI_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/ritualistic_magic/ritualistic_table.png");

    private EditBox field1;
    private EditBox field2;
    private EditBox field3;

    private static final int PANEL_WIDTH = 170;
    private static final int ROW_HEIGHT = 16;
    private boolean dropdownOpen = false;
    @Nullable private ResourceLocation selectedRitual = null;
    private int listScroll = 0;
    private int detailScroll = 0;

    public RitualScreen(RitualMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);

        this.imageWidth = 176;
        this.imageHeight = 240;
    }

    @Override
    protected void init() {
        super.init();

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2 + 12;

        field1 = new EditBox(this.font, x + 20, y + 66, 136, 16, Component.translatableWithFallback("lotmcraft.text.field_1", "Field 1"));
        field1.setMaxLength(128);
        field1.setHint(Component.literal("..."));
        this.addRenderableWidget(field1);

        field2 = new EditBox(this.font, x + 20, y + 83, 136, 16, Component.translatableWithFallback("lotmcraft.text.field_2", "Field 2"));
        field2.setMaxLength(128);
        field2.setHint(Component.literal("..."));
        this.addRenderableWidget(field2);

        field3 = new EditBox(this.font, x + 20, y + 100, 136, 16, Component.translatableWithFallback("lotmcraft.text.field_3", "Field 3"));
        field3.setMaxLength(128);
        field3.setHint(Component.literal("..."));
        this.addRenderableWidget(field3);

        if (menu.blockEntity != null) {
            field1.setValue(menu.blockEntity.getHonorificLine1());
            field2.setValue(menu.blockEntity.getHonorificLine2());
            field3.setValue(menu.blockEntity.getHonorificLine3());
        }

        this.addRenderableWidget(Button.builder(Component.translatableWithFallback("lotmcraft.text.start_ritual", "Start Ritual"), button -> {
                    if(menu.blockEntity == null) return;
                    PacketHandler.sendToServer(new RitualStartPacket(
                            menu.blockEntity.getBlockPos(),
                            field1.getValue(),
                            field2.getValue(),
                            field3.getValue()
                    ));
                })
                .bounds(x + 38, y + 120, 100, 20)
                .build());

        updateFillButton();
    }


    private static final int HEADER_HEIGHT = 20;
    private static final int FOOTER_HEIGHT = 20;
    private static final int GOLD = 0xFFC9A04A;
    private static final int GOLD_DARK = 0xFF7A5A24;
    private static final int GOLD_LIGHT = 0xFFF3D489;
    private static final int INK = 0xFFE9DCC0;
    private static final int INK_DIM = 0xFF9C8B70;
    private static final int LEATHER_TOP = 0xF22B1A22;
    private static final int LEATHER_BOTTOM = 0xF2140B12;

    private int detailContentHeight = 0;

    private void updateFillButton() {
    }

    private int panelX() {
        return Math.max(4, (width - imageWidth) / 2 - PANEL_WIDTH - 6);
    }

    private int guiTop() {
        return (height - imageHeight) / 2;
    }

    private int panelTop() {
        return guiTop() + HEADER_HEIGHT + 3;
    }

    private int panelBottom() {
        return guiTop() + imageHeight - (selectedRitual != null ? FOOTER_HEIGHT + 3 : 0);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private List<ResourceLocation> memorizedRituals() {
        Player player = Minecraft.getInstance().player;
        if (player == null) return List.of();
        List<ResourceLocation> list = new ArrayList<>(player.getData(ModAttachments.MEMORIZED_RITUALS).getRituals());
        list.removeIf(id -> RitualMemory.lookup(id) == null);
        list.sort(Comparator.comparing(id -> RitualMemory.getDisplayName(id).getString()));
        return list;
    }

    private static int ritualColor(RitualRecipe ritual) {
        ChatFormatting color = ChatFormatting.getByName(ritual.bookColor());
        if (color == null || color.getColor() == null || color == ChatFormatting.BLACK) return 0xFFE9DCC0;
        int rgb = color.getColor();
        if (((rgb >> 16 & 0xFF) + (rgb >> 8 & 0xFF) + (rgb & 0xFF)) < 200) rgb = blend(rgb, 0xFFFFFF, 0.45f);
        return 0xFF000000 | rgb;
    }

    private static int blend(int a, int b, float t) {
        int r = (int) ((a >> 16 & 0xFF) * (1 - t) + (b >> 16 & 0xFF) * t);
        int g = (int) ((a >> 8 & 0xFF) * (1 - t) + (b >> 8 & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private void drawFrame(GuiGraphics g, int x, int y, int w, int h, boolean highlighted) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF0A0507);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, highlighted ? GOLD_LIGHT : GOLD);
        g.fill(x, y, x + w, y + h, GOLD_DARK);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, LEATHER_TOP, LEATHER_BOTTOM);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, 0x30FFFFFF);
        for (int[] c : new int[][]{{x, y}, {x + w - 1, y}, {x, y + h - 1}, {x + w - 1, y + h - 1}}) {
            drawDiamond(g, c[0], c[1], 2, GOLD_LIGHT);
        }
    }

    private void drawDiamond(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int i = -r; i <= r; i++) {
            int span = r - Math.abs(i);
            g.fill(cx - span, cy + i, cx + span + 1, cy + i + 1, color);
        }
    }

    private void drawDivider(GuiGraphics g, int x, int y, int w) {
        int mid = x + w / 2;
        for (int i = x; i < mid - 4; i++) {
            float t = (float) (i - x) / Math.max(1, mid - 4 - x);
            g.fill(i, y, i + 1, y + 1, ((int) (t * 255) << 24) | (GOLD & 0xFFFFFF));
        }
        for (int i = mid + 5; i < x + w; i++) {
            float t = 1 - (float) (i - mid - 5) / Math.max(1, x + w - mid - 5);
            g.fill(i, y, i + 1, y + 1, ((int) (t * 255) << 24) | (GOLD & 0xFFFFFF));
        }
        drawDiamond(g, mid, y, 2, GOLD_LIGHT);
    }

    private int drawChip(GuiGraphics g, int x, int y, Component text, int color) {
        int w = font.width(text) + 8;
        g.fill(x + 1, y, x + w - 1, y + 11, color & 0x00FFFFFF | 0x55000000);
        g.fill(x, y + 1, x + w, y + 10, color & 0x00FFFFFF | 0x55000000);
        g.fill(x + 1, y + 1, x + w - 1, y + 10, 0xC0120A0E);
        g.drawString(font, text, x + 4, y + 2, color, false);
        return w;
    }

    private void drawSectionTitle(GuiGraphics g, int x, int y, Component title) {
        drawDiamond(g, x + 2, y + 3, 2, GOLD);
        g.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), x + 8, y, GOLD_LIGHT, false);
    }

    private void renderHeader(GuiGraphics g, int mouseX, int mouseY) {
        int x = panelX();
        int y = guiTop();
        boolean hovered = inRect(mouseX, mouseY, x, y, PANEL_WIDTH, HEADER_HEIGHT);
        drawFrame(g, x, y, PANEL_WIDTH, HEADER_HEIGHT, hovered || dropdownOpen);

        g.drawString(font, "✦", x + 7, y + 6, hovered ? GOLD_LIGHT : GOLD, false);
        Component title = Component.translatable("gui.lotmcraft.ritual.memorized");
        g.drawString(font, title, x + 19, y + 6, hovered ? 0xFFFFF4DA : INK, false);

        int count = memorizedRituals().size();
        String countText = String.valueOf(count);
        int cw = font.width(countText) + 6;
        int cx = x + PANEL_WIDTH - 20 - cw;
        g.fill(cx, y + 5, cx + cw, y + 15, 0xFF5A2E3E);
        g.fill(cx + 1, y + 4, cx + cw - 1, y + 16, 0xFF5A2E3E);
        g.drawString(font, countText, cx + 3, y + 6, GOLD_LIGHT, false);

        g.drawString(font, dropdownOpen ? "▲" : "▼", x + PANEL_WIDTH - 13, y + 6, hovered ? GOLD_LIGHT : GOLD, false);
    }

    private void renderFooter(GuiGraphics g, int mouseX, int mouseY) {
        int x = panelX();
        int y = guiTop() + imageHeight - FOOTER_HEIGHT;
        boolean hovered = inRect(mouseX, mouseY, x, y, PANEL_WIDTH, FOOTER_HEIGHT);
        drawFrame(g, x, y, PANEL_WIDTH, FOOTER_HEIGHT, hovered);
        if (hovered) g.fillGradient(x + 1, y + 1, x + PANEL_WIDTH - 1, y + FOOTER_HEIGHT - 1, 0x30F3D489, 0x10F3D489);
        Component label = Component.literal("✎ ").append(Component.translatable("gui.lotmcraft.ritual.prepare"));
        g.drawString(font, label, x + (PANEL_WIDTH - font.width(label)) / 2, y + 6, hovered ? 0xFFFFF4DA : GOLD_LIGHT, false);
    }

    private void renderDropdown(GuiGraphics g, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        renderHeader(g, mouseX, mouseY);
        if (!dropdownOpen) {
            g.pose().popPose();
            return;
        }

        int px = panelX();
        int top = panelTop();
        int bottom = panelBottom();
        drawFrame(g, px, top, PANEL_WIDTH, bottom - top, false);

        RitualRecipe selected = selectedRitual == null ? null : RitualMemory.lookup(selectedRitual);
        g.enableScissor(px + 1, top + 1, px + PANEL_WIDTH - 1, bottom - 1);
        if (selected != null) {
            renderDetails(g, selectedRitual, selected, px, top, bottom, mouseX, mouseY);
        } else {
            renderList(g, px, top, bottom, mouseX, mouseY);
        }
        g.disableScissor();

        if (selected != null) renderFooter(g, mouseX, mouseY);
        g.pose().popPose();
    }

    private void renderList(GuiGraphics g, int px, int top, int bottom, int mouseX, int mouseY) {
        List<ResourceLocation> rituals = memorizedRituals();
        if (rituals.isEmpty()) {
            int ly = top + 30;
            drawDiamond(g, px + PANEL_WIDTH / 2, top + 16, 4, GOLD_DARK);
            for (FormattedCharSequence line : font.split(Component.translatable("gui.lotmcraft.ritual.none_memorized")
                    .withStyle(ChatFormatting.ITALIC), PANEL_WIDTH - 20)) {
                g.drawString(font, line, px + (PANEL_WIDTH - font.width(line)) / 2, ly, INK_DIM, false);
                ly += 10;
            }
            return;
        }

        int visible = (bottom - top - 6) / ROW_HEIGHT;
        listScroll = Math.clamp(listScroll, 0, Math.max(0, rituals.size() - visible));
        boolean scrollable = rituals.size() > visible;
        int rowWidth = PANEL_WIDTH - (scrollable ? 10 : 6);

        for (int i = 0; i < visible && i + listScroll < rituals.size(); i++) {
            ResourceLocation id = rituals.get(i + listScroll);
            RitualRecipe ritual = RitualMemory.lookup(id);
            int ry = top + 3 + i * ROW_HEIGHT;
            int rx = px + 3;
            boolean hovered = inRect(mouseX, mouseY, rx, ry, rowWidth, ROW_HEIGHT);
            int color = ritual == null ? INK : ritualColor(ritual);

            if (hovered) {
                g.fillGradient(rx, ry, rx + rowWidth, ry + ROW_HEIGHT, 0x40F3D489, 0x18F3D489);
                g.fill(rx, ry, rx + 2, ry + ROW_HEIGHT, GOLD_LIGHT);
            } else if (i % 2 == 0) {
                g.fill(rx, ry, rx + rowWidth, ry + ROW_HEIGHT, 0x12FFFFFF);
            }

            drawDiamond(g, rx + 8, ry + ROW_HEIGHT / 2, 3, 0xFF000000 | color);
            drawDiamond(g, rx + 8, ry + ROW_HEIGHT / 2, 1, 0xFFFFFFFF);

            String seq = ritual == null || ritual.conditions().minSequence() > 9 ? "" : String.valueOf(ritual.conditions().minSequence());
            int seqWidth = seq.isEmpty() ? 0 : font.width(seq) + 8;
            String name = font.plainSubstrByWidth(RitualMemory.getDisplayName(id).getString(), rowWidth - 20 - seqWidth);
            g.drawString(font, name, rx + 16, ry + (ROW_HEIGHT - 8) / 2, hovered ? 0xFFFFF4DA : INK, false);
            if (!seq.isEmpty()) {
                int sx = rx + rowWidth - seqWidth - 1;
                g.fill(sx, ry + 3, sx + seqWidth - 2, ry + ROW_HEIGHT - 3, 0x60000000);
                g.drawString(font, seq, sx + 3, ry + (ROW_HEIGHT - 8) / 2, ritual.failureChance() > 0 ? 0xFFE08A6A : INK_DIM, false);
            }
        }

        if (scrollable) {
            int trackX = px + PANEL_WIDTH - 6;
            int trackTop = top + 4;
            int trackHeight = bottom - top - 8;
            g.fill(trackX, trackTop, trackX + 3, trackTop + trackHeight, 0x50000000);
            int thumbHeight = Math.max(12, trackHeight * visible / rituals.size());
            int thumbY = trackTop + (trackHeight - thumbHeight) * listScroll / Math.max(1, rituals.size() - visible);
            g.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, GOLD);
        }
    }

    private void renderDetails(GuiGraphics g, ResourceLocation id, RitualRecipe ritual, int px, int top, int bottom, int mouseX, int mouseY) {
        int inner = PANEL_WIDTH - 16;
        int maxScroll = Math.max(0, detailContentHeight - (bottom - top - 6));
        detailScroll = Math.clamp(detailScroll, 0, maxScroll);
        int x = px + 8;
        int y = top + 5 - detailScroll;
        int startY = y;
        int color = ritualColor(ritual);

        Component back = Component.literal("‹ ").append(Component.translatable("gui.back"));
        boolean backHovered = inRect(mouseX, mouseY, x - 2, y - 1, font.width(back) + 4, 11);
        g.drawString(font, back, x, y, backHovered ? GOLD_LIGHT : INK_DIM, false);
        y += 14;

        for (FormattedCharSequence line : font.split(RitualMemory.getDisplayName(id).copy().withStyle(ChatFormatting.BOLD), inner)) {
            g.drawString(font, line, px + (PANEL_WIDTH - font.width(line)) / 2, y, color, true);
            y += 10;
        }
        y += 3;
        drawDivider(g, px + 8, y, inner);
        y += 7;

        int chipX = x;
        int minSeq = ritual.conditions().minSequence();
        chipX += drawChip(g, chipX, y, Component.translatable("gui.lotmcraft.ritual.chip_sequence",
                minSeq > 9 ? "-" : String.valueOf(minSeq)), INK) + 3;
        if (ritual.failureChance() > 0) {
            drawChip(g, chipX, y, Component.translatable("gui.lotmcraft.ritual.chip_failure",
                    Math.round(ritual.failureChance() * 100)), 0xFFE08A6A);
        }
        y += 16;

        drawSectionTitle(g, x, y, Component.translatable("gui.lotmcraft.ritual.section_candle"));
        y += 12;
        ItemStack candle = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(ritual.candle())));
        g.fill(x, y, x + 18, y + 18, 0x40000000);
        g.renderItem(candle, x + 1, y + 1);
        g.drawString(font, font.plainSubstrByWidth(candle.getHoverName().getString(), inner - 24), x + 22, y + 5, INK, false);
        y += 22;

        drawSectionTitle(g, x, y, Component.translatable("gui.lotmcraft.ritual.section_sacrifices"));
        y += 12;
        for (RitualRecipe.Sacrifice sacrifice : ritual.sacrifices()) {
            boolean characteristic = "lotmcraft:beyonder_characteristic".equals(sacrifice.item());
            ItemStack stack = characteristic ? ItemStack.EMPTY
                    : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(sacrifice.item())), sacrifice.count());
            String name = characteristic ? Component.translatable("lotm.beyonder_characteristic").getString() : stack.getHoverName().getString();
            g.fill(x, y, x + 18, y + 18, 0x40000000);
            if (!stack.isEmpty()) {
                g.renderItem(stack, x + 1, y + 1);
                g.renderItemDecorations(font, stack, x + 1, y + 1);
            } else {
                drawDiamond(g, x + 9, y + 9, 4, 0xFFB070E0);
            }
            g.drawString(font, font.plainSubstrByWidth(name, inner - 24), x + 22, y + 5, INK, false);
            y += 20;
        }
        y += 2;

        drawSectionTitle(g, x, y, Component.translatable("gui.lotmcraft.ritual.section_honorific"));
        y += 12;
        int quoteTop = y;
        for (String honorific : ritual.honorific().lines()) {
            for (FormattedCharSequence line : font.split(Component.literal(honorific).withStyle(ChatFormatting.ITALIC), inner - 8)) {
                g.drawString(font, line, x + 6, y, 0xFFD9C7A6, false);
                y += 10;
            }
            y += 2;
        }
        g.fill(x + 1, quoteTop - 1, x + 2, y - 2, GOLD_DARK);
        y += 2;

        drawDivider(g, px + 8, y, inner);
        y += 7;
        Component backlash = Component.literal("⚠ ").append(Component.translatable("ritual.lotmcraft.backlash_label"))
                .append(Component.translatable("ritual.lotmcraft.backlash_name." + ritual.backlashOrDefault().type()));
        for (FormattedCharSequence line : font.split(backlash, inner)) {
            g.drawString(font, line, x, y, 0xFFE0645A, false);
            y += 10;
        }
        y += 4;

        detailContentHeight = y - startY;
    }

    private boolean isOverPanel(double mouseX, double mouseY) {
        int px = panelX();
        if (inRect(mouseX, mouseY, px, guiTop(), PANEL_WIDTH, HEADER_HEIGHT)) return true;
        return dropdownOpen && inRect(mouseX, mouseY, px, panelTop(), PANEL_WIDTH, guiTop() + imageHeight - panelTop());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int px = panelX();
        if (inRect(mouseX, mouseY, px, guiTop(), PANEL_WIDTH, HEADER_HEIGHT)) {
            dropdownOpen = !dropdownOpen;
            playClick();
            return true;
        }
        if (!dropdownOpen) return super.mouseClicked(mouseX, mouseY, button);

        if (selectedRitual != null && inRect(mouseX, mouseY, px, guiTop() + imageHeight - FOOTER_HEIGHT, PANEL_WIDTH, FOOTER_HEIGHT)) {
            RitualRecipe ritual = RitualMemory.lookup(selectedRitual);
            if (ritual != null) {
                List<String> lines = ritual.honorific().lines();
                EditBox[] fields = {field1, field2, field3};
                for (int i = 0; i < fields.length; i++) {
                    fields[i].setValue(i < lines.size() ? lines.get(i) : "");
                }
                if (menu.blockEntity != null) {
                    PacketHandler.sendToServer(new RitualPrepareMemorizedPacket(menu.blockEntity.getBlockPos(), selectedRitual));
                }
                playClick();
            }
            return true;
        }

        if (inRect(mouseX, mouseY, px, panelTop(), PANEL_WIDTH, panelBottom() - panelTop())) {
            if (selectedRitual != null) {
                if (mouseY < panelTop() + 16 - detailScroll) {
                    selectedRitual = null;
                    playClick();
                }
                return true;
            }
            List<ResourceLocation> rituals = memorizedRituals();
            int index = (int) ((mouseY - panelTop() - 3) / ROW_HEIGHT) + listScroll;
            if (mouseY >= panelTop() + 3 && index >= 0 && index < rituals.size()) {
                selectedRitual = rituals.get(index);
                detailScroll = 0;
                playClick();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager().play(
                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (dropdownOpen && isOverPanel(mouseX, mouseY)) {
            if (selectedRitual != null) detailScroll -= (int) (scrollY * 12);
            else listScroll -= (int) scrollY;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
    }


    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, GUI_TEXTURE);

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        guiGraphics.blit(GUI_TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
    }

    @Override
    public void onClose() {
        if (menu.blockEntity != null) {
            PacketHandler.sendToServer(new RitualSaveLinesPacket(
                    menu.blockEntity.getBlockPos(),
                    field1.getValue(),
                    field2.getValue(),
                    field3.getValue()
            ));
        }
        super.onClose();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderDropdown(guiGraphics, mouseX, mouseY);
        if (!isOverPanel(mouseX, mouseY)) this.renderTooltip(guiGraphics, mouseX, mouseY);
        else if (dropdownOpen && selectedRitual != null && inRect(mouseX, mouseY, panelX(), guiTop() + imageHeight - FOOTER_HEIGHT, PANEL_WIDTH, FOOTER_HEIGHT)) {
            guiGraphics.renderTooltip(font, font.split(Component.translatable("gui.lotmcraft.ritual.prepare.tooltip"), 180), mouseX, mouseY);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        for (EditBox field : new EditBox[]{field1, field2, field3}) {
            if (field.isFocused() && field.isVisible()) {
                field.keyPressed(keyCode, scanCode, modifiers);
                return true;
            }
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}