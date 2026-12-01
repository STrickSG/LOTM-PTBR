package de.jakob.lotm.entity.client.ability_entities.hermit_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarDomeEntity;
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

public class StarDomeRenderer extends EntityRenderer<StarDomeEntity> {

    private static final int STARS = 64;

    public StarDomeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull StarDomeEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(@NotNull StarDomeEntity entity, @NotNull Frustum frustum, double x, double y, double z) {
        return true;
    }

    /** Nothing in the entity pass: water and clouds come later and would paint over it. See StarlightLateRenderer. */
    @Override
    public void render(@NotNull StarDomeEntity dome, float yaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int light) {
    }

    public static void draw(StarDomeEntity dome, float partialTicks, PoseStack poseStack, MultiBufferSource buffers) {
        float time = dome.tickCount + partialTicks;
        float grow = Mth.clamp(time / 12f, 0f, 1f);
        grow = 1 - (1 - grow) * (1 - grow) * (1 - grow);
        float fade = Mth.clamp((dome.life() - time) / 20f, 0f, 1f);
        float r = dome.radius() * grow;
        if (r < 0.05f) return;
        Matrix4f m = poseStack.last().pose();
        Vector3f cam = StormFx.camera(dome.getX(), dome.getY(), dome.getZ());
        float spin = time * 0.004f;

        Vector3f[] pts = new Vector3f[STARS];
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < STARS; i++) {
            float y = 1f - (i + 0.5f) / STARS;
            float rad = (float) Math.sqrt(1 - y * y);
            float a = (float) (golden * i) + spin;
            pts[i] = new Vector3f(Mth.cos(a) * rad * r, y * r, Mth.sin(a) * rad * r);
        }

        VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
        int bands = 10, seg = 32;
        for (int b = 0; b < bands; b++) {
            float y0 = (float) b / bands, y1 = (float) (b + 1) / bands;
            float r0 = (float) Math.sqrt(1 - y0 * y0) * r, r1 = (float) Math.sqrt(1 - y1 * y1) * r;
            int c0 = StarFx.argb(StarFx.NIGHT, 0.10f * fade * (1 - y0 * 0.6f)), c1 = StarFx.argb(StarFx.NIGHT, 0.10f * fade * (1 - y1 * 0.6f));
            for (int s = 0; s < seg; s++) {
                float a0 = Mth.TWO_PI * s / seg, a1 = Mth.TWO_PI * (s + 1) / seg;
                StormFx.quad(blend, m, Mth.cos(a0) * r0, y0 * r, Mth.sin(a0) * r0, c0, Mth.cos(a1) * r0, y0 * r, Mth.sin(a1) * r0, c0,
                        Mth.cos(a1) * r1, y1 * r, Mth.sin(a1) * r1, c1, Mth.cos(a0) * r1, y1 * r, Mth.sin(a0) * r1, c1);
            }
        }

        VertexConsumer add = buffers.getBuffer(StarFx.ADD);
        for (int i = 0; i < STARS; i++) {
            int n1 = -1, n2 = -1;
            float d1 = Float.MAX_VALUE, d2 = Float.MAX_VALUE;
            for (int j = 0; j < STARS; j++) {
                if (j == i) continue;
                float d = pts[i].distanceSquared(pts[j]);
                if (d < d1) { d2 = d1; n2 = n1; d1 = d; n1 = j; }
                else if (d < d2) { d2 = d; n2 = j; }
            }
            int col = StarFx.argb(StarFx.STAR_BLUE, 0.22f * fade);
            if (n1 > i) StarFx.line(add, m, pts[i], pts[n1], cam, 0.035f, col, col);
            if (n2 > i && StormFx.hash(i * 3.1f) > 0.4f) StarFx.line(add, m, pts[i], pts[n2], cam, 0.03f, col, col);
        }
        for (int i = 0; i < STARS; i++) {
            float size = (0.12f + 0.1f * StormFx.hash(i * 7.7f)) * StarFx.twinkle(time, i);
            StarFx.star(add, m, pts[i].x, pts[i].y, pts[i].z, cam, size, StarFx.STARLIGHT, 0.95f * fade, time * 0.01f + i);
        }
        StormFx.glowDisc(add, m, 0, 0.05f, 0, r, StarFx.STAR_BLUE, 0.08f * fade);
    }
}
