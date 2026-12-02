package de.jakob.lotm.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.block.entity.BrewingCauldronBlockEntity;
import de.jakob.lotm.rendering.bbmodel.BBModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class BrewingCauldronBlockEntityRenderer implements BlockEntityRenderer<BrewingCauldronBlockEntity> {

    /** Blockbench model built by tools/blockbench/build_custom_models.py; its liquid bars use their own texture. */
    private static final String MODEL = "brewing_cauldron";
    private static final float LIQUID_TOP = 11f / 16f;

    private final ItemRenderer itemRenderer;

    public BrewingCauldronBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(BrewingCauldronBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        if (be.getLevel() == null) return;

        float time = be.getLevel().getGameTime() + pt;
        float brew = be.getBrewAnim(pt);
        float progress = be.getProgressFraction(pt);
        float fill = be.getFill(pt);

        int block = Math.max(LightTexture.block(packedLight), Math.round(brew * 13f));
        int glowLight = LightTexture.pack(block, LightTexture.sky(packedLight));

        BBModel model = BBModel.get("bb_models", MODEL);
        int liquid = model.textureIndex("liquid");
        float seconds = time / 20f;
        float finish = be.getFinishAnimSeconds(pt);
        model.resetPose();
        if (finish >= 0f && finish < model.length("brewfinish")) model.apply("brewfinish", finish, 1f);
        model.apply("animation", seconds, 1f);

        pose.pushPose();
        pose.translate(0.5f, 0f, 0.5f);
        for (int texture = 0; texture < model.textureCount(); texture++) {
            if (texture == liquid) continue;
            model.renderTexture(texture, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(model.texture(texture))),
                    packedLight, OverlayTexture.NO_OVERLAY, -1);
        }

        float surface = fill;
        if (be.hasLiquid(pt) && liquid >= 0) {
            surface += brew * (0.6f / 16f + Mth.sin(time * 0.35f) * 0.25f / 16f);
            pose.pushPose();
            pose.translate(0f, surface - LIQUID_TOP, 0f);
            model.renderTexture(liquid, pose, buffers.getBuffer(RenderType.entityTranslucent(model.texture(liquid))),
                    glowLight, OverlayTexture.NO_OVERLAY, liquidColor(be, pt, time, brew));
            pose.popPose();
        }
        pose.popPose();

        renderIngredients(be, pose, buffers, surface, time, brew, progress, glowLight);
        renderOutput(be, pose, buffers, surface, time, pt, packedLight);
    }

    private static int liquidColor(BrewingCauldronBlockEntity be, float pt, float time, float brew) {
        int rgb = be.getLiquidColor(pt);
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        float lift = 0.25f * brew * (0.8f + 0.2f * Mth.sin(time * 0.2f));
        r = Math.min(1f, r + lift * (1f - r) * 0.6f + 0.08f);
        g = Math.min(1f, g + lift * (1f - g) * 0.6f + 0.08f);
        b = Math.min(1f, b + lift * (1f - b) * 0.6f + 0.08f);
        return 0xE0000000 | (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
    }

    private void renderIngredients(BrewingCauldronBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                   float surface, float time, float brew, float progress, int light) {
        List<ItemStack> items = be.getFloatingIngredients();
        if (items.isEmpty()) return;

        int n = items.size();
        float spin = be.getSwirl(0f);
        for (int i = 0; i < n; i++) {
            ItemStack stack = items.get(i);
            boolean main = i == 0 && n > 1;

            float baseRadius = main ? 0.0f : 0.24f;
            float radius = Mth.lerp(brew, baseRadius, baseRadius * (1f - progress * 0.85f));
            float angle = (float) Math.toRadians(spin * (main ? 0.5f : 1.0f) + i * (360f / Math.max(1, n - 1)));
            float bob = Mth.sin(time * 0.12f + i * 1.7f) * 0.015f;
            float hover = Mth.lerp(brew, 0.05f, 0.14f - progress * 0.22f);
            float y = surface + hover + bob;
            float scale = (main ? 0.32f : 0.22f) * (1f - brew * progress * 0.75f);
            if (scale <= 0.01f) continue;

            pose.pushPose();
            pose.translate(0.5f + Mth.cos(angle) * radius, y, 0.5f + Mth.sin(angle) * radius);
            pose.mulPose(Axis.YP.rotationDegrees(-spin * 2f - i * 47f));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(brew, 70f, 25f) + Mth.sin(time * 0.1f + i) * 10f));
            pose.scale(scale, scale, scale);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose,
                    buffers, be.getLevel(), (int) be.getBlockPos().asLong() + i);
            pose.popPose();
        }
    }

    private void renderOutput(BrewingCauldronBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                              float surface, float time, float pt, int packedLight) {
        ItemStack out = be.getOutputStack();
        float anim = be.getOutputAnim(pt);
        if (out.isEmpty() || anim < 0.01f) return;

        float eased = 1f - (1f - anim) * (1f - anim) * (1f - anim);
        float y = Mth.lerp(eased, surface, 1.05f) + Mth.sin(time * 0.08f) * 0.03f * eased;
        float scale = 0.42f * (0.3f + 0.7f * eased);

        pose.pushPose();
        pose.translate(0.5f, y, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.0f));
        pose.scale(scale, scale, scale);
        int light = LightTexture.pack(Math.max(LightTexture.block(packedLight), 12), LightTexture.sky(packedLight));
        itemRenderer.renderStatic(out, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose,
                buffers, be.getLevel(), (int) be.getBlockPos().asLong());
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(BrewingCauldronBlockEntity be) {
        return new AABB(be.getBlockPos()).expandTowards(0, 1, 0);
    }
}
