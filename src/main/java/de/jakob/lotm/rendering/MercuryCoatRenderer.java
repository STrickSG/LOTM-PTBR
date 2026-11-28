package de.jakob.lotm.rendering;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.twilight_giant.MercuryArmoryAbility;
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
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/** Client-side the coat is recognised like MercuryArmoryAbility.coated: a hidden mercury caster standing inside the target. */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class MercuryCoatRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mercury_coat.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    private MercuryCoatRenderer() {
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

    private static boolean coated(LivingEntity entity) {
        for (Player player : entity.level().players()) {
            if (player != entity && player.distanceToSqr(entity) < 0.04D && MercuryArmoryAbility.isHidden(player)) return true;
        }
        return false;
    }

    private static final class Layer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

        Layer(RenderLayerParent<T, M> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, T entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible() || !coated(entity)) return;
            float light = Math.max(0.55F, (packedLight & 0xFFFF) / (float) 0xF0);
            float ripple = 0.92F + 0.08F * Mth.sin(ageInTicks * 0.21F + entity.getId());
            int c = (int) (255 * Mth.clamp(light * ripple, 0F, 1F));
            int color = 0xFF000000 | ((int) (c * 0.94F) << 16) | ((int) (c * 0.96F) << 8) | c;
            VertexConsumer consumer = buffers.getBuffer(Types.MERCURY);
            getParentModel().renderToBuffer(poseStack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        }
    }

    private static final class Types extends RenderType {

        private static final TexturingStateShard FLOW = new TexturingStateShard(
                "mercury_coat_flow",
                () -> {
                    float t = (Util.getMillis() % 1_000_000L) / 1000.0F;
                    RenderSystem.setTextureMatrix(new Matrix4f()
                            .translation(0.03F * Mth.sin(t * 0.7F), -(t * 0.11F) % 1.0F, 0)
                            .scale(1.25F, 1.25F, 1));
                },
                RenderSystem::resetTextureMatrix
        );

        static final RenderType MERCURY = create(
                "mercury_coat",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                        .setTextureState(new TextureStateShard(TEXTURE, false, false))
                        .setTexturingState(FLOW)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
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
