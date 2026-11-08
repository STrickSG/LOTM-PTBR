package de.jakob.lotm.entity.client.forsaken_land;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.function.Predicate;

public class ForsakenGlowLayer<T extends Mob, M extends EntityModel<T>> extends EyesLayer<T, M> {

    private final RenderType renderType;
    private final Predicate<T> visible;

    public ForsakenGlowLayer(RenderLayerParent<T, M> parent, ResourceLocation texture, Predicate<T> visible) {
        super(parent);
        this.renderType = RenderType.eyes(texture);
        this.visible = visible;
    }

    public ForsakenGlowLayer(RenderLayerParent<T, M> parent, ResourceLocation texture) {
        this(parent, texture, e -> true);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!visible.test(entity) || entity.isInvisible()) return;
        super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
    }

    @Override
    public RenderType renderType() {
        return renderType;
    }
}
