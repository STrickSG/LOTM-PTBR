package de.jakob.lotm.entity.client.uniqueness;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public final class UniquenessRelicRenderer {

    private record Baked(ModelPart root, Map<String, ModelPart> parts, ResourceLocation texture, ResourceLocation glow) {}

    private static final Map<String, Baked> CACHE = new HashMap<>();
    private static EntityModelSet cachedFor;

    private UniquenessRelicRenderer() {
    }

    public static boolean has(String pathway) {
        return UniquenessModels.LAYERS.containsKey(pathway);
    }

    private static Baked baked(String pathway) {
        EntityModelSet models = Minecraft.getInstance().getEntityModels();
        if (models != cachedFor) {
            CACHE.clear();
            cachedFor = models;
        }
        return CACHE.computeIfAbsent(pathway, p -> {
            ModelLayerLocation layer = UniquenessModels.LAYERS.get(p);
            ModelPart root = models.bakeLayer(layer);
            return new Baked(root, UniquenessModels.parts(p, root),
                    ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/uniqueness/" + p + ".png"),
                    ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/uniqueness/" + p + "_glow.png"));
        });
    }

    public static float time(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : (mc.level.getGameTime() % 100000L) + partialTick;
    }

    public static void render(String pathway, PoseStack poseStack, MultiBufferSource buffer, int light, float time, float scale) {
        render(pathway, poseStack, buffer, light, time, scale, 0);
    }

    public static void render(String pathway, PoseStack poseStack, MultiBufferSource buffer, int light, float time, float scale, long seed) {
        if (!has(pathway)) return;
        Baked b = baked(pathway);
        UniquenessBehaviours.Look look = UniquenessBehaviours.animate(pathway, b.root(), b.parts(), time, seed);

        poseStack.pushPose();
        float s = scale * 0.85F;
        poseStack.scale(s, -s, -s);
        int alpha = (int) (255 * Mth.clamp(look.alpha(), 0, 1));
        b.root().render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(b.texture())), light, OverlayTexture.NO_OVERLAY, (alpha << 24) | 0xFFFFFF);
        int g = (int) (255 * Mth.clamp(0.85F * look.glow() * look.alpha(), 0, 1));
        int glow = 0xFF000000 | (g << 16) | (g << 8) | g;
        b.root().render(poseStack, buffer.getBuffer(RenderType.eyes(b.glow())), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glow);
        poseStack.popPose();
    }
}
