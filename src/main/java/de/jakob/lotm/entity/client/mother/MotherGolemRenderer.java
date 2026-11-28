package de.jakob.lotm.entity.client.mother;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.mother.MotherGolemEntity;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.IronGolem;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;

public class MotherGolemRenderer extends IronGolemRenderer {
    private static final Map<MotherGolemEntity.Variant, ResourceLocation> TEXTURES = new EnumMap<>(MotherGolemEntity.Variant.class);
    private static final ResourceLocation MAGMA_GLOW = tex("magma_glow");
    private static final ResourceLocation RUNES = tex("runes_glow");

    static {
        for (MotherGolemEntity.Variant variant : MotherGolemEntity.Variant.values()) TEXTURES.put(variant, tex(variant.key()));
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mother/golem/" + name + ".png");
    }

    public MotherGolemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.addLayer(new GlowLayer(this));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull IronGolem entity) {
        return entity instanceof MotherGolemEntity golem ? TEXTURES.get(golem.getVariant()) : super.getTextureLocation(entity);
    }

    private static final class GlowLayer extends RenderLayer<IronGolem, IronGolemModel<IronGolem>> {
        GlowLayer(RenderLayerParent<IronGolem, IronGolemModel<IronGolem>> parent) {
            super(parent);
        }

        @Override
        public void render(@NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int light, @NotNull IronGolem entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(entity instanceof MotherGolemEntity golem) || golem.isInvisible()) return;
            if (golem.getVariant() == MotherGolemEntity.Variant.MAGMA) {
                float flicker = 0.75f + 0.25f * Mth.sin(ageInTicks * 0.21f) * Mth.sin(ageInTicks * 0.13f + 1.3f);
                int c = (int) (flicker * 255);
                getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(MAGMA_GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | c << 16 | c << 8 | c);
            }
            if (golem.getTier() > 0) {
                float pulse = 0.55f + 0.45f * Mth.sin(ageInTicks * 0.08f);
                int c = (int) (pulse * 255);
                getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(RUNES)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | c << 16 | c << 8 | c);
            }
        }
    }
}
