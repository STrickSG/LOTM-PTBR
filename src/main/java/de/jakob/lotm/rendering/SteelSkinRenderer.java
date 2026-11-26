package de.jakob.lotm.rendering;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import net.minecraft.Util;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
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
import org.joml.Matrix4f;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class SteelSkinRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/steel_skin.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    private SteelSkinRenderer() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (EntityType<?> type : event.getEntityTypes()) {
            EntityRenderer<?> renderer = event.getRenderer(type);
            if (renderer instanceof LivingEntityRenderer<?, ?> living) attach(living);
        }
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> player) attach(player);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void attach(LivingEntityRenderer<?, ?> renderer) {
        ((LivingEntityRenderer) renderer).addLayer(new Layer((LivingEntityRenderer) renderer));
    }

    private static boolean active(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById("steel_skin") instanceof ToggleAbility skin && skin.isActiveForEntity(entity);
    }

    private static final class Layer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

        Layer(RenderLayerParent<T, M> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, T entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible() || !active(entity)) return;

            float light = Math.max(0.45F, (packedLight & 0xFFFF) / (float) 0xF0);
            float pulse = 0.85F + 0.15F * Mth.sin(ageInTicks * 0.08F + entity.getId());
            float intensity = Mth.clamp(0.62F * light * pulse, 0, 1);
            int c = (int) (255 * intensity);
            int color = 0xFF000000 | (c << 16) | ((int) (c * 0.97F) << 8) | (int) Math.min(255, c * 1.06F);

            VertexConsumer consumer = buffers.getBuffer(Types.STEEL);
            getParentModel().renderToBuffer(poseStack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        }
    }

    private static final class Types extends RenderType {

        private static final TexturingStateShard SWEEP = new TexturingStateShard(
                "steel_skin_sweep",
                () -> {
                    float t = (Util.getMillis() % 1_000_000L) / 1000.0F;
                    RenderSystem.setTextureMatrix(new Matrix4f().translation((t * 0.06F) % 1.0F, (t * 0.06F) % 1.0F, 0).scale(1.5F, 1.5F, 1));
                },
                RenderSystem::resetTextureMatrix
        );

        static final RenderType STEEL = create(
                "steel_skin",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                        .setTextureState(new TextureStateShard(TEXTURE, false, false))
                        .setTexturingState(SWEEP)
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(EQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(false)
        );

        private Types() {
            super("unused", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {});
        }
    }
}
