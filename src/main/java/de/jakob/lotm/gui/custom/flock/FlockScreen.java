package de.jakob.lotm.gui.custom.flock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import de.jakob.lotm.attachments.GrazedSoulsComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazedSoul;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.FlockActionPayload;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class FlockScreen extends Screen {

    private static final int W = 320;
    private static final int H = 210;
    private static final int CARD_W = 144;
    private static final int CARD_H = 26;
    private static final int VISIBLE_CARDS = 6;
    private static final int GRID_COLS = 6;
    private static final int GRID_CELL = 22;
    private static final int GRID_ROWS = 4;

    @Nullable
    private UUID selected;
    private boolean binding;
    private final List<String> chosen = new ArrayList<>();
    private int listScroll;
    private int gridScroll;
    private boolean confirmDismiss;
    private float opened;
    @Nullable
    private UUID eligibleFor;
    private List<String> eligibleCache = List.of();

    public FlockScreen(@Nullable UUID focus, boolean bind) {
        super(Component.translatable("gui.lotmcraft.flock.title"));
        this.selected = focus;
        this.binding = bind;
    }

    private GrazedSoulsComponent component() {
        Player player = Minecraft.getInstance().player;
        return player == null ? new GrazedSoulsComponent() : player.getData(ModAttachments.GRAZED_SOULS);
    }

    @Nullable
    private GrazedSoul selectedSoul() {
        GrazedSoulsComponent component = component();
        if (selected != null && component.get(selected) != null) return component.get(selected);
        if (component.size() == 0) return null;
        GrazedSoul fallback = component.active() != null ? component.active() : component.souls().get(0);
        selected = fallback.id();
        return fallback;
    }

    private int shepherdSequence() {
        Player player = Minecraft.getInstance().player;
        return player == null ? 9 : ClientBeyonderCache.getSequence(player.getUUID());
    }

    private static String limitText(int limit) {
        return limit == Integer.MAX_VALUE ? "∞" : Integer.toString(limit);
    }

    private int capacity() {
        Player player = Minecraft.getInstance().player;
        if (player == null || !"hanged_man".equals(ClientBeyonderCache.getPathway(player.getUUID()))) return 0;
        return GrazingHandler.capacity(ClientBeyonderCache.getSequence(player.getUUID()), ClientBeyonderCache.getDigestionProgress(player.getUUID()));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        FlockStyle.shroud(g, width, height, Math.min(1f, opened / 6f));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        opened += partialTick;
        super.render(g, mouseX, mouseY, partialTick);
        int x = (width - W) / 2;
        int y = (height - H) / 2;
        float time = (Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.tickCount) + partialTick;

        RenderSystem.enableBlend();
        g.blit(FlockStyle.PANEL, x, y, W, H, 0, 0, W, H, W, H);
        g.pose().pushPose();
        g.pose().translate(x + W - 70, y + H - 70, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(time * 0.6f));
        g.pose().translate(-56, -56, 0);
        FlockStyle.tinted(g, FlockStyle.SIGIL, 0, 0, 112, 112, 128, 128, 0x5A1A30, 0.25f);
        g.pose().popPose();

        g.drawString(font, title, x + 12, y + 10, FlockStyle.VIOLET, true);
        GrazedSoulsComponent component = component();
        Component count = Component.translatable("gui.lotmcraft.flock.capacity", component.size(), limitText(capacity()));
        g.drawString(font, count, x + W - 12 - font.width(count), y + 10, FlockStyle.DIM, true);
        g.fill(x + 10, y + 22, x + W - 10, y + 23, 0x88A02040);

        renderList(g, x + 10, y + 28, mouseX, mouseY, time);
        GrazedSoul soul = selectedSoul();
        if (soul == null) {
            g.drawCenteredString(font, Component.translatable("gui.lotmcraft.flock.empty"), x + 236, y + 100, FlockStyle.DIM);
            return;
        }
        if (binding && !soul.isBound()) {
            renderBinding(g, soul, x + 164, y + 28, mouseX, mouseY);
        } else {
            binding = false;
            renderDetails(g, soul, x + 164, y + 28, mouseX, mouseY, time);
        }
    }

    private void renderList(GuiGraphics g, int x, int y, int mouseX, int mouseY, float time) {
        GrazedSoulsComponent component = component();
        List<GrazedSoul> souls = component.souls();
        listScroll = Mth.clamp(listScroll, 0, Math.max(0, souls.size() - VISIBLE_CARDS));
        for (int i = 0; i < VISIBLE_CARDS && i + listScroll < souls.size(); i++) {
            GrazedSoul soul = souls.get(i + listScroll);
            int cy = y + i * (CARD_H + 3);
            boolean hover = FlockStyle.inside(mouseX, mouseY, x, cy, CARD_W, CARD_H);
            boolean isSelected = soul.id().equals(selected);
            int row = isSelected ? 2 : hover ? 1 : 0;
            RenderSystem.enableBlend();
            g.blit(FlockStyle.CARD, x, cy, CARD_W, CARD_H, 0, row * CARD_H, CARD_W, CARD_H, CARD_W, CARD_H * 3);
            float flicker = 0.75f + 0.25f * Mth.sin(time * 0.15f + i * 1.7f);
            FlockStyle.tinted(g, FlockStyle.WISP, x + 3, cy + 2, 22, 22, 32, 32, GrazingHandler.pathwayColor(soul), flicker);
            String name = font.plainSubstrByWidth(soul.name(), CARD_W - 50);
            g.drawString(font, name, x + 28, cy + 4, FlockStyle.TEXT, false);
            g.drawString(font, FlockStyle.pathwayLine(soul), x + 28, cy + 14, FlockStyle.DIM, false);
            FlockStyle.bar(g, x + 28, cy + 23, CARD_W - 34, 1, soul.durability() / GrazedSoul.MAX_DURABILITY, 0xFFB8304A);
            if (component.isLed(soul.id())) {
                RenderSystem.enableBlend();
                g.blit(FlockStyle.CROOK, x + CARD_W - 16, cy + 5, 12, 12, 0, 0, 16, 16, 16, 16);
            }
            if (!soul.isBound()) {
                g.drawString(font, "!", x + CARD_W - 22, cy + 7, FlockStyle.CRIMSON, true);
            }
        }
        if (souls.size() > VISIBLE_CARDS) {
            int trackH = VISIBLE_CARDS * (CARD_H + 3) - 3;
            int thumbH = Math.max(12, trackH * VISIBLE_CARDS / souls.size());
            int thumbY = y + (trackH - thumbH) * listScroll / Math.max(1, souls.size() - VISIBLE_CARDS);
            g.fill(x + CARD_W + 2, y, x + CARD_W + 4, y + trackH, 0x44200810);
            g.fill(x + CARD_W + 2, thumbY, x + CARD_W + 4, thumbY + thumbH, 0xFFA02040);
        }
    }

    private void renderDetails(GuiGraphics g, GrazedSoul soul, int x, int y, int mouseX, int mouseY, float time) {
        int color = 0xFF000000 | GrazingHandler.pathwayColor(soul);
        float pulse = 0.7f + 0.3f * Mth.sin(time * 0.12f);
        FlockStyle.tinted(g, FlockStyle.WISP, x, y, 34, 34, 32, 32, GrazingHandler.pathwayColor(soul), pulse);
        g.drawString(font, font.plainSubstrByWidth(soul.name(), 104), x + 38, y + 4, color, true);
        g.drawString(font, FlockStyle.pathwayLine(soul), x + 38, y + 15, FlockStyle.DIM, false);
        Component potency = Component.translatable(soul.isDepraved() ? "gui.lotmcraft.flock.depraved" : "gui.lotmcraft.flock.forced",
                Math.round(soul.potency() * 100));
        g.drawString(font, potency, x + 38, y + 25, soul.isDepraved() ? FlockStyle.VIOLET : FlockStyle.CRIMSON, false);

        g.drawString(font, Component.translatable("gui.lotmcraft.flock.spirituality"), x, y + 42, FlockStyle.DIM, false);
        FlockStyle.bar(g, x + 64, y + 44, 78, 4, soul.spirituality() / GrazingHandler.maxSpirituality(soul), 0xFF8A6AE0);
        g.drawString(font, Component.translatable("gui.lotmcraft.flock.endurance"), x, y + 54, FlockStyle.DIM, false);
        FlockStyle.bar(g, x + 64, y + 56, 78, 4, soul.durability() / GrazedSoul.MAX_DURABILITY, 0xFFC0304A);

        g.drawString(font, Component.translatable("gui.lotmcraft.flock.powers"), x, y + 70, FlockStyle.TEXT, false);
        String hovered = null;
        if (!soul.isBound()) {
            g.drawWordWrap(font, Component.translatable("gui.lotmcraft.flock.unbound"), x, y + 82, 142, FlockStyle.DIM);
        } else if (soul.powers().isEmpty()) {
            g.drawString(font, Component.translatable("gui.lotmcraft.flock.no_powers"), x, y + 82, FlockStyle.DIM, false);
        } else {
            for (int i = 0; i < soul.powers().size(); i++) {
                String power = soul.powers().get(i);
                int px = x + (i % 6) * 24;
                int py = y + 82 + (i / 6) * 24;
                g.fill(px - 1, py - 1, px + 21, py + 21, 0xFF3A1020);
                FlockStyle.icon(g, power, px, py, 20);
                if (FlockStyle.inside(mouseX, mouseY, px, py, 20, 20)) hovered = power;
            }
        }

        boolean active = component().isLed(soul.id());
        int by = y + H - 28 - 26;
        FlockStyle.button(g, font, x, by, 68, 16, Component.translatable(active ? "gui.lotmcraft.flock.unlead" : "gui.lotmcraft.flock.lead"), mouseX, mouseY, true);
        if (!soul.isBound()) {
            FlockStyle.button(g, font, x + 74, by, 68, 16, Component.translatable("gui.lotmcraft.flock.bind"), mouseX, mouseY, true);
        } else {
            FlockStyle.button(g, font, x + 74, by, 68, 16, Component.translatable(confirmDismiss ? "gui.lotmcraft.flock.confirm" : "gui.lotmcraft.flock.let_go"), mouseX, mouseY, true);
        }
        if (hovered != null) tooltip(g, hovered, mouseX, mouseY);
    }

    private List<String> eligible(GrazedSoul soul) {
        if (!soul.id().equals(eligibleFor)) {
            eligibleFor = soul.id();
            eligibleCache = GrazingHandler.eligiblePowers(soul);
        }
        return eligibleCache;
    }

    private void renderBinding(GuiGraphics g, GrazedSoul soul, int x, int y, int mouseX, int mouseY) {
        int limit = GrazingHandler.powersPerSoul(shepherdSequence());
        g.drawString(font, Component.translatable("gui.lotmcraft.flock.bind_title", soul.name()), x, y + 2, FlockStyle.VIOLET, true);
        g.drawString(font, Component.translatable("gui.lotmcraft.flock.bind_count", chosen.size(), limitText(limit)), x, y + 14,
                chosen.size() >= limit ? FlockStyle.CRIMSON : FlockStyle.DIM, false);
        List<String> powers = eligible(soul);
        int rows = (powers.size() + GRID_COLS - 1) / GRID_COLS;
        gridScroll = Mth.clamp(gridScroll, 0, Math.max(0, rows - GRID_ROWS));
        String hovered = null;
        int gy = y + 28;
        for (int i = gridScroll * GRID_COLS; i < powers.size() && i < (gridScroll + GRID_ROWS) * GRID_COLS; i++) {
            String power = powers.get(i);
            int local = i - gridScroll * GRID_COLS;
            int px = x + (local % GRID_COLS) * (GRID_CELL + 2);
            int py = gy + (local / GRID_COLS) * (GRID_CELL + 2);
            boolean picked = chosen.contains(power);
            boolean hover = FlockStyle.inside(mouseX, mouseY, px, py, GRID_CELL, GRID_CELL);
            g.fill(px, py, px + GRID_CELL, py + GRID_CELL, picked ? FlockStyle.CRIMSON : hover ? 0xFF6A2A48 : 0xFF2A1022);
            g.fill(px + 1, py + 1, px + GRID_CELL - 1, py + GRID_CELL - 1, picked ? 0xFF4A0818 : 0xFF140810);
            FlockStyle.icon(g, power, px + 2, py + 2, GRID_CELL - 4);
            if (FlockStyle.isPassive(power)) g.fill(px + GRID_CELL - 5, py + 2, px + GRID_CELL - 2, py + 5, FlockStyle.VIOLET);
            if (hover) hovered = power;
        }
        if (rows > GRID_ROWS) {
            g.drawString(font, (gridScroll + 1) + "/" + (rows - GRID_ROWS + 1), x + 120, y + 14, FlockStyle.DIM, false);
        }
        int by = y + H - 28 - 26;
        FlockStyle.button(g, font, x, by, 68, 16, Component.translatable("gui.lotmcraft.flock.bind_confirm"), mouseX, mouseY, !chosen.isEmpty() || powers.isEmpty());
        FlockStyle.button(g, font, x + 74, by, 68, 16, Component.translatable("gui.lotmcraft.flock.back"), mouseX, mouseY, true);
        if (hovered != null) tooltip(g, hovered, mouseX, mouseY);
    }

    private void tooltip(GuiGraphics g, String power, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        lines.add(FlockStyle.name(power).copy().withColor(FlockStyle.VIOLET));
        if (FlockStyle.isPassive(power)) lines.add(Component.translatable("gui.lotmcraft.flock.passive").withColor(FlockStyle.DIM));
        Component description = FlockStyle.description(power);
        if (description != null) lines.add(description);
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        lines.forEach(line -> wrapped.addAll(font.split(line, 200)));
        g.renderTooltip(font, wrapped, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (width - W) / 2;
        int y = (height - H) / 2;
        GrazedSoulsComponent component = component();
        List<GrazedSoul> souls = component.souls();
        for (int i = 0; i < VISIBLE_CARDS && i + listScroll < souls.size(); i++) {
            if (FlockStyle.inside(mouseX, mouseY, x + 10, y + 28 + i * (CARD_H + 3), CARD_W, CARD_H)) {
                GrazedSoul soul = souls.get(i + listScroll);
                if (!soul.id().equals(selected)) {
                    selected = soul.id();
                    binding = false;
                    confirmDismiss = false;
                    chosen.clear();
                    click();
                }
                return true;
            }
        }
        GrazedSoul soul = selectedSoul();
        if (soul == null) return super.mouseClicked(mouseX, mouseY, button);
        int rx = x + 164;
        int by = y + 28 + H - 28 - 26;
        if (binding && !soul.isBound()) {
            List<String> powers = eligible(soul);
            int limit = GrazingHandler.powersPerSoul(shepherdSequence());
            for (int i = gridScroll * GRID_COLS; i < powers.size() && i < (gridScroll + GRID_ROWS) * GRID_COLS; i++) {
                int local = i - gridScroll * GRID_COLS;
                int px = rx + (local % GRID_COLS) * (GRID_CELL + 2);
                int py = y + 56 + (local / GRID_COLS) * (GRID_CELL + 2);
                if (FlockStyle.inside(mouseX, mouseY, px, py, GRID_CELL, GRID_CELL)) {
                    String power = powers.get(i);
                    if (chosen.contains(power)) chosen.remove(power);
                    else if (chosen.size() < limit) chosen.add(power);
                    click();
                    return true;
                }
            }
            if (FlockStyle.inside(mouseX, mouseY, rx, by, 68, 16) && (!chosen.isEmpty() || powers.isEmpty())) {
                PacketHandler.sendToServer(new FlockActionPayload(FlockActionPayload.BIND, Optional.of(soul.id()), List.copyOf(chosen)));
                chosen.clear();
                binding = false;
                click();
                return true;
            }
            if (FlockStyle.inside(mouseX, mouseY, rx + 74, by, 68, 16)) {
                binding = false;
                chosen.clear();
                click();
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (FlockStyle.inside(mouseX, mouseY, rx, by, 68, 16)) {
            boolean active = component.isLed(soul.id());
            PacketHandler.sendToServer(new FlockActionPayload(FlockActionPayload.ACTIVATE,
                    active && component.ledCount() <= 1 ? Optional.empty() : Optional.of(soul.id()), List.of()));
            click();
            return true;
        }
        if (FlockStyle.inside(mouseX, mouseY, rx + 74, by, 68, 16)) {
            if (!soul.isBound()) {
                binding = true;
                chosen.clear();
                gridScroll = 0;
            } else if (confirmDismiss) {
                PacketHandler.sendToServer(new FlockActionPayload(FlockActionPayload.DISMISS, Optional.of(soul.id()), List.of()));
                confirmDismiss = false;
                selected = null;
            } else {
                confirmDismiss = true;
            }
            click();
            return true;
        }
        confirmDismiss = false;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int x = (width - W) / 2;
        if (mouseX < x + 160) {
            listScroll -= (int) Math.signum(scrollY);
        } else {
            gridScroll -= (int) Math.signum(scrollY);
        }
        return true;
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SCULK_CLICKING, 1.4f, 0.5f));
    }
}
