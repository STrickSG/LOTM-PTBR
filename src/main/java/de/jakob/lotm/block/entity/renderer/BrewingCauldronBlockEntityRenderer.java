package de.jakob.lotm.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.block.entity.BrewingCauldronBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class BrewingCauldronBlockEntityRenderer implements BlockEntityRenderer<BrewingCauldronBlockEntity> {

    private static final ResourceLocation WATER_STILL = ResourceLocation.withDefaultNamespace("block/water_still");

    private static final float INNER_MIN = 2f / 16f + 0.002f;
    private static final float INNER_MAX = 14f / 16f - 0.002f;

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

        float surface = fill;
        if (be.hasLiquid(pt)) {
            surface += brew * (0.6f / 16f + Mth.sin(time * 0.35f) * 0.25f / 16f);
            renderLiquid(be, pose, buffers, surface, time, pt, brew, glowLight);
        }

        renderIngredients(be, pose, buffers, surface, time, brew, progress, glowLight);
        renderOutput(be, pose, buffers, surface, time, pt, packedLight);
    }

    private void renderLiquid(BrewingCauldronBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                              float y, float time, float pt, float brew, int light) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(WATER_STILL);
        int rgb = be.getLiquidColor(pt);
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;

        float lift = 0.25f * brew * (0.8f + 0.2f * Mth.sin(time * 0.2f));
        r = Math.min(1f, r + lift * (1f - r) * 0.6f + 0.08f);
        g = Math.min(1f, g + lift * (1f - g) * 0.6f + 0.08f);
        b = Math.min(1f, b + lift * (1f - b) * 0.6f + 0.08f);
        float alpha = 0.88f;

        VertexConsumer vc = buffers.getBuffer(RenderType.translucent());
        PoseStack.Pose last = pose.last();

        float angle = (float) Math.toRadians(be.getSwirl(pt));
        float cu = (sprite.getU0() + sprite.getU1()) / 2f;
        float cv = (sprite.getV0() + sprite.getV1()) / 2f;
        float hu = (sprite.getU1() - sprite.getU0()) * 0.35f;   // 0.35 * sqrt(2) < 0.5: corners stay inside the sprite
        float hv = (sprite.getV1() - sprite.getV0()) * 0.35f;
        float cos = Mth.cos(angle), sin = Mth.sin(angle);

        float[][] corners = {{INNER_MIN, INNER_MIN, -1, -1}, {INNER_MIN, INNER_MAX, -1, 1},
                {INNER_MAX, INNER_MAX, 1, 1}, {INNER_MAX, INNER_MIN, 1, -1}};
        for (float[] c : corners) {
            float u = cu + (c[2] * cos - c[3] * sin) * hu;
            float v = cv + (c[2] * sin + c[3] * cos) * hv;
            vc.addVertex(last, c[0], y, c[1]).setColor(r, g, b, alpha).setUv(u, v).setLight(light)
                    .setNormal(last, 0f, 1f, 0f);
        }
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
