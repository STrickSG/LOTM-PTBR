package de.jakob.lotm.entity.client.ability_entities.hermit_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity;
import de.jakob.lotm.rendering.hermit.StarFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;

public class StarRenderer extends EntityRenderer<StarEntity> {

    private static final int TRAIL = 12;
    private static final Map<StarEntity, ArrayDeque<Vec3>> TRAILS = new WeakHashMap<>();

    public StarRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull StarEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(@NotNull StarEntity entity, @NotNull net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return true;
    }

    /** Nothing in the entity pass: water and clouds come later and would paint over it. See StarlightLateRenderer. */
    @Override
    public void render(@NotNull StarEntity star, float yaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int light) {
    }

    public static void draw(StarEntity star, float partialTicks, PoseStack poseStack, MultiBufferSource buffers) {
        double ox = Mth.lerp(partialTicks, star.xo, star.getX());
        double oy = Mth.lerp(partialTicks, star.yo, star.getY());
        double oz = Mth.lerp(partialTicks, star.zo, star.getZ());
        Vec3 world = new Vec3(ox, oy, oz);
        LivingEntity owner = star.owner();
        if (star.state() == StarEntity.ORBIT && owner != null) {
            world = StarEntity.orbitPosition(owner, star.slot(), owner.tickCount, partialTicks);
        }

        ArrayDeque<Vec3> trail = TRAILS.computeIfAbsent(star, s -> new ArrayDeque<>());
        if (trail.isEmpty() || trail.peekLast().distanceToSqr(world) > 0.0025) {
            trail.addLast(world);
            while (trail.size() > TRAIL) trail.removeFirst();
        }

        float time = star.tickCount + partialTicks;
        Matrix4f m = poseStack.last().pose();
        Vector3f cam = StormFx.camera(ox, oy, oz);
        VertexConsumer add = buffers.getBuffer(StarFx.ADD);

        Vector3f[] pts = new Vector3f[trail.size()];
        int i = 0;
        for (Vec3 p : trail) pts[i++] = new Vector3f((float) (p.x - ox), (float) (p.y - oy), (float) (p.z - oz));
        boolean flying = star.state() == StarEntity.FLYING;
        StarFx.trail(add, m, pts, i, cam, flying ? 0.2f : 0.09f, StarFx.STARLIGHT, flying ? 0.8f : 0.45f);

        float lx = (float) (world.x - ox), ly = (float) (world.y - oy), lz = (float) (world.z - oz);
        float tw = StarFx.twinkle(time, star.getId());
        float size = switch (star.state()) {
            case StarEntity.FLYING -> 0.32f;
            case StarEntity.HANGING -> 0.42f + 0.05f * Mth.sin(time * 0.1f);
            default -> 0.22f;
        };
        if (star.tickCount < 8) size *= (star.tickCount + partialTicks) / 8f;
        StarFx.star(add, m, lx, ly, lz, cam, size * tw, StarFx.STARLIGHT, 0.95f, time * 0.02f + star.getId());
        if (star.state() == StarEntity.HANGING) StormFx.glowSprite(add, m, lx, ly, lz, cam, 1.6f, StarFx.STAR_BLUE, 0.12f * tw);
    }
}
