package de.jakob.lotm.gui.custom.flock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import de.jakob.lotm.attachments.GrazedSoulsComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazedSoul;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.FlockActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Optional;

public class FlockWheelScreen extends Screen {

    private static final int CENTER_RADIUS = 34;

    private float opened;
    private int hovered = -2;

    public FlockWheelScreen() {
        super(Component.translatable("gui.lotmcraft.flock.wheel"));
    }

    private GrazedSoulsComponent component() {
        Player player = Minecraft.getInstance().player;
        return player == null ? new GrazedSoulsComponent() : player.getData(ModAttachments.GRAZED_SOULS);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        FlockStyle.shroud(g, width, height, Math.min(1f, opened / 5f) * 0.85f);
    }

    private float radius(int count) {
        float base = count > 12 ? 104 : 86;
        float t = Math.min(1f, opened / 6f);
        return base * (1 - (1 - t) * (1 - t) * (1 - t));
    }

    private double angle(int index, int count) {
        return index / (double) count * Math.PI * 2 - Math.PI / 2;
    }

    private int nodeAt(double mouseX, double mouseY, List<GrazedSoul> souls) {
        double cx = width / 2.0, cy = height / 2.0;
        double dx = mouseX - cx, dy = mouseY - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < CENTER_RADIUS) return -1;
        if (souls.isEmpty() || dist > radius(souls.size()) + 30) return -2;
        double a = Math.atan2(dy, dx) + Math.PI / 2;
        if (a < 0) a += Math.PI * 2;
        return (int) Math.round(a / (Math.PI * 2) * souls.size()) % souls.size();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        opened += partialTick;
        super.render(g, mouseX, mouseY, partialTick);
        GrazedSoulsComponent component = component();
        List<GrazedSoul> souls = component.souls();
        int cx = width / 2, cy = height / 2;
        float time = (Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.tickCount) + partialTick;
        int now = nodeAt(mouseX, mouseY, souls);
        if (now != hovered && now >= -1) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SCULK_CLICKING, 1.8f, 0.3f));
        }
        hovered = now;

        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(time * 0.8f));
        float r = radius(Math.max(1, souls.size())) * 2 + 40;
        FlockStyle.tinted(g, FlockStyle.SIGIL, (int) (-r / 2), (int) (-r / 2), (int) r, (int) r, 128, 128, 0x6A1830, 0.35f);
        g.pose().popPose();

        float rad = radius(Math.max(1, souls.size()));
        for (int i = 0; i < souls.size(); i++) {
            GrazedSoul soul = souls.get(i);
            double a = angle(i, souls.size());
            int nx = cx + (int) (Math.cos(a) * rad);
            int ny = cy + (int) (Math.sin(a) * rad);
            boolean hover = i == hovered;
            boolean active = component.isLed(soul.id());
            int size = hover ? 34 : 26;
            float flicker = 0.7f + 0.3f * Mth.sin(time * 0.2f + i * 1.3f);
            if (active) {
                g.fill(nx - size / 2 - 3, ny + size / 2 - 1, nx + size / 2 + 3, ny + size / 2 + 1, FlockStyle.CRIMSON);
            }
            FlockStyle.tinted(g, FlockStyle.WISP, nx - size / 2, ny - size / 2, size, size, 32, 32,
                    GrazingHandler.pathwayColor(soul), hover ? 1f : flicker * (soul.isBound() ? 1f : 0.55f));
            if (hover) {
                String name = font.plainSubstrByWidth(soul.name(), 110);
                g.drawCenteredString(font, name, nx, ny + size / 2 + 4, FlockStyle.TEXT);
            }
        }

        g.fill(cx - CENTER_RADIUS + 4, cy - 1, cx + CENTER_RADIUS - 4, cy, 0x55A02040);
        if (hovered >= 0 && hovered < souls.size()) {
            GrazedSoul soul = souls.get(hovered);
            g.drawCenteredString(font, FlockStyle.pathwayLine(soul), cx, cy - 22, FlockStyle.DIM);
            int count = soul.powers().size();
            int start = cx - count * 11;
            for (int i = 0; i < count; i++) {
                FlockStyle.icon(g, soul.powers().get(i), start + i * 22 + 2, cy - 9, 18);
            }
            if (!soul.isBound()) g.drawCenteredString(font, Component.translatable("gui.lotmcraft.flock.unbound_short"), cx, cy + 12, FlockStyle.CRIMSON);
            else {
                FlockStyle.bar(g, cx - 28, cy + 14, 56, 2, soul.spirituality() / GrazingHandler.maxSpirituality(soul), 0xFF8A6AE0);
                FlockStyle.bar(g, cx - 28, cy + 19, 56, 2, soul.durability() / GrazedSoul.MAX_DURABILITY, 0xFFC0304A);
            }
        } else if (hovered == -1) {
            g.drawCenteredString(font, Component.translatable("gui.lotmcraft.flock.unlead"), cx, cy - 4, FlockStyle.CRIMSON);
        } else if (souls.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("gui.lotmcraft.flock.empty"), cx, cy - 4, FlockStyle.DIM);
        } else {
            List<GrazedSoul> led = component.ledSouls();
            if (led.isEmpty()) {
                g.drawCenteredString(font, Component.translatable("gui.lotmcraft.flock.none_led"), cx, cy - 4, FlockStyle.DIM);
            } else {
                for (int i = 0; i < led.size(); i++) {
                    g.drawCenteredString(font, font.plainSubstrByWidth(led.get(i).name(), 60), cx, cy - 4 * led.size() + i * 9, FlockStyle.VIOLET);
                }
            }
        }
        g.drawCenteredString(font, Component.translatable("gui.lotmcraft.flock.wheel_hint"), cx, height - 24, FlockStyle.DIM);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<GrazedSoul> souls = component().souls();
        int node = nodeAt(mouseX, mouseY, souls);
        if (node == -1) {
            PacketHandler.sendToServer(new FlockActionPayload(FlockActionPayload.ACTIVATE, Optional.empty(), List.of()));
            onClose();
            return true;
        }
        if (node >= 0 && node < souls.size()) {
            GrazedSoul soul = souls.get(node);
            if (button == 1 || !soul.isBound()) {
                Minecraft.getInstance().setScreen(new FlockScreen(soul.id(), !soul.isBound()));
                return true;
            }
            PacketHandler.sendToServer(new FlockActionPayload(FlockActionPayload.ACTIVATE, Optional.of(soul.id()), List.of()));
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
