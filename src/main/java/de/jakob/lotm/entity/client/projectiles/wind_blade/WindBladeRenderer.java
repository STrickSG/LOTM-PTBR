package de.jakob.lotm.entity.client.projectiles.wind_blade;

import org.joml.Matrix4f;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.WindBladeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class WindBladeRenderer extends EntityRenderer<WindBladeEntity> {

    private WindBladeModel model;

    public WindBladeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new WindBladeModel<>(context.bakeLayer(WindBladeModel.LAYER_LOCATION));
    }

    @Override
    public void render(WindBladeEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.getTags().contains("petrified")) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot()) + 90.0F));
            VertexConsumer stone = ItemRenderer.getFoilBufferDirect(buffer, this.model.renderType(LOTMCraft.STONE_TEXTURE), false, false);
            this.model.renderToBuffer(poseStack, stone, packedLight, OverlayTexture.NO_OVERLAY, 0xFF808080);
            poseStack.popPose();
        } else {
            renderCrescent(entity, partialTicks, poseStack, buffer);
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private void renderCrescent(WindBladeEntity entity, float partialTicks, PoseStack poseStack, MultiBufferSource buffer) {
        Vec3 motion = entity.getDeltaMovement();
        Vec3 forward = motion.lengthSqr() > 1e-4 ? motion.normalize() : Vec3.directionFromRotation(entity.getXRot(), entity.getYRot());
        Vec3 up = new Vec3(0, 1, 0).subtract(forward.scale(forward.y));
        up = up.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : up.normalize();
        Vec3 side = forward.cross(up).normalize();

        float age = entity.tickCount + partialTicks;
        Vec3 centre = new Vec3(0, entity.getBbHeight() * 0.5, 0);
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());

        for (int sheet = -1; sheet <= 1; sheet++) {
            double fan = Math.toRadians(sheet * 24);
            Vec3 f = forward.scale(Math.cos(fan)).add(side.scale(Math.sin(fan)));
            float sheetAlpha = sheet == 0 ? 1f : 0.55f;
            double height = HALF_HEIGHT * (1 + 0.04 * Math.sin(age * 1.3 + sheet));
            float flicker = 0.85f + 0.15f * Mth.sin(age * 2.1f + sheet * 2);
            crescent(consumer, matrix, centre, f, up, height, BULGE, THICKNESS * 1.8, 150, 205, 235, 0.22f * sheetAlpha * flicker);
            crescent(consumer, matrix, centre, f, up, height * 0.96, BULGE, THICKNESS, 225, 245, 255, 0.75f * sheetAlpha * flicker);
            for (int k = -2; k <= 2; k++) {
                double t = k * 0.38;
                Vec3 lead = centre.add(up.scale(height * t)).add(f.scale(BULGE * (1 - t * t)));
                Vec3 tail = lead.subtract(f.scale(1.4 + 0.3 * Math.sin(age * 0.9 + k)));
                strip(consumer, matrix, lead, tail, up.scale(0.025), 210, 240, 255, 0.35f * sheetAlpha);
            }
        }
    }

    private static final double HALF_HEIGHT = 1.35;
    private static final double BULGE = 0.55;
    private static final double THICKNESS = 0.32;
    private static final int SEGMENTS = 24;

    private static void crescent(VertexConsumer consumer, Matrix4f matrix, Vec3 centre, Vec3 forward, Vec3 up,
                                 double halfHeight, double bulge, double thickness, int r, int g, int b, float alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            double t0 = -1 + 2.0 * i / SEGMENTS;
            double t1 = -1 + 2.0 * (i + 1) / SEGMENTS;
            Vec3 lead0 = centre.add(up.scale(halfHeight * t0)).add(forward.scale(bulge * (1 - t0 * t0)));
            Vec3 lead1 = centre.add(up.scale(halfHeight * t1)).add(forward.scale(bulge * (1 - t1 * t1)));
            Vec3 back0 = lead0.subtract(forward.scale(thickness * Math.pow(1 - t0 * t0, 0.7)));
            Vec3 back1 = lead1.subtract(forward.scale(thickness * Math.pow(1 - t1 * t1, 0.7)));
            int a0 = (int) (255 * alpha * (1 - 0.6 * Math.abs(t0)));
            int a1 = (int) (255 * alpha * (1 - 0.6 * Math.abs(t1)));
            quad(consumer, matrix, lead0, lead1, back1, back0, r, g, b, a0, a1, 0, 0);
        }
    }

    private static void strip(VertexConsumer consumer, Matrix4f matrix, Vec3 from, Vec3 to, Vec3 half, int r, int g, int b, float alpha) {
        int a = (int) (255 * alpha);
        quad(consumer, matrix, from.subtract(half), from.add(half), to.add(half), to.subtract(half), r, g, b, a, a, 0, 0);
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
                             int r, int g, int b, int a0, int a1, int a2, int a3) {
        vertex(consumer, matrix, p0, r, g, b, a0);
        vertex(consumer, matrix, p1, r, g, b, a1);
        vertex(consumer, matrix, p2, r, g, b, a2);
        vertex(consumer, matrix, p3, r, g, b, a3);
        vertex(consumer, matrix, p3, r, g, b, a3);
        vertex(consumer, matrix, p2, r, g, b, a2);
        vertex(consumer, matrix, p1, r, g, b, a1);
        vertex(consumer, matrix, p0, r, g, b, a0);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 p, int r, int g, int b, int a) {
        consumer.addVertex(matrix, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }

    protected int getBlockLightLevel(WindBladeEntity projectileEntity, BlockPos blockpos) { return 15; }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull WindBladeEntity entity) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/wind_blade/wind_blade.png");
    }
}