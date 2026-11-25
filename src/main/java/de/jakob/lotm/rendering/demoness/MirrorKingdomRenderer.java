package de.jakob.lotm.rendering.demoness;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.MirrorKingdomEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.Random;

public class MirrorKingdomRenderer extends EntityRenderer<MirrorKingdomEntity> {

    private static final int RINGS = 14;
    private static final int SEGMENTS = 44;
    private static final int SHARDS = 48;

    public MirrorKingdomRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(@NotNull MirrorKingdomEntity entity, @NotNull Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(@NotNull MirrorKingdomEntity entity, float yaw, float partialTick, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        float life = entity.lifetime();
        float rise = Mth.clamp(age / 40f, 0f, 1f);
        float fade = Mth.clamp((life - age) / 30f, 0f, 1f);
        float radius = entity.radius();
        if (fade <= 0) return;
        Vec3 camera = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick));

        VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
        PoseStack.Pose last = pose.last();
        float sweep = age * 0.012f;
        for (int ring = 0; ring < RINGS; ring++) {
            float lat0 = ring * Mth.HALF_PI / RINGS, lat1 = (ring + 1) * Mth.HALF_PI / RINGS;
            for (int seg = 0; seg < SEGMENTS; seg++) {
                float lon0 = seg * Mth.TWO_PI / SEGMENTS + ring * 0.07f, lon1 = (seg + 1) * Mth.TWO_PI / SEGMENTS + ring * 0.07f;
                Vector3f a = point(radius, lat0, lon0, rise), b = point(radius, lat0, lon1, rise);
                Vector3f c = point(radius, lat1, lon1, rise), d = point(radius, lat1, lon0, rise);
                Vector3f center = new Vector3f(a).add(b).add(c).add(d).mul(0.25f);
                Vector3f normal = new Vector3f(center).normalize();
                Vector3f view = new Vector3f((float) (center.x - camera.x), (float) (center.y - camera.y), (float) (center.z - camera.z)).normalize();
                float facing = Math.abs(normal.dot(view));
                float glint = Math.max(0, Mth.cos((lon0 + lat0 * 2.3f) - sweep * 6f));
                glint = glint * glint * glint * glint;
                float alpha = (0.05f + 0.22f * (1 - facing) + 0.35f * glint) * fade;
                int pane = color(0.72f + 0.2f * glint, 0.68f + 0.25f * glint, 0.92f, alpha);
                shrink(a, center, 0.94f);
                shrink(b, center, 0.94f);
                shrink(c, center, 0.94f);
                shrink(d, center, 0.94f);
                quad(consumer, last, a, b, c, d, pane);
                int frame = color(0.85f, 0.82f, 1f, (0.18f + 0.3f * glint) * fade);
                edge(consumer, last, a, b, frame, radius * 0.0035f);
                edge(consumer, last, b, c, frame, radius * 0.0035f);
            }
        }

        Random random = new Random(entity.getId());
        for (int i = 0; i < SHARDS; i++) {
            float orbit = radius * (0.15f + random.nextFloat() * 0.7f);
            float height = 2 + random.nextFloat() * radius * 0.5f * rise;
            float speed = 0.004f + random.nextFloat() * 0.01f;
            float angle = random.nextFloat() * Mth.TWO_PI + age * speed;
            float size = 0.4f + random.nextFloat() * 1.1f;
            pose.pushPose();
            pose.translate(Mth.cos(angle) * orbit, height + Mth.sin(age * 0.03f + i) * 0.6f, Mth.sin(angle) * orbit);
            pose.mulPose(Axis.YP.rotation(age * 0.02f + i));
            pose.mulPose(Axis.XP.rotation(age * 0.013f + i * 0.5f));
            PoseStack.Pose shard = pose.last();
            float shine = 0.4f + 0.6f * Math.max(0, Mth.sin(age * 0.08f + i * 1.7f));
            int tint = color(0.85f, 0.85f, 1f, 0.35f * shine * fade);
            Vector3f p0 = new Vector3f(0, size, 0), p1 = new Vector3f(size * 0.6f, -size * 0.4f, 0), p2 = new Vector3f(-size * 0.5f, -size * 0.6f, 0);
            quad(consumer, shard, p0, p1, p2, p2, tint);
            pose.popPose();
        }
    }

    private static Vector3f point(float radius, float latitude, float longitude, float rise) {
        float horizontal = Mth.cos(latitude) * radius;
        return new Vector3f(Mth.cos(longitude) * horizontal, Mth.sin(latitude) * radius * rise, Mth.sin(longitude) * horizontal);
    }

    private static void shrink(Vector3f point, Vector3f center, float factor) {
        point.sub(center).mul(factor).add(center);
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {
        consumer.addVertex(pose, a.x, a.y, a.z).setColor(color);
        consumer.addVertex(pose, b.x, b.y, b.z).setColor(color);
        consumer.addVertex(pose, c.x, c.y, c.z).setColor(color);
        consumer.addVertex(pose, d.x, d.y, d.z).setColor(color);
        consumer.addVertex(pose, d.x, d.y, d.z).setColor(color);
        consumer.addVertex(pose, c.x, c.y, c.z).setColor(color);
        consumer.addVertex(pose, b.x, b.y, b.z).setColor(color);
        consumer.addVertex(pose, a.x, a.y, a.z).setColor(color);
    }

    private static void edge(VertexConsumer consumer, PoseStack.Pose pose, Vector3f from, Vector3f to, int color, float width) {
        Vector3f up = new Vector3f(from).add(to).normalize().mul(width);
        quad(consumer, pose, new Vector3f(from).sub(up), new Vector3f(to).sub(up), new Vector3f(to).add(up), new Vector3f(from).add(up), color);
    }

    private static int color(float r, float g, float b, float a) {
        return (Mth.clamp((int) (a * 255), 0, 255) << 24) | (Mth.clamp((int) (r * 255), 0, 255) << 16)
                | (Mth.clamp((int) (g * 255), 0, 255) << 8) | Mth.clamp((int) (b * 255), 0, 255);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull MirrorKingdomEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
