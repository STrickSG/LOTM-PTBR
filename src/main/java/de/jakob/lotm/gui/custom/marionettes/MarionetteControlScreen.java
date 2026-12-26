package de.jakob.lotm.gui.custom.marionettes;

import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.gui.custom.brass.BrassButton;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.PlayerDivinationSelectedPacket;
import de.jakob.lotm.network.packets.toServer.ReleaseMarionettePacket;
import de.jakob.lotm.network.packets.toServer.RequestMarionetteSyncPacket;
import de.jakob.lotm.network.packets.toServer.SyncMarionetteToServerPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PlayerSelectionWorkType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import de.jakob.lotm.util.LotmText;

public class MarionetteControlScreen extends AbstractContainerScreen<MarionetteMenu> {

    private static final int MAX_WIDTH = 380;
    private static final int ROW_HEIGHT = 36;
    private static final int HEADER_H = 46;
    private static final int FOOTER_H = 38;

    private MarionetteList list;
    private int panelX, panelY, panelW, panelH;

    public MarionetteControlScreen(MarionetteMenu container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    @Override
    protected void init() {
        this.panelW = Math.min(this.width - 24, MAX_WIDTH);
        this.panelH = Math.max(150, this.height - 32);
        this.panelX = (this.width - panelW) / 2;
        this.panelY = (this.height - panelH) / 2;
        this.imageWidth = panelW;
        this.imageHeight = panelH;
        this.leftPos = panelX;
        this.topPos = panelY;

        int listX = panelX + 17;
        int listY = panelY + HEADER_H + 3;
        int listW = panelW - 34;
        int listH = panelH - HEADER_H - FOOTER_H - 6;

        this.list = new MarionetteList(this, this.minecraft, listW, listH, listY, ROW_HEIGHT);
        this.list.setX(listX);

        if (menu.isServants()) {
            for (MarionetteMenu.ServantRow row : menu.getServants()) this.list.addServant(row);
        } else {
            for (LivingEntity entity : menu.getMarionettes()) this.list.addEntity(entity);
        }
        this.addRenderableWidget(this.list);

        this.addRenderableWidget(new BrassButton(this.width / 2 - 55, panelY + panelH - FOOTER_H + 10, 110, 20,
                Component.translatable("gui.lotm.marionette_control.close"), b -> onClose()));

        if (!menu.isServants()) PacketHandler.sendToServer(new RequestMarionetteSyncPacket(menu.getEntityIds()));
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        BrassUi.vignette(g, this.width, this.height);
        renderBg(g, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = panelX, y = panelY;
        BrassUi.frame(g, x, y, panelW, panelH);

        Component title = BrassUi.ellipsize(this.font, this.title, panelW - 120);
        int plateW = Math.min(panelW - 80, this.font.width(title) + 44);
        int plateX = x + (panelW - plateW) / 2;
        BrassUi.nameplate(g, plateX, y + 12, plateW, 22);
        BrassUi.drawCenteredShadow(g, this.font, title, x + panelW / 2, y + 19, BrassUi.TEXT_GOLD);

        int count = this.list == null ? 0 : this.list.children().size();
        Component countText = Component.literal(String.valueOf(count));
        int cw = this.font.width(countText) + 26;
        int cx = x + panelW - 16 - cw;
        BrassUi.counter(g, this.font, cx, y + 16, cw, 14, Component.empty(), BrassUi.TEXT_HEADING);
        BrassUi.sprite(g, BrassUi.ICON_ALLIES, cx + 5, y + 18, 9, 9);
        g.drawString(this.font, countText, cx + 17, y + 19, BrassUi.TEXT_HEADING, true);

        int dividerY = y + HEADER_H - 8;
        BrassUi.divider(g, x + 16, dividerY, panelW - 32);

        BrassUi.inset(g, x + 14, y + HEADER_H, panelW - 28, panelH - HEADER_H - FOOTER_H);

        if (count == 0) {
            Component none = Component.translatable(menu.isGolems() ? "gui.lotm.golems.none" : menu.isFlickers() ? "gui.lotm.flickers.none"
                    : menu.isServants() ? "gui.lotm.servants.none" : "gui.lotm.marionette_control.none")
                    .withStyle(ChatFormatting.ITALIC);
            int my = y + HEADER_H + (panelH - HEADER_H - FOOTER_H) / 2 - 4;
            BrassUi.ornamentedCentered(g, this.font, none, x + panelW / 2, my, BrassUi.TEXT_DIM);
        }

        BrassUi.divider(g, x + 16, y + panelH - FOOTER_H + 2, panelW - 32);
        BrassUi.reset();
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (this.list != null) this.list.renderTooltips(g, mouseX, mouseY);
    }

    public void applySync(List<RequestMarionetteSyncPacket.MarionetteEntry> entries) {
        if (this.list == null) return;
        for (RequestMarionetteSyncPacket.MarionetteEntry data : entries) {
            for (MarionetteList.Entry entry : this.list.children()) {
                if (entry.entityId == data.entityId()) {
                    entry.applySync(data);
                    break;
                }
            }
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public static class MarionetteList extends ContainerObjectSelectionList<MarionetteList.Entry> {

        private static final int SCROLLBAR_W = 8;

        private final MarionetteControlScreen screen;

        public MarionetteList(MarionetteControlScreen screen, Minecraft mc, int width, int height, int y0, int itemHeight) {
            super(mc, width, height, y0, itemHeight);
            this.screen = screen;
            this.setRenderHeader(false, 0);
        }

        public void addEntity(LivingEntity entity) {
            this.addEntry(new Entry(screen, entity));
        }

        public void addServant(MarionetteMenu.ServantRow row) {
            this.addEntry(new Entry(screen, row));
        }

        public void removeServant(UUID id) {
            Entry found = null;
            for (Entry entry : this.children()) {
                if (entry.matches(id)) found = entry;
            }
            if (found != null) this.removeEntry(found);
        }

        @Override
        public int getRowWidth() {
            // rows stay centred (vanilla hit-testing assumes that); leave room for the rail on both sides
            return this.width - (scrollbarVisible() ? (SCROLLBAR_W + 4) * 2 : 8);
        }

        @Override
        protected int getScrollbarPosition() {
            return this.getRight() - SCROLLBAR_W - 1;
        }

        @Override
        public void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            for (Entry entry : children()) entry.visible = false;
            g.enableScissor(getX(), getY(), getRight(), getBottom());
            this.renderListItems(g, mouseX, mouseY, partialTick);
            g.disableScissor();

            if (getScrollAmount() > 0) g.fillGradient(getX(), getY(), getRight(), getY() + 6, 0x90000000, 0x00000000);
            if (getScrollAmount() < getMaxScroll()) g.fillGradient(getX(), getBottom() - 6, getRight(), getBottom(), 0x00000000, 0x90000000);

            if (scrollbarVisible()) {
                int rx = getScrollbarPosition();
                BrassUi.sprite(g, BrassUi.SCROLL_RAIL, rx, getY() + 1, SCROLLBAR_W, getHeight() - 2);
                int knobY = getY() + 1 + (int) ((getHeight() - 2 - 14) * (getScrollAmount() / Math.max(1, getMaxScroll())));
                boolean hover = mouseX >= rx && mouseX < rx + SCROLLBAR_W && mouseY >= knobY && mouseY < knobY + 14;
                BrassUi.sprite(g, hover ? BrassUi.SCROLL_KNOB_HOVER : BrassUi.SCROLL_KNOB, rx, knobY, SCROLLBAR_W, 14);
            }
        }

        void renderTooltips(GuiGraphics g, int mouseX, int mouseY) {
            if (!isMouseOver(mouseX, mouseY)) return;
            for (Entry entry : children()) {
                if (entry.renderTooltip(g, mouseX, mouseY)) return;
            }
        }

        public static class Entry extends ContainerObjectSelectionList.Entry<Entry> {

            private static final int PORTRAIT = 28;
            private static final int MODE_W = 70;

            private final MarionetteControlScreen screen;
            private final LivingEntity entity;
            private final int entityId;
            private final boolean servant;
            private final UUID servantId;
            private final String servantName;
            private final String servantDetail;

            private final boolean isBeyonder;
            private final String pathway;
            private final int sequence;
            private final int accent;

            private MarionetteComponent.MarionetteMode mode = MarionetteComponent.MarionetteMode.FOLLOW;
            private boolean suppressUpdates;

            private final BrassButton modeButton;
            private final BrassButton.Lever attackLever;
            private final BrassButton.Mini releaseButton;
            private final boolean flicker;
            private final BrassButton possessButton;
            private boolean anchored;
            private final BrassButton anchorButton;

            private int lastLeft, lastTop, lastNameRight;
            private boolean visible;

            Entry(MarionetteControlScreen screen, MarionetteMenu.ServantRow row) {
                this.screen = screen;
                this.flicker = screen.menu.isFlickers();
                this.entity = null;
                this.entityId = -1;
                this.servant = true;
                this.servantId = row.id();
                this.servantName = row.name();
                this.servantDetail = row.detail();
                this.isBeyonder = row.beyonder();
                this.pathway = row.pathway();
                this.sequence = row.sequence();
                this.accent = BrassUi.pathwayColor(isBeyonder ? pathway : null);
                this.anchored = row.anchored();

                this.possessButton = new BrassButton(0, 0, 58, 18, Component.translatable("gui.lotm.flickers.possess"), b -> possess())
                        .textColor(BrassUi.TEXT_ARCANE).glow(0xB98BFF);
                this.anchorButton = new BrassButton(0, 0, 50, 18, anchorLabel(), b -> anchor());
                this.modeButton = new BrassButton(0, 0, 0, 0, Component.empty(), b -> {});
                this.attackLever = new BrassButton.Lever(0, 0, 0, Component.empty(), false, v -> {});
                this.releaseButton = releaseButton(this::releaseServant);
                this.suppressUpdates = true;
            }

            Entry(MarionetteControlScreen screen, LivingEntity entity) {
                this.screen = screen;
                this.flicker = false;
                this.entity = entity;
                this.entityId = entity.getId();
                this.servant = false;
                this.servantId = null;
                this.servantName = "";
                this.servantDetail = "";

                this.isBeyonder = BeyonderData.isBeyonder(entity);
                this.pathway = isBeyonder ? BeyonderData.getPathway(entity) : "";
                this.sequence = isBeyonder ? BeyonderData.getSequence(entity) : -1;
                this.accent = BrassUi.pathwayColor(isBeyonder ? pathway : null);

                this.possessButton = new BrassButton(0, 0, 0, 0, Component.empty(), b -> {});
                this.anchorButton = new BrassButton(0, 0, 0, 0, Component.empty(), b -> {});

                this.modeButton = new BrassButton(0, 0, MODE_W, 18, modeLabel(), b -> cycleMode(1));
                Component attack = Component.translatable("gui.lotm.marionette.attack");
                int leverW = Minecraft.getInstance().font.width(attack) + 30;
                this.attackLever = new BrassButton.Lever(0, 0, leverW, attack, true, value -> pushUpdate());
                this.releaseButton = releaseButton(this::release);
                this.suppressUpdates = false;
            }

            private static BrassButton.Mini releaseButton(Runnable action) {
                BrassButton.Mini mini = new BrassButton.Mini(0, 0, 16, Component.literal("✖"), BrassUi.TEXT_BAD, b -> action.run());
                mini.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.lotm.marionette.release")));
                return mini;
            }

            private Component modeLabel() {
                return Component.literal(niceName(mode.name()));
            }

            private void cycleMode(int direction) {
                MarionetteComponent.MarionetteMode[] values = MarionetteComponent.MarionetteMode.values();
                mode = values[Math.floorMod(mode.ordinal() + direction, values.length)];
                modeButton.setMessage(modeLabel());
                pushUpdate();
            }

            private void pushUpdate() {
                if (suppressUpdates) return;
                PacketDistributor.sendToServer(new SyncMarionetteToServerPacket(entityId, mode.ordinal(), attackLever.isOn()));
            }

            private void release() {
                PacketDistributor.sendToServer(new ReleaseMarionettePacket(entityId));
            }

            private void releaseServant() {
                PacketDistributor.sendToServer(new PlayerDivinationSelectedPacket(servantId, flicker ? PlayerSelectionWorkType.FLICKER_REMOVE : PlayerSelectionWorkType.SERVANT_MANAGE));
                screen.minecraft.execute(() -> {
                    screen.menu.removeServant(servantId);
                    screen.list.removeServant(servantId);
                });
            }

            private Component anchorLabel() {
                return Component.translatable(anchored ? "gui.lotm.flickers.move" : "gui.lotm.flickers.stay");
            }

            private void anchor() {
                PacketDistributor.sendToServer(new PlayerDivinationSelectedPacket(servantId, screen.menu.isGolems() ? PlayerSelectionWorkType.GOLEM_ANCHOR : PlayerSelectionWorkType.FLICKER_ANCHOR));
                anchored = !anchored;
                anchorButton.setMessage(anchorLabel());
            }

            private void possess() {
                PacketDistributor.sendToServer(new PlayerDivinationSelectedPacket(servantId, screen.menu.isGolems() ? PlayerSelectionWorkType.GOLEM_POSSESS : PlayerSelectionWorkType.FLICKER_POSSESS));
                screen.onClose();
            }

            private boolean matches(UUID id) {
                return servant && servantId.equals(id);
            }

            public void applySync(RequestMarionetteSyncPacket.MarionetteEntry data) {
                suppressUpdates = true;
                MarionetteComponent.MarionetteMode[] values = MarionetteComponent.MarionetteMode.values();
                this.mode = values[Mth.clamp(data.modeOrdinal(), 0, values.length - 1)];
                this.modeButton.setMessage(modeLabel());
                this.attackLever.setOn(data.shouldAttack());
                suppressUpdates = false;
            }

            private static String niceName(String raw) {
                String[] parts = raw.toLowerCase(Locale.ROOT).split("_");
                StringBuilder sb = new StringBuilder();
                for (String part : parts) {
                    if (part.isEmpty()) continue;
                    if (!sb.isEmpty()) sb.append(' ');
                    sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
                }
                return sb.toString();
            }

            private Component displayName() {
                return servant ? Component.literal(servantName) : entity.getDisplayName();
            }

            private Component subLine() {
                Component path = isBeyonder ? BrassUi.pathwayLine(pathway, sequence) : Component.empty();
                if (servant && !servantDetail.isEmpty()) {
                    if (path.getString().isEmpty()) return Component.literal(servantDetail);
                    return path.copy().append("   " + servantDetail);
                }
                return path;
            }

            private int controlsWidth() {
                int w = 16 + 6;
                if (flicker) w += possessButton.getWidth() + anchorButton.getWidth() + 8;
                else if (!servant) w += MODE_W + attackLever.getWidth() + 10;
                return w;
            }

            @Override
            public void render(@NotNull GuiGraphics g, int index, int top, int left, int width, int height,
                               int mouseX, int mouseY, boolean hovering, float partialTick) {
                Font font = Minecraft.getInstance().font;
                this.visible = true;
                this.lastLeft = left;
                this.lastTop = top;

                BrassUi.drawer(g, left, top, width, height);
                if (hovering) g.fill(left + 3, top + 3, left + width - 3, top + height - 3, 0x12FFFFFF);
                g.fill(left + 3, top + 4, left + 4, top + height - 4, 0xCC000000 | accent);

                int px = left + 6, py = top + (height - PORTRAIT) / 2;
                BrassUi.inset(g, px, py, PORTRAIT, PORTRAIT);
                if (entity != null && entity.isAlive()) {
                    BrassUi.portrait(g, entity, px + 2, py + 2, px + PORTRAIT - 2, py + PORTRAIT - 2, mouseX, mouseY);
                } else {
                    BrassUi.monogram(g, font, displayName().getString(), px, py, PORTRAIT, PORTRAIT, accent);
                }

                int tx = px + PORTRAIT + 7;
                int textRight = left + width - controlsWidth() - 4;
                int textW = Math.max(10, textRight - tx);
                this.lastNameRight = tx + textW;

                Component sub = subLine();
                boolean hasSub = !sub.getString().isEmpty();
                int nameY = hasSub ? top + 6 : top + (entity != null ? 9 : 12);
                Component name = BrassUi.ellipsize(font, displayName(), textW);
                g.drawString(font, name, tx, nameY, hovering ? 0xFFFFFFFF : BrassUi.TEXT_NORMAL, true);

                if (hasSub) {
                    g.drawString(font, BrassUi.ellipsize(font, sub, textW), tx, top + 17,
                            isBeyonder ? (0xFF000000 | accent) : BrassUi.TEXT_DIM, true);
                }

                if (entity != null) {
                    float hp = Mth.clamp(entity.getHealth() / Math.max(1f, entity.getMaxHealth()), 0f, 1f);
                    int barW = Math.min(textW, 80);
                    int by = top + height - 6;
                    g.fill(tx, by, tx + barW, by + 2, 0xFF1A1410);
                    int hpColor = hp > 0.5f ? 0xFF7BC86C : hp > 0.25f ? 0xFFE0B04A : 0xFFD8584A;
                    g.fill(tx, by, tx + Math.round(barW * hp), by + 2, hpColor);
                }

                int cy = top + (height - 18) / 2;
                int cx = left + width - 6 - 16;
                releaseButton.setPosition(cx, cy + 1);
                if (!(flicker && screen.menu.isGolems())) releaseButton.render(g, mouseX, mouseY, partialTick);

                if (flicker) {
                    cx -= possessButton.getWidth() + 4;
                    possessButton.setPosition(cx, cy);
                    possessButton.render(g, mouseX, mouseY, partialTick);
                    cx -= anchorButton.getWidth() + 4;
                    anchorButton.setPosition(cx, cy);
                    anchorButton.render(g, mouseX, mouseY, partialTick);
                } else if (!servant) {
                    cx -= attackLever.getWidth() + 6;
                    attackLever.setPosition(cx, cy + 1);
                    attackLever.render(g, mouseX, mouseY, partialTick);
                    cx -= MODE_W + 4;
                    modeButton.setPosition(cx, cy);
                    modeButton.render(g, mouseX, mouseY, partialTick);
                }
            }

            boolean renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
                if (!visible) return false;
                Font font = Minecraft.getInstance().font;
                int tx = lastLeft + 6 + PORTRAIT + 7;
                if (mouseX < lastLeft + 6 || mouseX >= lastNameRight || mouseY < lastTop || mouseY >= lastTop + ROW_HEIGHT - 4) return false;
                Component full = displayName();
                if (font.width(full) <= lastNameRight - tx && font.width(subLine()) <= lastNameRight - tx) return false;
                g.renderComponentTooltip(font, subLine().getString().isEmpty() ? List.of(full) : List.of(full, subLine().copy().withColor(accent)), mouseX, mouseY);
                return true;
            }

            @Override
            public @NotNull List<? extends GuiEventListener> children() {
                if (flicker && screen.menu.isGolems()) return List.of(anchorButton, possessButton);
                if (flicker) return List.of(anchorButton, possessButton, releaseButton);
                if (servant) return List.of(releaseButton);
                return List.of(modeButton, attackLever, releaseButton);
            }

            @Override
            public @NotNull List<? extends NarratableEntry> narratables() {
                if (flicker && screen.menu.isGolems()) return List.of(anchorButton, possessButton);
                if (flicker) return List.of(anchorButton, possessButton, releaseButton);
                if (servant) return List.of(releaseButton);
                return List.of(modeButton, attackLever, releaseButton);
            }
        }
    }
}
