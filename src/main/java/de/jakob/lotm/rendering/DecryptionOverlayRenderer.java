package de.jakob.lotm.rendering;

import com.mojang.math.Axis;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorClientFlags;
import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.error.handler.TheftHandler;
import de.jakob.lotm.rendering.error.ErrorClientState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import de.jakob.lotm.util.LotmText;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class DecryptionOverlayRenderer {

    public static HashMap<UUID, LivingEntity> entitiesLookedAtByPlayerWithActiveDecryption = new HashMap<>();

    private static final ResourceLocation VIGNETTE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/decryption_overlay.png");

    private static final int ACCENT = 0xFF5CFF68;
    private static final int ACCENT_DIM = 0xFF2E8A3A;
    private static final int TEXT = 0xFFE4F5E6;
    private static final int TEXT_DIM = 0xFF8FB894;
    private static final int PANEL_TOP = 0xE00C1610;
    private static final int PANEL_BOTTOM = 0xE0060A07;
    private static final int HEALTH_LOW = 0xFFB0102A;
    private static final int HEALTH_HIGH = 0xFFE43FA3;
    private static final String CIPHER = "#%&@$*+=?<>/\\0123456789ABCDEF";

    private static final int SLOT = 18;

    private static int lastTargetId = -1;
    private static float revealStart = 0f;
    private static float trailHealth = -1f;

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "decryption_overlay"),
                DecryptionOverlayRenderer::renderOverlay);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        if (player == null) {
            removeShader(mc);
            return;
        }

    }

    private static void applyShader(Minecraft mc, String shaderName) {
        if (mc.gameRenderer.currentEffect() == null ||
                !mc.gameRenderer.currentEffect().getName().equals(shaderName)) {
            try {
                mc.gameRenderer.loadEffect(
                        ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "shaders/post/" + shaderName + ".json")
                );
            } catch (Exception ignored) {
            }
        }
    }

    private static void removeShader(Minecraft mc) {
        if (mc.gameRenderer.currentEffect() != null) {
            mc.gameRenderer.shutdownEffect();
        }
    }

    private static void renderOverlay(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        if (!entitiesLookedAtByPlayerWithActiveDecryption.containsKey(mc.player.getUUID())) {
            lastTargetId = -1;
            trailHealth = -1f;
            return;
        }

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        float time = HudTheme.time(mc, dt);

        if (ErrorClientFlags.controllerActive) {
            float scale = 0.7f;
            g.pose().pushPose();
            g.pose().translate(screenWidth / 2f * (1 - scale), 10 * (1 - scale), 0);
            g.pose().scale(scale, scale, 1);
            renderController(g, mc, screenWidth, time, dt);
            g.pose().popPose();
            return;
        }

        renderVignette(g, screenWidth, screenHeight, time);

        LivingEntity entity = entitiesLookedAtByPlayerWithActiveDecryption.get(mc.player.getUUID());
        if (entity == null) {
            lastTargetId = -1;
            trailHealth = -1f;
            return;
        }

        if (entity.getId() != lastTargetId) {
            lastTargetId = entity.getId();
            revealStart = time;
            trailHealth = entity.getHealth();
        }

        Font font = mc.font;
        boolean showDecryption = ErrorClientState.decryptionTarget == entity.getId()
                && mc.level.getGameTime() - ErrorClientState.decryptionReceived <= 20;
        List<String> lines = showDecryption ? ErrorClientState.decryptionLines : List.of();

        int width = Math.max(190, Math.min(280, screenWidth / 3));
        int x = screenWidth / 2 - width / 2;
        int y = 10;
        int height = 40 + (showDecryption ? 18 + lines.size() * 10 + 2 : 0);

        drawPanel(g, x, y, width, height, time);

        String name = entity.getName().getString();
        String shown = scramble(name, (time - revealStart) / (6f + name.length() * 0.8f), time);
        g.drawString(font, "◆", x + 7, y + 6, ACCENT, false);
        g.drawString(font, shown, x + 17, y + 6, TEXT, true);
        String dist = String.format("%.1fm", mc.player.distanceTo(entity));
        g.drawString(font, dist, x + width - 7 - font.width(dist), y + 6, TEXT_DIM, false);

        renderHealthBar(g, font, entity, x + 7, y + 19, width - 14, 13, dt);

        if (showDecryption) {
            int sy = y + 38;
            for (int dx = x + 6; dx < x + width - 6; dx += 4) {
                g.fill(dx, sy, dx + 2, sy + 1, HudTheme.withAlpha(ACCENT_DIM, 0.7f));
            }
            renderDecryptedInformation(g, font, lines, x + 7, sy + 5, width - 14, time);
        }

        renderScanline(g, x, y, width, height, time);
        renderStealableItems(g, font, entity, screenWidth / 2, y + height + 4, width);
    }

    private static final ResourceLocation STEAM_PLATE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/paragon/controller_plate.png");
    private static final ResourceLocation STEAM_GEAR = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/paragon/gear_12_brass.png");
    private static final int STEAM_BORDER = 12;
    private static final int BRASS = 0xFFD9A94F;
    private static final int BRASS_DARK = 0xFF7A5420;
    private static final int STEAM_TEXT = 0xFFF0DDB0;
    private static final int STEAM_DIM = 0xFFB89A66;
    private static final int STEAM_GREEN = 0xFF55FF55;

    private static void renderController(GuiGraphics g, Minecraft mc, int screenWidth, float time, DeltaTracker dt) {
        LivingEntity entity = entitiesLookedAtByPlayerWithActiveDecryption.get(mc.player.getUUID());
        if (entity == null) {
            lastTargetId = -1;
            trailHealth = -1f;
            return;
        }
        if (entity.getId() != lastTargetId) {
            lastTargetId = entity.getId();
            revealStart = time;
            trailHealth = entity.getHealth();
        }
        Font font = mc.font;
        boolean showDecryption = ErrorClientState.decryptionTarget == entity.getId()
                && mc.level.getGameTime() - ErrorClientState.decryptionReceived <= 20;
        List<String> lines = showDecryption ? ErrorClientState.decryptionLines : List.of();

        int width = Math.max(190, Math.min(280, screenWidth / 3));
        for (String line : lines) width = Math.max(width, font.width("§l" + line.replaceAll("§([0-9a-fA-F])", "§$1§l")) + 12 + 2 * (STEAM_BORDER + 4));
        width = Math.min(width, screenWidth - 20);
        int x = screenWidth / 2 - width / 2;
        int y = 10;
        int inner = STEAM_BORDER + 2;
        int height = inner * 2 + 32 + (showDecryption ? 22 + lines.size() * 11 : 0);

        drawSteamPlate(g, x, y, width, height);
        drawGear(g, x + inner + 5, y + inner + 4, time);

        String name = entity.getName().getString();
        String shown = scramble(name, (time - revealStart) / (6f + name.length() * 0.8f), time);
        g.drawString(font, shown, x + inner + 14, y + inner, STEAM_TEXT, true);
        String dist = String.format("%.1fm", mc.player.distanceTo(entity));
        g.drawString(font, dist, x + width - inner - font.width(dist), y + inner, STEAM_DIM, true);

        renderSteamHealth(g, font, entity, x + inner, y + inner + 13, width - inner * 2, 13, dt);

        if (showDecryption) {
            int sy = y + inner + 32;
            g.fill(x + inner - 2, sy, x + width - inner + 2, sy + 3, BRASS);
            g.fill(x + inner - 2, sy + 2, x + width - inner + 2, sy + 3, BRASS_DARK);
            for (int rx = x + inner + 4; rx < x + width - inner - 2; rx += 14) g.fill(rx, sy + 1, rx + 2, sy + 2, 0xFF3A2A12);
            renderSteamInformation(g, font, lines, x + inner, sy + 7, width - inner * 2, time);
        }

        renderStealableItems(g, font, entity, screenWidth / 2, y + height + 4, width);
    }

    private static void drawSteamPlate(GuiGraphics g, int x, int y, int w, int h) {
        int b = STEAM_BORDER;
        int tw = 256, th = 192;
        g.blit(STEAM_PLATE, x, y, 0, 0, b, b, tw, th);
        g.blit(STEAM_PLATE, x + w - b, y, tw - b, 0, b, b, tw, th);
        g.blit(STEAM_PLATE, x, y + h - b, 0, th - b, b, b, tw, th);
        g.blit(STEAM_PLATE, x + w - b, y + h - b, tw - b, th - b, b, b, tw, th);
        int edgeW = tw - 2 * b;
        int edgeH = th - 2 * b;
        for (int ex = x + b; ex < x + w - b; ex += edgeW) {
            int part = Math.min(edgeW, x + w - b - ex);
            g.blit(STEAM_PLATE, ex, y, b, 0, part, b, tw, th);
            g.blit(STEAM_PLATE, ex, y + h - b, b, th - b, part, b, tw, th);
        }
        for (int ey = y + b; ey < y + h - b; ey += edgeH) {
            int part = Math.min(edgeH, y + h - b - ey);
            g.blit(STEAM_PLATE, x, ey, 0, b, b, part, tw, th);
            g.blit(STEAM_PLATE, x + w - b, ey, tw - b, b, b, part, tw, th);
        }
        g.fill(x + b, y + b, x + w - b, y + h - b, 0xF0140D0A);
    }

    private static void drawGear(GuiGraphics g, int cx, int cy, float time) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotation(time * 0.03f));
        g.pose().scale(0.1f, 0.1f, 1f);
        g.blit(STEAM_GEAR, -72, -72, 0f, 0f, 144, 144, 144, 144);
        g.pose().popPose();
    }

    private static void renderSteamHealth(GuiGraphics g, Font font, LivingEntity entity, int x, int y, int w, int h, DeltaTracker dt) {
        float max = Math.max(1f, entity.getMaxHealth());
        float health = Math.max(0f, entity.getHealth());
        if (trailHealth < health) trailHealth = health;
        else trailHealth += (health - trailHealth) * HudTheme.smoothFactor(dt.getRealtimeDeltaTicks(), 0.92f);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, BRASS);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, BRASS_DARK);
        g.fill(x, y, x + w, y + h, 0xFF120A08);
        int trailW = Math.round(w * HudTheme.clamp01(trailHealth / max));
        int fillW = Math.round(w * HudTheme.clamp01(health / max));
        if (trailW > fillW) g.fill(x + fillW, y, x + trailW, y + h, 0xAAFFB89A);
        if (fillW > 0) {
            g.fillGradient(x, y, x + fillW, y + h, 0xFFFF7A55, 0xFFB41C1C);
            g.fill(x, y, x + fillW, y + 2, 0x66FFFFFF);
        }
        for (int i = 1; i < 10; i++) {
            int tx = x + w * i / 10;
            g.fill(tx, y + h - 3, tx + 1, y + h, 0x55000000);
        }
        String text = formatNumber(health) + " / " + formatNumber(max);
        g.drawCenteredString(font, text, x + w / 2, y + (h - font.lineHeight) / 2 + 1, 0xFFFFFFFF);
    }

    private static void renderSteamInformation(GuiGraphics g, Font font, List<String> lines, int x, int y, int w, float time) {
        int level = ErrorClientState.decryptionLevel;
        float fraction = level >= 5 ? 1f : ErrorClientState.decryptionFraction;
        g.drawString(font, "DECIPHER", x, y, STEAM_DIM, true);
        String count = level + "/5";
        int countX = x + w - font.width(count);
        g.drawString(font, count, countX, y, level >= 5 ? STEAM_GREEN : STEAM_TEXT, true);
        int pipsX = x + font.width("DECIPHER") + 6;
        int pipsW = countX - 6 - pipsX;
        int gap = 2;
        int pipW = (pipsW - gap * 4) / 5;
        float glow = HudTheme.pulse(time, 0.2f);
        for (int i = 0; i < 5; i++) {
            int px = pipsX + i * (pipW + gap);
            int py = y + 2;
            g.fill(px - 1, py - 1, px + pipW + 1, py + 5, BRASS_DARK);
            g.fill(px, py, px + pipW, py + 4, 0xFF1A120A);
            if (i < level) g.fill(px, py, px + pipW, py + 4, BRASS);
            else if (i == level) g.fill(px, py, px + Math.round(pipW * HudTheme.clamp01(fraction)), py + 4, HudTheme.withAlpha(BRASS, 0.5f + 0.4f * glow));
        }
        int lineY = y + 14;
        for (String line : lines) {
            g.drawString(font, "§l>", x + 1, lineY, STEAM_GREEN, true);
            g.drawString(font, "§l" + line.replaceAll("§([0-9a-fA-F])", "§$1§l"), x + 12, lineY, 0xFFFFFFFF, true);
            lineY += 11;
        }
    }

    private static void renderVignette(GuiGraphics g, int screenWidth, int screenHeight, float time) {
        float a = 0.7f + 0.3f * HudTheme.pulse(time, 0.06f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(0.85f, 1f, 0.88f, a);
        g.blit(VIGNETTE, 0, 0, screenWidth, screenHeight, 0, 0, 128, 96, 128, 96);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    private static void drawPanel(GuiGraphics g, int x, int y, int w, int h, float time) {
        HudWidgets.drawGradientV(g, x, y, w, h, PANEL_TOP, PANEL_BOTTOM);

        int rim = HudTheme.withAlpha(ACCENT, 0.25f);
        g.fill(x, y, x + w, y + 1, rim);
        g.fill(x, y + h - 1, x + w, y + h, rim);
        g.fill(x, y + 1, x + 1, y + h - 1, rim);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, rim);

        int len = 7;
        int o = Math.round(HudTheme.pulse(time, 0.12f));
        int c = ACCENT;
        corner(g, x - o, y - o, len, 1, 1, c);
        corner(g, x + w + o, y - o, len, -1, 1, c);
        corner(g, x - o, y + h + o, len, 1, -1, c);
        corner(g, x + w + o, y + h + o, len, -1, -1, c);
    }

    private static void corner(GuiGraphics g, int x, int y, int len, int dx, int dy, int color) {
        int x0 = dx > 0 ? x : x - len;
        int y0 = dy > 0 ? y : y - 2;
        g.fill(x0, y0, x0 + len, y0 + 2, color);
        int vx = dx > 0 ? x : x - 2;
        int vy = dy > 0 ? y : y - len;
        g.fill(vx, vy, vx + 2, vy + len, color);
    }

    private static void renderScanline(GuiGraphics g, int x, int y, int w, int h, float time) {
        float t = HudTheme.frac(time * 0.015f);
        int sy = y + 1 + (int) (t * (h - 2));
        float fade = (float) Math.sin(t * Math.PI);
        g.fill(x + 1, sy, x + w - 1, sy + 1, HudTheme.withAlpha(ACCENT, 0.18f * fade));
        if (sy - 1 > y) g.fill(x + 1, sy - 1, x + w - 1, sy, HudTheme.withAlpha(ACCENT, 0.07f * fade));
    }

    private static String scramble(String text, float progress, float time) {
        if (progress >= 1f) return text;
        int revealed = (int) (Math.max(0f, progress) * text.length());
        StringBuilder sb = new StringBuilder(text.length());
        long tick = (long) (time / 2f);
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (i < revealed || ch == ' ') {
                sb.append(ch);
            } else {
                long h = (tick * 31 + i) * 0x9E3779B97F4A7C15L;
                sb.append(CIPHER.charAt((int) ((h >>> 33) % CIPHER.length())));
            }
        }
        return sb.toString();
    }

    private static void renderHealthBar(GuiGraphics g, Font font, LivingEntity entity, int x, int y, int w, int h,
                                        DeltaTracker dt) {
        float max = Math.max(1f, entity.getMaxHealth());
        float health = Math.max(0f, entity.getHealth());
        if (trailHealth < health) {
            trailHealth = health;
        } else {
            trailHealth += (health - trailHealth) * HudTheme.smoothFactor(dt.getRealtimeDeltaTicks(), 0.92f);
        }

        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, HudTheme.withAlpha(ACCENT_DIM, 0.6f));
        g.fill(x, y, x + w, y + h, 0xCC050806);

        int trailW = Math.round(w * HudTheme.clamp01(trailHealth / max));
        int fillW = Math.round(w * HudTheme.clamp01(health / max));
        if (trailW > fillW) {
            g.fill(x + fillW, y, x + trailW, y + h, 0xAAFFB8C8);
        }
        if (fillW > 0) {
            HudWidgets.drawGradientH(g, x, y, fillW, h, HEALTH_LOW, HEALTH_HIGH);
            g.fill(x, y, x + fillW, y + 1, 0x55FFFFFF);
            g.fill(x, y + h - 2, x + fillW, y + h, 0x33000000);
        }

        for (int i = 1; i < 10; i++) {
            int tx = x + w * i / 10;
            g.fill(tx, y + h - 3, tx + 1, y + h, 0x44000000);
        }

        String text = "❤ " + formatNumber(health) + " / " + formatNumber(max);
        g.drawString(font, text, x + 4, y + (h - font.lineHeight) / 2 + 1, 0xFFFFFFFF, true);
        String pct = Math.round(100f * health / max) + "%";
        g.drawString(font, pct, x + w - 4 - font.width(pct), y + (h - font.lineHeight) / 2 + 1, 0xDDFFFFFF, true);
    }

    private static void renderDecryptedInformation(GuiGraphics g, Font font, List<String> lines,
                                                   int x, int y, int w, float time) {
        int level = ErrorClientState.decryptionLevel;
        float fraction = level >= 5 ? 1f : ErrorClientState.decryptionFraction;

        g.drawString(font, LotmText.t("lotmcraft.text.decryption", "DECRYPTION"), x, y, TEXT_DIM, false);
        String count = level + "/5";
        int countX = x + w - font.width(count);
        g.drawString(font, count, countX, y, level >= 5 ? ACCENT : TEXT, false);

        int pipsX = x + font.width(LotmText.t("lotmcraft.text.decryption", "DECRYPTION")) + 6;
        int pipsW = countX - 6 - pipsX;
        int gap = 2;
        int pipW = (pipsW - gap * 4) / 5;
        float glow = HudTheme.pulse(time, 0.2f);
        for (int i = 0; i < 5; i++) {
            int px = pipsX + i * (pipW + gap);
            int py = y + 2;
            g.fill(px, py, px + pipW, py + 4, 0xFF13261A);
            if (i < level) {
                g.fill(px, py, px + pipW, py + 4, ACCENT);
                g.fill(px, py, px + pipW, py + 1, 0x88FFFFFF);
            } else if (i == level) {
                int fw = Math.round(pipW * HudTheme.clamp01(fraction));
                g.fill(px, py, px + fw, py + 4, HudTheme.withAlpha(ACCENT, 0.5f + 0.4f * glow));
                g.fill(px, py, px + pipW, py + 1, HudTheme.withAlpha(ACCENT, 0.3f));
            }
        }

        int lineY = y + 13;
        for (String line : lines) {
            g.drawString(font, "›", x + 1, lineY, ACCENT, false);
            g.drawString(font, line, x + 9, lineY, TEXT, false);
            lineY += 10;
        }
    }

    private static void renderStealableItems(GuiGraphics g, Font font, LivingEntity entity, int centerX, int y, int maxWidth) {
        List<Item> stealableItems = TheftHandler.getStealableItemsForEntity(entity);
        if (stealableItems.isEmpty()) {
            return;
        }

        String label = LotmText.t("lotmcraft.text.stealable", "STEALABLE");
        g.drawString(font, label, centerX - font.width(label) / 2, y, TEXT_DIM, true);
        y += 11;

        int perRow = Math.max(1, Math.min(stealableItems.size(), maxWidth / (SLOT + 2)));
        for (int i = 0; i < stealableItems.size(); i++) {
            int row = i / perRow;
            int col = i % perRow;
            int inRow = Math.min(perRow, stealableItems.size() - row * perRow);
            int rowW = inRow * (SLOT + 2) - 2;
            int sx = centerX - rowW / 2 + col * (SLOT + 2);
            int sy = y + row * (SLOT + 2);

            g.fill(sx, sy, sx + SLOT, sy + SLOT, HudTheme.withAlpha(ACCENT, 0.45f));
            g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xDD08100B);
            g.renderItem(new ItemStack(stealableItems.get(i)), sx + 1, sy + 1);
        }
    }

    private static String formatNumber(float v) {
        return v == Math.rint(v) ? String.valueOf((int) v) : String.format("%.1f", v);
    }

    public static void clearCache() {
        entitiesLookedAtByPlayerWithActiveDecryption.clear();
    }
}
