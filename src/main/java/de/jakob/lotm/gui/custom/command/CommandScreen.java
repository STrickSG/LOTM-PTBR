package de.jakob.lotm.gui.custom.command;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.CohortActionPacket;
import de.jakob.lotm.network.packets.toServer.SubordinateActionPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class CommandScreen extends Screen {

    private static final int BG_TOP = 0xF2190C0D;
    private static final int BG_BOTTOM = 0xF20C0607;
    private static final int HEADER_TOP = 0xFF3B1311;
    private static final int HEADER_BOTTOM = 0xFF210A09;
    private static final int BORDER = 0xFF5E211B;
    private static final int GOLD = 0xFFD9AE5B;
    private static final int GOLD_DIM = 0x66D9AE5B;
    private static final int GOLD_FAINT = 0x26D9AE5B;
    private static final int TEXT = 0xFFF2E6D4;
    private static final int MUTED = 0xFF9E8C7F;
    private static final int FAINT = 0xFF6B5C53;
    private static final int RED = 0xFFD2483C;
    private static final int RED_DARK = 0xFF7A1F19;
    private static final int GREEN = 0xFF79C47A;
    private static final int BLUE = 0xFF7FA7D9;

    private static final ResourceLocation EMBLEM =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/icons/red_priest_icon.png");

    private static final int SUB_ROW = 38;
    private static final int MEMBER_ROW = 28;
    private static final long CONFIRM_MS = 3000;

    private CommandMenuData data;
    private int tab;
    private double scroll;
    private int contentHeight;
    private final Map<UUID, LivingEntity> clientEntities = new HashMap<>();

    private UUID confirmRelease;
    private UUID confirmKick;
    private boolean confirmCohortExit;
    private long confirmUntil;
    private int refreshTicks;

    private int px, py, pw, ph;
    private int listTop, listBottom;

    private final List<Hit> hits = new ArrayList<>();
    private List<Component> hoverTooltip;

    private record Hit(int x, int y, int w, int h, boolean clipped, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public CommandScreen(CommandMenuData data, int tab) {
        super(Component.translatable("gui.lotm.command.title"));
        this.data = data;
        if (tab < 0) {
            tab = data.subordinates().isEmpty() && data.cohort().role() != CommandMenuData.ROLE_NONE
                    ? CommandMenuData.TAB_COHORT : CommandMenuData.TAB_SUBORDINATES;
        }
        this.tab = tab;
        resolveClientEntities();
    }

    public void setData(CommandMenuData data) {
        this.data = data;
        resolveClientEntities();
    }

    public void selectTab(int tab) {
        if (tab != this.tab) {
            this.tab = tab;
            this.scroll = 0;
        }
    }

    private void resolveClientEntities() {
        clientEntities.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Set<UUID> wanted = new HashSet<>();
        for (CommandMenuData.SubordinateRow row : data.subordinates()) {
            if (row.loaded()) wanted.add(row.id());
        }
        if (wanted.isEmpty()) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && wanted.contains(entity.getUUID())) {
                clientEntities.put(entity.getUUID(), living);
            }
        }
    }

    @Override
    protected void init() {
        pw = Math.min(width - 16, 430);
        ph = Math.min(height - 16, 280);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        listTop = py + 60;
        listBottom = py + ph - 32;
    }

    @Override
    public void tick() {
        if (++refreshTicks >= 40) {
            refreshTicks = 0;
            PacketHandler.sendToServer(new CohortActionPacket(CommandMenuService.COHORT_REFRESH, Optional.empty()));
        }
        if (confirmUntil != 0 && System.currentTimeMillis() > confirmUntil) {
            clearConfirms();
        }
    }

    private void clearConfirms() {
        confirmRelease = null;
        confirmKick = null;
        confirmCohortExit = false;
        confirmUntil = 0;
    }

    private void armConfirm() {
        confirmUntil = System.currentTimeMillis() + CONFIRM_MS;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        hits.clear();
        hoverTooltip = null;

        drawFrame(g);
        drawHeader(g, mouseX, mouseY);

        if (tab == CommandMenuData.TAB_SUBORDINATES) {
            drawSubordinateToolbar(g, mouseX, mouseY);
            drawSubordinateList(g, mouseX, mouseY, partialTick);
        } else {
            drawCohort(g, mouseX, mouseY);
        }
        drawFooter(g, mouseX, mouseY);

        if (hoverTooltip != null) {
            g.renderComponentTooltip(font, hoverTooltip, mouseX, mouseY);
        }
    }

    private void drawFrame(GuiGraphics g) {
        g.fill(px - 3, py - 3, px + pw + 3, py + ph + 3, 0x66000000);
        g.fillGradient(px, py, px + pw, py + ph, BG_TOP, BG_BOTTOM);
        g.renderOutline(px, py, pw, ph, BORDER);
        g.renderOutline(px + 2, py + 2, pw - 4, ph - 4, GOLD_FAINT);

        g.fillGradient(px + 1, py + 1, px + pw - 1, py + 30, HEADER_TOP, HEADER_BOTTOM);
        g.fill(px + 1, py + 30, px + pw - 1, py + 31, GOLD_DIM);

        int len = 9;
        int[][] corners = {{px + 4, py + 4, 1, 1}, {px + pw - 5, py + 4, -1, 1}, {px + 4, py + ph - 5, 1, -1}, {px + pw - 5, py + ph - 5, -1, -1}};
        for (int[] c : corners) {
            int cx = c[0], cy = c[1], dx = c[2], dy = c[3];
            hLine(g, cx, cx + dx * len, cy, GOLD);
            vLine(g, cx, cy, cy + dy * len, GOLD);
            g.fill(cx + dx * 2, cy + dy * 2, cx + dx * 2 + 1, cy + dy * 2 + 1, GOLD);
        }

        int fy = py + ph - 28;
        g.fill(px + 10, fy, px + pw - 10, fy + 1, GOLD_FAINT);
        diamond(g, px + pw / 2, fy, GOLD_DIM);
    }

    private void drawHeader(GuiGraphics g, int mouseX, int mouseY) {
        g.blit(EMBLEM, px + 8, py + 6, 18, 18, 0, 0, 1000, 1000, 1000, 1000);
        g.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), px + 31, py + 7, GOLD, true);
        g.drawString(font, Component.translatable("gui.lotm.command.subtitle"), px + 31, py + 18, MUTED, false);

        int tabY = py + 36;
        int tabH = 18;
        int subCount = data.subordinates().size();
        CommandMenuData.CohortView cohort = data.cohort();
        String cohortCount = cohort.role() == CommandMenuData.ROLE_NONE ? "-" : (cohort.members().size() + 1) + "/" + (cohort.maxSize() + 1);

        int x = px + 10;
        x = drawTab(g, x, tabY, tabH, Component.translatable("gui.lotm.command.tab.subordinates"), String.valueOf(subCount),
                CommandMenuData.TAB_SUBORDINATES, mouseX, mouseY);
        drawTab(g, x + 4, tabY, tabH, Component.translatable("gui.lotm.command.tab.cohort"), cohortCount,
                CommandMenuData.TAB_COHORT, mouseX, mouseY);
        g.fill(px + 10, tabY + tabH, px + pw - 10, tabY + tabH + 1, GOLD_FAINT);
    }

    private int drawTab(GuiGraphics g, int x, int y, int h, Component label, String badge, int id, int mouseX, int mouseY) {
        int badgeW = font.width(badge) + 8;
        int w = font.width(label) + badgeW + 18;
        boolean active = tab == id;
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        if (active) {
            g.fillGradient(x, y, x + w, y + h, 0x553B1311, 0xAA5A1A16);
            g.fill(x, y + h - 2, x + w, y + h, GOLD);
        } else if (hover) {
            g.fill(x, y, x + w, y + h, 0x22FFFFFF);
        }
        g.drawString(font, label, x + 8, y + 5, active ? TEXT : MUTED, false);
        int bx = x + 8 + font.width(label) + 5;
        g.fill(bx, y + 3, bx + badgeW, y + h - 4, active ? RED_DARK : 0x33FFFFFF);
        g.drawString(font, badge, bx + 4, y + 5, active ? GOLD : MUTED, false);
        hits.add(new Hit(x, y, w, h, false, () -> selectTab(id)));
        return x + w;
    }

    private void drawSubordinateToolbar(GuiGraphics g, int mouseX, int mouseY) {
        int y = py + 44;
        boolean any = data.subordinates().stream().anyMatch(CommandMenuData.SubordinateRow::loaded);
        int x = px + pw - 12;
        x = chipRight(g, x, y - 7, Component.literal("⚔ ").append(Component.translatable("gui.lotm.subordinates.off")), MUTED, false, any, mouseX, mouseY, false,
                () -> bulk(CommandMenuService.ACTION_ATTACK_OFF), Component.translatable("gui.lotm.subordinates.tip.all_attack_off"));
        x = chipRight(g, x - 3, y - 7, Component.literal("⚔ ").append(Component.translatable("gui.lotm.subordinates.on")), RED, false, any, mouseX, mouseY, false,
                () -> bulk(CommandMenuService.ACTION_ATTACK_ON), Component.translatable("gui.lotm.subordinates.tip.all_attack_on"));
        x = chipRight(g, x - 3, y - 7, Component.translatable("gui.lotm.subordinates.btn_hold_all"), BLUE, false, any, mouseX, mouseY, false,
                () -> bulk(CommandMenuService.ACTION_STAY), Component.translatable("gui.lotm.subordinates.tip.all_hold"));
        chipRight(g, x - 3, y - 7, Component.translatable("gui.lotm.subordinates.btn_follow_all"), GREEN, false, any, mouseX, mouseY, false,
                () -> bulk(CommandMenuService.ACTION_FOLLOW), Component.translatable("gui.lotm.subordinates.tip.all_follow"));
    }

    private void bulk(int action) {
        PacketHandler.sendToServer(new SubordinateActionPacket(Optional.empty(), action));
    }

    private void drawSubordinateList(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        List<CommandMenuData.SubordinateRow> rows = data.subordinates();
        int left = px + 10;
        int right = px + pw - 10;
        contentHeight = rows.size() * SUB_ROW;
        clampScroll();

        if (rows.isEmpty()) {
            drawEmptyState(g, Component.translatable("gui.lotm.subordinates.none"), Component.translatable("gui.lotm.subordinates.none_hint"));
            return;
        }

        g.enableScissor(left, listTop, right, listBottom);
        int y = listTop - (int) scroll;
        for (int i = 0; i < rows.size(); i++, y += SUB_ROW) {
            if (y + SUB_ROW < listTop || y > listBottom) continue;
            drawSubordinateRow(g, rows.get(i), i, left, y, right - left - (needsScrollbar() ? 6 : 0), mouseX, mouseY, partialTick);
        }
        g.disableScissor();
        drawScrollbar(g, right - 4);
    }

    private void drawSubordinateRow(GuiGraphics g, CommandMenuData.SubordinateRow row, int index, int x, int y, int w,
                                    int mouseX, int mouseY, float partialTick) {
        int h = SUB_ROW - 3;
        boolean hover = inList(mouseX, mouseY) && inside(mouseX, mouseY, x, y, w, h);
        int bg = hover ? 0x24FFFFFF : (index % 2 == 0 ? 0x14FFFFFF : 0x0AFFFFFF);
        g.fill(x, y, x + w, y + h, bg);
        int accent = !row.loaded() ? FAINT : row.beyonder() ? pathwayColor(row.pathway()) : GOLD_DIM;
        g.fill(x, y, x + 2, y + h, accent);

        int pxl = x + 6, pyl = y + 3, ps = h - 6;
        g.fill(pxl, pyl, pxl + ps, pyl + ps, 0x66000000);
        g.renderOutline(pxl, pyl, ps, ps, row.loaded() ? GOLD_DIM : 0x33FFFFFF);
        drawPortrait(g, row, pxl + 1, pyl + 1, ps - 2, mouseX, mouseY);

        int tx = pxl + ps + 7;
        int textColor = row.loaded() ? TEXT : MUTED;
        g.drawString(font, crop(row.name(), 22), tx, y + 4, textColor, false);
        g.drawString(font, describe(row), tx, y + 15, row.beyonder() ? lighten(pathwayColor(row.pathway())) : MUTED, false);

        int barW = 52;
        int barY = y + 27;
        float frac = row.maxHealth() > 0 ? Mth.clamp(row.health() / row.maxHealth(), 0, 1) : 0;
        g.fill(tx, barY, tx + barW, barY + 3, 0x55000000);
        g.fill(tx, barY, tx + Math.round(barW * frac), barY + 3, row.loaded() ? healthColor(frac) : FAINT);
        drawSmall(g, location(row), tx + barW + 5, barY - 1, FAINT);

        int cy = y + (h - 16) / 2;
        int cx = x + w - 6;
        boolean loaded = row.loaded();

        boolean confirming = row.id().equals(confirmRelease);
        Component releaseLabel = confirming ? Component.translatable("gui.lotm.subordinates.confirm") : Component.literal("✖");
        cx = chipRight(g, cx, cy, releaseLabel, RED, confirming, true, mouseX, mouseY, true, () -> {
            if (row.id().equals(confirmRelease)) {
                PacketHandler.sendToServer(new SubordinateActionPacket(Optional.of(row.id()), CommandMenuService.ACTION_RELEASE));
                clearConfirms();
            } else {
                clearConfirms();
                confirmRelease = row.id();
                armConfirm();
            }
        }, Component.translatable("gui.lotm.subordinates.tip.release"), Component.translatable("gui.lotm.subordinates.tip.release_detail").withStyle(ChatFormatting.GRAY));

        cx = chipRight(g, cx - 3, cy, Component.literal("◎"), GOLD, false, loaded && row.distance() >= 0, mouseX, mouseY, true,
                () -> PacketHandler.sendToServer(new SubordinateActionPacket(Optional.of(row.id()), CommandMenuService.ACTION_HIGHLIGHT)),
                Component.translatable("gui.lotm.subordinates.tip.locate"));

        cx = chipRight(g, cx - 3, cy, Component.literal("⚔"), RED, row.shouldAttack(), loaded, mouseX, mouseY, true,
                () -> {
                    int action = row.shouldAttack() ? CommandMenuService.ACTION_ATTACK_OFF : CommandMenuService.ACTION_ATTACK_ON;
                    replaceRow(row, withAttack(row, !row.shouldAttack()));
                    PacketHandler.sendToServer(new SubordinateActionPacket(Optional.of(row.id()), action));
                },
                Component.translatable(row.shouldAttack() ? "gui.lotm.subordinates.tip.attack_on" : "gui.lotm.subordinates.tip.attack_off"));

        Component hold = Component.translatable("gui.lotm.subordinates.hold");
        Component follow = Component.translatable("gui.lotm.subordinates.follow");
        int segW = Math.max(font.width(hold), font.width(follow)) + 10;
        int sx = cx - 3 - segW * 2;
        segment(g, sx, cy, segW, follow, row.followMode(), GREEN, loaded, mouseX, mouseY, () -> setFollow(row, true),
                Component.translatable("gui.lotm.subordinates.tip.follow"));
        segment(g, sx + segW, cy, segW, hold, !row.followMode(), BLUE, loaded, mouseX, mouseY, () -> setFollow(row, false),
                Component.translatable("gui.lotm.subordinates.tip.hold"));

        if (hover && !row.loaded() && inside(mouseX, mouseY, x, y, sx - x - 4, h)) {
            hoverTooltip = List.of(Component.translatable("gui.lotm.subordinates.tip.unloaded").withStyle(ChatFormatting.GRAY));
        }
    }

    private void setFollow(CommandMenuData.SubordinateRow row, boolean follow) {
        if (row.followMode() == follow) return;
        replaceRow(row, withFollow(row, follow));
        PacketHandler.sendToServer(new SubordinateActionPacket(Optional.of(row.id()),
                follow ? CommandMenuService.ACTION_FOLLOW : CommandMenuService.ACTION_STAY));
    }

    private void drawPortrait(GuiGraphics g, CommandMenuData.SubordinateRow row, int x, int y, int size, int mouseX, int mouseY) {
        LivingEntity living = clientEntities.get(row.id());
        if (living != null && !living.isRemoved()) {
            float extent = Math.max(living.getBbHeight(), living.getBbWidth() * 1.4f);
            int scale = Math.max(3, (int) (size * 0.82f / Math.max(0.4f, extent)));
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, y, x + size, y + size, scale, 0.0625f,
                    mouseX, mouseY, living);
            return;
        }
        ItemStack egg = spawnEgg(row.typeId());
        if (!egg.isEmpty()) {
            g.renderItem(egg, x + (size - 16) / 2, y + (size - 16) / 2);
        } else {
            String initial = row.name().isEmpty() ? "?" : row.name().substring(0, 1).toUpperCase(Locale.ROOT);
            g.drawCenteredString(font, initial, x + size / 2, y + (size - 8) / 2, GOLD);
        }
    }

    private void drawCohort(GuiGraphics g, int mouseX, int mouseY) {
        CommandMenuData.CohortView cohort = data.cohort();
        int left = px + 10;
        int right = px + pw - 10;

        if (cohort.role() == CommandMenuData.ROLE_NONE) {
            Component hint = cohort.canLead()
                    ? Component.translatable("gui.lotm.cohort.none_hint_leader", cohort.maxSize())
                    : Component.translatable("gui.lotm.cohort.none_hint");
            drawEmptyState(g, Component.translatable("gui.lotm.cohort.none"), hint);
            return;
        }

        int cardY = py + 60;
        int cardH = 42;
        CommandMenuData.MemberRow leader = cohort.leader();
        g.fillGradient(left, cardY, right, cardY + cardH, 0x553B1311, 0x22100606);
        g.renderOutline(left, cardY, right - left, cardH, GOLD_DIM);
        if (leader != null) {
            int fx = left + 6, fy = cardY + 5;
            g.fill(fx - 1, fy - 1, fx + 33, fy + 33, GOLD);
            drawFace(g, leader.id(), fx, fy, 32);
            if (!leader.online()) g.fill(fx, fy, fx + 32, fy + 32, 0x88000000);
            int tx = fx + 40;
            g.drawString(font, Component.literal("♛ ").append(Component.literal(leader.name())).withStyle(ChatFormatting.BOLD), tx, cardY + 7, GOLD, true);
            g.drawString(font, Component.translatable("gui.lotm.cohort.commander"), tx, cardY + 18, MUTED, false);
            Component detail = leader.online()
                    ? Component.literal(leader.beyonder() ? pathwayLine(leader.pathway(), leader.sequence()) : "")
                    : Component.translatable("gui.lotm.cohort.offline");
            g.drawString(font, detail, tx, cardY + 29, leader.online() && leader.beyonder() ? lighten(pathwayColor(leader.pathway())) : FAINT, false);

            int sx = right - 8;
            sx = statusPill(g, sx, cardY + 8, Component.translatable("gui.lotm.cohort.alleviation"), cohort.alleviation(), BLUE,
                    mouseX, mouseY, Component.translatable("gui.lotm.cohort.tip.alleviation"));
            statusPill(g, sx - 4, cardY + 8, Component.translatable("gui.lotm.cohort.focus"), cohort.focus(), RED,
                    mouseX, mouseY, Component.translatable("gui.lotm.cohort.tip.focus"));
            if (cohort.sequenceForSize() >= 0) {
                String capacity = Component.translatable("gui.lotm.cohort.capacity", cohort.maxSize()).getString();
                drawSmall(g, capacity, right - 8 - (int) (font.width(capacity) * 0.75f), cardY + 29, FAINT);
            }
        }

        int secY = cardY + cardH + 8;
        Component label = Component.translatable("gui.lotm.cohort.members", cohort.members().size(), cohort.maxSize());
        g.drawString(font, label, left + 2, secY, GOLD, false);
        int lineX = left + font.width(label) + 8;
        g.fill(lineX, secY + 4, right, secY + 5, GOLD_FAINT);

        int top = secY + 13;
        boolean leaderView = cohort.role() == CommandMenuData.ROLE_LEADER;
        int openSlots = leaderView ? Math.max(0, cohort.maxSize() - cohort.members().size()) : 0;
        int rowCount = cohort.members().size() + openSlots;
        contentHeight = rowCount * MEMBER_ROW;
        int savedTop = listTop;
        listTop = top;
        clampScroll();

        if (rowCount == 0) {
            g.drawCenteredString(font, Component.translatable(leader != null && !leader.online()
                    ? "gui.lotm.cohort.leader_offline" : "gui.lotm.cohort.no_members"), (left + right) / 2, top + 12, FAINT);
        }

        g.enableScissor(left, listTop, right, listBottom);
        int y = listTop - (int) scroll;
        int w = right - left - (needsScrollbar() ? 6 : 0);
        for (int i = 0; i < cohort.members().size(); i++, y += MEMBER_ROW) {
            if (y + MEMBER_ROW < listTop || y > listBottom) continue;
            drawMemberRow(g, cohort.members().get(i), i, left, y, w, leaderView, mouseX, mouseY);
        }
        for (int i = 0; i < openSlots; i++, y += MEMBER_ROW) {
            if (y + MEMBER_ROW < listTop || y > listBottom) continue;
            drawOpenSlot(g, left, y, w);
        }
        g.disableScissor();
        drawScrollbar(g, right - 4);
        listTop = savedTop;
    }

    private void drawMemberRow(GuiGraphics g, CommandMenuData.MemberRow member, int index, int x, int y, int w,
                               boolean leaderView, int mouseX, int mouseY) {
        int h = MEMBER_ROW - 3;
        boolean hover = inList(mouseX, mouseY) && inside(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, hover ? 0x24FFFFFF : (index % 2 == 0 ? 0x14FFFFFF : 0x0AFFFFFF));
        g.fill(x, y, x + 2, y + h, member.online() && member.beyonder() ? pathwayColor(member.pathway()) : FAINT);

        int fx = x + 7, fy = y + (h - 16) / 2;
        drawFace(g, member.id(), fx, fy, 16);
        if (!member.online()) g.fill(fx, fy, fx + 16, fy + 16, 0x88000000);
        g.fill(fx + 13, fy + 13, fx + 17, fy + 17, 0xFF000000);
        g.fill(fx + 14, fy + 14, fx + 16, fy + 16, member.online() ? GREEN : FAINT);

        int tx = fx + 23;
        g.drawString(font, crop(member.name(), 18), tx, y + 4, member.online() ? TEXT : MUTED, false);
        String detail = !member.online() ? Component.translatable("gui.lotm.cohort.offline").getString()
                : member.beyonder() ? pathwayLine(member.pathway(), member.sequence()) : Component.translatable("gui.lotm.cohort.not_beyonder").getString();
        drawSmall(g, detail, tx, y + 15, member.online() && member.beyonder() ? lighten(pathwayColor(member.pathway())) : FAINT);

        int cx = x + w - 6;
        int cy = y + (h - 16) / 2;
        if (leaderView) {
            boolean confirming = member.id().equals(confirmKick);
            cx = chipRight(g, cx, cy, confirming ? Component.translatable("gui.lotm.cohort.confirm_kick") : Component.literal("✖"),
                    RED, confirming, true, mouseX, mouseY, true, () -> {
                        if (member.id().equals(confirmKick)) {
                            PacketHandler.sendToServer(new CohortActionPacket(CommandMenuService.COHORT_KICK, Optional.of(member.id())));
                            clearConfirms();
                        } else {
                            clearConfirms();
                            confirmKick = member.id();
                            armConfirm();
                        }
                    }, Component.translatable("gui.lotm.cohort.tip.kick"));
            cx -= 6;
        }
        if (member.online() && member.maxHealth() > 0) {
            float frac = Mth.clamp(member.health() / member.maxHealth(), 0, 1);
            int barW = 46;
            int bx = cx - barW;
            g.fill(bx, y + 11, bx + barW, y + 14, 0x55000000);
            g.fill(bx, y + 11, bx + Math.round(barW * frac), y + 14, healthColor(frac));
            String hp = (int) Math.ceil(member.health()) + "/" + (int) Math.ceil(member.maxHealth());
            drawSmall(g, hp, bx - (int) (font.width(hp) * 0.75f) - 4, y + 10, FAINT);
        }
    }

    private void drawOpenSlot(GuiGraphics g, int x, int y, int w) {
        int h = MEMBER_ROW - 3;
        dashedOutline(g, x + 1, y + 1, w - 2, h - 2, 0x33D9AE5B);
        g.drawString(font, Component.translatable("gui.lotm.cohort.open_slot"), x + 30, y + (h - 8) / 2, FAINT, false);
        g.drawString(font, "+", x + 12, y + (h - 8) / 2, GOLD_DIM, false);
    }

    private int statusPill(GuiGraphics g, int rightX, int y, Component label, boolean active, int color, int mouseX, int mouseY, Component tooltip) {
        int w = font.width(label) + 14;
        int x = rightX - w;
        g.fill(x, y, x + w, y + 13, active ? (color & 0x00FFFFFF) | 0x55000000 : 0x22FFFFFF);
        g.renderOutline(x, y, w, 13, active ? color : 0x33FFFFFF);
        g.fill(x + 4, y + 5, x + 7, y + 8, active ? color : FAINT);
        g.drawString(font, label, x + 10, y + 3, active ? TEXT : FAINT, false);
        if (inside(mouseX, mouseY, x, y, w, 13)) {
            hoverTooltip = List.of(label.copy().withStyle(ChatFormatting.GOLD),
                    Component.translatable(active ? "gui.lotm.cohort.active" : "gui.lotm.cohort.inactive").withStyle(active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY),
                    tooltip.copy().withStyle(ChatFormatting.GRAY));
        }
        return x;
    }

    private void drawFooter(GuiGraphics g, int mouseX, int mouseY) {
        int y = py + ph - 22;
        int closeW = font.width(Component.translatable("gui.lotm.command.close")) + 20;
        button(g, px + pw - 10 - closeW, y, closeW, Component.translatable("gui.lotm.command.close"), GOLD, false, true, mouseX, mouseY, this::onClose);

        CommandMenuData.CohortView cohort = data.cohort();
        if (tab == CommandMenuData.TAB_COHORT && cohort.role() != CommandMenuData.ROLE_NONE) {
            boolean leader = cohort.role() == CommandMenuData.ROLE_LEADER;
            Component label = confirmCohortExit
                    ? Component.translatable(leader ? "gui.lotm.cohort.confirm_disband" : "gui.lotm.cohort.confirm_leave")
                    : Component.translatable(leader ? "gui.lotm.cohort.disband" : "gui.lotm.cohort.leave");
            int w = font.width(label) + 20;
            button(g, px + 10, y, w, label, RED, confirmCohortExit, true, mouseX, mouseY, () -> {
                if (confirmCohortExit) {
                    PacketHandler.sendToServer(new CohortActionPacket(leader ? CommandMenuService.COHORT_DISBAND : CommandMenuService.COHORT_LEAVE, Optional.empty()));
                    clearConfirms();
                } else {
                    clearConfirms();
                    confirmCohortExit = true;
                    armConfirm();
                }
            });
        } else if (tab == CommandMenuData.TAB_SUBORDINATES && !data.subordinates().isEmpty()) {
            List<CommandMenuData.SubordinateRow> rows = data.subordinates();
            long loaded = rows.stream().filter(CommandMenuData.SubordinateRow::loaded).count();
            long nearby = rows.stream().filter(r -> r.distance() >= 0).count();
            Component summary = Component.translatable("gui.lotm.subordinates.summary", nearby, loaded, rows.size());
            g.drawString(font, summary, px + 12, y + 4, FAINT, false);
        }
    }

    private void drawEmptyState(GuiGraphics g, Component title, Component hint) {
        int cx = px + pw / 2;
        int cy = (listTop + listBottom) / 2 - 18;
        diamond(g, cx, cy - 10, GOLD_DIM);
        g.drawCenteredString(font, title, cx, cy, TEXT);
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(hint, pw - 60);
        int y = cy + 14;
        for (net.minecraft.util.FormattedCharSequence line : lines) {
            g.drawCenteredString(font, line, cx, y, MUTED);
            y += 10;
        }
    }

    private int chipRight(GuiGraphics g, int rightX, int y, Component label, int accent, boolean active, boolean enabled,
                          int mouseX, int mouseY, boolean clipped, Runnable action, Component... tooltip) {
        int w = Math.max(16, font.width(label) + 8);
        int x = rightX - w;
        boolean hover = enabled && inside(mouseX, mouseY, x, y, w, 16) && (!clipped || inList(mouseX, mouseY));
        int fill = !enabled ? 0x14FFFFFF : active ? (accent & 0x00FFFFFF) | 0x66000000 : hover ? 0x33FFFFFF : 0x1EFFFFFF;
        g.fill(x, y, x + w, y + 16, fill);
        g.renderOutline(x, y, w, 16, !enabled ? 0x22FFFFFF : active || hover ? accent : 0x44FFFFFF);
        int textColor = !enabled ? FAINT : active ? TEXT : hover ? accent : MUTED;
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 4, textColor, false);
        if (enabled) hits.add(new Hit(x, y, w, 16, clipped, action));
        if (hover && tooltip.length > 0) hoverTooltip = List.of(tooltip);
        return x;
    }

    private void segment(GuiGraphics g, int x, int y, int w, Component label, boolean active, int accent, boolean enabled,
                         int mouseX, int mouseY, Runnable action, Component tooltip) {
        boolean hover = enabled && inside(mouseX, mouseY, x, y, w, 16) && inList(mouseX, mouseY);
        int fill = !enabled ? 0x14FFFFFF : active ? (accent & 0x00FFFFFF) | 0x55000000 : hover ? 0x33FFFFFF : 0x1EFFFFFF;
        g.fill(x, y, x + w, y + 16, fill);
        g.renderOutline(x, y, w, 16, !enabled ? 0x22FFFFFF : active ? accent : 0x44FFFFFF);
        int textColor = !enabled ? FAINT : active ? TEXT : hover ? accent : MUTED;
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 4, textColor, false);
        if (enabled) hits.add(new Hit(x, y, w, 16, true, action));
        if (hover) hoverTooltip = List.of(tooltip);
    }

    private void button(GuiGraphics g, int x, int y, int w, Component label, int accent, boolean active, boolean enabled,
                        int mouseX, int mouseY, Runnable action) {
        int h = 16;
        boolean hover = enabled && inside(mouseX, mouseY, x, y, w, h);
        g.fillGradient(x, y, x + w, y + h, active ? 0xAA7A1F19 : hover ? 0x553B1311 : 0x33241010, active ? 0xAA4A1210 : 0x33120808);
        g.renderOutline(x, y, w, h, active || hover ? accent : GOLD_DIM);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 4, active || hover ? TEXT : MUTED, false);
        if (enabled) hits.add(new Hit(x, y, w, h, false, action));
    }

    private void drawScrollbar(GuiGraphics g, int x) {
        if (!needsScrollbar()) return;
        int trackH = listBottom - listTop;
        int thumbH = Math.max(14, trackH * trackH / contentHeight);
        int maxScroll = contentHeight - trackH;
        int thumbY = listTop + (int) ((trackH - thumbH) * (scroll / maxScroll));
        g.fill(x, listTop, x + 3, listBottom, 0x22FFFFFF);
        g.fill(x, thumbY, x + 3, thumbY + thumbH, GOLD_DIM);
    }

    private boolean needsScrollbar() {
        return contentHeight > listBottom - listTop;
    }

    private void clampScroll() {
        int max = Math.max(0, contentHeight - (listBottom - listTop));
        scroll = Mth.clamp(scroll, 0, max);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit hit = hits.get(i);
                if (!hit.contains(mouseX, mouseY)) continue;
                if (hit.clipped() && !inList(mouseX, mouseY)) continue;
                Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
                hit.action().run();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= scrollY * 16;
        clampScroll();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            selectTab(tab == CommandMenuData.TAB_SUBORDINATES ? CommandMenuData.TAB_COHORT : CommandMenuData.TAB_SUBORDINATES);
            return true;
        }
        if (LOTMCraft.openSubordinateMenuKey != null && LOTMCraft.openSubordinateMenuKey.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean inList(double mouseX, double mouseY) {
        int top = tab == CommandMenuData.TAB_COHORT ? py + 60 + 42 + 8 + 13 : listTop;
        return mouseY >= top && mouseY < listBottom && mouseX >= px && mouseX < px + pw;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void replaceRow(CommandMenuData.SubordinateRow old, CommandMenuData.SubordinateRow updated) {
        List<CommandMenuData.SubordinateRow> rows = new ArrayList<>(data.subordinates());
        int i = rows.indexOf(old);
        if (i >= 0) rows.set(i, updated);
        data = new CommandMenuData(rows, data.cohort());
    }

    private static CommandMenuData.SubordinateRow withFollow(CommandMenuData.SubordinateRow r, boolean follow) {
        return new CommandMenuData.SubordinateRow(r.id(), r.name(), r.typeId(), r.pathway(), r.sequence(), r.health(), r.maxHealth(),
                r.dimension(), r.pos(), r.loaded(), r.distance(), follow, r.shouldAttack());
    }

    private static CommandMenuData.SubordinateRow withAttack(CommandMenuData.SubordinateRow r, boolean attack) {
        return new CommandMenuData.SubordinateRow(r.id(), r.name(), r.typeId(), r.pathway(), r.sequence(), r.health(), r.maxHealth(),
                r.dimension(), r.pos(), r.loaded(), r.distance(), r.followMode(), attack);
    }

    private Component describe(CommandMenuData.SubordinateRow row) {
        if (row.beyonder()) return Component.literal(pathwayLine(row.pathway(), row.sequence()));
        EntityType<?> type = entityType(row.typeId());
        return type != null ? type.getDescription() : Component.literal(row.typeId());
    }

    private String location(CommandMenuData.SubordinateRow row) {
        if (row.distance() >= 0) return Component.translatable("gui.lotm.subordinates.distance", row.distance()).getString();
        String dim = dimensionName(row.dimension());
        String coords = row.pos().getX() + ", " + row.pos().getY() + ", " + row.pos().getZ();
        if (!row.loaded()) return Component.translatable("gui.lotm.subordinates.unloaded", dim, coords).getString();
        return Component.translatable("gui.lotm.subordinates.elsewhere", dim).getString();
    }

    private static String dimensionName(String id) {
        ResourceLocation loc = ResourceLocation.tryParse(id);
        if (loc == null) return id;
        String key = "dimension." + loc.getNamespace() + "." + loc.getPath();
        Component translated = Component.translatable(key);
        String s = translated.getString();
        if (!s.equals(key)) return s;
        String path = loc.getPath().replace('_', ' ');
        return Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    private static EntityType<?> entityType(String typeId) {
        ResourceLocation loc = ResourceLocation.tryParse(typeId);
        if (loc == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(loc)) return null;
        return BuiltInRegistries.ENTITY_TYPE.get(loc);
    }

    private static ItemStack spawnEgg(String typeId) {
        EntityType<?> type = entityType(typeId);
        if (type == null) return ItemStack.EMPTY;
        SpawnEggItem egg = SpawnEggItem.byId(type);
        return egg == null ? ItemStack.EMPTY : new ItemStack(egg);
    }

    private static String pathwayLine(String pathway, int sequence) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
        String seqName = info != null ? info.getSequenceName(sequence) : "";
        String seq = Component.translatable("gui.lotm.command.sequence", sequence).getString();
        return seqName.isEmpty() ? seq : seq + " · " + seqName;
    }

    private static int pathwayColor(String pathway) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
        return info == null ? GOLD : 0xFF000000 | info.color();
    }

    private static int lighten(int argb) {
        int r = (argb >> 16) & 0xFF, gr = (argb >> 8) & 0xFF, b = argb & 0xFF;
        r = r + (255 - r) / 3;
        gr = gr + (255 - gr) / 3;
        b = b + (255 - b) / 3;
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    private static int healthColor(float frac) {
        if (frac > 0.6f) return GREEN;
        if (frac > 0.3f) return 0xFFE0B04A;
        return RED;
    }

    private void drawFace(GuiGraphics g, UUID id, int x, int y, int size) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(id) : null;
        PlayerSkin skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
        PlayerFaceRenderer.draw(g, skin, x, y, size);
    }

    private void drawSmall(GuiGraphics g, String text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75f, 0.75f, 1f);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private static String crop(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private static void hLine(GuiGraphics g, int x1, int x2, int y, int color) {
        g.fill(Math.min(x1, x2), y, Math.max(x1, x2) + 1, y + 1, color);
    }

    private static void vLine(GuiGraphics g, int x, int y1, int y2, int color) {
        g.fill(x, Math.min(y1, y2), x + 1, Math.max(y1, y2) + 1, color);
    }

    private static void diamond(GuiGraphics g, int cx, int cy, int color) {
        g.fill(cx - 1, cy - 2, cx + 1, cy + 3, color);
        g.fill(cx - 2, cy - 1, cx + 2, cy + 2, color);
    }

    private static void dashedOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        for (int i = 0; i < w; i += 4) {
            g.fill(x + i, y, x + Math.min(i + 2, w), y + 1, color);
            g.fill(x + i, y + h - 1, x + Math.min(i + 2, w), y + h, color);
        }
        for (int i = 0; i < h; i += 4) {
            g.fill(x, y + i, x + 1, y + Math.min(i + 2, h), color);
            g.fill(x + w - 1, y + i, x + w, y + Math.min(i + 2, h), color);
        }
    }
}
