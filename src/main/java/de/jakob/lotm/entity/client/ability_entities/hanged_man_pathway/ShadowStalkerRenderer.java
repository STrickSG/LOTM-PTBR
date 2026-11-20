package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowStalkerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ShadowStalkerRenderer extends MobRenderer<ShadowStalkerEntity, ShadowStalkerModel<ShadowStalkerEntity>> {

    private static final ResourceLocation TEXTURE = HangedManRenderLayers.texture("shadow_stalker");
    private static final ResourceLocation GLOW = HangedManRenderLayers.texture("shadow_stalker_glow");

    public ShadowStalkerRenderer(EntityRendererProvider.Context context) {
        super(context, new ShadowStalkerModel<>(context.bakeLayer(ShadowStalkerModel.LAYER_LOCATION)), 0.6f);
        addLayer(new HangedManRenderLayers.Haze<>(this, TEXTURE, 1.06f, 0.4f, 0x60100820));
        addLayer(new HangedManRenderLayers.Glow<>(this, GLOW, ShadowStalkerRenderer::tint, 0.11f));
    }

    private static int tint(ShadowStalkerEntity entity) {
        return switch (entity.getDisposition()) {
            case ShadowStalkerEntity.RAVENOUS -> 0xFF2A2A;
            case ShadowStalkerEntity.NEUTRAL -> 0xB8C8D8;
            default -> 0xFFFFFF;
        };
    }

    @Override
    public void render(ShadowStalkerEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float emerge = entity.getEmergeProgress(partialTick);
        poseStack.pushPose();
        float eased = 1 - (1 - emerge) * (1 - emerge);
        poseStack.translate(0, -(1 - eased) * entity.getBbHeight() * 1.05, 0);
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
        poseStack.popPose();
    }

    @Override
    protected void scale(ShadowStalkerEntity entity, PoseStack poseStack, float partialTick) {
        float s = 1.1f + 0.02f * Mth.sin((entity.tickCount + partialTick) * 0.05f);
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowStalkerEntity entity) {
        return TEXTURE;
    }
}
