package de.jakob.lotm.entity.client.ability_entities.red_priest_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.HunterTrapEntity;
import de.jakob.lotm.rendering.red_priest.WarFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.UUID;

public class HunterTrapRenderer extends EntityRenderer<HunterTrapEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/red_priest/hunter_trap.png");
    private static final float TEX = 64f;

    private static final float[] PLATE_TOP = {0, 0, 32, 32};
    private static final float[] PLATE_SIDE = {32, 0, 64, 4};
    private static final float[] PRIMER = {32, 4, 40, 12};
    private static final float[] PEG = {40, 4, 44, 16};
    private static final float[] PEG_TOP = {44, 4, 48, 8};
    private static final float[] ROPE = {32, 16, 64, 20};
    private static final float[] NOOSE = {32, 20, 64, 52};
    private static final float[] CALTROP = {48, 4, 56, 12};
    private static final float[] VENOM = {0, 32, 32, 64};

    private static final float OTHERS_SEE_FROM = 3.5f;
    private static final float OTHERS_SEE_FULL = 1.75f;

    public HunterTrapRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0f;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull HunterTrapEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(@NotNull HunterTrapEntity trap, float yaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int light) {
        float alpha = visibility(trap);
        if (alpha <= 0.01f) return;
        float time = trap.tickCount + partialTicks;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-trap.getYRot()));
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        switch (trap.kind()) {
            case EXPLOSIVE -> plate(c, pose, light, alpha);
            case SNARE -> snare(c, pose, light, alpha, trap, partialTicks);
            case POISON -> caltrops(c, pose, light, alpha, trap.getId());
        }
        poseStack.popPose();

        glow(trap, time, alpha, poseStack, buffers, partialTicks);
        super.render(trap, yaw, partialTicks, poseStack, buffers, light);
    }

    private static float visibility(HunterTrapEntity trap) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return 0f;
        UUID owner = trap.ownerId();
        float arming = Mth.clamp((trap.tickCount + 4) / (float) HunterTrapEntity.ARM_TICKS, 0.35f, 1f);
        if (player.getUUID().equals(owner) || player.isSpectator()) return arming;
        if (trap.sprungAt() >= 0) return 1f;
        float d = (float) Math.sqrt(player.distanceToSqr(trap));
        return 0.85f * (1f - WarFx.smooth(OTHERS_SEE_FULL, OTHERS_SEE_FROM, d));
    }

    private static void plate(VertexConsumer c, PoseStack.Pose pose, int light, float alpha) {
        int col = color(1f, 1f, 1f, alpha);
        float r = 0.4f, h = 0.06f;
        int sides = 10;
        for (int i = 0; i < sides; i++) {
            float a0 = Mth.TWO_PI * i / sides, a1 = Mth.TWO_PI * (i + 1) / sides;
            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r, x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            vertex(c, pose, 0, h, 0, uv(PLATE_TOP, 0.5f, 0.5f), col, light, 0, 1, 0);
            vertex(c, pose, x1, h, z1, uv(PLATE_TOP, 0.5f + x1 / (2 * r), 0.5f + z1 / (2 * r)), col, light, 0, 1, 0);
            vertex(c, pose, x0, h, z0, uv(PLATE_TOP, 0.5f + x0 / (2 * r), 0.5f + z0 / (2 * r)), col, light, 0, 1, 0);
            vertex(c, pose, 0, h, 0, uv(PLATE_TOP, 0.5f, 0.5f), col, light, 0, 1, 0);
            float nx = Mth.cos((a0 + a1) * 0.5f), nz = Mth.sin((a0 + a1) * 0.5f);
            float u0 = i / (float) sides, u1 = (i + 1) / (float) sides;
            vertex(c, pose, x0, 0, z0, uv(PLATE_SIDE, u0, 1), col, light, nx, 0, nz);
            vertex(c, pose, x0, h, z0, uv(PLATE_SIDE, u0, 0), col, light, nx, 0, nz);
            vertex(c, pose, x1, h, z1, uv(PLATE_SIDE, u1, 0), col, light, nx, 0, nz);
            vertex(c, pose, x1, 0, z1, uv(PLATE_SIDE, u1, 1), col, light, nx, 0, nz);
        }
        box(c, pose, -0.075f, h, -0.075f, 0.075f, h + 0.05f, 0.075f, PRIMER, PRIMER, col, light);
        box(c, pose, -0.22f, h, -0.025f, -0.09f, h + 0.025f, 0.025f, PLATE_SIDE, PLATE_SIDE, col, light);
        box(c, pose, 0.09f, h, -0.025f, 0.22f, h + 0.025f, 0.025f, PLATE_SIDE, PLATE_SIDE, col, light);
    }

    private static final float PEG_RADIUS = 0.46f;

    private static void snare(VertexConsumer c, PoseStack.Pose pose, int light, float alpha, HunterTrapEntity trap, float partialTicks) {
        int col = color(1f, 1f, 1f, alpha);
        boolean sprung = trap.sprungAt() >= 0;
        Entity victim = sprung ? trap.level().getEntity(trap.victimId()) : null;

        if (victim == null) {
            float r = 0.36f, y = 0.012f;
            vertex(c, pose, -r, y, -r, uv(NOOSE, 0, 0), col, light, 0, 1, 0);
            vertex(c, pose, -r, y, r, uv(NOOSE, 0, 1), col, light, 0, 1, 0);
            vertex(c, pose, r, y, r, uv(NOOSE, 1, 1), col, light, 0, 1, 0);
            vertex(c, pose, r, y, -r, uv(NOOSE, 1, 0), col, light, 0, 1, 0);
        }

        Vector3f[] pegTops = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            float a = Mth.HALF_PI * i + Mth.PI * 0.25f;
            float px = Mth.cos(a) * PEG_RADIUS, pz = Mth.sin(a) * PEG_RADIUS;
            float tilt = sprung ? 0.06f : 0.1f;
            float tx = px + Mth.cos(a) * tilt, tz = pz + Mth.sin(a) * tilt;
            pegTops[i] = new Vector3f(tx, 0.2f, tz);
            peg(c, pose, px, pz, tx, tz, col, light);
            if (victim == null) {
                float nr = 0.3f;
                rope(c, pose, new Vector3f(tx, 0.16f, tz), new Vector3f(Mth.cos(a) * nr, 0.02f, Mth.sin(a) * nr), 0.018f, col, light);
            }
        }

        if (victim == null) return;
        Vec3 base = trap.getPosition(partialTicks);
        Vec3 at = victim.getPosition(partialTicks).subtract(base);
        float yawRad = trap.getYRot() * Mth.DEG_TO_RAD;
        // undo the trap's yaw for the victim offset (geometry is drawn in the trap's rotated frame)
        float cos = Mth.cos(yawRad), sin = Mth.sin(yawRad);
        float vx = (float) (at.x * cos + at.z * sin), vz = (float) (-at.x * sin + at.z * cos), vy = (float) at.y;
        float width = Math.max(0.2f, victim.getBbWidth() * 0.45f);
        float legH = Math.min(0.55f, victim.getBbHeight() * 0.3f);
        float since = trap.tickCount + partialTicks - trap.sprungAt();
        float cinch = Mth.clamp(since / 4f, 0f, 1f);
        Vector3f center = new Vector3f(vx, vy, vz);
        for (int i = 0; i < 4; i++) {
            float a = Mth.HALF_PI * i + Mth.PI * 0.25f + 0.3f;
            Vector3f ankle = new Vector3f(center).add(Mth.cos(a) * width, legH * (0.35f + 0.25f * (i & 1)), Mth.sin(a) * width);
            Vector3f end = new Vector3f(pegTops[i]).lerp(ankle, cinch);
            rope(c, pose, pegTops[i], end, 0.022f, col, light);
        }
        for (int ring = 0; ring < 2; ring++) {
            float ry = legH * (0.3f + 0.35f * ring);
            float rr = Mth.lerp(cinch, width * 2.2f, width * (1.05f - 0.1f * ring));
            loop(c, pose, new Vector3f(center).add(0, ry, 0), rr, 0.03f, col, light);
        }
    }

    private static void peg(VertexConsumer c, PoseStack.Pose pose, float bx, float bz, float tx, float tz, int col, int light) {
        float w = 0.035f;
        Vector3f b = new Vector3f(bx, -0.02f, bz), t = new Vector3f(tx, 0.2f, tz);
        Vector3f[] off = {new Vector3f(-w, 0, -w), new Vector3f(w, 0, -w), new Vector3f(w, 0, w), new Vector3f(-w, 0, w)};
        for (int i = 0; i < 4; i++) {
            Vector3f o0 = off[i], o1 = off[(i + 1) % 4];
            float nx = (o0.x + o1.x), nz = (o0.z + o1.z);
            float len = Mth.sqrt(nx * nx + nz * nz);
            nx /= len;
            nz /= len;
            vertex(c, pose, b.x + o0.x, b.y, b.z + o0.z, uv(PEG, 0, 1), col, light, nx, 0, nz);
            vertex(c, pose, t.x + o0.x, t.y, t.z + o0.z, uv(PEG, 0, 0), col, light, nx, 0, nz);
            vertex(c, pose, t.x + o1.x, t.y, t.z + o1.z, uv(PEG, 1, 0), col, light, nx, 0, nz);
            vertex(c, pose, b.x + o1.x, b.y, b.z + o1.z, uv(PEG, 1, 1), col, light, nx, 0, nz);
        }
        vertex(c, pose, t.x - w, t.y, t.z - w, uv(PEG_TOP, 0, 0), col, light, 0, 1, 0);
        vertex(c, pose, t.x - w, t.y, t.z + w, uv(PEG_TOP, 0, 1), col, light, 0, 1, 0);
        vertex(c, pose, t.x + w, t.y, t.z + w, uv(PEG_TOP, 1, 1), col, light, 0, 1, 0);
        vertex(c, pose, t.x + w, t.y, t.z - w, uv(PEG_TOP, 1, 0), col, light, 0, 1, 0);
    }

    private static void rope(VertexConsumer c, PoseStack.Pose pose, Vector3f a, Vector3f b, float width, int col, int light) {
        Vector3f dir = new Vector3f(b).sub(a);
        float len = dir.length();
        if (len < 1.0e-4f) return;
        Vector3f s1 = new Vector3f(dir).cross(0, 1, 0);
        if (s1.lengthSquared() < 1.0e-6f) s1.set(1, 0, 0);
        s1.normalize(width * 0.5f);
        Vector3f s2 = new Vector3f(dir).cross(s1).normalize(width * 0.5f);
        float u1 = Math.min(1f, len / 1.5f);
        for (Vector3f s : new Vector3f[]{s1, s2}) {
            vertex(c, pose, a.x - s.x, a.y - s.y, a.z - s.z, uv(ROPE, 0, 0), col, light, 0, 1, 0);
            vertex(c, pose, a.x + s.x, a.y + s.y, a.z + s.z, uv(ROPE, 0, 1), col, light, 0, 1, 0);
            vertex(c, pose, b.x + s.x, b.y + s.y, b.z + s.z, uv(ROPE, u1, 1), col, light, 0, 1, 0);
            vertex(c, pose, b.x - s.x, b.y - s.y, b.z - s.z, uv(ROPE, u1, 0), col, light, 0, 1, 0);
        }
    }

    private static void loop(VertexConsumer c, PoseStack.Pose pose, Vector3f center, float radius, float height, int col, int light) {
        int seg = 14;
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg, a1 = Mth.TWO_PI * (i + 1) / seg;
            float x0 = center.x + Mth.cos(a0) * radius, z0 = center.z + Mth.sin(a0) * radius;
            float x1 = center.x + Mth.cos(a1) * radius, z1 = center.z + Mth.sin(a1) * radius;
            float nx = Mth.cos((a0 + a1) * 0.5f), nz = Mth.sin((a0 + a1) * 0.5f);
            float u0 = (i % 4) / 4f, u1 = u0 + 0.25f;
            vertex(c, pose, x0, center.y - height * 0.5f, z0, uv(ROPE, u0, 0), col, light, nx, 0, nz);
            vertex(c, pose, x0, center.y + height * 0.5f, z0, uv(ROPE, u0, 1), col, light, nx, 0, nz);
            vertex(c, pose, x1, center.y + height * 0.5f, z1, uv(ROPE, u1, 1), col, light, nx, 0, nz);
            vertex(c, pose, x1, center.y - height * 0.5f, z1, uv(ROPE, u1, 0), col, light, nx, 0, nz);
        }
    }

    private static void caltrops(VertexConsumer c, PoseStack.Pose pose, int light, float alpha, int seed) {
        int col = color(1f, 1f, 1f, alpha);
        float r = 0.42f, y = 0.008f;
        vertex(c, pose, -r, y, -r, uv(VENOM, 0, 0), color(1f, 1f, 1f, alpha * 0.85f), light, 0, 1, 0);
        vertex(c, pose, -r, y, r, uv(VENOM, 0, 1), color(1f, 1f, 1f, alpha * 0.85f), light, 0, 1, 0);
        vertex(c, pose, r, y, r, uv(VENOM, 1, 1), color(1f, 1f, 1f, alpha * 0.85f), light, 0, 1, 0);
        vertex(c, pose, r, y, -r, uv(VENOM, 1, 0), color(1f, 1f, 1f, alpha * 0.85f), light, 0, 1, 0);

        int count = 7;
        for (int i = 0; i < count; i++) {
            float h1 = StormFx.hash(seed * 0.37f + i * 3.1f), h2 = StormFx.hash(seed * 0.91f + i * 7.3f), h3 = StormFx.hash(seed + i * 1.7f);
            float a = Mth.TWO_PI * (i + h1 * 0.6f) / count;
            float d = i == 0 ? 0f : 0.14f + 0.22f * h2;
            caltrop(c, pose, Mth.cos(a) * d, Mth.sin(a) * d, h3 * Mth.TWO_PI, 0.085f + 0.025f * h2, col, light);
        }
    }

    private static void caltrop(VertexConsumer c, PoseStack.Pose pose, float x, float z, float spin, float size, int col, int light) {
        float cosS = Mth.cos(spin), sinS = Mth.sin(spin);
        Vector3f center = new Vector3f(x, size * 0.34f, z);
        Vector3f[] tips = {
                new Vector3f(0, 1, 0),
                new Vector3f(0.943f, -0.333f, 0),
                new Vector3f(-0.471f, -0.333f, 0.816f),
                new Vector3f(-0.471f, -0.333f, -0.816f)
        };
        for (Vector3f tip : tips) {
            float tx = tip.x * cosS - tip.z * sinS, tz = tip.x * sinS + tip.z * cosS;
            Vector3f axis = new Vector3f(tx, tip.y, tz);
            Vector3f end = new Vector3f(center).add(axis.x * size, axis.y * size, axis.z * size);
            Vector3f u = new Vector3f(axis).cross(Math.abs(axis.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0)).normalize();
            Vector3f v = new Vector3f(axis).cross(u).normalize();
            float br = size * 0.17f;
            Vector3f[] base = new Vector3f[3];
            for (int k = 0; k < 3; k++) {
                float ang = Mth.TWO_PI * k / 3f;
                base[k] = WarFx.point(center, u, v, Mth.cos(ang) * br, Mth.sin(ang) * br);
            }
            for (int k = 0; k < 3; k++) {
                Vector3f p0 = base[k], p1 = base[(k + 1) % 3];
                Vector3f n = new Vector3f(p1).sub(p0).cross(new Vector3f(end).sub(p0)).normalize();
                vertex(c, pose, p0.x, p0.y, p0.z, uv(CALTROP, 0, 1), col, light, n.x, n.y, n.z);
                vertex(c, pose, p1.x, p1.y, p1.z, uv(CALTROP, 1, 1), col, light, n.x, n.y, n.z);
                vertex(c, pose, end.x, end.y, end.z, uv(CALTROP, 0.5f, 0), col, light, n.x, n.y, n.z);
                vertex(c, pose, end.x, end.y, end.z, uv(CALTROP, 0.5f, 0), col, light, n.x, n.y, n.z);
            }
        }
    }

    private static void glow(HunterTrapEntity trap, float time, float alpha, PoseStack poseStack, MultiBufferSource buffers, float partialTicks) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.getUUID().equals(trap.ownerId()) || trap.sprungAt() >= 0) return;
        Matrix4f m = poseStack.last().pose();
        Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = trap.getPosition(partialTicks);
        Vector3f cam = new Vector3f((float) (camPos.x - at.x), (float) (camPos.y - at.y), (float) (camPos.z - at.z));
        VertexConsumer add = buffers.getBuffer(StormFx.ADD);
        boolean armed = trap.isArmed();
        switch (trap.kind()) {
            case EXPLOSIVE -> {
                float period = armed ? 24f : 6f;
                float blink = (time % period) < period * 0.25f ? 1f : 0.15f;
                StormFx.glowSprite(add, m, 0, 0.13f, 0, cam, 0.16f, WarFx.CRIMSON, 0.9f * blink * alpha);
            }
            case SNARE -> {
                float pulse = 0.5f + 0.5f * Mth.sin(time * 0.15f);
                StormFx.glowDisc(add, m, 0, 0.02f, 0, 0.45f, WarFx.BLOOD, 0.18f * pulse * alpha);
            }
            case POISON -> {
                float pulse = 0.5f + 0.5f * Mth.sin(time * 0.2f);
                StormFx.glowDisc(add, m, 0, 0.02f, 0, 0.42f, new float[]{0.35f, 0.85f, 0.2f}, 0.16f * pulse * alpha);
            }
        }
    }

    private static float[] uv(float[] region, float fu, float fv) {
        return new float[]{(region[0] + (region[2] - region[0]) * fu) / TEX, (region[1] + (region[3] - region[1]) * fv) / TEX};
    }

    private static int color(float r, float g, float b, float a) {
        return StormFx.argb(r, g, b, a);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, float x, float y, float z, float[] uv, int col, int light,
                               float nx, float ny, float nz) {
        c.addVertex(pose, x, y, z).setColor(col).setUv(uv[0], uv[1]).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, nx, ny, nz);
    }

    private static void box(VertexConsumer c, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1,
                            float[] top, float[] side, int col, int light) {
        vertex(c, pose, x0, y1, z0, uv(top, 0, 0), col, light, 0, 1, 0);
        vertex(c, pose, x0, y1, z1, uv(top, 0, 1), col, light, 0, 1, 0);
        vertex(c, pose, x1, y1, z1, uv(top, 1, 1), col, light, 0, 1, 0);
        vertex(c, pose, x1, y1, z0, uv(top, 1, 0), col, light, 0, 1, 0);

        vertex(c, pose, x0, y0, z0, uv(side, 0, 1), col, light, 0, 0, -1);
        vertex(c, pose, x0, y1, z0, uv(side, 0, 0), col, light, 0, 0, -1);
        vertex(c, pose, x1, y1, z0, uv(side, 1, 0), col, light, 0, 0, -1);
        vertex(c, pose, x1, y0, z0, uv(side, 1, 1), col, light, 0, 0, -1);

        vertex(c, pose, x1, y0, z1, uv(side, 0, 1), col, light, 0, 0, 1);
        vertex(c, pose, x1, y1, z1, uv(side, 0, 0), col, light, 0, 0, 1);
        vertex(c, pose, x0, y1, z1, uv(side, 1, 0), col, light, 0, 0, 1);
        vertex(c, pose, x0, y0, z1, uv(side, 1, 1), col, light, 0, 0, 1);

        vertex(c, pose, x0, y0, z1, uv(side, 0, 1), col, light, -1, 0, 0);
        vertex(c, pose, x0, y1, z1, uv(side, 0, 0), col, light, -1, 0, 0);
        vertex(c, pose, x0, y1, z0, uv(side, 1, 0), col, light, -1, 0, 0);
        vertex(c, pose, x0, y0, z0, uv(side, 1, 1), col, light, -1, 0, 0);

        vertex(c, pose, x1, y0, z0, uv(side, 0, 1), col, light, 1, 0, 0);
        vertex(c, pose, x1, y1, z0, uv(side, 0, 0), col, light, 1, 0, 0);
        vertex(c, pose, x1, y1, z1, uv(side, 1, 0), col, light, 1, 0, 0);
        vertex(c, pose, x1, y0, z1, uv(side, 1, 1), col, light, 1, 0, 0);
    }
}
