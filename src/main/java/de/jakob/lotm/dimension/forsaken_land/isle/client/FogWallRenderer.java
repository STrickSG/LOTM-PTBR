package de.jakob.lotm.dimension.forsaken_land.isle.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.isle.IsleGeometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.Arrays;
import java.util.Comparator;

import static de.jakob.lotm.dimension.forsaken_land.isle.IsleGeometry.GAP_HALF_WIDTH;
import static de.jakob.lotm.dimension.forsaken_land.isle.IsleGeometry.WALL_INNER;
import static de.jakob.lotm.dimension.forsaken_land.isle.IsleGeometry.WALL_OUTER;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class FogWallRenderer {

    private FogWallRenderer() {}

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/environment/fog_wall.png");

    private static final int LAYERS = 6;
    private static final float[] LAYER_ALPHA = {0.42f, 0.55f, 0.95f, 0.95f, 0.55f, 0.42f};
    private static final float SEGMENT = 10f;
    private static final float[] BAND_Y = {20f, 60f, 200f, 420f, 720f};
    private static final float[] BAND_ALPHA = {1f, 1f, 1f, 0.8f, 0f};
    private static final float GAP_FADE = 8f;
    private static final int SIDE_PLANES = 4;
    private static final float RANGE = 112f;
    private static final float RANGE_FADE = 40f;

    static float brightness(float partialTick) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return 1f;
        float sky = level.getSkyDarken(partialTick);
        float flash = level.getSkyFlashTime() > 0 ? 0.55f : 0f;
        return Mth.clamp(sky * 1.05f + flash, 0.14f, 1.25f);
    }

    private static float[] tone(float light) {
        float[] fog = RenderSystem.getShaderFogColor();
        float k = 0.55f;
        return new float[]{
                Mth.lerp(k, fog[0], 0.60f * light),
                Mth.lerp(k, fog[1], 0.61f * light),
                Mth.lerp(k, fog[2], 0.65f * light)};
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        IsleGeometry geo = ForsakenIsleClient.geometry(mc.level);
        if (geo == null) return;

        Vec3 cam = event.getCamera().getPosition();
        float far = Math.min(mc.gameRenderer.getDepthFar(), RANGE);
        double r = geo.distance(cam.x, cam.z);
        if (r - WALL_OUTER > far + SEGMENT) return;

        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = (mc.level.getGameTime() % 1_000_000L) + partial;
        float[] tone = tone(brightness(partial));

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TEXTURE);

        Matrix4f mat = new Matrix4f();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        double side = geo.corridorOffset(cam.x, cam.z);
        boolean inPassage = !Double.isNaN(side) && Math.abs(side) < GAP_HALF_WIDTH + 12
                && r > WALL_INNER - 24 && r < WALL_OUTER + 24;
        if (!inPassage) passageSides(buffer, mat, geo, cam, far, time, tone);

        Integer[] order = new Integer[LAYERS];
        for (int i = 0; i < LAYERS; i++) order[i] = i;
        Arrays.sort(order, Comparator.comparingDouble(i -> -Math.abs(layerRadius(i) - r)));
        for (int layer : order) curtain(buffer, mat, geo, cam, far, time, tone, layer);

        if (inPassage) passageSides(buffer, mat, geo, cam, far, time, tone);

        MeshData mesh = buffer.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static float layerRadius(int layer) {
        return Mth.lerp(layer / (float) (LAYERS - 1), WALL_INNER + 2f, WALL_OUTER - 2f);
    }

    private static void curtain(BufferBuilder b, Matrix4f mat, IsleGeometry geo, Vec3 cam, float far,
                                float time, float[] tone, int layer) {
        float radius = layerRadius(layer);
        double circumference = Mth.TWO_PI * radius;
        int segments = Mth.ceil(circumference / SEGMENT);
        float repeats = Math.max(1, Math.round(circumference / (72f + layer * 11f)));
        float scrollU = time * (layer % 2 == 0 ? 0.00031f : -0.00023f) * (1 + layer * 0.2f);
        float scrollV = time * (0.0012f + layer * 0.00015f);
        float vScale = 1f / (95f + layer * 9f);
        float alpha = LAYER_ALPHA[layer];
        float shade = 0.9f + 0.04f * layer;
        float r = tone[0] * shade, g = tone[1] * shade, bl = tone[2] * shade;
        float reach = far + SEGMENT;

        for (int i = 0; i < segments; i++) {
            double a0 = Mth.TWO_PI * i / segments, a1 = Mth.TWO_PI * (i + 1) / segments;
            double r0 = radius + sway(a0, layer, time), r1 = radius + sway(a1, layer, time);
            double x0 = geo.centerX() + Math.cos(a0) * r0, z0 = geo.centerZ() + Math.sin(a0) * r0;
            double x1 = geo.centerX() + Math.cos(a1) * r1, z1 = geo.centerZ() + Math.sin(a1) * r1;
            double mx = (x0 + x1) * 0.5 - cam.x, mz = (z0 + z1) * 0.5 - cam.z;
            if (mx * mx + mz * mz > reach * reach) continue;

            float g0 = gapFade(geo, x0, z0), g1 = gapFade(geo, x1, z1);
            if (g0 <= 0f && g1 <= 0f) continue;
            float u0 = repeats * i / (float) segments + scrollU, u1 = repeats * (i + 1) / (float) segments + scrollU;
            column(b, mat, cam, x0, z0, x1, z1, u0, u1, vScale, scrollV, r, g, bl, alpha * g0, alpha * g1);
        }
    }

    private static double sway(double angle, int layer, float time) {
        return 2.4 * Math.sin(angle * 31 + layer * 1.3 + time * 0.004)
                + 1.3 * Math.sin(angle * 83 - layer * 0.7 - time * 0.0065);
    }

    private static void passageSides(BufferBuilder b, Matrix4f mat, IsleGeometry geo, Vec3 cam, float far,
                                     float time, float[] tone) {
        double gx = geo.gapX(), gz = geo.gapZ();
        float reach = far + SEGMENT;
        for (int sign = -1; sign <= 1; sign += 2) {
            for (int k = 0; k < SIDE_PLANES; k++) {
                double offset = sign * (GAP_HALF_WIDTH + 1.0 + k * 3.0);
                double start = Math.sqrt(WALL_INNER * (double) WALL_INNER - offset * offset);
                double end = Math.sqrt(WALL_OUTER * (double) WALL_OUTER - offset * offset);
                int segments = Mth.ceil((end - start) / SEGMENT);
                float scrollU = time * 0.0004f * (k + 1) * sign;
                float scrollV = time * (0.0013f + k * 0.0002f);
                float alpha = 0.55f + 0.1f * k;
                for (int i = 0; i < segments; i++) {
                    double s0 = Mth.lerp(i / (double) segments, start, end);
                    double s1 = Mth.lerp((i + 1) / (double) segments, start, end);
                    double x0 = geo.centerX() + s0 * gx - offset * gz, z0 = geo.centerZ() + s0 * gz + offset * gx;
                    double x1 = geo.centerX() + s1 * gx - offset * gz, z1 = geo.centerZ() + s1 * gz + offset * gx;
                    double mx = (x0 + x1) * 0.5 - cam.x, mz = (z0 + z1) * 0.5 - cam.z;
                    if (mx * mx + mz * mz > reach * reach) continue;
                    float e0 = endFade(s0 - start, end - s0), e1 = endFade(s1 - start, end - s1);
                    float u0 = (float) (s0 / 70.0) + scrollU, u1 = (float) (s1 / 70.0) + scrollU;
                    column(b, mat, cam, x0, z0, x1, z1, u0, u1, 1f / 100f, scrollV, tone[0], tone[1], tone[2], alpha * e0, alpha * e1);
                }
            }
        }
    }

    private static float endFade(double fromStart, double toEnd) {
        return Mth.clamp((float) Math.min(fromStart, toEnd) / 6f, 0.25f, 1f);
    }

    private static void column(BufferBuilder b, Matrix4f mat, Vec3 cam, double x0, double z0, double x1, double z1,
                               float u0, float u1, float vScale, float scrollV, float red, float green, float blue,
                               float alpha0, float alpha1) {
        float rx0 = (float) (x0 - cam.x), rz0 = (float) (z0 - cam.z);
        float rx1 = (float) (x1 - cam.x), rz1 = (float) (z1 - cam.z);
        float cr = Mth.clamp(red, 0f, 1f), cg = Mth.clamp(green, 0f, 1f), cb = Mth.clamp(blue, 0f, 1f);
        alpha0 *= rangeFade(rx0, rz0);
        alpha1 *= rangeFade(rx1, rz1);
        if (alpha0 <= 0f && alpha1 <= 0f) return;
        for (int band = 0; band < BAND_Y.length - 1; band++) {
            float y0 = BAND_Y[band], y1 = BAND_Y[band + 1];
            float ry0 = (float) (y0 - cam.y), ry1 = (float) (y1 - cam.y);
            float v0 = y0 * vScale - scrollV, v1 = y1 * vScale - scrollV;
            float a0 = BAND_ALPHA[band], a1 = BAND_ALPHA[band + 1];
            b.addVertex(mat, rx0, ry0, rz0).setUv(u0, v0).setColor(cr, cg, cb, alpha0 * a0);
            b.addVertex(mat, rx1, ry0, rz1).setUv(u1, v0).setColor(cr, cg, cb, alpha1 * a0);
            b.addVertex(mat, rx1, ry1, rz1).setUv(u1, v1).setColor(cr, cg, cb, alpha1 * a1);
            b.addVertex(mat, rx0, ry1, rz0).setUv(u0, v1).setColor(cr, cg, cb, alpha0 * a1);
        }
    }

    private static float rangeFade(float dx, float dz) {
        float f = (Mth.sqrt(dx * dx + dz * dz) - (RANGE - RANGE_FADE)) / RANGE_FADE;
        f = 1f - Mth.clamp(f, 0f, 1f);
        return f * f * (3f - 2f * f);
    }

    private static float gapFade(IsleGeometry geo, double x, double z) {
        double side = geo.corridorOffset(x, z);
        if (Double.isNaN(side)) return 1f;
        float f = (float) ((Math.abs(side) - GAP_HALF_WIDTH) / GAP_FADE);
        f = Mth.clamp(f, 0f, 1f);
        return f * f * (3f - 2f * f);
    }
}
