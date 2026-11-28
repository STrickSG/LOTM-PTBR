package de.jakob.lotm.rendering.sun;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

// Never fetch another render type while still writing to an earlier consumer ("Not building!"): every method fetches
// its consumer right before writing and drops it afterwards.
public final class SunStarDrawer {
    private SunStarDrawer() {}

    public static final ResourceLocation SOLID = tex("solid"), BLOOM = tex("bloom"), MOTE = tex("mote"), RING = tex("ring"),
            SURFACE = tex("sun_surface"), CORONA = tex("corona"), FLARE = tex("flare"), BODY = tex("sun_body");
    private static final java.util.Map<ResourceLocation, ResourceLocation> ALPHA = java.util.Map.of(
            BLOOM, tex("bloom_a"), MOTE, tex("mote_a"), RING, tex("ring_a"), CORONA, tex("corona_a"), FLARE, tex("flare_a"));

    /**
     * How the vertex helpers write colour: alpha-blended (colour + alpha, for {@link #glow}) or additive (premultiplied,
     * for {@link #add}). Set whenever a consumer is fetched through those two, so it always matches the consumer in use.
     */
    private static boolean blended = true;

    public static VertexConsumer glow(MultiBufferSource buffers, ResourceLocation texture) {
        blended = true;
        return buffers.getBuffer(SunRenderTypes.lightGlass(ALPHA.getOrDefault(texture, texture)));
    }

    public static VertexConsumer add(MultiBufferSource buffers, ResourceLocation texture) {
        blended = false;
        return buffers.getBuffer(RenderType.eyes(texture));
    }

    public static final float[] WHITE = {1f, 1f, 1f};
    public static final float[] CORE_HOT = {1f, 0.9f, 0.62f};
    public static final float[] PALE = {1f, 0.95f, 0.8f};
    public static final float[] GOLD = {1f, 0.72f, 0.26f};
    public static final float[] AMBER = {1f, 0.55f, 0.14f};
    public static final float[] EMBER = {0.95f, 0.34f, 0.07f};
    public static final float[] CRIMSON = {0.85f, 0.14f, 0.06f};
    public static final float[] BLUE_WHITE = {0.8f, 0.9f, 1f};
    public static final float[] BLUE = {0.5f, 0.66f, 1f};

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/light/" + name + ".png");
    }

    public record Look(float[] core, float[] mid, float[] limb, float boil, float pulse, float streamers, float brightness, float churn) {
        public Look withBrightness(float b) {
            return new Look(core, mid, limb, boil, pulse, streamers, b, churn);
        }
    }

    public static final Look CREATED = new Look(CORE_HOT, GOLD, EMBER, 0.02f, 0, 1f, 1f, 0.012f);
    public static final Look TRUE = new Look(PALE, GOLD, AMBER, 0.018f, 0, 1.2f, 1.1f, 0.01f);

    public static void star(PoseStack pose, MultiBufferSource buffers, float r, float t, Vector3f eye, long seed, Look look) {
        if (look.brightness <= 0.01f || r <= 0.01f) return;
        float rr = r * (1 + look.pulse);
        boolean inside = eye.length() < rr * 1.1f;
        float body = Math.min(1f, look.brightness);

        if (!inside) {
            blended = true;
            VertexConsumer vc = buffers.getBuffer(SunRenderTypes.sunBody(BODY));
            Shape heave = (theta, phi) -> 1 + look.boil * (Mth.sin(phi * 6 + t * 2.3f) + Mth.sin(theta * 8 - t * 1.7f + phi * 2)) * 0.6f;
            bodySphere(vc, pose.last().pose(), rr, eye, 24, 40, 2f, t * look.churn, look, body, heave);
        }
        Matrix4f m = pose.last().pose();
        VertexConsumer surf = glow(buffers, SURFACE);
        texturedSphere(surf, m, rr * 1.006f, eye, 22, 36, 3f, -t * look.churn * 1.6f + 0.37f, 0.21f,
                new Look(WHITE, look.core, look.mid, 0, 0, 0, look.brightness, 0), inside ? 0.15f : 0.3f);

        VertexConsumer geo = glow(buffers, SOLID);
        sphere(geo, m, rr * 1.03f, eye, 18, 32, (theta, phi, facing, fres) ->
                rgba(look.limb, 0.75f * fres * fres * fres * look.brightness), null);
        sphere(geo, m, rr * 1.18f, eye, 16, 28, (theta, phi, facing, fres) -> rgba(look.mid, 0.16f * fres * fres * look.brightness), null);
        prominences(geo, m, rr, t, eye, seed, look);
        streamers(geo, m, rr, t, eye, seed, look);

        ejecta(glow(buffers, MOTE), pose, rr, t, seed, look);
        if (inside) return;
        corona(buffers, pose, rr, t, look, 1f);
        VertexConsumer bloom = glow(buffers, BLOOM);
        billboard(bloom, pose, 0, 0, 0, rr * 5.2f, look.mid, 0.2f * look.brightness, 0);
        billboard(bloom, pose, 0, 0, 0, rr * 2.9f, look.core, 0.28f * look.brightness, 0);
    }

    private static void bodySphere(VertexConsumer vc, Matrix4f m, float radius, Vector3f eye, int rings, int segs, float tiles,
                                   float uOff, Look look, float alpha, Shape shape) {
        Vector3f[][] p = new Vector3f[rings + 1][segs + 1];
        float[][][] c = new float[rings + 1][segs + 1][];
        for (int i = 0; i <= rings; i++) {
            float theta = Mth.PI * i / rings;
            for (int j = 0; j <= segs; j++) {
                float phi = Mth.TWO_PI * j / segs;
                Vector3f n = new Vector3f(Mth.sin(theta) * Mth.cos(phi), Mth.cos(theta), Mth.sin(theta) * Mth.sin(phi));
                Vector3f pos = new Vector3f(n).mul(radius * (shape == null ? 1 : shape.at(theta, phi)));
                float facing = Math.max(0, n.dot(new Vector3f(eye).sub(pos).normalize()));
                float heat = (float) Math.pow(facing, 0.5);
                p[i][j] = pos;
                c[i][j] = rgba(lerp(lerp(look.limb, look.mid, Math.min(1, heat * 1.6f)), look.core, heat * heat), alpha);
            }
        }
        for (int i = 0; i < rings; i++) {
            float v0 = i / (float) rings, v1 = (i + 1) / (float) rings;
            for (int j = 0; j < segs; j++) {
                float u0 = j / (float) segs * tiles + uOff, u1 = (j + 1) / (float) segs * tiles + uOff;
                v(vc, m, p[i][j], c[i][j], u0, v0);
                v(vc, m, p[i + 1][j], c[i + 1][j], u0, v1);
                v(vc, m, p[i + 1][j + 1], c[i + 1][j + 1], u1, v1);
                v(vc, m, p[i][j + 1], c[i][j + 1], u1, v0);
            }
        }
    }

    public static void corona(MultiBufferSource buffers, PoseStack pose, float rr, float t, Look look, float scale) {
        VertexConsumer vc = glow(buffers, CORONA);
        float b = look.brightness * look.streamers;
        billboard(vc, pose, 0, 0, 0, rr * 6f * scale, look.mid, 0.55f * b, t * 0.02f);
        billboard(vc, pose, 0, 0, 0, rr * 6.6f * scale, look.limb, 0.35f * b, -t * 0.013f + 1.3f);
    }

    private static void streamers(VertexConsumer vc, Matrix4f m, float r, float t, Vector3f eye, long seed, Look look) {
        Random rnd = new Random(seed);
        Quaternionf spin = new Quaternionf().rotationY(t * 0.05f).rotateX(t * 0.02f);
        for (int k = 0; k < 10; k++) {
            Vector3f dir = new Vector3f(rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1).normalize();
            spin.transform(dir);
            float flicker = 0.55f + 0.45f * Mth.sin(t * (0.6f + rnd.nextFloat()) + k * 2.3f);
            float len = r * (1.8f + rnd.nextFloat() * 1.4f) * Math.max(0.3f, look.streamers);
            float width = r * (0.08f + rnd.nextFloat() * 0.1f);
            blade(vc, m, new Vector3f(dir).mul(r * 0.95f), new Vector3f(dir).mul(len), width, eye, look.mid, 0.12f * flicker * look.brightness, 0f);
        }
    }

    public static void prominences(VertexConsumer vc, Matrix4f m, float r, float t, Vector3f eye, long seed, Look look) {
        prominences(vc, m, r, t, eye, seed, look, 6, 1f);
    }

    public static void prominences(VertexConsumer vc, Matrix4f m, float r, float t, Vector3f eye, long seed, Look look, int count, float heightScale) {
        Random rnd = new Random(seed ^ 0x9E3779B97F4A7C15L);
        for (int k = 0; k < count; k++) {
            Vector3f a = new Vector3f(rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1).normalize();
            Vector3f axis = new Vector3f(rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1).cross(a).normalize();
            Vector3f b = new Quaternionf().rotationAxis(0.35f + rnd.nextFloat() * 0.3f, axis).transform(new Vector3f(a));
            float cycle = (t * (0.07f + rnd.nextFloat() * 0.06f) + rnd.nextFloat()) % 1f;
            float height = r * (0.25f + 0.3f * rnd.nextFloat()) * Mth.sin(cycle * Mth.PI) * heightScale;
            float alpha = 0.6f * Mth.sin(cycle * Mth.PI) * look.brightness;
            int segs = 14;
            Vector3f prev = null;
            for (int s = 0; s <= segs; s++) {
                float u = s / (float) segs;
                Vector3f p = new Vector3f(a).lerp(b, u).normalize().mul(r * 0.98f + height * Mth.sin(u * Mth.PI));
                if (prev != null) blade(vc, m, prev, p, r * 0.06f, eye, look.limb, alpha, alpha);
                prev = p;
            }
        }
    }

    public static void ejecta(VertexConsumer vc, PoseStack pose, float r, float t, long seed, Look look) {
        Random rnd = new Random(seed * 13 + 5);
        for (int k = 0; k < 36; k++) {
            Vector3f dir = new Vector3f(rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1).normalize();
            float cycle = (t * (0.15f + rnd.nextFloat() * 0.2f) + rnd.nextFloat()) % 1f;
            Vector3f p = dir.mul(r * (1.02f + cycle * 1.4f));
            float b = Mth.sin(cycle * Mth.PI) * look.brightness;
            billboard(vc, pose, p.x, p.y, p.z, r * 0.07f * (1.2f - cycle * 0.6f), look.core, 0.8f * b, 0);
        }
    }

    public static void crowns(MultiBufferSource buffers, PoseStack pose, float r, float t, int count, float dist, float[] rgb, float brightness) {
        VertexConsumer vc = glow(buffers, RING);
        for (int k = 0; k < count; k++) {
            pose.pushPose();
            pose.mulPose(new Quaternionf().rotationY(t * (0.12f + 0.05f * k) * (k % 2 == 0 ? 1 : -1) + k * 1.7f)
                    .rotateX(0.35f + 0.5f * k).rotateZ(0.15f * k));
            flatRing(vc, pose, r * dist * 2 * (1 + 0.12f * k) / 0.78f, rgb, brightness * (0.85f + 0.15f * Mth.sin(t * 1.3f + k)), 0);
            pose.popPose();
        }
    }

    @FunctionalInterface public interface Shade { float[] at(float theta, float phi, float facing, float fres); }
    @FunctionalInterface public interface Shape { float at(float theta, float phi); }

    public static void sphere(VertexConsumer vc, Matrix4f m, float radius, Vector3f eye, int rings, int segs, Shade shade, Shape shape) {
        Vector3f[][] p = new Vector3f[rings + 1][segs + 1];
        float[][][] c = new float[rings + 1][segs + 1][];
        for (int i = 0; i <= rings; i++) {
            float theta = Mth.PI * i / rings;
            for (int j = 0; j <= segs; j++) {
                float phi = Mth.TWO_PI * j / segs;
                Vector3f n = new Vector3f(Mth.sin(theta) * Mth.cos(phi), Mth.cos(theta), Mth.sin(theta) * Mth.sin(phi));
                float rr = radius * (shape == null ? 1 : shape.at(theta, phi));
                Vector3f pos = new Vector3f(n).mul(rr);
                float facing = Math.abs(n.dot(new Vector3f(eye).sub(pos).normalize()));
                p[i][j] = pos;
                c[i][j] = shade.at(theta, phi, facing, 1 - facing);
            }
        }
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < segs; j++) {
                v(vc, m, p[i][j], c[i][j], 0.5f, 0.5f);
                v(vc, m, p[i + 1][j], c[i + 1][j], 0.5f, 0.5f);
                v(vc, m, p[i + 1][j + 1], c[i + 1][j + 1], 0.5f, 0.5f);
                v(vc, m, p[i][j + 1], c[i][j + 1], 0.5f, 0.5f);
            }
        }
    }

    public static void texturedSphere(VertexConsumer vc, Matrix4f m, float radius, Vector3f eye, int rings, int segs, float tiles,
                                      float uOff, float vOff, Look look, float strength) {
        Vector3f[][] p = new Vector3f[rings + 1][segs + 1];
        float[][][] c = new float[rings + 1][segs + 1][];
        for (int i = 0; i <= rings; i++) {
            float theta = Mth.PI * i / rings;
            for (int j = 0; j <= segs; j++) {
                float phi = Mth.TWO_PI * j / segs;
                Vector3f n = new Vector3f(Mth.sin(theta) * Mth.cos(phi), Mth.cos(theta), Mth.sin(theta) * Mth.sin(phi));
                Vector3f pos = new Vector3f(n).mul(radius);
                float facing = Math.abs(n.dot(new Vector3f(eye).sub(pos).normalize()));
                float heat = (float) Math.pow(facing, 0.6);
                p[i][j] = pos;
                c[i][j] = rgba(lerp(look.limb, lerp(look.mid, look.core, heat), Math.min(1, heat * 1.6f)), strength * (0.15f + 0.85f * heat) * look.brightness);
            }
        }
        for (int i = 0; i < rings; i++) {
            float v0 = i / (float) rings + vOff, v1 = (i + 1) / (float) rings + vOff;
            for (int j = 0; j < segs; j++) {
                float u0 = j / (float) segs * tiles + uOff, u1 = (j + 1) / (float) segs * tiles + uOff;
                v(vc, m, p[i][j], c[i][j], u0, v0);
                v(vc, m, p[i + 1][j], c[i + 1][j], u0, v1);
                v(vc, m, p[i + 1][j + 1], c[i + 1][j + 1], u1, v1);
                v(vc, m, p[i][j + 1], c[i][j + 1], u1, v0);
            }
        }
    }

    public static void blade(VertexConsumer vc, Matrix4f m, Vector3f from, Vector3f to, float width, Vector3f eye, float[] rgb, float a0, float a1) {
        Vector3f dir = new Vector3f(to).sub(from);
        if (dir.lengthSquared() < 1e-6f) return;
        Vector3f side = new Vector3f(dir).cross(new Vector3f(eye).sub(from));
        if (side.lengthSquared() < 1e-6f) return;
        side.normalize().mul(width);
        float[] c0 = rgba(rgb, a0), c1 = rgba(rgb, a1);
        Vector3f p1 = new Vector3f(from).add(side), p2 = new Vector3f(from).sub(side);
        Vector3f q1 = new Vector3f(to).add(new Vector3f(side).mul(0.25f)), q2 = new Vector3f(to).sub(new Vector3f(side).mul(0.25f));
        v(vc, m, p1, c0, 0.5f, 0.5f); v(vc, m, p2, c0, 0.5f, 0.5f); v(vc, m, q2, c1, 0.5f, 0.5f); v(vc, m, q1, c1, 0.5f, 0.5f);
        v(vc, m, q1, c1, 0.5f, 0.5f); v(vc, m, q2, c1, 0.5f, 0.5f); v(vc, m, p2, c0, 0.5f, 0.5f); v(vc, m, p1, c0, 0.5f, 0.5f);
    }

    public static void line(VertexConsumer vc, Matrix4f m, Vector3f from, Vector3f to, float width, Vector3f eye, float[] rgb, float a0, float a1) {
        Vector3f dir = new Vector3f(to).sub(from);
        if (dir.lengthSquared() < 1e-6f) return;
        Vector3f mid = new Vector3f(from).add(to).mul(0.5f);
        Vector3f side = new Vector3f(dir).cross(new Vector3f(eye).sub(mid));
        if (side.lengthSquared() < 1e-6f) return;
        side.normalize().mul(width);
        float[] c0 = rgba(rgb, a0), c1 = rgba(rgb, a1);
        Vector3f p1 = new Vector3f(from).add(side), p2 = new Vector3f(from).sub(side);
        Vector3f q1 = new Vector3f(to).add(side), q2 = new Vector3f(to).sub(side);
        v(vc, m, p1, c0, 0.5f, 0.5f); v(vc, m, p2, c0, 0.5f, 0.5f); v(vc, m, q2, c1, 0.5f, 0.5f); v(vc, m, q1, c1, 0.5f, 0.5f);
        v(vc, m, q1, c1, 0.5f, 0.5f); v(vc, m, q2, c1, 0.5f, 0.5f); v(vc, m, p2, c0, 0.5f, 0.5f); v(vc, m, p1, c0, 0.5f, 0.5f);
    }

    public static void flatRing(VertexConsumer vc, PoseStack pose, float size, float[] rgb, float brightness, float spin) {
        if (brightness <= 0.01f) return;
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationY(spin));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        float h = size / 2;
        float[] c = paint(rgb, brightness);
        sv(vc, last, m, -h, 0, -h, 0, 0, c); sv(vc, last, m, -h, 0, h, 0, 1, c);
        sv(vc, last, m, h, 0, h, 1, 1, c); sv(vc, last, m, h, 0, -h, 1, 0, c);
        sv(vc, last, m, h, 0, -h, 1, 0, c); sv(vc, last, m, h, 0, h, 1, 1, c);
        sv(vc, last, m, -h, 0, h, 0, 1, c); sv(vc, last, m, -h, 0, -h, 0, 0, c);
        pose.popPose();
    }

    public static Quaternionf cameraOrientation() {
        return Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
    }

    public static void billboard(VertexConsumer vc, PoseStack pose, float x, float y, float z, float size, float[] rgb, float brightness, float spin) {
        if (brightness <= 0.01f) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(cameraOrientation());
        if (spin != 0) pose.mulPose(new Quaternionf().rotationZ(spin));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        float h = size / 2;
        float[] c = paint(rgb, brightness);
        sv(vc, last, m, -h, -h, 0, 0, 1, c); sv(vc, last, m, h, -h, 0, 1, 1, c);
        sv(vc, last, m, h, h, 0, 1, 0, c); sv(vc, last, m, -h, h, 0, 0, 0, c);
        pose.popPose();
    }

    public static void streak(VertexConsumer vc, PoseStack pose, float w, float hgt, float[] rgb, float brightness) {
        if (brightness <= 0.01f) return;
        pose.pushPose();
        pose.mulPose(cameraOrientation());
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        float hw = w / 2, hh = hgt / 2;
        float[] c = paint(rgb, brightness);
        sv(vc, last, m, -hw, -hh, 0, 0, 1, c); sv(vc, last, m, hw, -hh, 0, 1, 1, c);
        sv(vc, last, m, hw, hh, 0, 1, 0, c); sv(vc, last, m, -hw, hh, 0, 0, 0, c);
        pose.popPose();
    }

    private static float[] paint(float[] rgb, float brightness) {
        if (blended) return new float[]{rgb[0], rgb[1], rgb[2], Mth.clamp(brightness, 0, 1)};
        return new float[]{Math.min(1, rgb[0] * brightness), Math.min(1, rgb[1] * brightness), Math.min(1, rgb[2] * brightness), 1f};
    }

    private static void sv(VertexConsumer vc, PoseStack.Pose last, Matrix4f m, float x, float y, float z, float u, float v, float[] c) {
        vc.addVertex(m, x, y, z).setColor(c[0], c[1], c[2], c[3]).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(last, 0, 1, 0);
    }

    public static void v(VertexConsumer vc, Matrix4f m, Vector3f p, float[] c, float u, float v) {
        float a = Mth.clamp(c[3], 0, 1);
        if (blended) {
            vc.addVertex(m, p.x, p.y, p.z).setColor(Math.min(1, c[0]), Math.min(1, c[1]), Math.min(1, c[2]), a)
                    .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
            return;
        }
        vc.addVertex(m, p.x, p.y, p.z).setColor(Math.min(1, c[0] * a), Math.min(1, c[1] * a), Math.min(1, c[2] * a), 1f)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
    }

    public static float[] rgba(float[] rgb, float a) {
        return new float[]{rgb[0], rgb[1], rgb[2], a};
    }

    public static float[] lerp(float[] a, float[] b, float t) {
        t = Mth.clamp(t, 0, 1);
        return new float[]{Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2])};
    }

    public static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
