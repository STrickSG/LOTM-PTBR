package de.jakob.lotm.entity.client.uniqueness;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public final class UniquenessRelicRenderer {

    public enum View {
        GUI,
        VIEW,
        WORLD
    }

    private static final ResourceLocation DETAIL = tex("detail");
    private static final ResourceLocation WHITE = tex("white");
    private static final ResourceLocation HALO = tex("halo");
    private static final ResourceLocation SPARK = tex("spark");

    private static final Set<String> PATHWAYS = Set.of("fool", "door", "error", "visionary", "hanged_man", "sun", "tyrant",
            "white_tower", "darkness", "death", "twilight_giant", "demoness", "red_priest", "hermit", "paragon",
            "wheel_of_fortune", "mother", "abyss", "black_emperor", "justiciar");

    private static final Map<String, RelicAnimator.Rig> RIGS = new HashMap<>();
    private static final Set<String> FAILED = new HashSet<>();

    public static final ResourceManagerReloadListener RELOAD_LISTENER = manager -> {
        RIGS.clear();
        FAILED.clear();
    };

    private static final Vector3f N = new Vector3f();
    private static final Vector4f P = new Vector4f();
    private static final Vector3f RIGHT = new Vector3f();
    private static final Vector3f UP = new Vector3f();

    private UniquenessRelicRenderer() {
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/relic/" + name + ".png");
    }

    public static boolean has(String pathway) {
        return PATHWAYS.contains(pathway);
    }

    private static RelicAnimator.Rig rig(String pathway) {
        RelicAnimator.Rig rig = RIGS.get(pathway);
        if (rig != null || FAILED.contains(pathway)) return rig;
        try {
            rig = new RelicAnimator.Rig(RelicMesh.load(Minecraft.getInstance().getResourceManager(), pathway));
            RIGS.put(pathway, rig);
        } catch (Exception e) {
            LOTMCraft.LOGGER.error("Could not load uniqueness relic mesh for {}", pathway, e);
            FAILED.add(pathway);
        }
        return rig;
    }

    public static float time(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : (mc.level.getGameTime() % 100000L) + partialTick;
    }

    public static void render(String pathway, PoseStack poseStack, MultiBufferSource buffer, int light, float time, float scale) {
        render(pathway, poseStack, buffer, light, time, scale, 0, View.GUI);
    }

    public static void render(String pathway, PoseStack poseStack, MultiBufferSource buffer, int light, float time, float scale,
                              long seed, View view) {
        if (!has(pathway)) return;
        RelicAnimator.Rig rig = rig(pathway);
        if (rig == null) return;
        RelicAnimator.Look look = RelicAnimator.animate(pathway, rig, time, seed);

        Ctx ctx = new Ctx(buffer, light, time, seed, view);
        poseStack.pushPose();
        float s = scale * 0.85F / 16F;
        poseStack.scale(s, s, s);
        renderPart(rig, rig.mesh.root(), null, poseStack, ctx, look.alpha(), look.glow());
        if ("tyrant".equals(pathway) && RelicAnimator.striking(time, seed)) {
            drawLightning(poseStack, ctx, time, seed);
        }
        poseStack.popPose();
    }

    private record Ctx(MultiBufferSource buffer, int light, float time, long seed, View view) {
    }

    private static void renderPart(RelicAnimator.Rig rig, RelicMesh.Part part, RelicMesh.Part parent, PoseStack ps, Ctx ctx,
                                   float alpha, float glow) {
        RelicAnimator.Pose pose = rig.poses[part.index];
        if (pose.hidden) return;
        ps.pushPose();
        float ox = parent == null ? 0 : parent.px, oy = parent == null ? 0 : parent.py, oz = parent == null ? 0 : parent.pz;
        ps.translate(part.px - ox + pose.tx, part.py - oy + pose.ty, part.pz - oz + pose.tz);
        if (pose.rx != 0 || pose.ry != 0 || pose.rz != 0) {
            ps.mulPose(new Quaternionf().rotationZYX(pose.rz, pose.ry, pose.rx));
        }
        if (pose.sx != 1 || pose.sy != 1 || pose.sz != 1) {
            ps.scale(pose.sx, pose.sy, pose.sz);
        }
        float a = alpha * pose.alpha;
        float g = glow * pose.glow;
        if (part.vertexCount() > 0 && a > 0.003F) {
            draw(part, ps.last(), ctx, a, g);
        }
        for (RelicMesh.Part child : part.children) {
            renderPart(rig, child, part, ps, ctx, a, g);
        }
        ps.popPose();
    }

    private static void draw(RelicMesh.Part part, PoseStack.Pose pose, Ctx ctx, float alpha, float glow) {
        switch (part.layer) {
            case SOLID -> drawMesh(part, pose, ctx, ctx.buffer.getBuffer(RenderType.entityTranslucent(DETAIL)), alpha, 1, false, false, ctx.light);
            // the text shader is unlit (no directional shading), which is what self-luminous parts need
            case EMISSIVE -> drawMesh(part, pose, ctx, ctx.buffer.getBuffer(RenderType.text(DETAIL)), alpha,
                    Math.min(1.6F, glow), false, true, LightTexture.FULL_BRIGHT);
            case GLOW -> drawMesh(part, pose, ctx, ctx.buffer.getBuffer(RenderType.eyes(WHITE)), alpha, glow, true, false, LightTexture.FULL_BRIGHT);
            case RIM -> drawMesh(part, pose, ctx, ctx.buffer.getBuffer(RenderType.eyes(WHITE)), alpha, glow, true, false, LightTexture.FULL_BRIGHT);
            case HALO -> drawSprites(part, pose, ctx, ctx.buffer.getBuffer(RenderType.eyes(HALO)), alpha * glow, false);
            case SPARK -> drawSprites(part, pose, ctx, ctx.buffer.getBuffer(RenderType.eyes(SPARK)), alpha * glow, true);
        }
    }

    // Additive: colours premultiplied by alpha. Faces are emitted on both sides because these render types cull
    private static void drawMesh(RelicMesh.Part part, PoseStack.Pose pose, Ctx ctx, VertexConsumer vc, float alpha, float bright,
                                 boolean additive, boolean doubleSided, int light) {
        boolean rim = part.layer == RelicMesh.Layer.RIM;
        boolean wave = part.has(RelicMesh.FLAG_WAVE);
        boolean noise = part.has(RelicMesh.FLAG_NOISE);
        int n = part.vertexCount();
        float[] px = new float[n], py = new float[n], pz = new float[n];
        float[] w = new float[n];
        float t = ctx.time;
        for (int i = 0; i < n; i++) {
            float x = part.pos[i * 3], y = part.pos[i * 3 + 1], z = part.pos[i * 3 + 2];
            if (wave) {
                float d = (float) Math.sqrt(x * x + y * y + z * z) / Math.max(0.001F, part.extent);
                float ax = x + part.px, ay = y + part.py;
                z += part.p1 * d * (Mth.sin(ax * 0.8F - t * 0.18F + ay * 0.35F) + 0.45F * Mth.sin(ay * 1.3F - t * 0.11F));
                x += part.p1 * 0.25F * d * Mth.sin(ay * 0.9F - t * 0.13F);
            }
            if (noise) {
                float ax = x + part.px, ay = y + part.py, az = z + part.pz;
                float k = part.p2 * 16F * noise3(ax * 0.45F, ay * 0.45F, az * 0.45F, t * 0.05F) / 4F;
                x += part.nrm[i * 3] * k;
                y += part.nrm[i * 3 + 1] * k;
                z += part.nrm[i * 3 + 2] * k;
            }
            px[i] = x;
            py[i] = y;
            pz[i] = z;
            if (rim) w[i] = rimFactor(pose, ctx.view, x, y, z, part.nrm[i * 3], part.nrm[i * 3 + 1], part.nrm[i * 3 + 2], part.p1);
            else w[i] = 1;
        }
        boolean both = additive || doubleSided || part.has(RelicMesh.FLAG_DOUBLE);
        int[] q = part.quads;
        for (int k = 0; k < q.length; k += 4) {
            emit(vc, pose, part, q[k], px, py, pz, w, alpha, bright, additive, light);
            emit(vc, pose, part, q[k + 1], px, py, pz, w, alpha, bright, additive, light);
            emit(vc, pose, part, q[k + 2], px, py, pz, w, alpha, bright, additive, light);
            emit(vc, pose, part, q[k + 3], px, py, pz, w, alpha, bright, additive, light);
            if (both) {
                emit(vc, pose, part, q[k + 3], px, py, pz, w, alpha, bright, additive, light);
                emit(vc, pose, part, q[k + 2], px, py, pz, w, alpha, bright, additive, light);
                emit(vc, pose, part, q[k + 1], px, py, pz, w, alpha, bright, additive, light);
                emit(vc, pose, part, q[k], px, py, pz, w, alpha, bright, additive, light);
            }
        }
    }

    private static void emit(VertexConsumer vc, PoseStack.Pose pose, RelicMesh.Part part, int i, float[] px, float[] py, float[] pz,
                             float[] w, float alpha, float bright, boolean additive, int light) {
        int c = part.color[i];
        float a = ((c >>> 24) & 0xFF) / 255F * alpha * w[i];
        float r = ((c >> 16) & 0xFF) / 255F, g = ((c >> 8) & 0xFF) / 255F, b = (c & 0xFF) / 255F;
        if (additive) {
            float k = a * bright;
            r *= k;
            g *= k;
            b *= k;
            a = 1;
        } else if (bright != 1) {
            r = Math.min(1, r * bright);
            g = Math.min(1, g * bright);
            b = Math.min(1, b * bright);
        }
        vc.addVertex(pose, px[i], py[i], pz[i])
                .setColor(r, g, b, Mth.clamp(a, 0, 1))
                .setUv(part.uv[i * 2], part.uv[i * 2 + 1])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, part.nrm[i * 3], part.nrm[i * 3 + 1], part.nrm[i * 3 + 2]);
    }

    private static float rimFactor(PoseStack.Pose pose, View view, float x, float y, float z, float nx, float ny, float nz, float power) {
        Matrix3f nm = pose.normal();
        nm.transform(N.set(nx, ny, nz));
        float len = N.length();
        if (len < 1e-5F) return 0;
        N.div(len);
        float d;
        if (view == View.GUI) {
            d = Math.abs(N.z);
        } else {
            Matrix4f m = pose.pose();
            m.transform(P.set(x, y, z, 1));
            float l = (float) Math.sqrt(P.x * P.x + P.y * P.y + P.z * P.z);
            if (l < 1e-5F) return 0;
            d = Math.abs((N.x * -P.x + N.y * -P.y + N.z * -P.z) / l);
        }
        return (float) Math.pow(Mth.clamp(1 - d, 0, 1), power <= 0 ? 2 : power);
    }

    private static float noise3(float x, float y, float z, float t) {
        return Mth.sin(x * 1.7F + t) * Mth.sin(y * 1.3F - t * 0.7F + x * 0.4F)
                + 0.6F * Mth.sin(z * 2.1F + t * 1.3F + y * 0.8F) * Mth.sin(x * 2.4F - t * 0.9F)
                + 0.4F * Mth.sin((x + y + z) * 3.1F + t * 1.7F);
    }

    private static void viewAxes(View view) {
        if (view == View.WORLD) {
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            UP.set(camera.getUpVector());
            RIGHT.set(camera.getLeftVector()).negate();
        } else {
            RIGHT.set(1, 0, 0);
            UP.set(0, 1, 0);
        }
    }

    private static void drawSprites(RelicMesh.Part part, PoseStack.Pose pose, Ctx ctx, VertexConsumer vc, float alpha, boolean twinkle) {
        viewAxes(ctx.view);
        Matrix4f m = pose.pose();
        float unit = (float) Math.cbrt(Math.abs(m.determinant3x3()));
        float nx = RIGHT.y * UP.z - RIGHT.z * UP.y, ny = RIGHT.z * UP.x - RIGHT.x * UP.z, nz = RIGHT.x * UP.y - RIGHT.y * UP.x;
        for (int i = 0; i < part.vertexCount(); i++) {
            m.transform(P.set(part.pos[i * 3], part.pos[i * 3 + 1], part.pos[i * 3 + 2], 1));
            float size = part.uv[i * 2] * unit;
            float rot = part.uv[i * 2 + 1];
            int c = part.color[i];
            float a = ((c >>> 24) & 0xFF) / 255F * alpha;
            if (twinkle) {
                float phase = ctx.time * 0.13F + i * 2.39F + (ctx.seed % 50);
                a *= 0.35F + 0.65F * Math.max(0, Mth.sin(phase)) ;
                rot += ctx.time * 0.02F;
                size *= 0.8F + 0.25F * Mth.sin(phase);
            }
            if (a < 0.003F) continue;
            float r = ((c >> 16) & 0xFF) / 255F * a, g = ((c >> 8) & 0xFF) / 255F * a, b = (c & 0xFF) / 255F * a;
            float cs = Mth.cos(rot) * size, sn = Mth.sin(rot) * size;
            float rx = RIGHT.x * cs + UP.x * sn, ry = RIGHT.y * cs + UP.y * sn, rz = RIGHT.z * cs + UP.z * sn;
            float ux = UP.x * cs - RIGHT.x * sn, uy = UP.y * cs - RIGHT.y * sn, uz = UP.z * cs - RIGHT.z * sn;
            sprite(vc, P.x - rx - ux, P.y - ry - uy, P.z - rz - uz, 0, 1, r, g, b, nx, ny, nz);
            sprite(vc, P.x + rx - ux, P.y + ry - uy, P.z + rz - uz, 1, 1, r, g, b, nx, ny, nz);
            sprite(vc, P.x + rx + ux, P.y + ry + uy, P.z + rz + uz, 1, 0, r, g, b, nx, ny, nz);
            sprite(vc, P.x - rx + ux, P.y - ry + uy, P.z - rz + uz, 0, 0, r, g, b, nx, ny, nz);
            // back side, in case the view axes end up mirrored
            sprite(vc, P.x - rx + ux, P.y - ry + uy, P.z - rz + uz, 0, 0, r, g, b, nx, ny, nz);
            sprite(vc, P.x + rx + ux, P.y + ry + uy, P.z + rz + uz, 1, 0, r, g, b, nx, ny, nz);
            sprite(vc, P.x + rx - ux, P.y + ry - uy, P.z + rz - uz, 1, 1, r, g, b, nx, ny, nz);
            sprite(vc, P.x - rx - ux, P.y - ry - uy, P.z - rz - uz, 0, 1, r, g, b, nx, ny, nz);
        }
    }

    private static void sprite(VertexConsumer vc, float x, float y, float z, float u, float v, float r, float g, float b,
                               float nx, float ny, float nz) {
        vc.addVertex(x, y, z).setColor(r, g, b, 1F).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(nx, ny, nz);
    }

    private static void drawLightning(PoseStack ps, Ctx ctx, float time, long seed) {
        VertexConsumer vc = ctx.buffer.getBuffer(RenderType.eyes(WHITE));
        PoseStack.Pose pose = ps.last();
        long strike = (long) Math.floor((time + (seed % 97)) / RelicAnimator.STRIKE_PERIOD);
        int bolts = 1 + (int) (RelicAnimator.hash(strike, 11) * 2);
        for (int b = 0; b < bolts; b++) {
            long key = strike * 31 + b;
            float x = (RelicAnimator.hash(key, 1) - 0.5F) * 6F;
            float z = (RelicAnimator.hash(key, 2) - 0.5F) * 3F;
            float y = -0.5F;
            float bx = 0, by = 0, bz = 0;
            for (int s = 0; s < 9; s++) {
                float nx = x + (RelicAnimator.hash(key, 10 + s) - 0.5F) * 1.8F;
                float ny = y - 0.95F - RelicAnimator.hash(key, 30 + s) * 0.4F;
                float nz = z + (RelicAnimator.hash(key, 50 + s) - 0.5F) * 1.0F;
                boltSegment(vc, pose, x, y, z, nx, ny, nz, 0.75F, 0.25F, 0.45F, 1F);
                boltSegment(vc, pose, x, y, z, nx, ny, nz, 0.22F, 0.95F, 0.97F, 1F);
                if (s == 3) {
                    bx = nx;
                    by = ny;
                    bz = nz;
                }
                x = nx;
                y = ny;
                z = nz;
            }
            float dir = RelicAnimator.hash(key, 70) > 0.5F ? 1 : -1;
            for (int s = 0; s < 3; s++) {
                float nx = bx + dir * (0.7F + RelicAnimator.hash(key, 80 + s) * 0.6F);
                float ny = by - 0.8F;
                float nz = bz + (RelicAnimator.hash(key, 90 + s) - 0.5F) * 0.8F;
                boltSegment(vc, pose, bx, by, bz, nx, ny, nz, 0.5F, 0.2F, 0.35F, 0.8F);
                boltSegment(vc, pose, bx, by, bz, nx, ny, nz, 0.15F, 0.85F, 0.9F, 0.8F);
                bx = nx;
                by = ny;
                bz = nz;
            }
        }
    }

    private static void boltSegment(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1,
                                    float width, float rg, float bAlpha, float intensity) {
        float r = rg * 0.75F * intensity, g = rg * 0.85F * intensity, b = bAlpha * intensity + 0.4F * intensity;
        float h = width / 2;
        quad(vc, pose, x0 - h, y0, z0, x0 + h, y0, z0, x1 + h, y1, z1, x1 - h, y1, z1, r, g, b);
        quad(vc, pose, x0, y0, z0 - h, x0, y0, z0 + h, x1, y1, z1 + h, x1, y1, z1 - h, r, g, b);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, float r, float g, float b) {
        float[][] pts = {{ax, ay, az}, {bx, by, bz}, {cx, cy, cz}, {dx, dy, dz}};
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < 4; k++) {
                float[] p = pts[pass == 0 ? k : 3 - k];
                vc.addVertex(pose, p[0], p[1], p[2]).setColor(r, g, b, 1F).setUv(0.5F, 0.5F)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
            }
        }
    }
}
