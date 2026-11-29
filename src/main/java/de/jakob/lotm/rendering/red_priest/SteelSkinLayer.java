package de.jakob.lotm.rendering.red_priest;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.red_priest.SteelSkinAbility;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class SteelSkinLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    private static final ResourceLocation ALLOY = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/red_priest/steel_skin.png");
    private static final ResourceLocation SHEEN = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/red_priest/steel_skin_sheen.png");

    private final HumanoidModel<T> shell;

    public SteelSkinLayer(RenderLayerParent<T, M> parent) {
        super(parent);
        this.shell = new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.62f), 0f), 64, 32).bakeRoot());
        this.shell.hat.visible = false;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(getParentModel() instanceof HumanoidModel<T> parent) || !SteelSkinAbility.isActive(entity)) return;
        parent.copyPropertiesTo(shell);
        shell.hat.visible = false;
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0f);

        shell.renderToBuffer(poseStack, buffers.getBuffer(RenderType.armorCutoutNoCull(ALLOY)), light, overlay, 0xFFFFFFFF);

        float t = (ageInTicks + entity.getId() * 7) * 0.004f;
        float glint = 0.35f + 0.15f * Mth.sin(ageInTicks * 0.05f + entity.getId());
        int c = (int) (glint * 255);
        int color = 0xFF000000 | (c << 16) | (c << 8) | Math.min(255, c + 12);
        shell.renderToBuffer(poseStack, buffers.getBuffer(RenderType.energySwirl(SHEEN, t % 1f, (t * 0.6f) % 1f)), light, OverlayTexture.NO_OVERLAY, color);
    }

    @EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {

        private Registration() {
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (EntityType<?> type : event.getEntityTypes()) {
                if (event.getRenderer(type) instanceof LivingEntityRenderer<?, ?> living) attach(living);
            }
            for (var skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> living) attach(living);
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static void attach(LivingEntityRenderer<?, ?> renderer) {
            if (renderer.getModel() instanceof HumanoidModel<?>) ((LivingEntityRenderer) renderer).addLayer(new SteelSkinLayer(renderer));
        }
    }
}
