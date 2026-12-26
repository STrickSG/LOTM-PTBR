package de.jakob.lotm.entity.client.ability_entities.justiciar_pathway.ancient_court;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.justiciar_pathway.AncientCourtEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.List;

public class AncientCourtEntityRenderer extends EntityRenderer<AncientCourtEntity> {

    private static final List<AncientCourtModel.Part> PARTS = AncientCourtModel.build();
    private static final AncientCourtModel.Material[] MATERIALS = AncientCourtModel.Material.values();
    private static final RenderType[] TYPES = {
            RenderType.entityCutoutNoCull(texture("court_stone")),
            RenderType.entityCutoutNoCull(texture("court_floor")),
            RenderType.entityCutoutNoCull(texture("court_gold")),
            RenderType.entityCutoutNoCull(texture("court_marble")),
            RenderType.entityCutoutNoCull(texture("court_dark")),
            RenderType.entityCutoutNoCull(texture("court_frieze")),
            RenderType.entityCutoutNoCull(texture("court_banner")),
            RenderType.entityCutoutNoCull(texture("court_carpet")),
            RenderType.entityCutoutNoCull(texture("court_steel"))
    };

    private static final float RISE_TICKS = 36f;
    private static final float ASSEMBLE_TICKS = 40f;
    private static final int MIN_STONE_LIGHT = 6;
    private static final int MIN_GOLD_LIGHT = 12;

    private static int leastLight(AncientCourtModel.Material material) {
        return switch (material) {
            case STEEL -> 15;
            case GOLD -> MIN_GOLD_LIGHT;
            default -> MIN_STONE_LIGHT;
        };
    }

    public AncientCourtEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/ancient_court/" + name + ".png");
    }

    @Override
    public void render(AncientCourtEntity entity, float yaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, yaw, partialTicks, poseStack, buffer, packedLight);

        float age = entity.tickCount + partialTicks;
        float left = Mth.clamp((entity.getDuration() - age) / 80f, 0f, 1f);
        float turn = -entity.getYRot() * Mth.DEG_TO_RAD;
        float cos = Mth.cos(turn);
        float sin = Mth.sin(turn);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(turn));
        PoseStack.Pose pose = poseStack.last();

        int[] light = new int[PARTS.size()];
        float[] sunk = new float[PARTS.size()];
        int[] shown = new int[PARTS.size()];
        for (int i = 0; i < light.length; i++) {
            AncientCourtModel.Part part = PARTS.get(i);
            light[i] = light(entity, part.x * cos + part.z * sin, part.z * cos - part.x * sin);
            if (part.assembled) {
                float built = Math.min((age - part.delay) / ASSEMBLE_TICKS, (left - 0.55f) / 0.45f);
                shown[i] = (int) (part.quads.size() * Mth.clamp(built, 0f, 1f));
            } else {
                float up = Mth.clamp((age - part.delay) / RISE_TICKS, 0f, 1f);
                float down = Math.min(1f, left / 0.6f);
                up = 1f - (1f - up) * (1f - up) * (1f - up);
                sunk[i] = -part.height * (1f - Math.min(up, down * down * (3f - 2f * down)));
                shown[i] = sunk[i] <= -part.height + 0.01f ? 0 : part.quads.size();
            }
        }

        for (AncientCourtModel.Material material : MATERIALS) {
            VertexConsumer consumer = buffer.getBuffer(TYPES[material.ordinal()]);
            int least = leastLight(material);
            for (int i = 0; i < light.length; i++) {
                AncientCourtModel.Part part = PARTS.get(i);
                if (shown[i] == 0) continue;
                int lit = LightTexture.pack(Math.max(least, LightTexture.block(light[i])), LightTexture.sky(light[i]));
                for (int q = 0; q < shown[i]; q++) {
                    AncientCourtModel.Quad quad = part.quads.get(q);
                    if (quad.material() == material) draw(consumer, pose, quad.data(), sunk[i], lit);
                }
            }
        }

        poseStack.popPose();
    }

    private static void draw(VertexConsumer consumer, PoseStack.Pose pose, float[] d, float dy, int light) {
        for (int i = 0; i < 20; i += 5) {
            consumer.addVertex(pose, d[i], d[i + 1] + dy, d[i + 2])
                    .setColor(0xFFFFFFFF)
                    .setUv(d[i + 3], d[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, d[20], d[21], d[22]);
        }
    }

    private static int light(AncientCourtEntity entity, float x, float z) {
        int block = 0;
        int sky = 0;
        for (int y = 1; y <= 9; y += 4) {
            int l = LevelRenderer.getLightColor(entity.level(), BlockPos.containing(entity.getX() + x, entity.getY() + y, entity.getZ() + z));
            block = Math.max(block, LightTexture.block(l));
            sky = Math.max(sky, LightTexture.sky(l));
        }
        return LightTexture.pack(block, sky);
    }

    @Override
    public boolean shouldRender(AncientCourtEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(AncientCourtEntity entity) {
        return texture("court_stone");
    }
}
