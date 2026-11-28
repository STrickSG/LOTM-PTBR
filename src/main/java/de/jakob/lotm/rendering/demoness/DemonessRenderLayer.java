package de.jakob.lotm.rendering.demoness;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class DemonessRenderLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    private static final ResourceLocation[] STONE = {
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/demoness/petrify_1.png"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/demoness/petrify_2.png"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/demoness/petrify_3.png")};
    private static final ResourceLocation MIRROR = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/demoness/mirror_sheen.png");

    public DemonessRenderLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!DemonessClientState.hasAny(entity)) return;
        int stacks = DemonessClientState.amount(entity, DemonessStatus.Kind.PETRIFY);
        if (stacks > 0) {
            int stage = stacks <= 2 ? 0 : stacks <= 5 ? 1 : 2;
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityDecal(STONE[stage])), light,
                    OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
        if (DemonessClientState.has(entity, DemonessStatus.Kind.FUSE) || DemonessClientState.has(entity, DemonessStatus.Kind.MIRROR_GLASS)) {
            float shimmer = 0.45f + 0.15f * Mth.sin(ageInTicks * 0.15f);
            int alpha = (int) (shimmer * 255);
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(MIRROR)), 0xF000F0,
                    OverlayTexture.NO_OVERLAY, (alpha << 24) | 0xFFFFFF);
        }
    }

    @EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            event.getSkins().forEach(skin -> add(event.getSkin(skin)));
            event.getEntityTypes().forEach(type -> add(event.getRenderer(type)));
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static void add(Object renderer) {
            if (renderer instanceof LivingEntityRenderer living) living.addLayer(new DemonessRenderLayer(living));
        }
    }
}
