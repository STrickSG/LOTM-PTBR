package de.jakob.lotm.entity.client.ability_entities.hermit_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarlightAmberEntity;
import de.jakob.lotm.rendering.hermit.StarFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class StarlightAmberRenderer extends EntityRenderer<StarlightAmberEntity> {

    private static final int SIDES = 8;
    private static final float[] RING_Y = {0f, 0.18f, 0.5f, 0.82f, 1f};
    private static final float[] RING_R = {0.55f, 0.95f, 1.08f, 0.95f, 0.5f};
    private static final Vector3f LIGHT = new Vector3f(0.4f, 0.8f, 0.3f).normalize();

    public StarlightAmberRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull StarlightAmberEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    /** Nothing in the entity pass: water and clouds come later and would paint over it. See StarlightLateRenderer. */
    @Override
    public void render(@NotNull StarlightAmberEntity amber, float yaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int light) {
    }

    public static void draw(StarlightAmberEntity amber, float partialTicks, PoseStack poseStack, MultiBufferSource buffers) {
        float time = amber.tickCount + partialTicks;
        float grow = Mth.clamp(time / 6f, 0f, 1f);
        grow = 1 - (1 - grow) * (1 - grow);
        float halfW = Math.max(0.55f, amber.heldWidth() * 0.85f) * 1.1f;
        float height = amber.heldHeight() * 1.18f + 0.25f;
        Matrix4f m = poseStack.last().pose();
        Vector3f cam = StormFx.camera(Mth.lerp(partialTicks, amber.xo, amber.getX()),
                Mth.lerp(partialTicks, amber.yo, amber.getY()), Mth.lerp(partialTicks, amber.zo, amber.getZ()));
        int seed = amber.getId();

        Vector3f[][] rings = new Vector3f[RING_Y.length][SIDES];
        for (int r = 0; r < RING_Y.length; r++) {
            for (int s = 0; s < SIDES; s++) {
                float jitter = 0.85f + 0.3f * StormFx.hash(seed * 13.1f + r * 7.3f + s * 3.7f);
                float a = Mth.TWO_PI * (s + 0.5f * (r % 2)) / SIDES;
                float rad = RING_R[r] * halfW * jitter;
                float y = (RING_Y[r] * height - 0.1f) * grow + (r == 0 ? -0.05f : 0);
                rings[r][s] = new Vector3f(Mth.cos(a) * rad, y, Mth.sin(a) * rad);
            }
        }

        VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
        for (int r = 0; r < RING_Y.length - 1; r++) {
            for (int s = 0; s < SIDES; s++) {
                Vector3f a = rings[r][s], b = rings[r][(s + 1) % SIDES], c = rings[r + 1][(s + 1) % SIDES], d = rings[r + 1][s];
                facet(blend, m, a, b, c, d);
            }
        }
        Vector3f top = new Vector3f(0, height * grow + 0.05f, 0), bottom = new Vector3f(0, -0.12f, 0);
        int last = RING_Y.length - 1;
        for (int s = 0; s < SIDES; s++) {
            facet(blend, m, rings[last][s], rings[last][(s + 1) % SIDES], top, top);
            facet(blend, m, rings[0][(s + 1) % SIDES], rings[0][s], bottom, bottom);
        }

        VertexConsumer add = buffers.getBuffer(StarFx.ADD);
        int edge = StarFx.argb(StarFx.AMBER, 0.55f), edgeDim = StarFx.argb(StarFx.AMBER_DEEP, 0.2f);
        for (int r = 0; r < RING_Y.length; r++) {
            for (int s = 0; s < SIDES; s++) {
                StarFx.line(add, m, rings[r][s], rings[r][(s + 1) % SIDES], cam, 0.025f, edge, edge);
                if (r + 1 < RING_Y.length) StarFx.line(add, m, rings[r][s], rings[r + 1][s], cam, 0.02f, edgeDim, edge);
            }
        }
        for (int k = 0; k < 9; k++) {
            float h = StormFx.hash(seed + k * 4.13f);
            float a = Mth.TWO_PI * StormFx.hash(seed + k * 9.71f) + time * 0.01f;
            float rr = halfW * 0.6f * StormFx.hash(seed + k * 2.37f);
            float y = (0.15f + 0.7f * h) * height * grow + 0.08f * Mth.sin(time * 0.05f + k);
            StarFx.star(add, m, Mth.cos(a) * rr, y, Mth.sin(a) * rr, cam, 0.09f * StarFx.twinkle(time, seed + k),
                    StarFx.AMBER, 0.8f, time * 0.03f + k);
        }
        StormFx.glowSprite(add, m, 0, height * 0.5f, 0, cam, Math.max(halfW, height) * 1.1f, StarFx.AMBER, 0.12f);
    }

    private static void facet(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f cc, Vector3f d) {
        Vector3f n = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a));
        if (n.lengthSquared() < 1.0e-8f) n = new Vector3f(cc).sub(a).cross(new Vector3f(b).sub(a));
        if (n.lengthSquared() > 1.0e-8f) n.normalize();
        float lit = 0.55f + 0.45f * Math.abs(n.dot(LIGHT));
        float[] col = {StarFx.AMBER[0] * lit, StarFx.AMBER[1] * lit, StarFx.AMBER[2] * lit * 0.9f};
        int c0 = StarFx.argb(col, 0.26f), c1 = StarFx.argb(col, 0.34f);
        StormFx.quad(c, m, a.x, a.y, a.z, c0, b.x, b.y, b.z, c0, cc.x, cc.y, cc.z, c1, d.x, d.y, d.z, c1);
    }
}
