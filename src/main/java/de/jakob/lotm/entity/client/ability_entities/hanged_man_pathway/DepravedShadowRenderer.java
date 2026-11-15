package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.DepravedShadowEntity;
import de.jakob.lotm.rendering.hanged_man.TintedBufferSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class DepravedShadowRenderer extends MobRenderer<DepravedShadowEntity, PlayerModel<DepravedShadowEntity>> {

    private static final ResourceLocation EYES = HangedManRenderLayers.texture("depraved_eyes");

    public DepravedShadowRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new Eyes(this));
    }

    @Override
    public void render(DepravedShadowEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float flicker = 0.1f + 0.04f * Mth.sin((entity.tickCount + partialTick) * 0.4f);
        super.render(entity, yaw, partialTick, poseStack, new TintedBufferSource(buffer, flicker, flicker * 0.6f, flicker * 1.4f, light), light);
    }

    @Override
    public ResourceLocation getTextureLocation(DepravedShadowEntity entity) {
        return entity.getSource().map(uuid -> {
            if (Minecraft.getInstance().getConnection() == null) return DefaultPlayerSkin.get(uuid).texture();
            PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(uuid);
            return info != null ? info.getSkin().texture() : DefaultPlayerSkin.get(uuid).texture();
        }).orElse(DefaultPlayerSkin.getDefaultTexture());
    }

    private static class Eyes extends RenderLayer<DepravedShadowEntity, PlayerModel<DepravedShadowEntity>> {
        Eyes(RenderLayerParent<DepravedShadowEntity, PlayerModel<DepravedShadowEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, DepravedShadowEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
            MultiBufferSource source = buffer instanceof TintedBufferSource tinted ? tinted.delegate() : buffer;
            int glow = (int) (200 + 55 * Mth.sin(age * 0.3f));
            getParentModel().renderToBuffer(poseStack, source.getBuffer(RenderType.eyes(EYES)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.color(255, glow, glow, glow));
        }
    }
}
