package de.jakob.lotm.rendering.paragon;

import java.util.List;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static de.jakob.lotm.rendering.paragon.VfxGeo.rnd;

/** All effects. Each is drawn in three passes: models, normal blending, additive glow. */
final class VfxEffects {
    static final float PI = (float) Math.PI;
    static final float TAU = PI * 2f;

    private VfxEffects() {}

    static float ease(float t) {
        return t * t * (3f - 2f * t);
    }

    /** Smooth fade-in over "in" seconds and fade-out over "out" seconds before the end. */
    static float fio(float s, float in, float out, float dur) {
        return ease(Mth.clamp(s / in, 0f, 1f)) * ease(Mth.clamp((dur - s) / out, 0f, 1f));
    }

    abstract static class Effect {
        final long start;
        final float duration; // seconds

        Effect(long start, float duration) {
            this.start = start;
            this.duration = duration;
        }

        /** Opaque geometry with depth writes (metal, locks). */
        void renderSolid(VfxCtx c, float s) {}

        /** Words. Called after the other passes. */
        void renderText(VfxCtx c, float s) {}

        /** Script words (VfxScript). Called in the alpha pass (c.addPass=false) and in the additive pass (true). */
        void renderScript(VfxCtx c, float s) {}

        void renderModel(VfxCtx c, float s) {}

        /** Release resources (textures) when the effect is removed. */
        void dispose(Minecraft mc) {}

        void renderAlpha(VfxCtx c, float s) {}

        void renderAdd(VfxCtx c, float s) {}
    }

    // ------------------------------------------------------------------ /blessing_star
    /** Stars fly and circle around the player. */
    static final class BlessingStar extends Effect {
        private final int entityId;

        BlessingStar(long start, int entityId) {
            super(start, 10f);
            this.entityId = entityId;
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            Entity e = c.mc.level.getEntity(entityId);
            if (e == null || e.isRemoved()) {
                return;
            }
            float fade = fio(s, 0.8f, 1.0f, duration);
            if (e == c.mc.player && c.mc.options.getCameraType().isFirstPerson()) {
                fade *= 0.55f; // the camera is inside the pillar - make it softer
            }
            float h = (e.getBbHeight() * 1.25f + 0.4f) * ease(Mth.clamp(s / 0.9f, 0f, 1f));
            Matrix4f m = c.begin(e.getPosition(c.partial));
            VfxStars.starField(c.vc, m, s, fade, h, 0.95f, VfxStars.LIGHT);
            c.end();
        }
    }

    // ------------------------------------------------------------------ /star_curse
    /** Dark stars fly to the enemy and then circle around it. */
    static final class StarCurse extends Effect {
        private static final int N = 34;
        private static final float FLIGHT = 1.2f;
        private final Vec3 from;
        private final int targetId;

        StarCurse(long start, Vec3 from, int targetId) {
            super(start, 7.5f);
            this.from = from;
            this.targetId = targetId;
        }

        private Entity target(VfxCtx c) {
            Entity t = c.mc.level.getEntity(targetId);
            return (t == null || t.isRemoved()) ? null : t;
        }

        private Vec3 starPos(int i, float s, Vec3 tc, float tw, float th) {
            float delay = i * 0.02f;
            float t = Mth.clamp((s - delay) / FLIGHT, 0f, 1f);
            if (t < 1f) {
                float e = ease(t);
                Vec3 base = from.lerp(tc, e);
                float k = Mth.sin(PI * e);
                float ang = s * 9f + i * 1.7f;
                float spread = 0.35f * (1f - 0.6f * e);
                return base.add(Mth.cos(ang) * spread + (rnd(i + 40) - 0.5f) * 2f * k,
                        k * (1.2f + 1.6f * rnd(i)) + Mth.sin(ang) * spread,
                        Mth.sin(ang) * spread + (rnd(i + 80) - 0.5f) * 2f * k);
            }
            float ra = Mth.clamp((s - delay - FLIGHT) / 0.6f, 0f, 1f);
            float rad = (tw * 0.85f + 0.55f) * ease(ra);
            float ang = s * (2.0f + 1.2f * rnd(i + 11)) + i * (TAU / N);
            float yo = (rnd(i + 22) - 0.5f) * th * 1.15f + Mth.sin(s * 2.2f + i) * 0.18f;
            return tc.add(Mth.cos(ang) * rad, yo, Mth.sin(ang) * rad);
        }

        private void draw(VfxCtx c, float s, boolean accent) {
            Entity t = target(c);
            if (t == null) {
                return;
            }
            Vec3 feet = t.getPosition(c.partial);
            float tw = t.getBbWidth(), th = t.getBbHeight();
            Vec3 tc = feet.add(0, th * 0.5, 0);
            float all = fio(s, 0.15f, 0.8f, duration);

            Matrix4f m = c.begin(tc);
            for (int i = 0; i < N; i++) {
                Vec3 p = starPos(i, s, tc, tw, th).subtract(tc);
                float size = 0.16f + 0.16f * rnd(i + 5);
                float tw2 = 0.6f + 0.4f * Mth.sin(s * 8f + i);
                float x = (float) p.x, y = (float) p.y, z = (float) p.z;
                if (accent) {
                    VfxGeo.glow(c.vc, m, x, y, z, size * 1.6f, 120, 50, 220, (int) (70 * all * tw2));
                    VfxGeo.sparkle(c.vc, m, x, y, z, size * 0.55f, s * 1.3f + i, 226, 170, 255, (int) (210 * all * tw2));
                } else {
                    VfxGeo.sparkle(c.vc, m, x, y, z, size, s * 1.3f + i, 64, 18, 118, (int) (235 * all * tw2));
                }
            }
            c.end();

            float ps = s - FLIGHT;
            if (ps > 0f) {
                float pf = fio(ps, 0.7f, 0.8f, duration - FLIGHT);
                float h = th * 1.35f * ease(Mth.clamp(ps / 0.9f, 0f, 1f));
                float rad = Math.max(0.55f, tw * 0.8f);
                Matrix4f m2 = c.begin(feet);
                VfxStars.starField(c.vc, m2, s, pf, h, rad, accent ? VfxStars.DARK_ACCENT : VfxStars.DARK_BASE);
                c.end();
            }
        }

        @Override
        void renderAlpha(VfxCtx c, float s) {
            draw(c, s, false);
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            draw(c, s, true);
        }
    }

    // ------------------------------------------------------------------ /solar_storm
    /**
     * A solar flare at the cursor point: a glowing disc (2 times larger than before), corona, rays,
     * prominences. Fast animation; at the end the disc shrinks, whitens and explodes in a flash.
     */
    static final class SolarStorm extends Effect {
        static final float SIZE = 4.2f;        // disc radius, blocks
        private static final float SPEED = 2.2f;     // how many times faster than the previous animation
        private static final float CHARGE_AT = 2.55f; // start of the "charging" before the explosion
        private static final float EXPLODE_AT = 3.0f; // moment of the explosion

        private final Vec3 pos;

        SolarStorm(long start, Vec3 pos) {
            super(start, 3.9f);
            this.pos = pos;
        }

        private static int mix(float t, int a, int b) {
            return (int) (a + (b - a) * t);
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(pos);
            float intro = ease(Mth.clamp(s / 0.25f, 0f, 1f));
            float charge = ease(Mth.clamp((s - CHARGE_AT) / (EXPLODE_AT - CHARGE_AT), 0f, 1f));
            float e = s - EXPLODE_AT;
            float sunA = e <= 0f ? 1f : Mth.clamp(1f - e / 0.1f, 0f, 1f);
            float tremor = charge * 0.05f * Mth.sin(s * 95f);
            float R = SIZE * (0.2f + 0.8f * intro) * (1f - 0.25f * charge) * (1f + tremor);

            // fast shock wave on appearance
            if (s < 0.6f) {
                float k = s / 0.6f;
                float rad = SIZE * 4f * ease(k);
                VfxGeo.annulusBB(vc, m, 0, 0, 0, rad * 0.8f, rad, 255, 235, 170, 0, (int) (210 * (1f - k)), 40);
            }
            if (sunA > 0.01f) {
                drawSun(vc, m, s, R, sunA, charge);
            }
            if (e > 0f) {
                drawExplosion(vc, m, e);
            }
            c.end();
        }

        private void drawSun(VertexConsumer vc, Matrix4f m, float s, float R, float a, float charge) {
            float t = s * SPEED;
            // corona and halo (they whiten by the time of the explosion)
            VfxGeo.annulusBB(vc, m, 0, 0, 0, R * 0.98f, R * 3.6f, 255, mix(charge, 140, 225), mix(charge, 30, 150),
                    (int) (150 * a), 0, 32);
            VfxGeo.annulusBB(vc, m, 0, 0, 0, R * 0.98f, R * 1.5f, 255, mix(charge, 190, 240), mix(charge, 60, 190),
                    (int) (200 * a), 0, 32);
            // rays
            for (int i = 0; i < 22; i++) {
                float ang = TAU * i / 22f + t * 0.15f;
                float len = R * (0.9f + 1.5f * rnd(i + 3)) * (0.75f + 0.25f * Mth.sin(t * 3f + i * 1.7f))
                        * (1f + 0.8f * charge);
                VfxGeo.spike(vc, m, 0, 0, 0, R * 0.96f, R + len, ang, 0.05f + 0.03f * rnd(i), 255,
                        mix(charge, 205, 245), mix(charge, 90, 200), (int) (190 * a));
            }
            // prominences
            for (int i = 0; i < 5; i++) {
                float th0 = TAU * i / 5f + 0.7f * i + t * 0.12f;
                float da = 0.5f + 0.35f * rnd(i + 9);
                float hh = R * (0.35f + 0.65f * (0.5f + 0.5f * Mth.sin(t * 1.8f + i * 1.9f)));
                VfxGeo.arcBB(vc, m, 0, 0, 0, R * 0.98f, hh, th0, da, R * 0.075f, 255, 150, 30, (int) (200 * a), 14);
                VfxGeo.arcBB(vc, m, 0, 0, 0, R * 0.98f, hh, th0 + 0.02f, da - 0.04f, R * 0.035f, 255, 238, 160,
                        (int) (235 * a), 14);
            }
            // glowing disc
            VfxGeo.discBB(vc, m, 0, 0, 0, R, 255, mix(charge, 252, 255), mix(charge, 225, 255), (int) (255 * a),
                    255, mix(charge, 196, 240), mix(charge, 70, 190), (int) (255 * a), 28);
            // sparks flying away from the disc
            for (int i = 0; i < 26; i++) {
                float tt = (t * 0.6f + rnd(i * 3 + 100)) % 1f;
                float ang = rnd(i * 3 + 101) * TAU;
                float d = R * (1.05f + tt * 2.8f);
                float px = Mth.cos(ang) * d, py = Mth.sin(ang) * d;
                float size = (0.08f + 0.12f * rnd(i * 3 + 102)) * (R / 2.1f) * 1.2f;
                VfxGeo.sparkle(vc, m, VfxGeo.lx * px + VfxGeo.ux * py, VfxGeo.ly * px + VfxGeo.uy * py,
                        VfxGeo.lz * px + VfxGeo.uz * py, size, s * 2f + i, 255, 200, 90, (int) (220 * (1f - tt) * a));
            }
        }

        /** Explosion: a blinding flash, two shock waves, rays and a sphere of sparks in all directions. */
        private void drawExplosion(VertexConsumer vc, Matrix4f m, float e) {
            float k = Mth.clamp(e / 0.8f, 0f, 1f);
            float ek = 1f - (1f - k) * (1f - k) * (1f - k); // fast start, smooth end

            // flash
            float fl = Mth.clamp(e / 0.2f, 0f, 1f);
            VfxGeo.glow(vc, m, 0, 0, 0, SIZE * (1.2f + 5.5f * ease(fl)), 255, 250, 225,
                    (int) (255 * Mth.clamp(1f - e / 0.6f, 0f, 1f)));
            VfxGeo.glow(vc, m, 0, 0, 0, SIZE * (2f + 8f * k), 255, 170, 50, (int) (150 * (1f - k)));

            // shock waves
            float r1 = SIZE * (1f + 9f * ek);
            VfxGeo.annulusBB(vc, m, 0, 0, 0, r1 * 0.86f, r1, 255, 240, 190, 0, (int) (235 * (1f - k)), 56);
            float k2 = Mth.clamp((e - 0.08f) / 0.72f, 0f, 1f);
            float ek2 = 1f - (1f - k2) * (1f - k2) * (1f - k2);
            float r2 = SIZE * (1f + 6.5f * ek2);
            VfxGeo.annulusBB(vc, m, 0, 0, 0, r2 * 0.9f, r2, 255, 170, 60, 0, (int) (170 * (1f - k2)), 48);

            // light rays
            for (int i = 0; i < 30; i++) {
                float ang = rnd(i + 200) * TAU;
                float base = SIZE * (0.4f + 2.5f * ek);
                float len = SIZE * (2f + 4f * rnd(i + 230)) * ek;
                VfxGeo.spike(vc, m, 0, 0, 0, base, base + len, ang, 0.04f + 0.04f * rnd(i + 260), 255, 225, 150,
                        (int) (230 * (1f - k)));
            }
            // sphere of sparks
            for (int i = 0; i < 60; i++) {
                float th = rnd(i * 3 + 400) * TAU;
                float ph = (float) Math.acos(2f * rnd(i * 3 + 401) - 1f);
                float dist = SIZE * (0.8f + (3f + 7f * rnd(i * 3 + 402)) * ek);
                float size = (0.22f + 0.3f * rnd(i * 3 + 403)) * (1f - 0.6f * k);
                VfxGeo.sparkle(vc, m, Mth.sin(ph) * Mth.cos(th) * dist, Mth.cos(ph) * dist,
                        Mth.sin(ph) * Mth.sin(th) * dist, size, th * 3f, 255, 215 + (int) (35 * rnd(i)), 120,
                        (int) (255 * (1f - k)));
            }
        }
    }

    // ------------------------------------------------------------------ /golem
    /** A disassembled iron golem (visual model), the parts fly in and assemble over 5 seconds. */
    static final class Golem extends Effect {
        private static final ResourceLocation TEX =
                ResourceLocation.withDefaultNamespace("textures/entity/iron_golem/iron_golem.png");
        private static final String[] NAMES = {"body", "head", "right_arm", "left_arm", "right_leg", "left_leg"};
        private static final float ASSEMBLED = 5.0f;
        private static final float LIFT = 36f; // height of the flight arc of a part (model units, 16 = one block)

        /** Lying pose: offset from the center in blocks (x, y above the ground, z) and the model rotation. */
        private static final float[][] LAY = {
                {0.0f, 0.42f, -0.9f, 1.5708f, 0.3f, 0f},    // body
                {-1.7f, 0.42f, -1.6f, 0f, 0.4f, 1.5708f},   // head
                {1.9f, 0.22f, -1.4f, 1.5708f, 0.5f, 0f},    // right arm
                {-1.9f, 0.22f, -0.1f, 1.5708f, -0.4f, 0f},  // left arm
                {1.0f, 0.25f, 0.9f, 1.5708f, 0.2f, 0f},     // right leg
                {-0.4f, 0.25f, 1.2f, 1.5708f, -0.3f, 0f},   // left leg
        };
        /** Assembly windows of each part (seconds): legs first, then the body, arms, head. */
        private static final float[][] WIN = {
                {1.2f, 3.0f}, {3.4f, 5.0f}, {2.2f, 3.9f}, {2.6f, 4.3f}, {0.2f, 1.8f}, {0.6f, 2.2f}};

        private final Vec3 pos;
        private final float yaw;
        private ModelPart[] parts;
        private float[][] init;

        Golem(long start, Vec3 pos, float yaw) {
            super(start, 7.2f);
            this.pos = pos;
            this.yaw = yaw;
        }

        private void ensureModel(Minecraft mc) {
            if (parts != null) {
                return;
            }
            ModelPart root = mc.getEntityModels().bakeLayer(ModelLayers.IRON_GOLEM);
            parts = new ModelPart[NAMES.length];
            init = new float[NAMES.length][];
            for (int i = 0; i < NAMES.length; i++) {
                ModelPart p = root.getChild(NAMES[i]);
                parts[i] = p;
                init[i] = new float[]{p.x, p.y, p.z, p.xRot, p.yRot, p.zRot};
            }
        }

        /** Pose of a part in model space: x,y,z,xRot,yRot,zRot and the assembly progress u. */
        private float[] partPose(int i, float s) {
            float[] lay = LAY[i], in = init[i];
            float w0 = WIN[i][0], w1 = WIN[i][1];
            float u = ease(Mth.clamp((s - w0) / (w1 - w0), 0f, 1f));
            float x = Mth.lerp(u, -lay[0] * 16f, in[0]);
            float y = Mth.lerp(u, (1.501f - lay[1]) * 16f, in[1]);
            float z = Mth.lerp(u, lay[2] * 16f, in[2]);
            y -= LIFT * Mth.sin(PI * u);
            // before flying, the part shudders and lifts a little
            float pre = u < 0.001f ? ease(Mth.clamp((s - (w0 - 0.45f)) / 0.45f, 0f, 1f)) : 0f;
            y -= pre * 5f + pre * 0.9f * Mth.sin(s * 48f + i);
            return new float[]{x, y, z, Mth.lerp(u, lay[3], in[3]), Mth.lerp(u, lay[4], in[4]),
                    Mth.lerp(u, lay[5], in[5]), u};
        }

        /** Offset of a part from the golem center in the world (blocks). */
        private Vec3 partWorld(float[] p) {
            float wx = -p[0] / 16f, wy = 1.501f - p[1] / 16f, wz = p[2] / 16f;
            float th = (float) Math.toRadians(-yaw);
            float cs = Mth.cos(th), sn = Mth.sin(th);
            return new Vec3(wx * cs + wz * sn, wy, -wx * sn + wz * cs);
        }

        @Override
        void renderModel(VfxCtx c, float s) {
            ensureModel(c.mc);
            float fade = fio(s, 0.5f, 0.8f, duration);
            int alpha = Mth.clamp((int) (255 * fade), 0, 255);
            if (alpha <= 3) {
                return;
            }
            int color = (alpha << 24) | 0x00FFFFFF;
            int light = LevelRenderer.getLightColor(c.mc.level, BlockPos.containing(pos.x, pos.y + 1.0, pos.z));
            RenderType rt = RenderType.entityTranslucent(TEX);
            VertexConsumer vc = c.buffers.getBuffer(rt);

            c.pose.pushPose();
            c.pose.translate(pos.x - c.cam.x, pos.y - c.cam.y, pos.z - c.cam.z);
            c.pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // facing the player
            c.pose.scale(-1f, -1f, 1f);
            c.pose.translate(0f, -1.501f, 0f);
            for (int i = 0; i < parts.length; i++) {
                float[] p = partPose(i, s);
                parts[i].setPos(p[0], p[1], p[2]);
                parts[i].setRotation(p[3], p[4], p[5]);
                parts[i].render(c.pose, vc, light, OverlayTexture.NO_OVERLAY, color);
            }
            c.pose.popPose();
            c.buffers.endBatch(rt);
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            ensureModel(c.mc);
            float fade = fio(s, 0.4f, 0.8f, duration);
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(pos);

            // rune ring on the ground
            HoloShapes.ringXZ(vc, m, 255, 215, 120, 0, 0.03f, 0, 2.25f, 2.33f, 0, TAU, (int) (150 * fade), 48);
            HoloShapes.ringXZ(vc, m, 255, 215, 120, 0, 0.03f, 0, 1.55f, 1.60f, 0, TAU, (int) (110 * fade), 40);
            for (int k = 0; k < 8; k++) {
                float a0 = s * 0.9f + k * TAU / 8f;
                HoloShapes.ringXZ(vc, m, 255, 235, 160, 0, 0.032f, 0, 1.88f, 1.98f, a0, a0 + 0.18f,
                        (int) (170 * fade), 4);
            }

            for (int i = 0; i < parts.length; i++) {
                float[] p = partPose(i, s);
                Vec3 w = partWorld(p);
                float u = p[6];
                if (u > 0.001f && u < 0.999f) { // a part in flight - glints and glow
                    for (int j = 0; j < 3; j++) {
                        float ang = s * 6f + j * TAU / 3f + i;
                        VfxGeo.sparkle(vc, m, (float) w.x + Mth.cos(ang) * 0.35f, (float) w.y + 0.2f + 0.15f * j,
                                (float) w.z + Mth.sin(ang) * 0.35f, 0.16f, s * 3f + j, 255, 235, 170,
                                (int) (230 * fade));
                    }
                    VfxGeo.glow(vc, m, (float) w.x, (float) w.y, (float) w.z, 0.7f, 255, 210, 110, (int) (110 * fade));
                }
                float lt = s - WIN[i][1]; // flash when a part is installed
                if (lt > 0f && lt < 0.35f) {
                    float k = lt / 0.35f;
                    VfxGeo.glow(vc, m, (float) w.x, (float) w.y, (float) w.z, 0.5f + 2.2f * k, 255, 225, 150,
                            (int) (170 * (1f - k)));
                    for (int j = 0; j < 5; j++) {
                        float ang = j * TAU / 5f + i;
                        VfxGeo.sparkle(vc, m, (float) w.x + Mth.cos(ang) * k * 0.9f, (float) w.y + 0.1f,
                                (float) w.z + Mth.sin(ang) * k * 0.9f, 0.14f * (1f - k) + 0.03f, ang, 255, 240, 190,
                                (int) (230 * (1f - k)));
                    }
                }
            }
            // final flash when the golem is assembled
            float ft = s - ASSEMBLED;
            if (ft > 0f && ft < 0.8f) {
                float k = ft / 0.8f;
                VfxGeo.glow(vc, m, 0, 1.4f, 0, 1.2f + 2.2f * k, 255, 235, 170, (int) (210 * (1f - k)));
                float rr = 1f + 4.5f * k;
                HoloShapes.ringXZ(vc, m, 255, 230, 150, 0, 0.04f, 0, rr - 0.12f, rr, 0, TAU, (int) (220 * (1f - k)), 48);
            }
            c.end();
        }
    }

    // ------------------------------------------------------------------ /absorb
    /** A green aura line flies forward to an obstacle. */
    static final class AbsorbBeam extends Effect {
        private static final float SPEED = 30f; // blocks per second
        private static final float TAIL = 3.2f; // tail length

        private final Vec3 start;
        private final Vec3 dir;
        private final float len;

        AbsorbBeam(long st, Vec3 a, Vec3 b) {
            super(st, Math.max(0.15f, (float) a.distanceTo(b) / SPEED) + TAIL / SPEED + 0.7f);
            Vec3 d = b.subtract(a);
            double l = d.length();
            this.start = a;
            this.len = (float) l;
            this.dir = l < 1e-4 ? new Vec3(0, 0, 1) : d.scale(1.0 / l);
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(start);
            float dx = (float) dir.x, dy = (float) dir.y, dz = (float) dir.z;
            float dist = s * SPEED;
            float head = Math.min(len, dist);
            float tail = Math.max(0f, Math.min(len, dist - TAIL));

            Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 u = dir.cross(up).normalize();
            Vec3 v = dir.cross(u);

            if (head - tail > 0.02f) {
                int n = 16;
                for (int i = 0; i < n; i++) {
                    float f0 = (float) i / n, f1 = (float) (i + 1) / n;
                    float d0 = tail + (head - tail) * f0, d1 = tail + (head - tail) * f1;
                    float al0 = f0 * f0, al1 = f1 * f1;
                    VfxGeo.streak(vc, m, dx * d0, dy * d0, dz * d0, dx * d1, dy * d1, dz * d1,
                            0.05f + 0.13f * f0, 0.05f + 0.13f * f1, 40, 255, 100, (int) (95 * al0), (int) (95 * al1));
                    VfxGeo.streak(vc, m, dx * d0, dy * d0, dz * d0, dx * d1, dy * d1, dz * d1,
                            0.025f + 0.065f * f0, 0.025f + 0.065f * f1, 110, 255, 150, (int) (170 * al0), (int) (170 * al1));
                    VfxGeo.streak(vc, m, dx * d0, dy * d0, dz * d0, dx * d1, dy * d1, dz * d1,
                            0.012f + 0.03f * f0, 0.012f + 0.03f * f1, 232, 255, 240, (int) (245 * al0), (int) (245 * al1));
                }
                // two spiral strands of the aura
                for (int k = 0; k < 2; k++) {
                    float px = 0, py = 0, pz = 0, pf = 0;
                    for (int i = 0; i <= 24; i++) {
                        float f = (float) i / 24;
                        float d = tail + (head - tail) * f;
                        float phi = d * 2.6f + s * 16f + k * PI;
                        float rr = 0.16f * (0.3f + 0.7f * f);
                        float cs = Mth.cos(phi), sn = Mth.sin(phi);
                        float qx = dx * d + (float) (u.x * cs + v.x * sn) * rr;
                        float qy = dy * d + (float) (u.y * cs + v.y * sn) * rr;
                        float qz = dz * d + (float) (u.z * cs + v.z * sn) * rr;
                        if (i > 0) {
                            VfxGeo.streak(vc, m, px, py, pz, qx, qy, qz, 0.022f, 0.022f, 90, 255, 150,
                                    (int) (190 * pf), (int) (190 * f));
                        }
                        px = qx; py = qy; pz = qz; pf = f;
                    }
                }
                // sparks along the tail
                for (int i = 0; i < 10; i++) {
                    float f = rnd(i * 3 + 1);
                    float d = tail + (head - tail) * f;
                    float ang = rnd(i * 3 + 2) * TAU + s * 4f;
                    float off = 0.1f + 0.25f * rnd(i * 3 + 3);
                    float cs = Mth.cos(ang), sn = Mth.sin(ang);
                    VfxGeo.sparkle(vc, m, dx * d + (float) (u.x * cs + v.x * sn) * off,
                            dy * d + (float) (u.y * cs + v.y * sn) * off,
                            dz * d + (float) (u.z * cs + v.z * sn) * off,
                            0.07f + 0.1f * rnd(i * 3 + 4), s * 5f + i, 150, 255, 190, (int) (200 * (0.4f + 0.6f * f)));
                }
            }
            // glow at the tip
            if (dist < len) {
                VfxGeo.glow(vc, m, dx * head, dy * head, dz * head, 0.55f, 60, 255, 120, 130);
                VfxGeo.sparkle(vc, m, dx * head, dy * head, dz * head, 0.55f, s * 6f, 190, 255, 210, 235);
            }
            // flash at the hit point
            float tArr = len / SPEED;
            if (s > tArr) {
                float bt = s - tArr;
                float k = Mth.clamp(bt / 0.7f, 0f, 1f);
                float ex = dx * len, ey = dy * len, ez = dz * len;
                VfxGeo.glow(vc, m, ex, ey, ez, 0.5f + 0.9f * k, 60, 255, 120, (int) (140 * (1f - k)));
                float rr = bt * 3.2f;
                VfxGeo.annulusBB(vc, m, ex, ey, ez, rr * 0.85f, rr + 0.02f, 90, 255, 140, 0, (int) (190 * (1f - k)), 24);
                for (int i = 0; i < 14; i++) {
                    float th = rnd(i * 3 + 50) * TAU;
                    float ph = (float) Math.acos(2f * rnd(i * 3 + 51) - 1f);
                    float dd = bt * (2.5f + 3f * rnd(i * 3 + 52));
                    VfxGeo.sparkle(vc, m, ex + Mth.sin(ph) * Mth.cos(th) * dd, ey + Mth.cos(ph) * dd,
                            ez + Mth.sin(ph) * Mth.sin(th) * dd, 0.12f * (1f - k) + 0.03f, th, 190, 255, 210,
                            (int) (230 * (1f - k)));
                }
            }
            c.end();
        }
    }

    // ------------------------------------------------------------------ /crystal_life
    /** A soft green aura dome of radius 7.5 blocks (15x15, 3 times larger than before), barely noticeable. */
    static final class CrystalDome extends Effect {
        static final float RADIUS = 7.5f;
        private final Vec3 pos;

        CrystalDome(long start, Vec3 pos) {
            super(start, 9f);
            this.pos = pos;
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            float grow = ease(Mth.clamp(s / 1.4f, 0f, 1f));
            float fade = ease(Mth.clamp((duration - s) / 1.5f, 0f, 1f));
            float r = RADIUS * grow;
            if (r < 0.2f) {
                return;
            }
            float a = fade * (0.85f + 0.15f * Mth.sin(s * 1.6f)); // light "breathing"
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(pos);

            // three nested transparent shells: glow only at the edges of the silhouette
            for (int k = 0; k < 3; k++) {
                float sc = 1f - 0.06f * k;
                VfxGeo.shell(vc, m, 0, 0, 0, r * sc, r * sc, r * sc, 0f, PI / 2f, 10, 28, 90, 255, 170,
                        (int) (2 * a), (int) (22 * a * (1f - 0.2f * k)), 0, false, s, 0);
            }
            // soft light on the ground: from a transparent center to the edge
            HoloShapes.beam(vc, m, 90, 255, 170, 0.03f, 0.03f, r * 0.15f, r * 0.98f, 0, (int) (34 * a), 40);
            HoloShapes.beam(vc, m, 120, 255, 190, 0.03f, 0.03f, r * 0.9f, r, 0, (int) (48 * a), 48);
            // waves spreading over the ground
            for (int k = 0; k < 2; k++) {
                float ph = (s * 0.25f + k * 0.5f) % 1f;
                float rr = r * ph;
                HoloShapes.beam(vc, m, 110, 255, 180, 0.035f, 0.035f, rr * 0.9f, rr, 0, (int) (40 * a * (1f - ph)), 40);
            }
            // soft stretched streaks of the aura
            for (int k = 0; k < 4; k++) {
                float ph = (s * 0.12f + k / 4f) % 1f;
                float y0 = ph * r * 0.6f;
                float rr = Mth.sqrt(Math.max(0.01f, r * r - y0 * y0)) * 0.985f;
                float env = Mth.sin(PI * ph);
                VfxGeo.swoosh(vc, m, rr, y0, r * 0.3f, s * 0.5f + k * TAU / 4f, 1.2f, r * 0.10f,
                        100, 255, 170, (int) (34 * a * env), 16);
            }
            // light sparks slowly rising inside
            for (int i = 0; i < 30; i++) {
                float ang = rnd(i * 4 + 1) * TAU;
                float rr = r * 0.9f * Mth.sqrt(rnd(i * 4 + 2));
                float y = ((s * 0.08f + rnd(i * 4 + 3)) % 1f) * r * 0.8f;
                float tw = 0.5f + 0.5f * Mth.sin(s * 3f + i * 2.1f);
                float x = Mth.cos(ang) * rr, z = Mth.sin(ang) * rr;
                VfxGeo.sparkle(vc, m, x, y, z, 0.12f + 0.12f * rnd(i * 4 + 4), s * 0.5f + i, 170, 255, 210,
                        (int) (110 * a * tw));
                VfxGeo.glow(vc, m, x, y, z, 0.5f, 90, 255, 170, (int) (18 * a * tw));
            }
            c.end();
        }
    }

    // ------------------------------------------------------------------ /absorb_life
    /** A green aura around each creature in the list, 2 seconds. */
    static final class AbsorbLife extends Effect {
        private final List<Integer> ids;

        AbsorbLife(long start, List<Integer> ids) {
            super(start, 2.0f);
            this.ids = ids;
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            float fade = fio(s, 0.25f, 0.5f, duration);
            VertexConsumer vc = c.vc;
            for (int id : ids) {
                Entity e = c.mc.level.getEntity(id);
                if (e == null || e.isRemoved()) {
                    continue;
                }
                if (e == c.mc.player && c.mc.options.getCameraType().isFirstPerson()) {
                    continue; // the camera is inside the aura - do not draw
                }
                float w = e.getBbWidth(), h = e.getBbHeight();
                float rx = w * 0.8f + 0.2f, ry = h * 0.62f + 0.15f, cy = h * 0.5f;
                float pulse = 0.85f + 0.15f * Mth.sin(s * 9f + id);
                Matrix4f m = c.begin(e.getPosition(c.partial));
                for (int k = 0; k < 3; k++) {
                    float sc = 1f - 0.12f * k;
                    VfxGeo.shell(vc, m, 0, cy, 0, rx * sc, ry * sc, rx * sc, -PI / 2f, PI / 2f, 6, 14,
                            60, 255, 120, (int) (7 * fade * pulse), (int) (44 * fade * pulse), 0, false, s, id);
                }
                for (int k = 0; k < 2; k++) { // rings rising along the body
                    float y = ((s * 0.9f + k * 0.5f) % 1f) * h;
                    float dyc = (y - cy) / ry;
                    float rr = rx * Mth.sqrt(Math.max(0f, 1f - dyc * dyc));
                    float env = Mth.sin(PI * y / h);
                    HoloShapes.ringXZ(vc, m, 130, 255, 160, 0, y, 0, rr - 0.02f, rr + 0.035f, 0, TAU,
                            (int) (190 * fade * env), 24);
                }
                for (int i = 0; i < 7; i++) { // sparks rising upward
                    float ang = s * 2f + rnd(i * 3 + id) * TAU;
                    float y = ((s * 0.8f + rnd(i * 3 + id + 1)) % 1f) * h;
                    float rr = rx * (0.7f + 0.4f * rnd(i * 3 + id + 2));
                    float tw = 0.5f + 0.5f * Mth.sin(s * 8f + i * 2f);
                    VfxGeo.sparkle(vc, m, Mth.cos(ang) * rr, y, Mth.sin(ang) * rr, 0.06f + 0.08f * rnd(i + id),
                            s * 2f + i, 170, 255, 200, (int) (220 * fade * tw));
                }
                c.end();
            }
        }
    }
}
