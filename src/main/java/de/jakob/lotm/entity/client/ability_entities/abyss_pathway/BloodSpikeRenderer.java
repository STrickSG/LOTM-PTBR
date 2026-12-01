package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodSpikeEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the blood spike: a smooth pointed (octagonal) cone stretching from the body toward the target.
 * No waves or scrolling textures - shape and texture are static.
 * Two passes: a dark dense core and a bright translucent shell around it (glow).
 */
public class BloodSpikeRenderer extends EntityRenderer<BloodSpikeEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_pool.png");

    private static final int RINGS = 12;
    private static final int SIDES = 8;
    private static final int VERTS = (RINGS + 1) * (SIDES + 1);

    private final float[] pos = new float[VERTS * 3];
    private final float[] nrm = new float[VERTS * 3];
    private final float[] uv = new float[VERTS * 2];

    public BloodSpikeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(BloodSpikeEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int flight = entity.getFlightTicks();
        if (flight <= 0) {
            return;
        }
        Vec3 d = entity.targetVec().subtract(entity.position());
        double dist = d.length();
        if (dist < 0.05) {
            return;
        }
        float nx = (float) (d.x / dist);
        float ny = (float) (d.y / dist);
        float nz = (float) (d.z / dist);

        float age = entity.tickCount + partialTick;
        float vis = entity.visibility(age);
        if (vis <= 0.0F) {
            return;
        }
        float tip = entity.travel(age);
        float tail = Math.max(0.0F, tip - BloodSpikeEntity.LENGTH);
        if (tip - tail < 0.05F) {
            return;
        }

        // orthonormal basis (n, u, w) around the spike axis
        float ux = -nz;
        float uy = 0.0F;
        float uz = nx;
        float ul = Mth.sqrt(ux * ux + uz * uz);
        if (ul < 1.0E-3F) {
            ux = 1.0F;
            uz = 0.0F;
        } else {
            ux /= ul;
            uz /= ul;
        }
        float wx = ny * uz - nz * uy;
        float wy = nz * ux - nx * uz;
        float wz = nx * uy - ny * ux;

        int light = LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 6),
                Math.max(LightTexture.sky(packedLight), 6));
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        PoseStack.Pose pose = poseStack.last();

        build(vis, tip, tail, nx, ny, nz, ux, uy, uz, wx, wy, wz, 1.0F, 0.0F);
        emit(consumer, pose, light, 210, 150, 150, (int) (255.0F * vis));

        build(vis, tip, tail, nx, ny, nz, ux, uy, uz, wx, wy, wz, 1.35F, 0.37F);
        emit(consumer, pose, light, 255, 60, 60, (int) (255.0F * 0.3F * vis));

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private void build(float vis, float tip, float tail,
                       float nx, float ny, float nz, float ux, float uy, float uz,
                       float wx, float wy, float wz, float radiusScale, float vOffset) {
        float len = tip - tail;
        int idx = 0;
        for (int i = 0; i <= RINGS; i++) {
            float along = tail + len * i / RINGS;
            // q: 0 at the tip, 1 at the base of the spike (grows as it emerges from the body)
            float q = (tip - along) / BloodSpikeEntity.LENGTH;
            float r = BloodSpikeEntity.BASE_RADIUS * radiusScale
                    * (float) Math.pow(Math.min(q, 1.0F), 0.7)
                    * (0.4F + 0.6F * vis);
            for (int j = 0; j <= SIDES; j++) {
                float a = Mth.TWO_PI * j / SIDES;
                float c = Mth.cos(a);
                float s = Mth.sin(a);
                float ox = ux * c + wx * s;
                float oy = uy * c + wy * s;
                float oz = uz * c + wz * s;
                pos[idx * 3] = nx * along + ox * r;
                pos[idx * 3 + 1] = ny * along + oy * r;
                pos[idx * 3 + 2] = nz * along + oz * r;
                nrm[idx * 3] = ox;
                nrm[idx * 3 + 1] = oy;
                nrm[idx * 3 + 2] = oz;
                uv[idx * 2] = 2.0F * j / SIDES;
                uv[idx * 2 + 1] = along * 0.5F + vOffset;
                idx++;
            }
        }
    }

    private void emit(VertexConsumer consumer, PoseStack.Pose pose, int light, int r, int g, int b, int a) {
        int stride = SIDES + 1;
        for (int i = 0; i < RINGS; i++) {
            for (int j = 0; j < SIDES; j++) {
                int p0 = i * stride + j;
                int p1 = p0 + 1;
                int p2 = (i + 1) * stride + j + 1;
                int p3 = (i + 1) * stride + j;
                put(consumer, pose, p0, light, r, g, b, a);
                put(consumer, pose, p1, light, r, g, b, a);
                put(consumer, pose, p2, light, r, g, b, a);
                put(consumer, pose, p3, light, r, g, b, a);
            }
        }
    }

    private void put(VertexConsumer consumer, PoseStack.Pose pose, int i, int light,
                     int r, int g, int b, int a) {
        consumer.addVertex(pose, pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                .setColor(r, g, b, a)
                .setUv(uv[i * 2], uv[i * 2 + 1])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nrm[i * 3], nrm[i * 3 + 1], nrm[i * 3 + 2]);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodSpikeEntity entity) {
        return TEXTURE;
    }
}
