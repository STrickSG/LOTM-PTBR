package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.darkness.SwordOfDarknessTiming;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.util.data.EntityLocation;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BoneSwordsOfDarknessEffect extends ActiveEffect {
    public static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/effect/darkness_ooze.png");
    public static final ModelResourceLocation SWORD_MODEL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "item/bone_sword_of_darkness"));

    private static final ItemStack RENDER_STACK = new ItemStack(net.minecraft.world.item.Items.BONE);

    private static final int DRIPS = 12;
    private static final int MAX_MIST = 90;
    private static final int MAX_DROPS = 40;
    private static final int MAX_SIGILS = 14;
    private static final int NODES = 6;
    private static final int STATIONS = 22;
    private static final int RING = 12;
    private static final float SWORD_SCALE = 1.15f;
    static final int CELLS = 8;

    private static final int RISE_TICKS = 12;
    private static final int DISSOLVE_TICKS = 22;

    private final Random rng = new Random();
    private final Sword[] swords = new Sword[]{new Sword(1)};
    private final List<Drop> drops = new ArrayList<>();
    private final List<Puff> mist = new ArrayList<>();
    private final List<Sigil> sigils = new ArrayList<>();

    private float smoothYaw, prevSmoothYaw;
    private boolean yawInit;
    private float lastPartial;
    private float endTick = -1;
    private float chargeStart = -1;
    private float fireTick = -1;
    private float raiseLevel, prevRaise, chopLevel, prevChop;
    private boolean returning;
    private float engulf;
    private float fp, prevFp;
    private static final int STREAMS = 24;
    private final float[] streamAng = new float[STREAMS], streamRad = new float[STREAMS],
            streamDelay = new float[STREAMS], streamSwirl = new float[STREAMS];
    private final List<Puddle> puddles = new ArrayList<>();
    private final List<Drop> pendingDrops = new ArrayList<>();

    private static final java.util.Map<Integer, BoneSwordsOfDarknessEffect> LIVE = new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean hasActiveSwords(int entityId) {
        BoneSwordsOfDarknessEffect fx = LIVE.get(entityId);
        return fx != null && fx.endTick < 0;
    }

    public static void beginCharge(int entityId) {
        BoneSwordsOfDarknessEffect fx = LIVE.get(entityId);
        if (fx == null || fx.endTick >= 0) return;
        fx.chargeStart = fx.currentTick;
        fx.fireTick = -1;
        fx.returning = false;
    }

    public static void fire(int entityId) {
        BoneSwordsOfDarknessEffect fx = LIVE.get(entityId);
        if (fx == null || fx.endTick >= 0 || fx.fireTick >= 0) return;
        if (fx.chargeStart < 0) fx.chargeStart = fx.currentTick - SwordOfDarknessTiming.CHARGE_TICKS;
        fx.fireTick = fx.currentTick;
        fx.burstAtSwords();
    }

    @Override
    public void cancel() {
        if (endTick < 0) endTick = currentTick + DISSOLVE_TICKS;
    }

    @Override
    public boolean isFinished() {
        boolean done = endTick >= 0 && currentTick >= endTick;
        if (done) { Entity e = entity(); if (e != null) LIVE.remove(e.getId(), this); }
        return done;
    }

    private float remaining(float t) { return endTick < 0 ? 1e9f : endTick - t; }

    public BoneSwordsOfDarknessEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
        Entity self = entity();
        if (self != null) LIVE.put(self.getId(), this);
        for (Sword s : swords) {
            for (int i = 0; i < DRIPS; i++) s.drips[i] = new Drip(0.1f + 0.85f * (i + rng.nextFloat() * 0.6f) / DRIPS);
        }
        for (int i = 0; i < STREAMS; i++) {
            streamAng[i] = (float) (i * Math.PI * 2 / STREAMS + rng.nextFloat() * 0.2f);
            streamRad[i] = 2.5f + rng.nextFloat() * 5.5f;
            streamDelay[i] = 1 + rng.nextFloat() * 13f;
            streamSwirl[i] = 1.2f + rng.nextFloat() * 1.2f;
        }
    }

    private Entity entity() {
        return location instanceof EntityLocation el ? el.getEntity() : null;
    }

    private record Frame(Vec3 pivot, Vector3f axis, Vector3f normal, float scale) {}

    private Frame frame(Sword sw, float t, float partial) {
        Entity e = entity();
        Vec3 base = e == null ? location.getPosition() : e.getPosition(partial);
        float yaw = (float) Math.toRadians(Mth.rotLerp(partial, prevSmoothYaw, smoothYaw));
        Vector3f fwd = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vector3f right = new Vector3f(-Mth.cos(yaw), 0, -Mth.sin(yaw));

        float appear = ease(Mth.clamp(t / RISE_TICKS, 0f, 1f));
        float dissolve = Mth.clamp(remaining(t) / DISSOLVE_TICKS, 0f, 1f);
        float fpb = Mth.lerp(partial, prevFp, fp);

        float bob = Mth.sin(t * 0.11f + sw.side * 1.7f) * 0.06f;
        Vector3f base3 = new Vector3f((float) base.x, (float) base.y, (float) base.z);

        Vector3f pos = new Vector3f(base3);
        pos.add(0, Mth.lerp(fpb, 1.0f, 1.2f) - (1 - appear) * 0.9f + bob, 0);
        pos.add(new Vector3f(fwd).mul(Mth.lerp(fpb, 1.3f, 1.75f)));
        pos.add(new Vector3f(right).mul(sw.side * Mth.lerp(fpb, 1.3f, 1.0f)));
        float tilt = (float) Math.toRadians(52);
        Vector3f axis = new Vector3f(right).mul(sw.side * Mth.sin(tilt)).add(0, Mth.cos(tilt), 0).add(new Vector3f(fwd).mul(0.15f)).normalize();
        Vector3f n = new Vector3f(right).mul(sw.side);

        float raise = ease(Mth.lerp(partial, prevRaise, raiseLevel));
        float chop = ease(Mth.lerp(partial, prevChop, chopLevel));
        if (raise > 0) {
            Vector3f rPos = new Vector3f(base3).add(0, Mth.lerp(fpb, 2.9f, 1.75f) + bob * 0.5f, 0)
                    .add(new Vector3f(fwd).mul(Mth.lerp(fpb, 0.25f, 1.4f)))
                    .add(new Vector3f(right).mul(0f));
            Vector3f rAxis = new Vector3f(0, 1, 0).add(new Vector3f(fwd).mul(0.12f)).normalize();
            Vector3f rN = new Vector3f(fwd);
            pos.lerp(rPos, raise);
            axis.lerp(rAxis, raise).normalize();
            n.lerp(rN, raise);
            if (chop > 0) {
                Vector3f cPos = new Vector3f(rPos).add(new Vector3f(fwd).mul(1.3f)).add(0, -0.9f, 0);
                Vector3f cAxis = new Vector3f(fwd).mul(0.9f).add(0, -0.4f, 0).normalize();
                Vector3f cN = new Vector3f(right).mul(sw.side);
                pos.lerp(cPos, chop);
                axis.lerp(cAxis, chop).normalize();
                n.lerp(cN, chop);
            }
        }
        n.sub(new Vector3f(axis).mul(n.dot(axis))).normalize();

        float scale = SWORD_SCALE * Mth.lerp(fpb, 1f, 0.55f) * appear * dissolve;
        return new Frame(new Vec3(pos.x, pos.y, pos.z), axis, n, scale);
    }

    private static float approach(float value, float target, float step) {
        if (value < target) return Math.min(target, value + step);
        return Math.max(target, value - step);
    }

    private static float ease(float x) { return 1 - (1 - x) * (1 - x) * (1 - x); }

    private static float bladeCx(float s) { return Mth.lerp(s, 8.1f, 9.05f) - 8f; }
    private static float bladeHx(float s) { return Mth.lerp(s, 1.7f, 0.95f); }
    private static float bladeHz(float s) { return Mth.lerp(s, 0.5f, 0.25f); }
    private static float bladeY(float s) { return Mth.lerp(s, 7.4f, 28.6f) - 13f; }

    private static Vector3f[] basis(Frame f) {
        Vector3f y = new Vector3f(f.axis);
        Vector3f z = new Vector3f(f.normal);
        Vector3f x = new Vector3f(y).cross(z).normalize();
        return new Vector3f[]{x, y, z};
    }

    private Vec3 local(Frame f, Vector3f[] b, float mx, float my, float mz) {
        float k = f.scale / 16f;
        Vector3f v = new Vector3f(b[0]).mul(mx * k).add(new Vector3f(b[1]).mul(my * k)).add(new Vector3f(b[2]).mul(mz * k));
        return new Vec3(f.pivot.x + v.x, f.pivot.y + v.y, f.pivot.z + v.z);
    }

    @Override
    public void tick() {
        super.tick();
        Entity e = entity();
        if (e != null) {
            if (!e.isAlive()) { cancel(); return; }
            float target = e.getYRot();
            if (!yawInit) { smoothYaw = target; yawInit = true; }
            prevSmoothYaw = smoothYaw;
            smoothYaw = Mth.rotLerp(0.18f, smoothYaw, target);
            prevFp = fp;
            boolean first = e == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            fp = Mth.clamp(fp + (first ? 0.2f : -0.2f), 0f, 1f);
        }
        prevRaise = raiseLevel;
        prevChop = chopLevel;
        if (chargeStart >= 0 && fireTick >= 0 && currentTick - fireTick > 20) returning = true;
        raiseLevel = approach(raiseLevel, chargeStart >= 0 && !returning ? 1f : 0f, 0.1f);
        chopLevel = approach(chopLevel, fireTick >= 0 && !returning ? 1f : 0f, 0.25f);
        if (returning && raiseLevel <= 0f && chopLevel <= 0f) {
            chargeStart = -1;
            fireTick = -1;
            returning = false;
        }

        float t = currentTick;
        float remaining = remaining(t);
        float live = Mth.clamp(remaining / DISSOLVE_TICKS, 0f, 1f) * ease(Mth.clamp(t / RISE_TICKS, 0f, 1f));

        float cT = chargeStart < 0 ? -1 : t - chargeStart;
        float env = fireTick < 0 ? 1f : Mth.clamp(1f - (t - fireTick) / 10f, 0f, 1f);
        engulf = cT < 0 ? 0 : Mth.clamp((cT - 6f) / 20f, 0f, 1f) * env;

        for (Sword sw : swords) {
            Frame f = frame(sw, t, 0f);
            Vector3f[] b = basis(f);
            Vec3 downPerp = downPerp(f);
            for (Drip d : sw.drips) d.step(this, f, b, downPerp, live, false);

            if (cT >= 4 && fireTick < 0 && mist.size() < MAX_MIST + 30 && rng.nextFloat() < 0.8f) {
                float s = rng.nextFloat();
                Vec3 p = local(f, b, bladeCx(s), bladeY(s), 0);
                double ang = rng.nextDouble() * Math.PI * 2;
                double rad = 0.35 + rng.nextDouble() * 0.3;
                Vec3 off = new Vec3(Math.cos(ang) * rad, 0, Math.sin(ang) * rad);
                mist.add(new Puff(p.add(off), new Vec3(-Math.sin(ang) * 0.035, 0.03 + rng.nextDouble() * 0.02, Math.cos(ang) * 0.035)
                        .subtract(off.scale(0.03)), 0.07f + rng.nextFloat() * 0.07f, 14 + rng.nextInt(10)).burst(0.32f, 0.96));
            }

            if (live > 0.2f && remaining > 14 && mist.size() < MAX_MIST && rng.nextFloat() < 0.6f) {
                for (int i = 0; i < 2; i++) {
                    float s = 0.05f + rng.nextFloat() * 0.95f;
                    Vec3 p = local(f, b, bladeCx(s) + (rng.nextFloat() - 0.5f) * 3f, bladeY(s), (rng.nextFloat() - 0.5f) * 2f);
                    Vec3 out = new Vec3(f.normal.x * sw.side * 0 + f.normal.x, f.normal.y, f.normal.z);
                    mist.add(new Puff(p, new Vec3(rng.nextGaussian() * 0.01, 0.006 + rng.nextDouble() * 0.01, rng.nextGaussian() * 0.01)
                            .add(out.scale(0.008)), 0.09f + rng.nextFloat() * 0.09f, 26 + rng.nextInt(26)));
                }
            }

            sw.sigilTimer--;
            if (sw.sigilTimer <= 0 && live > 0.6f && remaining > 30 && sigils.size() < MAX_SIGILS) {
                sw.sigilTimer = 22 + rng.nextInt(24);
                float s = 0.2f + rng.nextFloat() * 0.6f;
                Vec3 p = local(f, b, bladeCx(s), bladeY(s), 0).add(f.normal.x * 0.09, f.normal.y * 0.09, f.normal.z * 0.09);
                int glyph = rng.nextFloat() < 0.4f ? 4 : 1 + rng.nextInt(3);
                sigils.add(new Sigil(p, new Vec3(f.normal.x * 0.012, 0.01 + rng.nextDouble() * 0.008, f.normal.z * 0.012), glyph, 52));
            }
        }
        for (var it = drops.iterator(); it.hasNext(); ) {
            Drop d = it.next();
            d.step();
            if (d.life <= 0) {
                if (d.hitGround) splat(d);
                else for (int i = 0; i < 2 && mist.size() < MAX_MIST; i++) {
                    mist.add(new Puff(d.pos, new Vec3(rng.nextGaussian() * 0.012, 0.004, rng.nextGaussian() * 0.012), 0.14f, 18 + rng.nextInt(10)));
                }
                it.remove();
            }
        }
        drops.addAll(pendingDrops);
        pendingDrops.clear();
        for (var it = puddles.iterator(); it.hasNext(); ) {
            Puddle p = it.next();
            if (p.step()) it.remove();
        }
        mist.removeIf(Puff::step);
        sigils.removeIf(Sigil::step);
    }

    private void burstAtSwords() {
        for (Sword sw : swords) {
            Frame f = frame(sw, currentTick, 0f);
            Vector3f[] b = basis(f);
            for (int i = 0; i < 14 && mist.size() < MAX_MIST + 40; i++) {
                float s = rng.nextFloat();
                Vec3 p = local(f, b, bladeCx(s), bladeY(s), 0);
                double ang = rng.nextDouble() * Math.PI * 2;
                double sp = 0.05 + rng.nextDouble() * 0.07;
                mist.add(new Puff(p, new Vec3(Math.cos(ang) * sp, (rng.nextDouble() - 0.3) * 0.05, Math.sin(ang) * sp),
                        0.1f + rng.nextFloat() * 0.1f, 14 + rng.nextInt(10)).burst(0.4f, 0.9));
            }
        }
    }

    private Vec3 downPerp(Frame f) {
        Vector3f down = new Vector3f(0, -1, 0);
        down.sub(new Vector3f(f.axis).mul(down.dot(f.axis)));
        if (down.lengthSquared() < 0.05f) down.set(f.normal);
        down.normalize();
        return new Vec3(down.x, down.y, down.z);
    }

    @Override
    public void update(PoseStack poseStack, float partialTick) {
        lastPartial = partialTick;
        super.update(poseStack, partialTick);
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float partial = Mth.clamp(lastPartial, 0f, 1f);
        float remaining = remaining(tick);
        float fade = Mth.clamp(remaining / 8f, 0f, 1f);

        BakedModel model = mc.getModelManager().getModel(SWORD_MODEL);
        for (Sword sw : swords) {
            Frame f = frame(sw, tick, partial);
            if (f.scale <= 0.01f) continue;
            Vector3f[] b = basis(f);
            poseStack.pushPose();
            poseStack.translate(f.pivot.x, f.pivot.y, f.pivot.z);
            org.joml.Matrix3f rot = new org.joml.Matrix3f(b[0], b[1], b[2]);
            poseStack.mulPose(new Quaternionf().setFromNormalized(rot));
            poseStack.scale(f.scale, f.scale, f.scale);
            poseStack.translate(0, -(13f / 16f - 0.5f), 0);
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(f.pivot));
            mc.getItemRenderer().render(RENDER_STACK, ItemDisplayContext.NONE, false, poseStack, buffers, light,
                    OverlayTexture.NO_OVERLAY, model);
            poseStack.popPose();
        }
        buffers.endBatch();

        VertexConsumer dark = buffers.getBuffer(RenderType.entityTranslucent(ATLAS));
        Matrix4f m = poseStack.last().pose();
        var cam = mc.gameRenderer.getMainCamera();
        Vector3f camRight = new Vector3f(cam.getLeftVector()).negate();
        Vector3f camUp = new Vector3f(cam.getUpVector());
        float live = Mth.clamp(remaining / DISSOLVE_TICKS, 0f, 1f) * ease(Mth.clamp(tick / RISE_TICKS, 0f, 1f));

        for (Sword sw : swords) {
            Frame f = frame(sw, tick, partial);
            if (f.scale <= 0.01f) continue;
            renderCoat(dark, m, sw, f, tick, live);
            Vec3 dp = downPerp(f);
            Vector3f[] b = basis(f);
            for (Drip d : sw.drips) d.render(dark, m, this, f, b, dp, partial, camRight, camUp, live);
        }
        for (Drop d : drops) d.render(dark, m, partial, camRight, camUp, fade);
        for (Puddle p : puddles) p.render(dark, m, fade);
        renderCharge(dark, null, false, m, tick, partial, camRight, camUp, fade);
        buffers.endBatch(RenderType.entityTranslucent(ATLAS));

        VertexConsumer fog = buffers.getBuffer(RenderType.entityTranslucent(ATLAS));
        for (Puff p : mist) p.render(fog, m, partial, camRight, camUp, fade);
        buffers.endBatch(RenderType.entityTranslucent(ATLAS));

        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(ATLAS));
        for (Sigil s : sigils) s.render(glow, m, partial, camRight, camUp, fade);
        renderCharge(null, glow, true, m, tick, partial, camRight, camUp, fade);
        buffers.endBatch(RenderType.entityTranslucentEmissive(ATLAS));
    }

    private void renderCoat(VertexConsumer vc, Matrix4f m, Sword sw, Frame f, float tick, float live) {
        Vector3f[] b = basis(f);
        Vec3 dp = downPerp(f);

        float dx = (float) (dp.x * b[0].x + dp.y * b[0].y + dp.z * b[0].z);
        float dz = (float) (dp.x * b[2].x + dp.y * b[2].y + dp.z * b[2].z);
        float dl = Mth.sqrt(dx * dx + dz * dz);
        if (dl < 1e-3f) { dx = 0; dz = 1; } else { dx /= dl; dz /= dl; }

        float fill = chargeStart < 0 ? 1.2f : Mth.clamp((tick - chargeStart - 4f) / 20f, 0f, 1.2f);
        Vec3[][] ring = new Vec3[STATIONS + 1][RING];
        float[][] thick = new float[STATIONS + 1][RING];
        boolean[][] bare = new boolean[STATIONS + 1][RING];
        for (int i = 0; i <= STATIONS; i++) {
            float s = 0.02f + 0.98f * i / STATIONS;
            float cx = bladeCx(s), hx = bladeHx(s), hz = bladeHz(s), y = bladeY(s);
            for (int k = 0; k < RING; k++) {
                float phi = (float) (k * Math.PI * 2 / RING);
                float ca = Mth.cos(phi), sa = Mth.sin(phi);
                float pool = Math.max(0, ca * dx + sa * dz);
                float wob = 0.72f + 0.28f * Mth.sin(s * 9f - tick * 0.16f + phi * 2f + sw.side);
                float lump = 0;
                for (Drip d : sw.drips) lump += d.mass * (float) Math.exp(-Math.pow((s - d.s) * 7.5, 2)) * pool * pool;

                float taper = 1.1f - 0.5f * s;

                float th = (0.55f + (float) Math.pow(pool, 1.5) * 1.5f * wob + lump * 1.4f) * taper * (1f + 1.0f * engulf * Mth.clamp((fill * 1.15f - s) / 0.12f, 0f, 1f));
                th *= live;
                thick[i][k] = th;
                float windowNoise = Mth.sin(s * 7.0f + phi * 1.3f - tick * 0.02f + sw.side * 2f) + Mth.sin(s * 13f - phi * 2.1f);
                bare[i][k] = (pool < 0.12f && s < 0.92f) || (pool < 0.7f && windowNoise > 0.75f + engulf * 0.5f);
                float rx = (hx + th) * ca, rz = (hz + th * 0.8f) * sa;
                ring[i][k] = local(f, b, cx + rx, y, rz);
            }
        }
        float u = 0.5f / CELLS, v = 0.5f;
        int light = LevelRenderer.getLightColor(Minecraft.getInstance().level, BlockPos.containing(f.pivot));
        for (int i = 0; i < STATIONS; i++) {
            for (int k = 0; k < RING; k++) {
                int k2 = (k + 1) % RING;

                if (live < 0.05f) continue;
                if (bare[i][k] && bare[i + 1][k] && bare[i][k2] && bare[i + 1][k2]) continue;
                Vec3 a = ring[i][k], bb = ring[i + 1][k], c = ring[i + 1][k2], d = ring[i][k2];
                Vec3 nrm = bb.subtract(a).cross(d.subtract(a)).normalize();
                float spec = (float) Math.pow(Math.max(0, nrm.dot(new Vec3(-0.35, 0.8, 0.5).normalize())), 18);
                float col = 0.015f + 0.30f * spec;
                quad(vc, m, a, bb, c, d, col, col, col + 0.03f, 1f, u, v, light, nrm);
            }
        }
    }

    private static Vec3 bezier(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float s) {
        float u = 1 - s;
        return p0.scale(u * u * u).add(p1.scale(3 * u * u * s)).add(p2.scale(3 * u * s * s)).add(p3.scale(s * s * s));
    }

    private void renderCharge(VertexConsumer dark, VertexConsumer glow, boolean glowPass, Matrix4f m, float tick, float partial,
                              Vector3f camRight, Vector3f camUp, float fade) {
        if (chargeStart < 0) return;
        Entity e = entity();
        if (e == null) return;
        float c = tick - chargeStart;
        float since = fireTick < 0 ? -1 : tick - fireTick;
        float env = since < 0 ? 1f : Mth.clamp(1f - since / 8f, 0f, 1f);
        if (env <= 0) return;
        Vec3 feet = e.getPosition(partial);
        int light = 0xF000F0;
        Vec3 up = new Vec3(0, 1, 0);
        Frame f0 = frame(swords[0], tick, partial);
        Vec3 target = f0.pivot.add(0, 0.55 * f0.scale, 0);
        Vector3f[] bk = basis(f0);
        Vec3[] tips = {local(f0, bk, bladeCx(1f), bladeY(1f), 0)};
        Vec3[] lows = {local(f0, bk, bladeCx(0.12f), bladeY(0.12f), 0)};

        if (c < 18) {
            float k = Mth.clamp(c / 14f, 0f, 1f);
            float R = 8.5f * ease(k);
            float width = 1.4f * (1 - k) + 0.3f;
            float a = (float) Math.pow(1 - Mth.clamp(c / 18f, 0f, 1f), 0.7) * fade;
            float y = (float) feet.y + 0.05f;
            int seg = 48;
            Vec3 n = new Vec3(0, 1, 0);
            float u = 0.5f / CELLS;
            for (int i = 0; i < seg; i++) {
                float a0 = (float) (i * Math.PI * 2 / seg), a1 = (float) ((i + 1) * Math.PI * 2 / seg);
                float w0 = 1f + 0.18f * Mth.sin(a0 * 7f + tick * 0.5f), w1 = 1f + 0.18f * Mth.sin(a1 * 7f + tick * 0.5f);
                float r0o = R * w0, r1o = R * w1, r0i = Math.max(0, R - width) * w0, r1i = Math.max(0, R - width) * w1;
                Vec3 p00 = new Vec3(feet.x + Mth.cos(a0) * r0i, y, feet.z + Mth.sin(a0) * r0i);
                Vec3 p01 = new Vec3(feet.x + Mth.cos(a0) * r0o, y, feet.z + Mth.sin(a0) * r0o);
                Vec3 p11 = new Vec3(feet.x + Mth.cos(a1) * r1o, y, feet.z + Mth.sin(a1) * r1o);
                Vec3 p10 = new Vec3(feet.x + Mth.cos(a1) * r1i, y, feet.z + Mth.sin(a1) * r1i);
                if (!glowPass) quad(dark, m, p00, p01, p11, p10, 0.01f, 0.01f, 0.03f, 0.9f * a, u, 0.5f, light, n);

                float h = 0.55f * (1 - k) + 0.12f;
                if (!glowPass) quad(dark, m, p01, p01.add(0, h, 0), p11.add(0, h, 0), p11, 0.01f, 0.01f, 0.03f, 0.8f * a, u, 0.5f, light, n);

                Vec3 q0 = new Vec3(feet.x + Mth.cos(a0) * (r0o - 0.1f), y + 0.01f, feet.z + Mth.sin(a0) * (r0o - 0.1f));
                Vec3 q1 = new Vec3(feet.x + Mth.cos(a1) * (r1o - 0.1f), y + 0.01f, feet.z + Mth.sin(a1) * (r1o - 0.1f));
                if (glowPass) quad(glow, m, q0, p01, p11, q1, 0.62f, 0.55f, 0.95f, 0.75f * a, u, 0.5f, light, n);
            }
        }

        if (!glowPass) for (int i = 0; i < STREAMS; i++) {
            float h = (c - streamDelay[i]) / 15f;
            if (h <= 0) continue;
            float s1 = Math.min(h, 1f), s0 = Math.max(0f, h - 0.4f);
            if (s0 >= 1f) continue;
            Vec3 p0 = new Vec3(feet.x + Mth.cos(streamAng[i]) * streamRad[i], feet.y + 0.05, feet.z + Mth.sin(streamAng[i]) * streamRad[i]);
            Vec3 tipK = tips[0], lowK = lows[0];
            Vec3 toT = new Vec3(lowK.x - p0.x, 0, lowK.z - p0.z);
            Vec3 p1 = p0.add(toT.scale(0.3)).add(0, 1.0, 0);
            Vec3 p2 = lowK.add(toT.normalize().scale(-0.25)).add(0, 0.1, 0);
            Vec3 prev = null;
            int segs = 8;
            for (int j = 0; j <= segs; j++) {
                float s = Mth.lerp(j / (float) segs, s0, s1);
                Vec3 pt = bezier(p0, p1, p2, tipK, s);

                float ang = streamSwirl[i] * (1 - s) * (1 - s) * 1.8f;
                double dx = pt.x - tipK.x, dz = pt.z - tipK.z;
                double cs = Math.cos(ang), sn = Math.sin(ang);
                pt = new Vec3(tipK.x + dx * cs - dz * sn, pt.y, tipK.z + dx * sn + dz * cs);
                if (prev != null) {
                    float t0 = (j - 1) / (float) segs, t1 = j / (float) segs;
                    ribbon(dark, m, prev, pt, Mth.lerp(t0, 0.008f, 0.03f) * env, Mth.lerp(t1, 0.008f, 0.03f) * env, camRight, camUp, 0.012f, light);
                }
                prev = pt;
            }
            if (prev != null && s1 < 1f) {
                billboard(dark, m, prev, camRight, camUp, 0.045f * env, 0.045f * env, 0, 0.012f, 0.012f, 0.03f, 1f, light);
            }
        }

        float intensity = Mth.clamp((c - 8f) / 16f, 0f, 1f) * env * fade;
        if (intensity > 0.01f) {
            float flick = 0.9f + 0.1f * Mth.sin(tick * 0.9f);
            Vec3 base = tips[0];
            Vec3 top = base.add(0, 7.5, 0);
            if (!glowPass) softRibbon(dark, m, base, top, 0.2f * intensity, 0.06f, camRight, camUp, 0.0f, 0.0f, 0.0f, 0.8f * intensity * flick, light);
            if (glowPass) softRibbon(glow, m, base, top, 0.1f * intensity, 0.02f, camRight, camUp, 0.7f, 0.65f, 1f, 0.4f * intensity * flick, light);
        }

        if (e == Minecraft.getInstance().player && c >= SwordOfDarknessTiming.CHARGE_TICKS && since < 0) {
            var hit = e.pick(SwordOfDarknessTiming.SLASH_RANGE, partial, false);
            Vec3 at = hit.getLocation();
            float pulse = 0.25f + 0.1f * Mth.sin(tick * 0.4f);
            double hh = SwordOfDarknessTiming.SLASH_HALF_HEIGHT;
            if (glowPass) softRibbon(glow, m, at.add(0, -hh, 0), at.add(0, hh, 0), 0.05f, 0.05f, camRight, camUp, 0.7f, 0.65f, 1f, pulse, light);
        }
    }

    static void softRibbon(VertexConsumer vc, Matrix4f m, Vec3 p0, Vec3 p1, float w0, float w1,
                           Vector3f camRight, Vector3f camUp, float r, float g, float b, float alpha, int light) {
        Vec3 dir = p1.subtract(p0);
        if (dir.lengthSqr() < 1e-8) return;
        Vector3f d = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z).normalize();
        Vector3f view = new Vector3f(camRight).cross(camUp);
        Vector3f side = new Vector3f(d).cross(view);
        if (side.lengthSquared() < 1e-6f) return;
        side.normalize();
        Vec3 a = p0.add(side.x * w0, side.y * w0, side.z * w0), bb = p0.add(-side.x * w0, -side.y * w0, -side.z * w0);
        Vec3 c = p1.add(-side.x * w1, -side.y * w1, -side.z * w1), e = p1.add(side.x * w1, side.y * w1, side.z * w1);
        float u0 = 7f / CELLS, u1 = 8f / CELLS;
        Vec3 n = new Vec3(0, 1, 0);
        vtx(vc, m, a, r, g, b, alpha, u1, 0f, light, n);
        vtx(vc, m, bb, r, g, b, alpha, u0, 0f, light, n);
        vtx(vc, m, c, r, g, b, alpha, u0, 1f, light, n);
        vtx(vc, m, e, r, g, b, alpha, u1, 1f, light, n);
    }

    static void quad(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             float r, float g, float bl, float alpha, float u, float v, int light, Vec3 n) {
        vtx(vc, m, a, r, g, bl, alpha, u, v, light, n);
        vtx(vc, m, b, r, g, bl, alpha, u, v, light, n);
        vtx(vc, m, c, r, g, bl, alpha, u, v, light, n);
        vtx(vc, m, d, r, g, bl, alpha, u, v, light, n);
    }

    static void vtx(VertexConsumer vc, Matrix4f m, Vec3 p, float r, float g, float b, float a,
                            float u, float v, int light, Vec3 n) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal((float) n.x, (float) n.y, (float) n.z);
    }

    static void billboard(VertexConsumer vc, Matrix4f m, Vec3 p, Vector3f right, Vector3f up,
                                  float hw, float hh, int cell, float r, float g, float b, float a, int light) {
        float u0 = cell / (float) CELLS, u1 = (cell + 1) / (float) CELLS;
        Vec3 n = new Vec3(0, 1, 0);
        Vec3 bl = p.add(-right.x * hw - up.x * hh, -right.y * hw - up.y * hh, -right.z * hw - up.z * hh);
        Vec3 br = p.add(right.x * hw - up.x * hh, right.y * hw - up.y * hh, right.z * hw - up.z * hh);
        Vec3 tr = p.add(right.x * hw + up.x * hh, right.y * hw + up.y * hh, right.z * hw + up.z * hh);
        Vec3 tl = p.add(-right.x * hw + up.x * hh, -right.y * hw + up.y * hh, -right.z * hw + up.z * hh);
        vtx(vc, m, bl, r, g, b, a, u0, 1f, light, n);
        vtx(vc, m, br, r, g, b, a, u1, 1f, light, n);
        vtx(vc, m, tr, r, g, b, a, u1, 0f, light, n);
        vtx(vc, m, tl, r, g, b, a, u0, 0f, light, n);
    }

    static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 p0, Vec3 p1, float w0, float w1,
                               Vector3f camRight, Vector3f camUp, float col, int light) {
        Vec3 dir = p1.subtract(p0);
        if (dir.lengthSqr() < 1e-8) return;
        Vector3f d = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z).normalize();
        Vector3f view = new Vector3f(camRight).cross(camUp);
        Vector3f side = new Vector3f(d).cross(view);
        if (side.lengthSquared() < 1e-6f) return;
        side.normalize();
        Vec3 a = p0.add(side.x * w0, side.y * w0, side.z * w0), b = p0.add(-side.x * w0, -side.y * w0, -side.z * w0);
        Vec3 c = p1.add(-side.x * w1, -side.y * w1, -side.z * w1), e = p1.add(side.x * w1, side.y * w1, side.z * w1);
        float u = 0.5f / CELLS;
        Vec3 n = new Vec3(0, 1, 0);
        vtx(vc, m, a, col, col, col + 0.02f, 1f, u, 0.5f, light, n);
        vtx(vc, m, b, col, col, col + 0.02f, 1f, u, 0.5f, light, n);
        vtx(vc, m, c, col, col, col + 0.02f, 1f, u, 0.5f, light, n);
        vtx(vc, m, e, col, col, col + 0.02f, 1f, u, 0.5f, light, n);
    }

    private static class Sword {
        final int side;
        final Drip[] drips = new Drip[DRIPS];
        int sigilTimer;
        Sword(int side) { this.side = side; this.sigilTimer = side < 0 ? 24 : 36; }
    }

    private class Drip {
        final float s;
        final Vec3[] pos = new Vec3[NODES], prev = new Vec3[NODES], cur = new Vec3[NODES];
        Vec3 anchorPrev, anchorCur;
        float mass;
        float growth;
        boolean init;

        Drip(float s) {
            this.s = s;
            this.mass = rng.nextFloat() * 0.6f;
            this.growth = 0.016f + rng.nextFloat() * 0.016f;
        }

        Vec3 anchor(Frame f, Vector3f[] b, Vec3 downPerp) {
            Vec3 c = local(f, b, bladeCx(s), bladeY(s), 0);
            float reach = (bladeHx(s) * 0.6f + 0.6f) / 16f * f.scale;
            return c.add(downPerp.scale(reach * 1.2));
        }

        void step(BoneSwordsOfDarknessEffect fx, Frame f, Vector3f[] b, Vec3 downPerp, float live, boolean castBurst) {
            Vec3 a = anchor(f, b, downPerp);
            if (!init) {
                for (int i = 0; i < NODES; i++) { pos[i] = a.add(0, -0.05 * i, 0); prev[i] = pos[i]; cur[i] = pos[i]; }
                anchorPrev = a;
                init = true;
            }
            anchorPrev = anchorCur == null ? a : anchorCur;
            anchorCur = a;
            for (int i = 0; i < NODES; i++) prev[i] = pos[i];

            if (live < 0.4f) {
                mass = Math.max(0, mass - 0.03f);
            } else {
                mass += growth * (1f + 3f * fx.engulf);
            }
            float rest = (0.03f + 0.065f * mass) * f.scale;
            pos[0] = a;

            for (int i = 1; i < NODES; i++) {
                Vec3 v = pos[i].subtract(cur[i]).scale(0.975);
                Vec3 g = new Vec3(0, -0.0075 * (1 + 2.2 * mass * (i == NODES - 1 ? 1 : 0.3)), 0);
                cur[i] = pos[i];
                pos[i] = pos[i].add(v).add(g);
            }
            for (int it = 0; it < 3; it++) {
                for (int i = 0; i < NODES - 1; i++) {
                    Vec3 d = pos[i + 1].subtract(pos[i]);
                    double len = d.length();
                    if (len < 1e-6) continue;
                    double diff = (len - rest) / len;
                    double stiff = 0.2;
                    Vec3 corr = d.scale(diff * stiff);
                    if (i == 0) pos[i + 1] = pos[i + 1].subtract(corr.scale(1.0));
                    else { pos[i] = pos[i].add(corr.scale(0.5)); pos[i + 1] = pos[i + 1].subtract(corr.scale(0.5)); }
                }
            }

            for (int i = 1; i < NODES; i++) {
                Vec3 dd = pos[i].subtract(pos[i - 1]);
                double maxSeg = rest * 2.2;
                if (dd.length() > maxSeg) pos[i] = pos[i - 1].add(dd.normalize().scale(maxSeg));
            }
            double total = pos[NODES - 1].distanceTo(pos[0]);
            double breakLen = (0.34 + 0.12 * mass) * f.scale;
            if (live > 0.4f && (mass >= 1f || total > breakLen * 2.7)) {
                float size = 0.035f + 0.04f * Math.min(1f, mass);
                if (drops.size() < MAX_DROPS) drops.add(new Drop(pos[NODES - 1], pos[NODES - 1].subtract(cur[NODES - 1]).add(0, -0.01, 0), size));
                if (rng.nextFloat() < 0.5f && drops.size() < MAX_DROPS) {
                    drops.add(new Drop(pos[NODES - 2], new Vec3(0, 0.004, 0), size * 0.4f));
                }

                for (int i = 1; i < NODES; i++) cur[i] = pos[i].add(0, -0.03 * i, 0);
                mass = 0.12f;
            }
        }

        void render(VertexConsumer vc, Matrix4f m, BoneSwordsOfDarknessEffect fx, Frame f, Vector3f[] b, Vec3 dp, float partial,
                    Vector3f camRight, Vector3f camUp, float live) {
            if (!init || live <= 0.02f) return;
            Vec3 aNow = anchor(f, b, dp);
            Vec3 aSim = anchorPrev.lerp(anchorCur, partial);
            Vec3 shift = aNow.subtract(aSim);
            Vec3[] p = new Vec3[NODES];
            for (int i = 0; i < NODES; i++) {
                Vec3 q = prev[i].lerp(pos[i], partial);
                p[i] = q.add(shift.scale(1.0 - i / (double) NODES * 0.7));
            }
            p[0] = aNow;
            int light = LevelRenderer.getLightColor(Minecraft.getInstance().level, BlockPos.containing(aNow));
            double total = p[NODES - 1].distanceTo(p[0]);
            float rest = (0.03f + 0.065f * mass) * f.scale * (NODES - 1);
            float stretch = (float) Mth.clamp(total / Math.max(1e-4, rest), 0.6, 4.0);
            float baseW = 0.034f * f.scale * live;
            float neck = Math.max(baseW * 0.3f, baseW * (float) (1.0 / Math.sqrt(stretch)));
            float beadR = (0.028f + 0.038f * (float) Math.pow(Math.min(1f, mass), 0.6)) * f.scale * live;
            for (int i = 0; i < NODES - 1; i++) {
                float t0 = i / (float) (NODES - 1), t1 = (i + 1) / (float) (NODES - 1);
                float w0 = Mth.lerp(t0, baseW * 2.4f, neck), w1 = Mth.lerp(t1, baseW * 2.4f, neck);
                if (i == NODES - 2) w1 = Math.max(w1, neck);
                ribbon(vc, m, p[i], p[i + 1], w0, w1, camRight, camUp, 0.012f, light);
            }

            Vec3 bead = p[NODES - 1];
            billboard(vc, m, bead.add(0, -beadR * 0.35, 0), camRight, camUp, beadR * 0.9f, beadR * 1.35f, 0, 0.012f, 0.012f, 0.03f, 1f, light);
            billboard(vc, m, p[0].add(0, -beadR * 0.15, 0), camRight, camUp, baseW * 2.2f, baseW * 1.6f, 0, 0.012f, 0.012f, 0.03f, 1f, light);
            billboard(vc, m, bead.add(camUp.x * beadR * 0.35, camUp.y * beadR * 0.35, camUp.z * beadR * 0.35)
                            .subtract(camRight.x * beadR * 0.3, camRight.y * beadR * 0.3, camRight.z * beadR * 0.3),
                    camRight, camUp, beadR * 0.22f, beadR * 0.16f, 5, 0.6f, 0.65f, 0.8f, 0.45f, light);
        }
    }

    private void splat(Drop d) {
        Vec3 at = d.pos;
        float sz = d.size;
        if (d.splash) {
            if (mist.size() < MAX_MIST) mist.add(new Puff(at, new Vec3(0, 0.01, 0), 0.07f, 12).burst(0.3f, 0.9));
            return;
        }
        int n = 7 + (int) (sz * 90);
        for (int i = 0; i < n && mist.size() < MAX_MIST + 30; i++) {
            double ang = rng.nextDouble() * Math.PI * 2;
            double sp = 0.035 + rng.nextDouble() * 0.06;
            mist.add(new Puff(at.add(0, 0.03, 0), new Vec3(Math.cos(ang) * sp, 0.012 + rng.nextDouble() * 0.03, Math.sin(ang) * sp),
                    0.07f + rng.nextFloat() * 0.07f, 14 + rng.nextInt(12)).burst(0.42f, 0.88));
        }
        for (int i = 0; i < 3 && drops.size() < MAX_DROPS + 20; i++) {
            double ang = rng.nextDouble() * Math.PI * 2;
            double sp = 0.04 + rng.nextDouble() * 0.05;
            pendingDrops.add(new Drop(at.add(0, 0.04, 0), new Vec3(Math.cos(ang) * sp, 0.09 + rng.nextDouble() * 0.05, Math.sin(ang) * sp), sz * 0.35f, true));
        }
        if (puddles.size() < 24) puddles.add(new Puddle(at, sz * 3.2f));
    }

    private class Puddle {
        final Vec3 pos;
        final float radius;
        int life = 44;
        final int maxLife = 44;

        Puddle(Vec3 pos, float radius) { this.pos = pos; this.radius = radius; }

        boolean step() {
            if (life % 4 == 0 && mist.size() < MAX_MIST + 30) {
                mist.add(new Puff(pos.add((rng.nextDouble() - 0.5) * radius, 0.03, (rng.nextDouble() - 0.5) * radius),
                        new Vec3(rng.nextGaussian() * 0.004, 0.012 + rng.nextDouble() * 0.01, rng.nextGaussian() * 0.004), 0.06f, 16).burst(0.28f, 0.95));
            }
            return --life <= 0;
        }

        void render(VertexConsumer vc, Matrix4f m, float fade) {
            float age = 1f - life / (float) maxLife;
            float r = radius * Math.min(1f, age * 5f + 0.2f) * (1f - 0.4f * Math.max(0, age - 0.5f) * 2f);
            float a = Mth.clamp(life / 16f, 0f, 1f) * fade;
            int light = LevelRenderer.getLightColor(Minecraft.getInstance().level, BlockPos.containing(pos));
            float y = (float) pos.y + 0.02f;
            Vec3 n = new Vec3(0, 1, 0);
            float u0 = 0f, u1 = 1f / CELLS;
            vtx(vc, m, new Vec3(pos.x - r, y, pos.z - r), 0.01f, 0.01f, 0.03f, a, u0, 0f, light, n);
            vtx(vc, m, new Vec3(pos.x - r, y, pos.z + r), 0.01f, 0.01f, 0.03f, a, u0, 1f, light, n);
            vtx(vc, m, new Vec3(pos.x + r, y, pos.z + r), 0.01f, 0.01f, 0.03f, a, u1, 1f, light, n);
            vtx(vc, m, new Vec3(pos.x + r, y, pos.z - r), 0.01f, 0.01f, 0.03f, a, u1, 0f, light, n);
        }
    }

    private class Drop {
        Vec3 pos, prev, vel;
        final float size;
        int life = 70;
        boolean hitGround;
        final boolean splash;

        Drop(Vec3 pos, Vec3 vel, float size) { this(pos, vel, size, false); }

        Drop(Vec3 pos, Vec3 vel, float size, boolean splash) {
            this.pos = pos; this.prev = pos; this.vel = vel; this.size = size; this.splash = splash;
        }

        void step() {
            prev = pos;
            vel = vel.add(0, -0.014, 0).scale(0.985);
            pos = pos.add(vel);
            life--;
            var level = Minecraft.getInstance().level;
            if (level != null) {
                var hit = level.clip(new net.minecraft.world.level.ClipContext(prev, pos, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                    pos = hit.getLocation();
                    hitGround = true;
                    life = 0;
                }
            }
        }

        void render(VertexConsumer vc, Matrix4f m, float partial, Vector3f camRight, Vector3f camUp, float fade) {
            Vec3 p = prev.lerp(pos, partial);
            float a = Mth.clamp(life / 10f, 0f, 1f) * fade;

            float stretch = 1.1f + (float) Math.min(0.7, vel.length() * 8);
            int light = LevelRenderer.getLightColor(Minecraft.getInstance().level, BlockPos.containing(p));
            billboard(vc, m, p, camRight, camUp, size * 0.85f, size * stretch, 0, 0.012f, 0.012f, 0.03f, a, light);
        }
    }

    private class Puff {
        Vec3 pos, prev, vel;
        final float size;
        final int maxLife;
        int life;
        float alpha = 0.16f;
        double drag = 0.97;

        Puff(Vec3 pos, Vec3 vel, float size, int life) {
            this.pos = pos; this.prev = pos; this.vel = vel; this.size = size; this.maxLife = life; this.life = life;
        }

        Puff burst(float alpha, double drag) { this.alpha = alpha; this.drag = drag; return this; }

        boolean step() {
            prev = pos;
            pos = pos.add(vel);
            vel = vel.scale(drag).add(rng.nextGaussian() * 0.0012, 0.0004, rng.nextGaussian() * 0.0012);
            return --life <= 0;
        }

        void render(VertexConsumer vc, Matrix4f m, float partial, Vector3f camRight, Vector3f camUp, float fade) {
            float age = 1f - life / (float) maxLife;
            float a = (float) Math.sin(Math.PI * Mth.clamp(age, 0f, 1f)) * alpha * fade;
            float sz = size * (0.8f + 0.9f * age);
            Vec3 p = prev.lerp(pos, partial);
            billboard(vc, m, p, camRight, camUp, sz, sz, 6, 0f, 0f, 0f, a, 0xF000F0);
        }
    }

    private class Sigil {
        Vec3 pos, prev, vel;
        final int glyph;
        final int maxLife;
        int life;
        final float spin = (rng.nextFloat() - 0.5f) * 0.0f;

        Sigil(Vec3 pos, Vec3 vel, int glyph, int life) {
            this.pos = pos; this.prev = pos; this.vel = vel; this.glyph = glyph; this.maxLife = life; this.life = life;
        }

        boolean step() {
            prev = pos;
            pos = pos.add(vel);
            vel = vel.scale(0.985).add(rng.nextGaussian() * 0.0008, 0.0002, rng.nextGaussian() * 0.0008);
            return --life <= 0;
        }

        void render(VertexConsumer vc, Matrix4f m, float partial, Vector3f camRight, Vector3f camUp, float fade) {
            float age = 1f - life / (float) maxLife;

            float a = Math.min(Mth.clamp(age / 0.18f, 0f, 1f), Mth.clamp((1f - age) / 0.45f, 0f, 1f)) * 0.9f * fade;
            float sz = 0.12f + 0.12f * age;
            boolean horror = glyph == 4;
            billboard(vc, m, prev.lerp(pos, partial), camRight, camUp, sz, sz, glyph,
                    horror ? 1f : 0.92f, horror ? 0.92f : 0.97f, horror ? 0.92f : 1f, a, 0xF000F0);
        }
    }
}
