package de.jakob.lotm.entity.client.forsaken_land;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.forsaken_land.SixWingedGargoyleEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class SixWingedGargoyleRenderer extends MobRenderer<SixWingedGargoyleEntity, SixWingedGargoyleModel<SixWingedGargoyleEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("six_winged_gargoyle");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("six_winged_gargoyle_glow");

    public SixWingedGargoyleRenderer(EntityRendererProvider.Context context) {
        super(context, new SixWingedGargoyleModel<>(context.bakeLayer(SixWingedGargoyleModel.LAYER_LOCATION)), 0.7f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW, SixWingedGargoyleEntity::isAwake));
    }

    @Override
    protected @Nullable RenderType getRenderType(SixWingedGargoyleEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        if (!bodyVisible && !translucent) return glowing ? RenderType.outline(TEXTURE) : null;
        return translucent ? RenderType.itemEntityTranslucentCull(TEXTURE) : RenderType.entityCutoutNoCull(TEXTURE);
    }

    @Override
    protected void scale(SixWingedGargoyleEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.1f, 1.1f, 1.1f);
    }

    @Override
    public ResourceLocation getTextureLocation(SixWingedGargoyleEntity entity) {
        return TEXTURE;
    }
}
