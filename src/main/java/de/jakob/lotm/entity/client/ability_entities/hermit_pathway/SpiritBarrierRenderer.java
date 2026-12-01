package de.jakob.lotm.entity.client.ability_entities.hermit_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.SpiritBarrierEntity;
import de.jakob.lotm.rendering.hermit.StarFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class SpiritBarrierRenderer extends EntityRenderer<SpiritBarrierEntity> {

    public SpiritBarrierRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull SpiritBarrierEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(@NotNull SpiritBarrierEntity entity, @NotNull Frustum frustum, double x, double y, double z) {
        return true;
    }

    /** Nothing in the entity pass: water and clouds come later and would paint over it. See StarlightLateRenderer. */
    @Override
    public void render(@NotNull SpiritBarrierEntity barrier, float yaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int light) {
    }

    public static void draw(SpiritBarrierEntity barrier, float partialTicks, PoseStack poseStack, MultiBufferSource buffers) {
        float time = barrier.tickCount + partialTicks;
        float in = Mth.clamp(time / 10f, 0f, 1f);
        float out = Mth.clamp((barrier.life() - time) / 20f, 0f, 1f);
        float hit = Mth.clamp(1f - (time - barrier.lastHit()) / 12f, 0f, 1f);
        float alpha = (0.05f + 0.35f * hit + 0.25f * (1 - in)) * out;
        if (alpha <= 0.01f) return;
        float r = barrier.radius() * (0.85f + 0.15f * in);
        Matrix4f m = poseStack.last().pose();
        Vector3f cam = StormFx.camera(barrier.getX(), barrier.getY(), barrier.getZ());
        VertexConsumer add = buffers.getBuffer(StarFx.ADD);

        int lat = 9, lon = 18;
        float spin = time * 0.01f;
        for (int i = 1; i < lat; i++) {
            float phi = Mth.PI * i / lat;
            float y = Mth.cos(phi) * r, rr = Mth.sin(phi) * r;
            for (int j = 0; j < lon; j++) {
                float a0 = Mth.TWO_PI * j / lon + spin, a1 = Mth.TWO_PI * (j + 1) / lon + spin;
                Vector3f p0 = new Vector3f(Mth.cos(a0) * rr, y, Mth.sin(a0) * rr);
                Vector3f p1 = new Vector3f(Mth.cos(a1) * rr, y, Mth.sin(a1) * rr);
                float shimmer = 0.6f + 0.4f * Mth.sin(time * 0.15f + i * 1.3f + j * 0.7f);
                int col = StarFx.argb(StarFx.PALE_VIOLET, alpha * shimmer);
                StarFx.line(add, m, p0, p1, cam, 0.03f, col, col);
            }
        }
        for (int j = 0; j < lon; j += 2) {
            float a = Mth.TWO_PI * j / lon + spin;
            Vector3f prev = null;
            for (int i = 0; i <= lat; i++) {
                float phi = Mth.PI * i / lat;
                Vector3f p = new Vector3f(Mth.cos(a) * Mth.sin(phi) * r, Mth.cos(phi) * r, Mth.sin(a) * Mth.sin(phi) * r);
                if (prev != null) {
                    int col = StarFx.argb(StarFx.VIOLET, alpha * 0.7f);
                    StarFx.line(add, m, prev, p, cam, 0.025f, col, col);
                }
                prev = p;
            }
        }
    }
}
