package de.jakob.lotm.gui.custom.environment_controller;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.List;

public final class ControllerPanel {
    public static final int W = 256, H = 192;

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/paragon/" + name);
    }

    private static final ResourceLocation PLATE = tex("controller_plate.png");
    private static final ResourceLocation OVERLAY = tex("controller_overlay.png");

    private static final int[] TEETH = {16, 12, 16, 8, 12, 8, 12, 16};
    private static final int[] PARENT = {-1, 0, 1, 2, 3, 0, 5, 6};
    private static final float[] PHI_DEG = {0, 15, -18, 65, 75, 112, 30, 12};
    private static final float ROOT_X = 46, ROOT_Y = 62;
    private static final float GEAR_SPEED = 0.6f;

    private static final float[] GX = new float[TEETH.length];
    private static final float[] GY = new float[TEETH.length];
    private static final ResourceLocation[] GEAR_TEX = new ResourceLocation[TEETH.length];

    static {
        for (int i = 0; i < TEETH.length; i++) {
            if (PARENT[i] < 0) {
                GX[i] = ROOT_X;
                GY[i] = ROOT_Y;
            }
            else {
                int p = PARENT[i];
                float dist = pitchRadius(TEETH[p]) + pitchRadius(TEETH[i]);
                float phi = (float) Math.toRadians(PHI_DEG[i]);
                GX[i] = GX[p] + Mth.cos(phi) * dist;
                GY[i] = GY[p] + Mth.sin(phi) * dist;
            }
            GEAR_TEX[i] = tex("gear_" + TEETH[i] + (i % 2 == 0 ? "_copper.png" : "_brass.png"));
        }
    }

    private float shownHp = -1f;

    private static float pitchRadius(int teeth) {
        return 2.5f * teeth;
    }

    private static int texSize(int teeth) {
        return switch (teeth) {
            case 16 -> 184;
            case 12 -> 144;
            default -> 104;
        };
    }

    public void reset() {
        shownHp = -1f;
    }

    public void render(GuiGraphics g, Font font, int left, int top, float hp, float max, List<String> lines) {
        g.blit(PLATE, left, top, 0f, 0f, W, H, 256, 192);
        g.enableScissor(left + 10, top + 10, left + 246, top + 182);
        drawGears(g, left, top);
        g.disableScissor();
        g.blit(OVERLAY, left, top, 0f, 0f, W, H, 256, 256);
        drawHp(g, font, left, top, hp, max);
        drawInfo(g, font, left, top, lines);
    }

    private void drawGears(GuiGraphics g, int left, int top) {
        float t = (Util.getMillis() % 100_000_000L) / 1000f;
        float[] theta = new float[TEETH.length];
        for (int i = 0; i < TEETH.length; i++) {
            if (PARENT[i] < 0) theta[i] = t * GEAR_SPEED;
            else {
                int p = PARENT[i];
                float phi = (float) Math.toRadians(PHI_DEG[i]);
                theta[i] = phi + (float) Math.PI + (float) Math.PI / TEETH[i] - ((float) TEETH[p] / TEETH[i]) * (theta[p] - phi);
            }
            int size = texSize(TEETH[i]);
            PoseStack ps = g.pose();
            ps.pushPose();
            ps.translate(left + GX[i], top + GY[i], 0);
            ps.mulPose(Axis.ZP.rotation(theta[i]));
            ps.scale(0.5f, 0.5f, 1f);
            g.blit(GEAR_TEX[i], -size / 2, -size / 2, 0f, 0f, size, size, size, size);
            ps.popPose();
        }
    }

    private void drawHp(GuiGraphics g, Font font, int left, int top, float hp, float max) {
        max = Math.max(1f, max);
        if (shownHp < 0f) shownHp = hp;
        shownHp += (hp - shownHp) * 0.15f;
        float frac = Mth.clamp(shownHp / max, 0f, 1f);
        int x0 = left + 26, x1 = left + 230, y0 = top + 22, y1 = top + 36;
        int fx = x0 + (int) ((x1 - x0) * frac);
        if (fx > x0) {
            g.fillGradient(x0, y0, fx, y1, 0xFFFF7A55, 0xFFB41C1C);
            g.fill(x0, y0, fx, y0 + 3, 0x66FFFFFF);
            float t = Util.getMillis() / 1000f;
            int bx = x0 + (int) ((t * 40f) % (x1 - x0));
            if (bx + 5 < fx) g.fill(bx, y0, bx + 5, y1, 0x22FFFFFF);
        }
        String label = (int) Math.ceil(hp) + " / " + (int) Math.ceil(max);
        g.drawCenteredString(font, label, left + W / 2, top + 26, 0xFFFFFFFF);
    }

    private void drawInfo(GuiGraphics g, Font font, int left, int top, List<String> lines) {
        int count = Math.min(lines.size(), 6);
        float scale = count > 5 ? 1.25f : 1.5f;
        int spacing = count > 5 ? 16 : 19;
        int maxWidth = (int) (170 / scale) - 12;
        for (int i = 0; i < count; i++) {
            PoseStack ps = g.pose();
            ps.pushPose();
            ps.translate(left + 60, top + 73 + i * spacing, 0);
            ps.scale(scale, scale, 1f);
            g.drawString(font, Component.literal(">").withStyle(Style.EMPTY.withBold(true).withColor(0x55FF55)), 0, 0, 0xFFFFFFFF, true);
            String text = "§l" + font.plainSubstrByWidth(lines.get(i), maxWidth).replaceAll("§([0-9a-fA-F])", "§$1§l");
            g.drawString(font, text, 12, 0, 0xFFFFFFFF, true);
            ps.popPose();
        }
    }
}
