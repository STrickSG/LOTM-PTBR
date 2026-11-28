package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.twilight.DawnFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Re-sent by the server every second while the aura runs (keep-alive): the newest copy per caster takes over
 * without fading in again, so late joiners pick it up and it ends a moment after the aura stops.
 * params: 0 = caster entity id.
 */
public class TwilightAuraEffect extends ActiveEffect {

    private static final Map<Integer, TwilightAuraEffect> LATEST = new HashMap<>();
    private static final int EMBERS = 16;

    private boolean registered;
    private boolean continued;

    public TwilightAuraEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || params == null) return;
        int id = (int) params[0];
        if (!registered) {
            registered = true;
            TwilightAuraEffect previous = LATEST.put(id, this);
            continued = previous != null && !previous.isFinished();
            if (previous != null) previous.cancel();
        }
        if (LATEST.get(id) != this) return;
        Entity entity = mc.level.getEntity(id);
        if (!(entity instanceof LivingEntity caster) || caster.isInvisible()) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        double x = Mth.lerp(partial, caster.xOld, caster.getX());
        double y = Mth.lerp(partial, caster.yOld, caster.getY());
        double z = Mth.lerp(partial, caster.zOld, caster.getZ());
        float in = continued ? 1f : StormFx.smooth(0f, 12f, tick);
        float out = 1f - StormFx.smooth(maxDuration - 8f, maxDuration, tick);
        float a = in * out;
        if (a <= 0.01f) return;
        float body = Mth.lerp(partial, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD;
        float bx = Mth.sin(body) * 0.45f, bz = -Mth.cos(body) * 0.45f;
        float h = caster.getBbHeight();
        float age = caster.tickCount + partial;
        Vector3f cam = StormFx.camera(x, y, z);
        boolean self = caster == mc.player && mc.options.getCameraType().isFirstPerson();
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> {
            float sunY = h * 0.62f;
            float pulse = 0.9f + 0.1f * Mth.sin(age * 0.06f);
            if (!self) {
                StormFx.glowSprite(blend, m, bx, sunY, bz, cam, 1.5f * pulse * h / 1.8f, DawnFx.TWILIGHT, 0.26f * a);
                StormFx.glowSprite(blend, m, bx, sunY, bz, cam, 0.7f * h / 1.8f, DawnFx.TWILIGHT_GOLD, 0.30f * a);
            }
            StormFx.glowDisc(blend, m, 0, 0.04f, 0, 2.4f, DawnFx.TWILIGHT_DEEP, 0.16f * a);
            for (int i = 0; i < EMBERS; i++) {
                float s = StormFx.hash(id * 0.31f + i * 1.73f);
                float u = (s + age * (0.008f + 0.006f * StormFx.hash(i * 3.3f))) % 1f;
                float ang = s * Mth.TWO_PI + age * 0.01f;
                float r = 0.5f + 1.1f * StormFx.hash(i * 9.1f);
                float life = Mth.sin(u * Mth.PI);
                float ex = Mth.cos(ang) * r, ez = Mth.sin(ang) * r, ey = u * h * 1.6f;
                if (i % 3 == 0) StormFx.glowSprite(blend, m, ex, ey, ez, cam, 0.2f, DawnFx.ASH, 0.45f * life * a);
                else StormFx.glowSprite(add, m, ex, ey, ez, cam, 0.09f, DawnFx.TWILIGHT, 0.7f * life * a);
            }
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    @Override
    public boolean isFinished() {
        boolean done = super.isFinished();
        if (done && params != null) LATEST.remove((int) params[0], this);
        return done;
    }
}
