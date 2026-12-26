package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.beyonders.abilities.darkness.handlers.SwordOfDarknessTiming;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static de.jakob.lotm.rendering.effectRendering.impl.BoneSwordsOfDarknessEffect.ATLAS;
import static de.jakob.lotm.rendering.effectRendering.impl.BoneSwordsOfDarknessEffect.CELLS;

public class DarknessWorldCutEffect extends ActiveEffect {
    private static final int MAX_MOTES = 70;
    private static final int LENS_SECTIONS = 8;
    private static final int WAKE_SECTIONS = 12;

    private static final class Mote {
        Vec3 pos, prev, vel;
        float size;
        int life, maxLife, cell;
        float alpha;
    }

    private final Random rng = new Random();
    private final List<Mote> motes = new ArrayList<>();
    private boolean inited, landedSpawned;
    private Vec3 start, end, dir, lateral, slashUp;
    private double travel;
    private float travelTicks;
    private float lastPartial;

    public DarknessWorldCutEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private void init() {
        if (inited) return;
        inited = true;
        start = getStartPos();
        end = getEndPos();
        Vec3 d = end.subtract(start);
        travel = Math.max(1, d.length());
        dir = d.scale(1 / travel);
        Vec3 lat = dir.cross(new Vec3(0, 1, 0));
        lateral = lat.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : lat.normalize();
        slashUp = lateral.cross(dir).normalize();
        travelTicks = (float) (travel / SwordOfDarknessTiming.SLASH_SPEED);
    }

    @Override
    public void update(PoseStack poseStack, float partialTick) {
        lastPartial = partialTick;
        super.update(poseStack, partialTick);
    }

    @Override
    public void tick() {
        super.tick();
        init();
        float t = currentTick;
        float dist = (float) Math.min(travel, SwordOfDarknessTiming.SLASH_SPEED * t);
        Vec3 center = start.add(dir.scale(dist));
        double hh = SwordOfDarknessTiming.SLASH_HALF_HEIGHT;
        if (t < travelTicks) {
            for (int i = 0; i < 3 && motes.size() < MAX_MOTES; i++) {
                Mote m = new Mote();
                m.pos = center.add(slashUp.scale((rng.nextDouble() * 2 - 1) * hh)).add(lateral.scale(rng.nextGaussian() * 0.3));
                m.prev = m.pos;
                m.vel = lateral.scale(rng.nextGaussian() * 0.04).add(0, rng.nextGaussian() * 0.012, 0).add(dir.scale(0.02));
                m.size = 0.08f + rng.nextFloat() * 0.08f;
                m.maxLife = m.life = 12 + rng.nextInt(10);
                m.cell = 6;
                m.alpha = 0.35f;
                motes.add(m);
            }
        } else if (!landedSpawned) {
            landedSpawned = true;
            for (int i = 0; i < 30 && motes.size() < MAX_MOTES + 20; i++) {
                Mote m = new Mote();
                m.pos = end.add(slashUp.scale((rng.nextDouble() * 2 - 1) * hh * 0.9));
                m.prev = m.pos;
                double ang = rng.nextDouble() * Math.PI * 2, sp = 0.04 + rng.nextDouble() * 0.09;
                m.vel = new Vec3(Math.cos(ang) * sp, (rng.nextDouble() - 0.5) * 0.03, Math.sin(ang) * sp);
                m.size = 0.1f + rng.nextFloat() * 0.12f;
                m.maxLife = m.life = 16 + rng.nextInt(12);
                m.cell = 6;
                m.alpha = 0.4f;
                motes.add(m);
            }
            for (int i = 0; i < 4; i++) {
                Mote m = new Mote();
                m.pos = end.add(lateral.scale((rng.nextDouble() - 0.5) * 1.2)).add(slashUp.scale((rng.nextDouble() - 0.5) * 6));
                m.prev = m.pos;
                m.vel = new Vec3(rng.nextGaussian() * 0.004, 0.012, rng.nextGaussian() * 0.004);
                m.size = 0.2f;
                m.maxLife = m.life = 46;
                m.cell = rng.nextFloat() < 0.4f ? 4 : 1 + rng.nextInt(3);
                m.alpha = 0.9f;
                motes.add(m);
            }
        }
        for (var it = motes.iterator(); it.hasNext(); ) {
            Mote m = it.next();
            m.prev = m.pos;
            m.pos = m.pos.add(m.vel);
            m.vel = m.vel.scale(0.94);
            if (--m.life <= 0) it.remove();
        }
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        renderPass(poseStack, tick, false);
        renderPass(poseStack, tick, true);
    }

    private void renderPass(PoseStack poseStack, float tick, boolean glowPass) {
        init();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer dark = glowPass ? null : buffers.getBuffer(RenderType.entityTranslucent(ATLAS));
        VertexConsumer glow = glowPass ? buffers.getBuffer(RenderType.entityTranslucentEmissive(ATLAS)) : null;
        Matrix4f m = poseStack.last().pose();
        var cam = mc.gameRenderer.getMainCamera();
        Vector3f camRight = new Vector3f(cam.getLeftVector()).negate();
        Vector3f camUp = new Vector3f(cam.getUpVector());
        float partial = Mth.clamp(lastPartial, 0f, 1f);

        double hh = SwordOfDarknessTiming.SLASH_HALF_HEIGHT;
        double dist = Math.min(travel, SwordOfDarknessTiming.SLASH_SPEED * tick);
        boolean landed = tick >= travelTicks;
        float since = landed ? tick - travelTicks : -1;
        Vec3 up = slashUp;
        int light = 0xF000F0;
        Vec3 n = up;
        float u = 0.5f / CELLS;

        if (!landed || since < 6) {
            float collapse = landed ? 1f - since / 6f : 1f;
            Vec3 center = start.add(dir.scale(dist));

            double L = Math.min(dist, 22);
            for (int k = 0; k < WAKE_SECTIONS; k++) {
                double s0 = dist - L * k / WAKE_SECTIONS, s1 = dist - L * (k + 1) / WAKE_SECTIONS;
                double h0 = hh * Math.pow(1 - k / (double) WAKE_SECTIONS, 0.8), h1 = hh * Math.pow(1 - (k + 1) / (double) WAKE_SECTIONS, 0.8);
                Vec3 c0 = start.add(dir.scale(s0)), c1 = start.add(dir.scale(s1));
                float a = 0.6f * (1 - k / (float) WAKE_SECTIONS) * collapse;
                if (!glowPass) BoneSwordsOfDarknessEffect.quad(dark, m, c0.add(up.scale(h0)), c0.subtract(up.scale(h0)), c1.subtract(up.scale(h1)), c1.add(up.scale(h1)),
                        0.01f, 0.01f, 0.03f, a, u, 0.5f, light, n);
            }

            if (!glowPass) lens(dark, m, center, lateral, slashUp, 1.5f * collapse, 0.01f, 0.01f, 0.03f, 0.95f, light, u);
            if (glowPass) lens(glow, m, center, lateral, slashUp, 0.5f * collapse, 0.72f, 0.66f, 1f, 0.85f, light, u);
        }

        if (landed) {
            float g = Mth.clamp(since / 4f, 0f, 1f);
            float close = Mth.clamp((since - 14f) / 22f, 0f, 1f);
            float w = 2.2f * (1 - (1 - g) * (1 - g) * (1 - g)) * (1 - close) + 0.02f;
            float a = 1f - 0.7f * close;
            if (since < 40) {
                if (!glowPass) lens(dark, m, end, lateral, slashUp, w, 0.01f, 0.01f, 0.03f, 0.95f * a, light, u);
                if (!glowPass) lens(dark, m, end, dir, slashUp, w * 0.6f, 0.01f, 0.01f, 0.03f, 0.9f * a, light, u);
                if (glowPass) lens(glow, m, end, lateral, slashUp, w * 0.28f, 0.72f, 0.66f, 1f, 0.8f * a, light, u);
                if (glowPass) lens(glow, m, end, dir, slashUp, w * 0.2f, 0.72f, 0.66f, 1f, 0.7f * a, light, u);
            }
        }

        for (Mote mo : motes) {
            float age = 1f - mo.life / (float) mo.maxLife;
            Vec3 p = mo.prev.lerp(mo.pos, partial);
            if (mo.cell == 6) {
                if (glowPass) continue;
                float a = (float) Math.sin(Math.PI * Mth.clamp(age, 0f, 1f)) * mo.alpha;
                float sz = mo.size * (0.8f + 0.9f * age);
                BoneSwordsOfDarknessEffect.billboard(dark, m, p, camRight, camUp, sz, sz, 6, 0f, 0f, 0f, a, light);
            } else {
                if (!glowPass) continue;
                float a = Math.min(Mth.clamp(age / 0.18f, 0f, 1f), Mth.clamp((1f - age) / 0.45f, 0f, 1f)) * mo.alpha;
                float sz = mo.size + 0.12f * age;
                boolean horror = mo.cell == 4;
                BoneSwordsOfDarknessEffect.billboard(glow, m, p, camRight, camUp, sz, sz, mo.cell,
                        horror ? 1f : 0.92f, horror ? 0.92f : 0.97f, horror ? 0.92f : 1f, a, light);
            }
        }
        buffers.endBatch(glowPass ? RenderType.entityTranslucentEmissive(ATLAS) : RenderType.entityTranslucent(ATLAS));
    }

    private static void lens(VertexConsumer vc, Matrix4f m, Vec3 center, Vec3 across, Vec3 up, float wmax,
                             float r, float g, float b, float alpha, int light, float u) {
        if (wmax <= 0.001f || alpha <= 0.01f) return;
        double hh = SwordOfDarknessTiming.SLASH_HALF_HEIGHT;
        Vec3 n = up;
        for (int j = 0; j < LENS_SECTIONS; j++) {
            double y0 = -hh + 2 * hh * j / LENS_SECTIONS, y1 = -hh + 2 * hh * (j + 1) / LENS_SECTIONS;
            double w0 = wmax * Math.pow(Math.max(0, 1 - (y0 / hh) * (y0 / hh)), 0.5);
            double w1 = wmax * Math.pow(Math.max(0, 1 - (y1 / hh) * (y1 / hh)), 0.5);
            Vec3 a = center.add(across.scale(w0)).add(up.scale(y0)), bb = center.subtract(across.scale(w0)).add(up.scale(y0));
            Vec3 c = center.subtract(across.scale(w1)).add(up.scale(y1)), d = center.add(across.scale(w1)).add(up.scale(y1));
            BoneSwordsOfDarknessEffect.quad(vc, m, a, bb, c, d, r, g, b, alpha, u, 0.5f, light, n);
        }
    }
}
