package de.jakob.lotm.rendering.paragon;

import de.jakob.lotm.LOTMCraft;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

import static de.jakob.lotm.rendering.paragon.HoloShapes.TAU;

/**
 * Draws the hologram of an item and the magnifier that "scans" it for 4 seconds.
 * The hologram is attached to the screen: it is drawn in camera space, so it does not move when the head turns.
 * Local axes: X - right, Y - up, Z - toward the player (out of the screen).
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class HologramRenderer {

    // Position on the screen: center, distance from the camera and overall size
    private static final float SCREEN_X = 0.0f;
    private static final float SCREEN_Y = 0.05f;
    private static final float DISTANCE = 2.1f;
    private static final float SIZE = 0.9f;
    private static final float TILT_DEG = 18f; // tilt so that the emitter ring is visible from above

    private static final float DURATION_S = HologramManager.DURATION_TICKS / 20f; // 4.0
    private static final float INTRO_S = 0.45f;     // hologram fade-in
    private static final float SCAN_START = 0.45f;  // the magnifier starts moving
    private static final float SCAN_END = 3.55f;    // the magnifier finishes

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        // The very last stage: over the world, weather and clouds
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        HologramManager.Hologram h = HologramManager.get();
        if (h == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float age = Math.max(0f, (mc.level.getGameTime() - h.startTick()) + partial);
        if (age >= HologramManager.DURATION_TICKS) {
            HologramManager.clear();
            return;
        }
        if (mc.options.hideGui) { // F1
            return;
        }

        // Draw in camera space: identity view matrix + clean PoseStack
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        RenderSystem.applyModelViewMatrix();
        try {
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX); // over walls
            FogRenderer.setupNoFog();
            if (h.block3d()) {
                Lighting.setupFor3DItems();
            } else {
                Lighting.setupForFlatItems();
            }
            render(mc, h, age, new PoseStack(), mc.renderBuffers().bufferSource());
        } finally {
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static void render(Minecraft mc, HologramManager.Hologram h, float age,
                               PoseStack pose, MultiBufferSource.BufferSource buffers) {
        float s = age / 20f;
        float intro = ease(Mth.clamp(s / INTRO_S, 0f, 1f));
        float outro = ease(Mth.clamp((DURATION_S - s) / INTRO_S, 0f, 1f));
        float fade = Math.min(intro, outro);
        float flicker = 0.88f + 0.12f * Mth.sin(age * 2.3f);
        float alpha = fade * flicker;

        pose.pushPose();
        pose.translate(SCREEN_X, SCREEN_Y, -DISTANCE); // the camera looks along -Z
        pose.scale(SIZE, SIZE, SIZE);
        pose.mulPose(Axis.XP.rotationDegrees(TILT_DEG));
        pose.translate(0, 0.04f * Mth.sin(s * 3f), 0);

        // 1. the item itself - translucent blue, slowly rotating
        pose.pushPose();
        float sc = h.scale() * (0.5f + 0.5f * fade);
        pose.scale(sc, sc, sc);
        pose.mulPose(Axis.YP.rotationDegrees(s * 70f));
        TintedBufferSource tinted = new TintedBufferSource(buffers, 110, 225, 255, (int) (175 * alpha));
        mc.getItemRenderer().renderStatic(h.stack(), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, pose, tinted, mc.level, 0);
        pose.popPose();
        buffers.endBatch();

        // 2. glowing elements: projector, beam, magnifier
        VertexConsumer vc = buffers.getBuffer(HoloRenderTypes.HOLO_QUADS);
        Matrix4f m = pose.last().pose();
        drawProjector(vc, m, s, alpha);

        float[] lp = lensPosition(s);
        float lensAlpha = Mth.clamp(s / 0.25f, 0f, 1f) * Mth.clamp((DURATION_S - s) / 0.25f, 0f, 1f);
        if (s >= SCAN_START && s <= SCAN_END) {
            drawScanSpot(vc, m, lp[0], lp[1], s, alpha);
        }

        pose.pushPose();
        pose.translate(lp[0], lp[1], 0.5f);
        pose.mulPose(Axis.ZP.rotationDegrees(33f + 6f * Mth.sin(s * 5f)));
        pose.mulPose(Axis.YP.rotationDegrees(lp[0] * 18f));
        HoloShapes.lens(vc, pose.last().pose(), lensAlpha);
        pose.popPose();

        buffers.endBatch(HoloRenderTypes.HOLO_QUADS);
        pose.popPose();
    }

    /** The emitter ring under the item and a faint light beam upward. */
    private static void drawProjector(VertexConsumer vc, Matrix4f m, float s, float alpha) {
        float y = -0.66f;
        float pulse = 0.5f + 0.5f * Mth.sin(s * 6f);
        HoloShapes.beam(vc, m, 90, 210, 255, y, 0.62f, 0.44f, 0.52f, (int) (70 * alpha), 0, 28);
        HoloShapes.ringXZ(vc, m, 110, 225, 255, 0, y, 0, 0.0f, 0.44f, 0, TAU, (int) ((26 + 14 * pulse) * alpha), 28);
        HoloShapes.ringXZ(vc, m, 170, 240, 255, 0, y, 0, 0.42f, 0.46f, 0, TAU, (int) (210 * alpha), 40);
        float spin = s * 2.2f;
        for (int k = 0; k < 6; k++) {
            float a0 = spin + k * TAU / 6f;
            HoloShapes.ringXZ(vc, m, 220, 252, 255, 0, y + 0.004f, 0, 0.50f, 0.54f, a0, a0 + 0.38f,
                    (int) (200 * alpha), 6);
        }
    }

    /** A highlighted spot and a scan line on the hologram under the magnifier. */
    private static void drawScanSpot(VertexConsumer vc, Matrix4f m, float lx, float ly, float s, float alpha) {
        HoloShapes.ringXY(vc, m, 120, 225, 255, lx, ly, 0.02f, 0, 0.21f, 0, TAU, (int) (26 * alpha), 24);
        float spin = s * 3.4f;
        for (int k = 0; k < 3; k++) {
            float a0 = spin + k * TAU / 3f;
            HoloShapes.ringXY(vc, m, 210, 250, 255, lx, ly, 0.03f, 0.205f, 0.225f, a0, a0 + 1.4f,
                    (int) (230 * alpha), 10);
        }
        // horizontal scan line fading toward the edges
        float hw = 0.62f, th = 0.010f;
        int aC = (int) (90 * alpha);
        HoloShapes.vert(vc, m, -hw, ly - th, 0.02f, 160, 235, 255, 0);
        HoloShapes.vert(vc, m, 0, ly - th, 0.02f, 160, 235, 255, aC);
        HoloShapes.vert(vc, m, 0, ly + th, 0.02f, 160, 235, 255, aC);
        HoloShapes.vert(vc, m, -hw, ly + th, 0.02f, 160, 235, 255, 0);
        HoloShapes.vert(vc, m, 0, ly - th, 0.02f, 160, 235, 255, aC);
        HoloShapes.vert(vc, m, hw, ly - th, 0.02f, 160, 235, 255, 0);
        HoloShapes.vert(vc, m, hw, ly + th, 0.02f, 160, 235, 255, 0);
        HoloShapes.vert(vc, m, 0, ly + th, 0.02f, 160, 235, 255, aC);
    }

    /** Magnifier path: flies in from the side, moves in a zigzag from top to bottom, flies out. Coordinates in the hologram plane. */
    private static float[] lensPosition(float s) {
        final float[] enter = {1.25f, 0.95f};
        final float[] exit = {-1.25f, 0.95f};
        float[] first = scanPath(0f);
        float[] last = scanPath(1f);
        if (s < SCAN_START) {
            float k = ease(Mth.clamp(s / SCAN_START, 0f, 1f));
            return new float[]{Mth.lerp(k, enter[0], first[0]), Mth.lerp(k, enter[1], first[1])};
        }
        if (s > SCAN_END) {
            float k = ease(Mth.clamp((s - SCAN_END) / (DURATION_S - SCAN_END), 0f, 1f));
            return new float[]{Mth.lerp(k, last[0], exit[0]), Mth.lerp(k, last[1], exit[1])};
        }
        return scanPath((s - SCAN_START) / (SCAN_END - SCAN_START));
    }

    private static float[] scanPath(float u) {
        float x = 0.5f * Mth.sin(u * TAU * 2.5f) + 0.05f * Mth.sin(u * 37f);
        float y = 0.48f - 0.96f * u;
        return new float[]{x, y};
    }

    private static float ease(float t) {
        return t * t * (3f - 2f * t);
    }
}
