package de.jakob.lotm.entity.client.ability_entities.tyrant_pathway.electromagnetic_tornado;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.ElectromagneticTornadoEntity;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class ElectromagneticTornadoRenderer extends EntityRenderer<ElectromagneticTornadoEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private static final float H = 22f;
    private static final float BASE_R = 1.4f;
    private static final float TOP_R = 8.5f;
    private static final float BOTTOM = -0.5f;
    private static final int RINGS = 24;
    private static final int SEG = 40;
    private static final float[] STONE = {0.42f, 0.42f, 0.42f};

    private static final Vector3f[] path = new Vector3f[13];

    public ElectromagneticTornadoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(ElectromagneticTornadoEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return frustum.isVisible(entity.getBoundingBox().inflate(TOP_R + 3, 1, TOP_R + 3).expandTowards(0, H + 2, 0));
    }

    private static float radius(float f) {
        return BASE_R + (TOP_R - BASE_R) * (float) Math.pow(f, 1.35);
    }

    private static float swayX(float f, float t) {
        return Mth.sin(t * 0.045f + f * 2.2f) * 0.9f * f;
    }

    private static float swayZ(float f, float t) {
        return Mth.cos(t * 0.038f + f * 1.7f) * 0.9f * f;
    }

    @Override
    public void render(ElectromagneticTornadoEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    public static boolean isVisible(ElectromagneticTornadoEntity entity, Frustum frustum) {
        return frustum == null || frustum.isVisible(entity.getBoundingBox().inflate(TOP_R + 3, 1, TOP_R + 3).expandTowards(0, H + 2, 0));
    }

    public static void draw(ElectromagneticTornadoEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        boolean petrified = entity.getTags().contains("petrified");
        float t = petrified ? 40f : entity.tickCount + partialTick;
        float appear = petrified ? 1f : StormFx.smooth(0f, 14f, entity.tickCount + partialTick);
        double ex = Mth.lerp(partialTick, entity.xOld, entity.getX());
        double ey = Mth.lerp(partialTick, entity.yOld, entity.getY());
        double ez = Mth.lerp(partialTick, entity.zOld, entity.getZ());
        Vector3f cam = StormFx.camera(ex, ey, ez);

        poseStack.pushPose();
        Matrix4f m = poseStack.last().pose();
        float flash = petrified ? 0f : flash(t);
        StormFx.twoPass(buffers, (blend, add) -> {
            if (blend != null) {
                dustSkirt(blend, m, t, appear, petrified);
                funnel(blend, m, t, appear, flash, petrified);
                debris(blend, m, t, appear, petrified);
            }
            if (add != null && !petrified) {
                fieldLines(add, m, cam, t, appear);
                arcs(add, m, cam, t, appear);
            }
        });
        poseStack.popPose();
    }

    private static float flash(float t) {
        float bucket = Mth.floor(t / 3f);
        float local = t - bucket * 3f;
        return StormFx.hash(bucket * 1.37f) < 0.45f ? Math.max(0f, 1f - local / 3f) : 0f;
    }

    private static void funnel(VertexConsumer c, Matrix4f m, float t, float appear, float flash, boolean petrified) {
        for (int shell = 0; shell < 3; shell++) {
            float rScale = 1f - shell * 0.18f;
            float speed = 0.16f + shell * 0.07f;
            float baseAlpha = (0.42f - shell * 0.06f) * appear;
            float shade = 1f - shell * 0.3f;
            for (int h = 0; h < RINGS; h++) {
                float f0 = h / (float) RINGS, f1 = (h + 1) / (float) RINGS;
                float y0 = BOTTOM + f0 * H * appear, y1 = BOTTOM + f1 * H * appear;
                float r0 = radius(f0) * rScale, r1 = radius(f1) * rScale;
                float cx0 = swayX(f0, t), cz0 = swayZ(f0, t), cx1 = swayX(f1, t), cz1 = swayZ(f1, t);
                for (int i = 0; i < SEG; i++) {
                    float a0 = i * Mth.TWO_PI / SEG, a1 = (i + 1) * Mth.TWO_PI / SEG;
                    int c00 = funnelColor(i, f0, t, speed, shell, baseAlpha, shade, flash, petrified);
                    int c01 = funnelColor(i + 1, f0, t, speed, shell, baseAlpha, shade, flash, petrified);
                    int c11 = funnelColor(i + 1, f1, t, speed, shell, baseAlpha, shade, flash, petrified);
                    int c10 = funnelColor(i, f1, t, speed, shell, baseAlpha, shade, flash, petrified);
                    StormFx.quad(c, m,
                            cx0 + Mth.cos(a0) * r0, y0, cz0 + Mth.sin(a0) * r0, c00,
                            cx0 + Mth.cos(a1) * r0, y0, cz0 + Mth.sin(a1) * r0, c01,
                            cx1 + Mth.cos(a1) * r1, y1, cz1 + Mth.sin(a1) * r1, c11,
                            cx1 + Mth.cos(a0) * r1, y1, cz1 + Mth.sin(a0) * r1, c10);
                }
            }
        }
    }

    private static int funnelColor(int i, float f, float t, float speed, int shell, float baseAlpha, float shade,
                                   float flash, boolean petrified) {
        float u = i * 8f / SEG + f * 5.5f + t * speed;
        float n = StormFx.noise(u, f * 6f - t * 0.05f + shell * 3.1f, 8) * 0.7f
                + StormFx.noise(u * 2f, f * 13f + shell, 16) * 0.3f;
        float streak = StormFx.smooth(0.28f, 0.8f, n);
        float edge = StormFx.smooth(0f, 0.06f, f) * (1f - StormFx.smooth(0.82f, 1f, f));
        float a = baseAlpha * (0.25f + 0.75f * streak) * edge;
        if (petrified) return StormFx.argb(STONE, a * 1.3f);
        float lift = flash * 0.22f * (1f - shell * 0.3f);
        return StormFx.argb(StormFx.CLOUD[0] * shade + 0.05f * streak + lift * 0.6f,
                StormFx.CLOUD[1] * shade + 0.05f * streak + lift * 0.6f,
                StormFx.CLOUD[2] * shade + 0.08f * streak + lift, a);
    }

    private static void dustSkirt(VertexConsumer c, Matrix4f m, float t, float appear, boolean petrified) {
        int seg = 36;
        float inner = BASE_R * 0.8f, outer = BASE_R + 5.5f;
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            float n0 = StormFx.noise(i * 6f / seg + t * 0.12f, t * 0.02f, 6), n1 = StormFx.noise((i + 1) * 6f / seg + t * 0.12f, t * 0.02f, 6);
            float o0 = outer * (0.75f + 0.4f * n0), o1 = outer * (0.75f + 0.4f * n1);
            int in = petrified ? StormFx.argb(STONE, 0.5f * appear) : StormFx.argb(0.24f, 0.22f, 0.22f, 0.45f * appear);
            int out = petrified ? StormFx.argb(STONE, 0f) : StormFx.argb(0.24f, 0.22f, 0.22f, 0f);
            StormFx.quad(c, m,
                    Mth.cos(a0) * inner, BOTTOM + 0.15f, Mth.sin(a0) * inner, in,
                    Mth.cos(a1) * inner, BOTTOM + 0.15f, Mth.sin(a1) * inner, in,
                    Mth.cos(a1) * o1, BOTTOM + 0.6f, Mth.sin(a1) * o1, out,
                    Mth.cos(a0) * o0, BOTTOM + 0.6f, Mth.sin(a0) * o0, out);
        }
    }

    private static void debris(VertexConsumer c, Matrix4f m, float t, float appear, boolean petrified) {
        for (int k = 0; k < 18; k++) {
            float seed = k * 7.13f;
            float f = (StormFx.hash(seed) + t * (0.004f + StormFx.hash(seed + 1) * 0.004f)) % 1f;
            float a = StormFx.hash(seed + 2) * Mth.TWO_PI + t * (0.22f - f * 0.1f);
            float r = radius(f) + 0.6f + StormFx.hash(seed + 3) * 1.4f;
            float x = swayX(f, t) + Mth.cos(a) * r, y = BOTTOM + f * H * appear, z = swayZ(f, t) + Mth.sin(a) * r;
            float s = 0.12f + StormFx.hash(seed + 4) * 0.22f;
            float spin = t * (0.15f + StormFx.hash(seed + 5) * 0.2f) + seed;
            float alpha = appear * StormFx.smooth(0f, 0.08f, f) * (1f - StormFx.smooth(0.85f, 1f, f));
            float g = 0.26f + StormFx.hash(seed + 6) * 0.14f;
            int col = petrified ? StormFx.argb(STONE, alpha) : StormFx.argb(g, g + 0.01f, g + 0.04f, 0.9f * alpha);
            float cs = Mth.cos(spin) * s, sn = Mth.sin(spin) * s;
            StormFx.quad(c, m, x - cs, y - sn, z, col, x + sn, y - cs, z + s * 0.4f, col, x + cs, y + sn, z, col, x - sn, y + cs, z - s * 0.4f, col);
            StormFx.quad(c, m, x, y - sn, z - cs, col, x + s * 0.4f, y - cs, z + sn, col, x, y + sn, z + cs, col, x - s * 0.4f, y + cs, z - sn, col);
        }
    }

    private static void fieldLines(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float appear) {
        int lines = 7, steps = 30;
        Vector3f[] p = new Vector3f[steps + 1];
        float[] w = new float[steps + 1];
        int[] col = new int[steps + 1];
        int[] glow = new int[steps + 1];
        float[] gw = new float[steps + 1];
        for (int l = 0; l < lines; l++) {
            float phi = l * Mth.TWO_PI / lines + t * 0.035f;
            float bulge = 2.2f + 0.8f * Mth.sin(t * 0.07f + l * 1.3f);
            for (int s = 0; s <= steps; s++) {
                float f = s / (float) steps;
                float r = radius(f) + bulge * (float) Math.pow(Mth.sin(f * Mth.PI), 1.4);
                float a = phi + f * 1.1f;
                p[s] = new Vector3f(swayX(f, t) + Mth.cos(a) * r, BOTTOM + 0.4f + f * (H - 1f) * appear, swayZ(f, t) + Mth.sin(a) * r);
                float pulse = (float) Math.pow(Math.max(0f, Mth.sin(f * 11f - t * 0.32f + l * 1.9f)), 6);
                float fade = StormFx.smooth(0f, 0.1f, f) * (1f - StormFx.smooth(0.85f, 1f, f)) * appear;
                w[s] = 0.07f + 0.05f * pulse;
                col[s] = StormFx.argb(StormFx.FIELD, (0.12f + 0.7f * pulse) * fade);
                gw[s] = 0.5f;
                glow[s] = StormFx.argb(StormFx.FIELD, 0.12f * pulse * fade);
            }
            StormFx.ribbon(add, m, p, steps + 1, cam, gw, glow);
            StormFx.ribbon(add, m, p, steps + 1, cam, w, col);
        }
    }

    private static void arcs(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float appear) {
        float bucket = Mth.floor(t / 3f);
        float life = 1f - (t - bucket * 3f) / 3f;
        for (int k = 0; k < 4; k++) {
            float seed = bucket * 11.7f + k * 3.3f;
            if (StormFx.hash(seed) > 0.75f) continue;
            float f0 = 0.05f + StormFx.hash(seed + 1) * 0.75f;
            float f1 = Math.min(0.97f, f0 + 0.12f + StormFx.hash(seed + 2) * 0.2f);
            float a0 = StormFx.hash(seed + 3) * Mth.TWO_PI;
            float a1 = a0 + (StormFx.hash(seed + 4) - 0.5f) * 2.4f;
            float r0 = radius(f0) * 1.04f, r1 = radius(f1) * 1.04f;
            Vector3f from = new Vector3f(swayX(f0, t) + Mth.cos(a0) * r0, BOTTOM + f0 * H * appear, swayZ(f0, t) + Mth.sin(a0) * r0);
            Vector3f to = new Vector3f(swayX(f1, t) + Mth.cos(a1) * r1, BOTTOM + f1 * H * appear, swayZ(f1, t) + Mth.sin(a1) * r1);
            StormFx.jag(from, to, 12, 0.35f + from.distance(to) * 0.08f, seed * 1.9f, path);
            StormFx.bolt(add, m, path, 13, cam, 0.07f, life * appear);
        }
        float strikeSeed = bucket * 5.9f + 0.7f;
        if (StormFx.hash(strikeSeed) < 0.18f) {
            float a = StormFx.hash(strikeSeed + 1) * Mth.TWO_PI;
            float d = BASE_R + 2.5f + StormFx.hash(strikeSeed + 2) * 3.5f;
            Vector3f from = new Vector3f(swayX(0.12f, t), BOTTOM + 0.12f * H * appear, swayZ(0.12f, t));
            Vector3f to = new Vector3f(Mth.cos(a) * d, BOTTOM + 0.05f, Mth.sin(a) * d);
            StormFx.jag(from, to, 12, 0.6f, strikeSeed * 2.3f, path);
            StormFx.bolt(add, m, path, 13, cam, 0.1f, life * appear);
            StormFx.glowDisc(add, m, to.x, to.y + 0.05f, to.z, 1.6f, StormFx.BOLT_GLOW, 0.4f * life * appear);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ElectromagneticTornadoEntity entity) {
        return TEXTURE;
    }
}
