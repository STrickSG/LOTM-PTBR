package de.jakob.lotm.gui.custom.quest;

import de.jakob.lotm.gui.custom.brass.BrassButton;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.QuestAcceptanceResponsePacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

public class QuestAcceptanceScreen extends Screen {

    private static final int WINDOW_WIDTH = 268;
    private static final int PAD = 16;

    private static final int PORTRAIT_W = 46;
    private static final int PORTRAIT_H = 56;
    private static final int HEADER_TOP = 14;
    private static final int BODY_TOP = HEADER_TOP + PORTRAIT_H + 12;
    private static final int FOOTER_H = 40;

    private static final int LINE_H = 10;
    private static final int SECTION_GAP = 8;

    private final String questId;
    private final Component questName;
    private final Component questDescription;
    private final Component questLore;
    private final List<ItemStack> rewards;
    private final float digestionReward;
    private final int questSequence;
    private final int npcId;

    private LivingEntity npc;
    private String npcPathway = "";
    private int npcSequence = -1;
    private int accent = BrassUi.BRASS_RGB;

    private int leftPos;
    private int topPos;
    private int windowHeight;

    private List<FormattedCharSequence> loreLines = List.of();
    private List<FormattedCharSequence> descLines = List.of();
    private int contentHeight;
    private double scroll;

    public QuestAcceptanceScreen(String questId, Component questName, Component questDescription,
                                 List<ItemStack> rewards, float digestionReward, int questSequence, int npcId) {
        super(Component.translatable("lotm.quest.acceptance.title"));
        this.questId = questId;
        this.questName = questName;
        this.questDescription = questDescription;
        String loreKey = "lotm.quest.impl." + questId + ".lore";
        Component lore = Component.translatable(loreKey);
        this.questLore = lore.getString().equals(loreKey) ? Component.empty() : lore;
        this.rewards = rewards;
        this.digestionReward = digestionReward;
        this.questSequence = questSequence;
        this.npcId = npcId;
    }

    private int bodyX() { return leftPos + PAD - 2; }
    private int bodyY() { return topPos + BODY_TOP; }
    private int bodyW() { return WINDOW_WIDTH - (PAD - 2) * 2; }
    private int bodyH() { return windowHeight - BODY_TOP - FOOTER_H; }
    private int textW() { return bodyW() - 16; }
    private int maxScroll() { return Math.max(0, contentHeight - (bodyH() - 12)); }

    private int rewardsPerRow() {
        return Math.max(1, (textW() + 2) / 20);
    }

    private int rewardRows() {
        return rewards.isEmpty() ? 0 : (rewards.size() + rewardsPerRow() - 1) / rewardsPerRow();
    }

    private boolean hasRewards() {
        return !rewards.isEmpty() || digestionReward > 0;
    }

    @Override
    protected void init() {
        super.init();

        if (this.minecraft != null && this.minecraft.level != null) {
            Entity e = this.minecraft.level.getEntity(npcId);
            if (e instanceof LivingEntity living) {
                this.npc = living;
                if (BeyonderData.isBeyonder(living)) {
                    this.npcPathway = BeyonderData.getPathway(living);
                    this.npcSequence = BeyonderData.getSequence(living);
                    this.accent = BrassUi.pathwayColor(npcPathway);
                }
            }
        }

        loreLines = questLore.getString().isEmpty() ? List.of()
                : this.font.split(questLore.copy().withStyle(ChatFormatting.ITALIC), textW());
        descLines = this.font.split(questDescription, textW());

        int h = 0;
        if (!loreLines.isEmpty()) h += 14 + loreLines.size() * LINE_H + SECTION_GAP;
        h += 14 + descLines.size() * LINE_H;
        if (hasRewards()) {
            h += SECTION_GAP + 14 + rewardRows() * 20;
            if (digestionReward > 0) h += 18;
        }
        this.contentHeight = h;

        int desired = BODY_TOP + h + 12 + FOOTER_H;
        this.windowHeight = Mth.clamp(desired, 200, Math.max(200, this.height - 16));
        this.leftPos = (this.width - WINDOW_WIDTH) / 2;
        this.topPos = (this.height - windowHeight) / 2;
        this.scroll = Mth.clamp(scroll, 0, maxScroll());

        int btnW = 104;
        int btnY = topPos + windowHeight - FOOTER_H + 10;
        this.addRenderableWidget(new BrassButton(leftPos + WINDOW_WIDTH / 2 - btnW - 4, btnY, btnW, 20,
                Component.translatable("lotm.quest.acceptance.accept"), b -> acceptQuest())
                .textColor(BrassUi.TEXT_GOOD).glow(0x6FD67A).highlighted(true));
        this.addRenderableWidget(new BrassButton(leftPos + WINDOW_WIDTH / 2 + 4, btnY, btnW, 20,
                Component.translatable("lotm.quest.acceptance.decline"), b -> declineQuest())
                .textColor(BrassUi.TEXT_BAD).glow(0xE07A6A));
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        BrassUi.vignette(g, this.width, this.height);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);

        int x = leftPos, y = topPos;
        BrassUi.frame(g, x, y, WINDOW_WIDTH, windowHeight);

        renderHeader(g, x, y, mouseX, mouseY);
        ItemStack hoveredReward = renderBody(g, mouseX, mouseY);

        BrassUi.divider(g, x + PAD, y + windowHeight - FOOTER_H + 2, WINDOW_WIDTH - PAD * 2);

        for (var renderable : this.renderables) renderable.render(g, mouseX, mouseY, partialTick);

        if (hoveredReward != null) {
            g.renderTooltip(this.font, hoveredReward, mouseX, mouseY);
        } else if (npc != null && isOverPortrait(mouseX, mouseY) && BrassUi.isKnownPathway(npcPathway)) {
            g.renderTooltip(this.font, List.of(
                    npc.getDisplayName().getVisualOrderText(),
                    BrassUi.pathwayLine(npcPathway, npcSequence).copy().withColor(accent).getVisualOrderText()
            ), mouseX, mouseY);
        }
    }

    private boolean isOverPortrait(int mouseX, int mouseY) {
        int px = leftPos + PAD, py = topPos + HEADER_TOP;
        return mouseX >= px && mouseX < px + PORTRAIT_W && mouseY >= py && mouseY < py + PORTRAIT_H;
    }

    private void renderHeader(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int px = x + PAD, py = y + HEADER_TOP;
        BrassUi.inset(g, px, py, PORTRAIT_W, PORTRAIT_H);
        g.fillGradient(px + 3, py + 3, px + PORTRAIT_W - 3, py + PORTRAIT_H - 3, 0x00000000, 0x40000000 | accent);
        if (npc != null) {
            BrassUi.portrait(g, npc, px + 3, py + 3, px + PORTRAIT_W - 3, py + PORTRAIT_H - 3, mouseX, mouseY);
        } else {
            BrassUi.monogram(g, this.font, "?", px, py, PORTRAIT_W, PORTRAIT_H, accent);
        }
        g.fill(px + 3, py + PORTRAIT_H - 4, px + PORTRAIT_W - 3, py + PORTRAIT_H - 3, 0xFF000000 | accent);

        int cx = px + PORTRAIT_W + 8;
        int cw = x + WINDOW_WIDTH - PAD - cx;

        g.drawString(this.font, this.title.copy().withStyle(ChatFormatting.ITALIC), cx + 2, y + HEADER_TOP + 2, BrassUi.TEXT_DIM, true);

        int plateY = y + HEADER_TOP + 13;
        List<FormattedCharSequence> nameLines = this.font.split(questName, cw - 20);
        int lines = Math.min(2, nameLines.size());
        int plateH = lines > 1 ? 30 : 22;
        BrassUi.nameplate(g, cx, plateY, cw, plateH);
        int ty = plateY + (plateH - lines * 10) / 2 + 1;
        for (int i = 0; i < lines; i++) {
            FormattedCharSequence line = nameLines.get(i);
            g.drawString(this.font, line, cx + (cw - this.font.width(line)) / 2, ty + i * 10, BrassUi.TEXT_GOLD, true);
        }

        int infoY = plateY + plateH + 4;
        if (npc != null) {
            Component giver = BrassUi.ellipsize(this.font,
                    Component.literal("— ").append(npc.getDisplayName()), cw - 4);
            g.drawString(this.font, giver, cx + 2, infoY, BrassUi.TEXT_NORMAL, true);
            infoY += 10;
        }
        Component seq = Component.translatable("lotm.quest.acceptance.sequence", questSequence > 9 ? "-" : questSequence);
        g.drawString(this.font, BrassUi.ellipsize(this.font, seq, cw - 4), cx + 2, Math.min(infoY, y + HEADER_TOP + PORTRAIT_H - 8),
                BrassUi.TEXT_DIM, true);

        BrassUi.divider(g, x + PAD, y + HEADER_TOP + PORTRAIT_H + 4, WINDOW_WIDTH - PAD * 2);
    }

    private ItemStack renderBody(GuiGraphics g, int mouseX, int mouseY) {
        int bx = bodyX(), by = bodyY(), bw = bodyW(), bh = bodyH();
        BrassUi.inset(g, bx, by, bw, bh);

        int left = bx + 8;
        int right = bx + bw - 8;
        int y = by + 7 - (int) scroll;
        ItemStack hovered = null;
        boolean mouseInBody = mouseX >= bx && mouseX < bx + bw && mouseY >= by + 3 && mouseY < by + bh - 3;

        g.enableScissor(bx + 3, by + 3, bx + bw - 3, by + bh - 3);

        if (!loreLines.isEmpty()) {
            BrassUi.section(g, this.font, null, Component.translatable("lotm.quest.acceptance.lore"), left, y, right, 0xFFFFB74D);
            y += 14;
            for (FormattedCharSequence line : loreLines) {
                g.drawString(this.font, line, left, y, BrassUi.TEXT_LORE, false);
                y += LINE_H;
            }
            y += SECTION_GAP;
        }

        BrassUi.section(g, this.font, BrassUi.ICON_QUESTS, Component.translatable("lotm.quest.acceptance.description"), left, y, right, 0xFF8EC5F2);
        y += 14;
        for (FormattedCharSequence line : descLines) {
            g.drawString(this.font, line, left, y, BrassUi.TEXT_BODY, false);
            y += LINE_H;
        }

        if (hasRewards()) {
            y += SECTION_GAP;
            BrassUi.section(g, this.font, null, Component.translatable("lotm.quest.acceptance.rewards"), left, y, right, BrassUi.TEXT_GOLD);
            y += 14;

            int perRow = rewardsPerRow();
            for (int i = 0; i < rewards.size(); i++) {
                ItemStack reward = rewards.get(i);
                int sx = left + (i % perRow) * 20;
                int sy = y + (i / perRow) * 20;
                boolean hover = mouseInBody && mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18;
                BrassUi.glowingSlot(g, sx, sy, hover, BrassUi.BRASS_RGB);
                g.renderItem(reward, sx + 1, sy + 1);
                g.renderItemDecorations(this.font, reward, sx + 1, sy + 1);
                if (hover) hovered = reward;
            }
            y += rewardRows() * 20;

            if (digestionReward > 0) {
                Component digestion = Component.translatable("lotm.quest.acceptance.digestion",
                        String.format(Locale.ROOT, "+%.1f%%", digestionReward * 100));
                int w = this.font.width(digestion) + 16;
                BrassUi.counter(g, this.font, left, y + 1, w, 14, digestion, BrassUi.TEXT_ARCANE);
            }
        }

        g.disableScissor();

        int max = maxScroll();
        if (max > 0) {
            if (scroll > 0) g.fillGradient(bx + 3, by + 3, bx + bw - 3, by + 11, 0xC0100E14, 0x00100E14);
            if (scroll < max) g.fillGradient(bx + 3, by + bh - 11, bx + bw - 3, by + bh - 3, 0x00100E14, 0xC0100E14);

            int railX = bx + bw - 7, railY = by + 4, railH = bh - 8;
            g.fill(railX, railY, railX + 2, railY + railH, 0x40D9A94F);
            int knobH = Math.max(10, railH * (bh - 12) / Math.max(1, contentHeight));
            int knobY = railY + (int) ((railH - knobH) * (scroll / max));
            g.fill(railX, knobY, railX + 2, knobY + knobH, 0xFFD9A94F);
        }

        return hovered;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (maxScroll() > 0) {
            scroll = Mth.clamp(scroll - scrollY * 12, 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void acceptQuest() {
        PacketHandler.sendToServer(new QuestAcceptanceResponsePacket(questId, true, npcId));
        this.onClose();
    }

    private void declineQuest() {
        PacketHandler.sendToServer(new QuestAcceptanceResponsePacket(questId, false, npcId));
        this.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
