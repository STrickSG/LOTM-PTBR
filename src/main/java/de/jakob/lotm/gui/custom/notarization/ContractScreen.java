package de.jakob.lotm.gui.custom.notarization;

import com.mojang.blaze3d.platform.InputConstants;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.ContractAction;
import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.ContractPenalty;
import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.ContractRules;
import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.ContractText;
import de.jakob.lotm.beyonders.abilities.sun.notarization.net.Candidate;
import de.jakob.lotm.network.packets.toServer.CreateContractPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ContractScreen extends AbstractContainerScreen<ContractMenu> {
    private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/notarization/contract_bg.png");
    private static final ResourceLocation WIDGETS = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/notarization/widgets.png");
    private static final ResourceLocation ICONS = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/notarization/icons.png");
    private static final int ICON_SHEET_W = 256;

    private static final int W = 256, H = 224;
    private static final int ROWS = 4, ROW_H = 11, LIST_W = 112;
    private static final int LIST_Y = 66, ACTION_Y = 116, OPTION_Y = 143, DETAIL_Y = 163, BTN_Y = 198;
    private static final int ICON_STEP = 25;
    private static final String[] UNITS = {"s", "m", "h"};
    private static final long[] UNIT_SECONDS = {1, 60, 3600};

    private final List<Candidate> candidates;
    private final List<ContractPenalty> penalties = new ArrayList<>();
    private int left, top;
    private int selA = -1, selB = -1, scrollA, scrollB;
    private ContractAction action = ContractAction.EXCHANGE;
    private int penaltyIdx = 0;
    private boolean unless;
    private int unit = 1;
    private boolean showB;
    private int pageA, pageB, slotA = -1, slotB = -1;
    private EditBox duration, posX, posY, posZ;
    private String durationText = "5", xText, yText, zText;
    private List<Component> tooltip;
    private ItemStack hoverStack = ItemStack.EMPTY;

    public ContractScreen(ContractMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.candidates = menu.candidates();
        this.imageWidth = W;
        this.imageHeight = H;
        for (ContractPenalty p : ContractPenalty.values()) {
            if (p.availableTo(menu.notarySeq()) && (p != ContractPenalty.DEATH_WITHOUT_RECOURSE || menu.holy())) penalties.add(p);
        }
        BlockPos here = inv.player.blockPosition();
        xText = String.valueOf(here.getX());
        yText = String.valueOf(here.getY());
        zText = String.valueOf(here.getZ());
    }

    @Override
    protected void init() {
        super.init();
        left = leftPos;
        top = topPos;
        if (selA < 0 && minecraft != null && minecraft.player != null) {
            UUID me = minecraft.player.getUUID();
            for (int i = 0; i < candidates.size(); i++) if (candidates.get(i).id().equals(me)) selA = i;
        }
        duration = box(left + 62, top + OPTION_Y, 44, durationText, true);
        duration.setResponder(s -> durationText = s);
        posX = box(left + 36, top + DETAIL_Y + 2, 54, xText, false);
        posY = box(left + 112, top + DETAIL_Y + 2, 54, yText, false);
        posZ = box(left + 188, top + DETAIL_Y + 2, 54, zText, false);
        posX.setResponder(s -> xText = s);
        posY.setResponder(s -> yText = s);
        posZ.setResponder(s -> zText = s);
        updateVisibility();
    }

    private EditBox box(int x, int y, int w, String value, boolean positiveOnly) {
        EditBox b = new EditBox(font, x, y, w, 13, Component.empty());
        b.setMaxLength(positiveOnly ? 9 : 10);
        b.setFilter(s -> s.isEmpty() || (positiveOnly ? s.matches("\\d+") : s.matches("-?\\d*")));
        b.setValue(value);
        b.setTextColor(0xFFF4E4B8);
        return addRenderableWidget(b);
    }

    private void updateVisibility() {
        boolean pos = action.needsPosition();
        posX.visible = posY.visible = posZ.visible = pos;
        if (!pos) { posX.setFocused(false); posY.setFocused(false); posZ.setFocused(false); }
    }

    @Override public boolean isPauseScreen() { return false; }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private ContractPenalty penalty() { return penalties.get(Mth.clamp(penaltyIdx, 0, penalties.size() - 1)); }

    private long seconds() {
        try {
            long v = Long.parseLong(durationText);
            return v > Long.MAX_VALUE / 20 / UNIT_SECONDS[unit] ? Long.MAX_VALUE / 20 : v * UNIT_SECONDS[unit];
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int parseInt(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    private ItemStack stackOf(int party, int slot) {
        if (party < 0 || slot < 0) return ItemStack.EMPTY;
        List<ItemStack> inv = candidates.get(party).inventory();
        return slot < inv.size() ? inv.get(slot) : ItemStack.EMPTY;
    }

    private ItemStack itemA() { return stackOf(selA, slotA); }
    private ItemStack itemB() { return stackOf(selB, slotB); }
    private int page() { return showB ? pageB : pageA; }
    private int pageStart() { return page() == 0 ? 0 : 9 + (page() - 1) * 9; }
    private void click() { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2f)); }

    private Component problem() {
        if (selA < 0 || selB < 0) return Component.translatable("contractnotary.screen.problem.parties");
        if (seconds() < ContractRules.MIN_SECONDS) return Component.translatable("contractnotary.screen.problem.duration", ContractRules.MIN_SECONDS);
        if (action.needsItems() && (itemA().isEmpty() || itemB().isEmpty())) return Component.translatable("contractnotary.screen.problem.items");
        return null;
    }

    private Component preview() {
        Component unchosen = Component.translatable("contractnotary.screen.unchosen");
        Component a = selA >= 0 ? Component.literal(candidates.get(selA).name()) : unchosen;
        Component b = selB >= 0 ? Component.literal(candidates.get(selB).name()) : unchosen;
        Component ia = itemA().isEmpty() ? null : itemA().getHoverName();
        Component ib = itemB().isEmpty() ? null : itemB().getHoverName();
        BlockPos pos = new BlockPos(parseInt(xText), parseInt(yText), parseInt(zText));
        return ContractText.sentence(action, a, b, ia, ib, pos, Math.max(0, seconds()), penalty(), unless,
                ChatFormatting.DARK_RED, ChatFormatting.DARK_AQUA, ChatFormatting.DARK_GREEN);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        tooltip = null;
        hoverStack = ItemStack.EMPTY;
        g.blit(BG, left, top, 0, 0, W, H, 256, 256);

        g.drawString(font, title, left + (W - font.width(title)) / 2, top + 11, menu.holy() ? 0xFFF6C8 : 0xFFE9A0, true);

        int bx = left + 12, by = top + 26, bw = W - 24, bh = 28;
        g.fill(bx, by, bx + bw, by + bh, 0x33200C02);
        g.renderOutline(bx, by, bw, bh, 0x88784A12);
        float s = 0.7f;
        g.pose().pushPose();
        g.pose().translate(bx + 4, by + 2, 0);
        g.pose().scale(s, s, 1f);
        List<FormattedCharSequence> lines = font.split(preview(), (int) ((bw - 8) / s));
        for (int i = 0; i < Math.min(4, lines.size()); i++) g.drawString(font, lines.get(i), 0, i * 9, 0x3B2A14, false);
        g.pose().popPose();

        g.drawString(font, Component.translatable("contractnotary.screen.party_a"), left + 12, top + 56, 0x5A3510, false);
        g.drawString(font, Component.translatable("contractnotary.screen.party_b"), left + 132, top + 56, 0x5A3510, false);
        drawList(g, mx, my, left + 12, top + LIST_Y, true);
        drawList(g, mx, my, left + 132, top + LIST_Y, false);

        ContractAction[] acts = ContractAction.values();
        for (int i = 0; i < acts.length; i++) {
            int x = left + 12 + i * ICON_STEP, y = top + ACTION_Y;
            boolean hov = inside(mx, my, x, y, 24, 24), sel = acts[i] == action;
            g.blit(WIDGETS, x, y, sel ? 112 : hov ? 88 : 64, 0, 24, 24, 256, 64);
            g.blit(ICONS, x + 2, y + 2, 20, 20, i * 32, 0, 32, 32, ICON_SHEET_W, 32);
            if (hov) tooltip = List.of(acts[i].displayName(), acts[i].description().copy().withStyle(ChatFormatting.GRAY));
        }

        int px = left + 192, py = top + ACTION_Y + 4, pw = 52;
        boolean penHover = inside(mx, my, px, py, pw, 16);
        drawButton(g, px, py, pw, penalty().displayName(), true, penHover);
        if (penHover) tooltip = List.of(Component.translatable("contractnotary.screen.penalty"),
                Component.translatable("contractnotary.penalty." + penalty().key() + ".desc").withStyle(ChatFormatting.GRAY));

        g.drawString(font, Component.translatable(action.isDeadline() ? "contractnotary.screen.deadline_label" : "contractnotary.screen.duration_label"),
                left + 12, top + OPTION_Y + 3, 0x3B2A14, false);
        int ux = left + 110;
        boolean unitHover = inside(mx, my, ux, top + OPTION_Y - 1, 26, 16);
        drawButton(g, ux, top + OPTION_Y - 1, 26, Component.literal(UNITS[unit]), true, unitHover);
        if (unitHover) tooltip = List.of(Component.translatable("contractnotary.screen.unit"));

        int cx = left + 144;
        boolean unlessHover = inside(mx, my, cx, top + OPTION_Y - 1, 100, 16);
        drawButton(g, cx, top + OPTION_Y - 1, 100, Component.translatable(unless ? "contractnotary.screen.unless_on" : "contractnotary.screen.unless_off"),
                true, unlessHover);
        if (unlessHover) tooltip = List.of(Component.translatable("contractnotary.screen.unless_desc").withStyle(ChatFormatting.GRAY));

        int iy = top + DETAIL_Y;
        if (action.needsItems()) drawItems(g, mx, my, iy);
        else if (action.needsPosition()) {
            g.drawString(font, "X", left + 26, iy + 5, 0x3B2A14, false);
            g.drawString(font, "Y", left + 102, iy + 5, 0x3B2A14, false);
            g.drawString(font, "Z", left + 178, iy + 5, 0x3B2A14, false);
        } else {
            g.fill(left + 12, iy, left + W - 12, iy + 18, 0xAA3A2A10);
            Component none = Component.translatable("contractnotary.screen.no_item");
            g.drawString(font, none, left + (W - font.width(none)) / 2, iy + 5, 0xE8C060, false);
        }

        Component prob = problem();
        boolean sealHover = inside(mx, my, left + 12, top + BTN_Y, 150, 16);
        drawButton(g, left + 12, top + BTN_Y, 150, Component.translatable(menu.holy() ? "contractnotary.screen.seal_holy" : "contractnotary.screen.seal"),
                prob == null, sealHover);
        drawButton(g, left + 170, top + BTN_Y, 74, Component.translatable("contractnotary.screen.cancel"), true,
                inside(mx, my, left + 170, top + BTN_Y, 74, 16));
        if (sealHover && prob != null) tooltip = List.of(prob.copy().withStyle(ChatFormatting.RED));
    }

    private void drawItems(GuiGraphics g, int mx, int my, int iy) {
        boolean sideHover = inside(mx, my, left + 12, iy + 1, 24, 16);
        drawButton(g, left + 12, iy + 1, 24, Component.literal(showB ? "B" : "A"), true, sideHover);
        if (sideHover) tooltip = List.of(Component.translatable(showB ? "contractnotary.screen.gives_b" : "contractnotary.screen.gives_a"));
        drawArrow(g, mx, my, left + 38, iy, true);
        drawArrow(g, mx, my, left + 214, iy, false);
        int party = showB ? selB : selA, chosen = showB ? slotB : slotA;
        for (int i = 0; i < 9; i++) {
            int x = left + 52 + i * 18;
            int idx = pageStart() + i;
            g.blit(WIDGETS, x, iy, idx == chosen ? 154 : 136, 0, 18, 18, 256, 64);
            ItemStack st = stackOf(party, idx);
            g.renderItem(st, x + 1, iy + 1);
            g.renderItemDecorations(font, st, x + 1, iy + 1);
            if (inside(mx, my, x, iy, 18, 18)) {
                g.fill(x + 1, iy + 1, x + 17, iy + 17, 0x80FFFFFF);
                if (!st.isEmpty()) hoverStack = st;
            }
        }
        g.drawString(font, (page() + 1) + "/4", left + 229, iy + 5, 0x3B2A14, false);
        if (party < 0) {
            g.fill(left + 52, iy, left + 214, iy + 18, 0xAA3A2A10);
            Component none = Component.translatable("contractnotary.screen.choose_party");
            g.drawString(font, none, left + 133 - font.width(none) / 2, iy + 5, 0xE8C060, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        if (!hoverStack.isEmpty()) g.renderTooltip(font, hoverStack, mx, my);
        else if (tooltip != null) g.renderComponentTooltip(font, tooltip, mx, my);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}

    private void drawList(GuiGraphics g, int mx, int my, int x, int y, boolean first) {
        int sel = first ? selA : selB, other = first ? selB : selA, scroll = first ? scrollA : scrollB;
        int h = ROWS * ROW_H + 2;
        g.fill(x, y, x + LIST_W, y + h, 0x772A1806);
        g.renderOutline(x, y, LIST_W, h, 0xFF8A5A12);
        if (candidates.isEmpty()) {
            Component none = Component.translatable("contractnotary.screen.nobody");
            g.drawString(font, none, x + (LIST_W - font.width(none)) / 2, y + h / 2 - 4, 0xB89A60, false);
            return;
        }
        UUID me = minecraft != null && minecraft.player != null ? minecraft.player.getUUID() : null;
        for (int i = 0; i < ROWS; i++) {
            int idx = scroll + i;
            if (idx >= candidates.size()) break;
            Candidate c = candidates.get(idx);
            int ey = y + 1 + i * ROW_H;
            boolean selected = idx == sel, disabled = idx == other;
            boolean hov = !disabled && inside(mx, my, x + 1, ey, LIST_W - 7, ROW_H);
            if (selected) g.fill(x + 1, ey, x + LIST_W - 5, ey + ROW_H, 0xCCE0A820);
            else if (hov) g.fill(x + 1, ey, x + LIST_W - 5, ey + ROW_H, 0x44FFFFFF);
            int col = selected ? 0x2A1800 : disabled ? 0x7A6A50 : 0xF4E4B8;
            String seq = "S" + c.sequence();
            int seqW = font.width(seq);
            String name = c.name() + (c.id().equals(me) ? "*" : "");
            name = font.plainSubstrByWidth(name, LIST_W - seqW - 14);
            g.drawString(font, name, x + 4, ey + 2, col, false);
            g.drawString(font, seq, x + LIST_W - 7 - seqW, ey + 2, selected ? 0x5A3000 : disabled ? 0x7A6A50 : 0xE8C060, false);
        }
        if (candidates.size() > ROWS) {
            int max = candidates.size() - ROWS;
            int th = Math.max(6, (h - 2) * ROWS / candidates.size());
            int ty = y + 1 + (h - 2 - th) * scroll / max;
            g.fill(x + LIST_W - 4, y + 1, x + LIST_W - 1, y + h - 1, 0x66000000);
            g.fill(x + LIST_W - 4, ty, x + LIST_W - 1, ty + th, 0xFFE0A820);
        }
    }

    private void drawArrow(GuiGraphics g, int mx, int my, int x, int y, boolean leftArrow) {
        boolean hov = inside(mx, my, x, y, 12, 18);
        g.blit(WIDGETS, x, y, leftArrow ? 188 : 200, hov ? 18 : 0, 12, 18, 256, 64);
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, Component label, boolean enabled, boolean hover) {
        int v = !enabled ? 32 : hover ? 16 : 0;
        g.blit(WIDGETS, x, y, 0, v, 4, 16, 256, 64);
        g.blit(WIDGETS, x + 4, y, w - 8, 16, 4, v, 56, 16, 256, 64);
        g.blit(WIDGETS, x + w - 4, y, 60, v, 4, 16, 256, 64);
        String text = font.plainSubstrByWidth(label.getString(), w - 6);
        g.drawString(font, text, x + (w - font.width(text)) / 2, y + 4, enabled ? 0x3B1E00 : 0x6B5B45, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (super.mouseClicked(mx, my, button) && getFocused() instanceof EditBox box && box.isVisible() && box.isMouseOver(mx, my)) return true;
        for (EditBox b : new EditBox[]{duration, posX, posY, posZ}) b.setFocused(false);
        setFocused(null);

        if (clickList(mx, my, left + 12, top + LIST_Y, true) || clickList(mx, my, left + 132, top + LIST_Y, false)) return true;

        ContractAction[] acts = ContractAction.values();
        for (int i = 0; i < acts.length; i++)
            if (inside(mx, my, left + 12 + i * ICON_STEP, top + ACTION_Y, 24, 24)) {
                action = acts[i];
                updateVisibility();
                click();
                return true;
            }

        if (inside(mx, my, left + 192, top + ACTION_Y + 4, 52, 16)) { penaltyIdx = (penaltyIdx + 1) % penalties.size(); click(); return true; }
        if (inside(mx, my, left + 110, top + OPTION_Y - 1, 26, 16)) { unit = (unit + 1) % UNITS.length; click(); return true; }
        if (inside(mx, my, left + 144, top + OPTION_Y - 1, 100, 16)) { unless = !unless; click(); return true; }

        if (action.needsItems()) {
            int iy = top + DETAIL_Y;
            if (inside(mx, my, left + 12, iy + 1, 24, 16)) { showB = !showB; click(); return true; }
            if (inside(mx, my, left + 38, iy, 12, 18)) { turnPage(-1); click(); return true; }
            if (inside(mx, my, left + 214, iy, 12, 18)) { turnPage(1); click(); return true; }
            for (int i = 0; i < 9; i++)
                if (inside(mx, my, left + 52 + i * 18, iy, 18, 18)) {
                    int idx = pageStart() + i;
                    if (!stackOf(showB ? selB : selA, idx).isEmpty()) {
                        if (showB) slotB = idx; else slotA = idx;
                        click();
                    }
                    return true;
                }
        }

        if (inside(mx, my, left + 170, top + BTN_Y, 74, 16)) { click(); onClose(); return true; }
        if (inside(mx, my, left + 12, top + BTN_Y, 150, 16) && problem() == null) { seal(); return true; }
        return false;
    }

    private void turnPage(int dir) {
        if (showB) pageB = (pageB + dir + 4) % 4; else pageA = (pageA + dir + 4) % 4;
    }

    private boolean clickList(double mx, double my, int x, int y, boolean first) {
        if (!inside(mx, my, x, y, LIST_W - 6, ROWS * ROW_H + 2)) return false;
        int i = ((int) my - y - 1) / ROW_H;
        int idx = (first ? scrollA : scrollB) + i;
        int other = first ? selB : selA;
        if (i < 0 || i >= ROWS || idx >= candidates.size() || idx == other) return true;
        if (first) { if (selA != idx) slotA = -1; selA = idx; } else { if (selB != idx) slotB = -1; selB = idx; }
        click();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == InputConstants.KEY_ESCAPE) return super.keyPressed(key, scan, mods);
        if (!(getFocused() instanceof EditBox box && box.isVisible())) return super.keyPressed(key, scan, mods);
        if (key != InputConstants.KEY_RETURN && key != InputConstants.KEY_NUMPADENTER) {
            box.keyPressed(key, scan, mods);
            return true;
        }
        box.setFocused(false);
        setFocused(null);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int dir = sy > 0 ? -1 : 1;
        int max = Math.max(0, candidates.size() - ROWS);
        if (inside(mx, my, left + 12, top + LIST_Y, LIST_W, ROWS * ROW_H + 2)) { scrollA = Mth.clamp(scrollA + dir, 0, max); return true; }
        if (inside(mx, my, left + 132, top + LIST_Y, LIST_W, ROWS * ROW_H + 2)) { scrollB = Mth.clamp(scrollB + dir, 0, max); return true; }
        if (action.needsItems() && inside(mx, my, left + 38, top + DETAIL_Y, 188, 18)) { turnPage(dir); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    private void seal() {
        Candidate a = candidates.get(selA), b = candidates.get(selB);
        String ia = action.needsItems() ? BuiltInRegistries.ITEM.getKey(itemA().getItem()).toString() : "";
        String ib = action.needsItems() ? BuiltInRegistries.ITEM.getKey(itemB().getItem()).toString() : "";
        BlockPos pos = new BlockPos(parseInt(xText), parseInt(yText), parseInt(zText));
        PacketDistributor.sendToServer(new CreateContractPayload(a.id(), b.id(), action.getId(), seconds(), ia, ib,
                penalty().getId(), unless, pos));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 1.5f));
        onClose();
    }
}
