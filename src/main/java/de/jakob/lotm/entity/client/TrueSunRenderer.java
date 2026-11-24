package de.jakob.lotm.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.beyonders.abilities.sun.TrueSunEntity;
import de.jakob.lotm.rendering.sun.SunStarDrawer;
import de.jakob.lotm.rendering.sun.SunStarDrawer.Look;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

import static de.jakob.lotm.rendering.sun.SunStarDrawer.*;

public class TrueSunRenderer extends EntityRenderer<TrueSunEntity> {

    private static final float TRUE_RADIUS = 9f, CREATED_RADIUS = 5f, DOMAIN_RADIUS = 1.6f, NOVA_UNIT = 6f;
    private static final float DOMAIN_HEIGHT = 11f;
    private static final int CREATED_IGNITE = 30;

    public TrueSunRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(TrueSunEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(TrueSunEntity entity) {
        return BLOOM;
    }

    @Override
    public void render(TrueSunEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = (entity.tickCount + partialTick) / 20f;
        Vec3 cam = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick));
        Vector3f eye = new Vector3f((float) cam.x, (float) cam.y, (float) cam.z);
        long seed = entity.getUUID().getMostSignificantBits();

        switch (entity.kind()) {
            case TrueSunEntity.VISUAL -> renderSupernova(entity, t, eye, seed, pose, buffers);
            case TrueSunEntity.DOMAIN -> renderDomainSun(entity, partialTick, t, eye, seed, pose, buffers);
            case TrueSunEntity.CREATED -> renderCreated(entity, partialTick, t, eye, seed, pose, buffers);
            default -> renderTrue(entity, partialTick, t, eye, seed, pose, buffers);
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private void renderCreated(TrueSunEntity entity, float partialTick, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float age = entity.age() + partialTick;
        float r = CREATED_RADIUS * entity.scale();
        float grown = age < CREATED_IGNITE ? smooth(age / CREATED_IGNITE) : 1f;
        star(pose, buffers, r * (0.05f + 0.95f * grown), t, eye, seed, CREATED.withBrightness(0.4f + 0.6f * grown));
        if (age < CREATED_IGNITE) {
            float flash = Mth.sin(Math.min(1f, age / 14f) * Mth.PI);
            billboard(glow(buffers, BLOOM), pose, 0, 0, 0, r * 10f, CORE_HOT, flash, 0);
        }
    }

    private void renderTrue(TrueSunEntity entity, float partialTick, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float formed = entity.formation(partialTick);
        float r = TRUE_RADIUS * entity.scale();
        if (formed < 1f) renderFormation(r, formed, t, eye, seed, pose, buffers);
        float grown = formed < 1f ? 0.15f + 0.85f * smooth(Math.max(0, (formed - 0.55f) / 0.45f)) : 1f;
        if (grown > 0.16f) {
            star(pose, buffers, r * grown, t, eye, seed, TRUE);
            crowns(buffers, pose, r * grown, t, 2, 1.75f, GOLD, 0.3f * smooth((grown - 0.16f) / 0.84f));
        }
        if (formed > 0.85f && formed < 1f) {
            float flash = Mth.sin((formed - 0.85f) / 0.15f * Mth.PI);
            billboard(glow(buffers, BLOOM), pose, 0, 0, 0, r * 9f, CORE_HOT, flash, 0);
        }
    }

    private void renderFormation(float r, float formed, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float merge = Math.min(1f, formed / 0.9f);
        VertexConsumer geo = glow(buffers, SOLID);
        Matrix4f m = pose.last().pose();
        Look small = new Look(CORE_HOT, GOLD, EMBER, 0.02f, 0, 0.6f, 1f, 0.01f);
        Vector3f[] centres = new Vector3f[5];
        float[] fades = new float[5], radii = new float[5];
        for (int i = 0; i < 5; i++) {
            float fade = 1 - smooth(Math.max(0, (merge - 0.85f) / 0.15f));
            if (fade <= 0) continue;
            Vector3f prev = null;
            for (int k = 14; k >= 0; k--) {
                float back = k * 0.012f;
                Vector3f p = spiral(i, Math.max(0, merge - back), t - back * 4, r);
                if (prev != null) blade(geo, m, prev, p, r * 0.12f * (1 - k / 15f), eye, GOLD, 0.45f * fade * (1 - k / 15f), 0.45f * fade * (1 - (k - 1) / 15f));
                prev = p;
            }
            Vector3f c = spiral(i, merge, t, r);
            float sr = r * (0.3f + 0.1f * merge);
            pose.pushPose();
            pose.translate(c.x, c.y, c.z);
            Vector3f local = new Vector3f(eye).sub(c);
            Matrix4f lm = pose.last().pose();
            sphere(geo, lm, sr, local, 12, 18, (theta, phi, facing, fres) ->
                    rgba(lerp(small.limb(), small.core(), (float) Math.pow(facing, 1.5)), (0.4f + 0.5f * facing) * fade), null);
            sphere(geo, lm, sr * 1.15f, local, 10, 16, (theta, phi, facing, fres) -> rgba(small.mid(), 0.4f * fres * fres * fade), null);
            pose.popPose();
            centres[i] = c; fades[i] = fade; radii[i] = sr;
        }
        VertexConsumer bloom = glow(buffers, BLOOM);
        for (int i = 0; i < 5; i++) {
            if (centres[i] != null) billboard(bloom, pose, centres[i].x, centres[i].y, centres[i].z, radii[i] * 5f, GOLD, 0.35f * fades[i], 0);
        }
    }

    private static Vector3f spiral(int i, float merge, float t, float r) {
        float a = i * Mth.TWO_PI / 5 + t * (1.2f + merge * 3f);
        float d = (1 - merge) * r * 2.6f + r * 0.15f;
        return new Vector3f(Mth.cos(a) * d, Mth.sin(a * 0.7f + i) * (1 - merge) * r * 0.6f, Mth.sin(a) * d);
    }

    private void renderDomainSun(TrueSunEntity entity, float partialTick, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float age = entity.age() + partialTick;
        int life = Math.max(1, entity.life());
        float rise = smooth(age / TrueSunEntity.DOMAIN_RISE);
        float set = smooth((life - age) / TrueSunEntity.DOMAIN_SET);
        if (set <= 0) return;
        float bob = 0.25f * Mth.sin(t * 0.8f);
        float y = 1.2f + (DOMAIN_HEIGHT - 1.2f) * (1 - (float) Math.pow(1 - rise, 3)) - (1 - set) * 3f + bob * rise;
        float r = DOMAIN_RADIUS * (0.35f + 0.65f * rise);

        pose.pushPose();
        pose.translate(0, y, 0);
        Vector3f local = new Vector3f(eye).sub(0, y, 0);
        star(pose, buffers, r, t, local, seed, CREATED.withBrightness(set * (0.6f + 0.4f * rise)));
        if (age < 14) {
            billboard(glow(buffers, BLOOM), pose, 0, 0, 0, 9f, CORE_HOT, Mth.sin(age / 14f * Mth.PI) * 0.8f, 0);
        }
        pose.popPose();
        flatRing(add(buffers, BLOOM), pose, 26f, GOLD, 0.07f * rise * set, 0);
    }

    private void renderSupernova(TrueSunEntity entity, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float r = NOVA_UNIT * entity.scale();
        float p = entity.progress();
        switch (entity.stage()) {
            case TrueSunEntity.IMPLODING -> renderCollapse(r, p, t, eye, seed, pose, buffers);
            case TrueSunEntity.EXPLODING -> renderBlast(p, t, eye, seed, pose, buffers);
            default -> renderRedGiant(r, p, t, eye, seed, pose, buffers);
        }
    }

    private static Look giantLook(float c, float t) {
        float red = smooth((c - 0.15f) / 0.6f);
        float beatRate = 1.2f + 5f * c;
        float beat = (float) Math.pow(Math.max(0, Mth.sin(t * beatRate)), 10);
        return new Look(lerp(CORE_HOT, AMBER, red), lerp(GOLD, EMBER, red), lerp(EMBER, CRIMSON, red),
                0.02f + 0.07f * c, (0.01f + 0.035f * c) * beat, 1f + 0.4f * c, 1f + 0.15f * c, 0.012f + 0.03f * c);
    }

    private void renderRedGiant(float r, float c, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        Look look = giantLook(c, t);
        star(pose, buffers, r, t, eye, seed, look);
        float rr = r * (1 + look.pulse());
        Matrix4f m = pose.last().pose();
        VertexConsumer geo = glow(buffers, SOLID);
        prominences(geo, m, rr, t * (1 + c), eye, seed * 31, look, 4 + Math.round(10 * c), 1.2f + 1.8f * c);
        float env = smooth((c - 0.3f) / 0.5f);
        if (env > 0) {
            sphere(geo, m, rr * 1.45f, eye, 18, 30, (theta, phi, facing, fres) -> rgba(CRIMSON, 0.1f * env * fres), (theta, phi) ->
                    1 + 0.05f * Mth.sin(phi * 5 + t * 0.7f) * Mth.sin(theta * 4 - t * 0.5f));
        }
        float crack = smooth((c - 0.82f) / 0.18f);
        if (crack > 0) {
            Look hot = new Look(WHITE, BLUE_WHITE, PALE, 0, 0, 0, crack, 0.08f);
            texturedSphere(glow(buffers, SURFACE), pose.last().pose(), rr * 1.012f, eye, 22, 36, 4f,
                    t * 0.08f, 0.5f, hot, 0.55f);
        }
        VertexConsumer rings = glow(buffers, RING);
        float period = 6f - 3.5f * c;
        for (int k = 0; k < 2; k++) {
            float u = ((t + k * period / 2) % period) / period;
            float ringRadius = r * (1.2f + 2.3f * u);
            flatRing(rings, pose, ringRadius * 2 / 0.78f, look.mid(), 0.4f * (1 - u) * (0.3f + 0.7f * c), t * 0.1f + k);
        }
    }

    private void renderCollapse(float r, float p, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float shrink = 1 - p * p * p;
        float rr = Math.max(r * 0.02f, r * shrink);
        Look giant = giantLook(1, t);
        Look look = new Look(lerp(giant.core(), WHITE, p * 2), lerp(giant.mid(), BLUE_WHITE, p * 1.5f), lerp(giant.limb(), BLUE, p),
                0.08f * shrink, 0, 0.4f + 1.2f * shrink, 1.2f + p, 0.05f + 0.1f * p);
        star(pose, buffers, rr, t, eye, seed, look);

        Matrix4f m = pose.last().pose();
        VertexConsumer geo = glow(buffers, SOLID);
        sphere(geo, m, r * 1.4f * (1 - 0.3f * p), eye, 18, 30, (theta, phi, facing, fres) -> rgba(CRIMSON, 0.12f * (1 - p) * fres), null);
        Random rnd = new Random(seed * 3);
        for (int k = 0; k < 60; k++) {
            Vector3f dir = new Vector3f(rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1).normalize();
            float u = (t * (1.5f + rnd.nextFloat()) + rnd.nextFloat()) % 1f;
            float from = r * (4.5f - 3.5f * u), to = Math.max(rr, from - r * 1.2f);
            blade(geo, m, new Vector3f(dir).mul(to), new Vector3f(dir).mul(from), r * 0.025f, eye, lerp(AMBER, WHITE, p), 0.5f * u, 0f);
        }
        float core = p * p;
        streak(glow(buffers, FLARE), pose, r * (2 + 14 * core), r * (0.15f + 0.5f * core), BLUE_WHITE, 0.3f + 0.9f * core);
        billboard(glow(buffers, BLOOM), pose, 0, 0, 0, r * (1.5f + 5f * core), WHITE, 0.3f + 0.8f * core, 0);
    }

    private void renderBlast(float p, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float front = TrueSunEntity.BLAST_RADIUS * (1 - (float) Math.pow(1 - p, 3));
        float fade = (float) Math.pow(1 - p, 0.8);
        float cool = smooth(p * 1.4f);
        float[] shock = lerp(WHITE, BLUE_WHITE, cool);
        float[] ejecta = lerp(lerp(WHITE, AMBER, Math.min(1, p * 3)), CRIMSON, smooth((p - 0.35f) / 0.65f));
        Matrix4f m = pose.last().pose();

        VertexConsumer geo = glow(buffers, SOLID);
        sphere(geo, m, front, eye, 24, 40, (theta, phi, facing, fres) ->
                rgba(shock, (0.04f + 0.9f * fres * fres * fres) * fade), (theta, phi) -> 1 + 0.02f * Mth.sin(phi * 9 + theta * 7 + t * 3));
        float shell = front * 0.78f;
        sphere(geo, m, shell, eye, 20, 34, (theta, phi, facing, fres) -> rgba(ejecta, (0.08f + 0.5f * fres * fres) * fade),
                (theta, phi) -> 1 + 0.06f * Mth.sin(phi * 7 + t) * Mth.sin(theta * 9 - t * 0.7f));
        Random rnd = new Random(seed * 7);
        for (int k = 0; k < 80; k++) {
            Vector3f dir = new Vector3f(rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1).normalize();
            float reach = 0.86f + rnd.nextFloat() * 0.14f;
            float flick = 0.7f + 0.3f * Mth.sin(t * (2 + rnd.nextFloat() * 3) + k);
            blade(geo, m, new Vector3f(dir).mul(shell * 0.9f), new Vector3f(dir).mul(front * reach), front * 0.012f, eye,
                    lerp(ejecta, AMBER, rnd.nextFloat()), 0.4f * fade * flick, 0f);
        }

        VertexConsumer surf = glow(buffers, SURFACE);
        Look veil = new Look(shock, shock, BLUE, 0, 0, 0, fade, 0);
        texturedSphere(surf, pose.last().pose(), front * 1.003f, eye, 22, 36, 6f, t * 0.01f, 0, veil, 0.22f);
        Look glow = new Look(ejecta, ejecta, CRIMSON, 0, 0, 0, fade, 0);
        texturedSphere(surf, pose.last().pose(), shell * 1.01f, eye, 20, 34, 5f, -t * 0.015f, 0.3f, glow, 0.3f);

        VertexConsumer rings = glow(buffers, RING);
        flatRing(rings, pose, front * 1.06f * 2 / 0.78f, WHITE, 0.9f * fade, t * 0.05f);
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(0, s * front * 0.32f, 0);
            pose.mulPose(new Quaternionf().rotationX(s * 0.12f));
            flatRing(rings, pose, front * 0.62f * 2 / 0.78f, shock, 0.4f * fade, -t * 0.04f);
            pose.popPose();
        }

        float flash = Math.max(0, 1 - p * 7);
        streak(glow(buffers, FLARE), pose, 200 + front * 3f, 12 + front * 0.12f, BLUE_WHITE, flash * 1.2f + 0.15f * fade);
        VertexConsumer bloom = glow(buffers, BLOOM);
        billboard(bloom, pose, 0, 0, 0, 80 + front * 1.6f, WHITE, flash * 1.3f, 0);
        billboard(bloom, pose, 0, 0, 0, front * 2.4f, ejecta, 0.12f * fade, 0);
        float pulsar = 0.5f + 0.5f * (float) Math.pow(Math.max(0, Mth.sin(t * 9f)), 6);
        billboard(bloom, pose, 0, 0, 0, 10f, BLUE_WHITE, (0.4f + 0.6f * pulsar) * (1 - p * 0.6f), 0);
    }
}
