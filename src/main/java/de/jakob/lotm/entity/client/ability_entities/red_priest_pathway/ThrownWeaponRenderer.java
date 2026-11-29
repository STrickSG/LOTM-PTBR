package de.jakob.lotm.entity.client.ability_entities.red_priest_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.beyonders.abilities.red_priest.weaponize.Payload;
import de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.ThrownWeaponEntity;
import de.jakob.lotm.rendering.red_priest.WarFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.PriestFlameVariants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class ThrownWeaponRenderer extends EntityRenderer<ThrownWeaponEntity> {

    private final ItemRenderer itemRenderer;

    public ThrownWeaponRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.15f;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull ThrownWeaponEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(@NotNull ThrownWeaponEntity entity, float yaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int light) {
        if (entity.tickCount < 2 && entityRenderDispatcher.camera.getEntity().distanceToSqr(entity) < 12.25) return;
        ItemStack stack = entity.getItem();
        float time = entity.tickCount + partialTicks;
        ThrownWeaponEntity.Mode mode = entity.mode();
        Vec3 motion = entity.getDeltaMovement();
        boolean burning = mode == ThrownWeaponEntity.Mode.AUGMENTED;

        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() * 0.5f, 0);
        float scale = mode == ThrownWeaponEntity.Mode.ARTILLERY ? 1.35f : 1.1f;
        if (entity.payload() == Payload.ARROW && motion.lengthSqr() > 1.0e-4) {
            float flightYaw = (float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG);
            float flightPitch = (float) (Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG);
            poseStack.mulPose(Axis.YP.rotationDegrees(flightYaw - 90f));
            poseStack.mulPose(Axis.ZP.rotationDegrees(flightPitch - 45f));
        } else {
            float flightYaw = motion.horizontalDistanceSqr() > 1.0e-6 ? (float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG) : entity.getYRot();
            poseStack.mulPose(Axis.YP.rotationDegrees(flightYaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(time * (burning ? 28f : 22f)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(time * 7f));
        }
        poseStack.scale(scale, scale, scale);
        int itemLight = burning ? LightTexture.FULL_BRIGHT : light;
        itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, itemLight, OverlayTexture.NO_OVERLAY, poseStack, buffers,
                entity.level(), entity.getId());
        poseStack.popPose();

        if (burning) fireball(entity, time, partialTicks, poseStack, buffers);
        else if (mode == ThrownWeaponEntity.Mode.ARTILLERY) streak(entity, partialTicks, poseStack, buffers, WarFx.STEEL, 0.25f);
        else if (motion.lengthSqr() > 0.6) streak(entity, partialTicks, poseStack, buffers, WarFx.GLASS, 0.14f);

        super.render(entity, yaw, partialTicks, poseStack, buffers, light);
    }

    public static float[] flame(int sequence) {
        return switch (PriestFlameVariants.byId(sequence)) {
            case DEFAULT, CRIMSON -> new float[]{1.00f, 0.42f, 0.10f};
            case WHITISH_RED -> new float[]{1.00f, 0.62f, 0.45f};
            case WHITE -> new float[]{1.00f, 0.95f, 0.85f};
            case WHITISH_BLUE -> new float[]{0.70f, 0.88f, 1.00f};
            case AZURE -> new float[]{0.30f, 0.62f, 1.00f};
            case AZURE_VIOLENT -> new float[]{0.45f, 0.42f, 1.00f};
            case VIOLENT -> new float[]{0.68f, 0.30f, 1.00f};
            case DARK -> new float[]{0.45f, 0.12f, 0.55f};
        };
    }

    private static Vector3f camera(ThrownWeaponEntity entity, float partialTicks) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTicks);
        return new Vector3f((float) (cam.x - at.x), (float) (cam.y - at.y), (float) (cam.z - at.z));
    }

    private static void fireball(ThrownWeaponEntity entity, float time, float partialTicks, PoseStack poseStack, MultiBufferSource buffers) {
        float[] rgb = flame(entity.flameSequence());
        float[] core = WarFx.lerp(rgb, new float[]{1f, 1f, 0.92f}, 0.6f);
        Matrix4f m = poseStack.last().pose();
        Vector3f cam = camera(entity, partialTicks);
        float cy = entity.getBbHeight() * 0.5f;
        float flicker = 0.85f + 0.15f * Mth.sin(time * 1.7f) * Mth.sin(time * 0.63f + 1.1f);
        VertexConsumer add = buffers.getBuffer(StormFx.ADD);

        StormFx.glowSprite(add, m, 0, cy, 0, cam, 1.05f * flicker, rgb, 0.55f);
        StormFx.glowSprite(add, m, 0, cy, 0, cam, 0.55f * flicker, core, 0.8f);
        for (int i = 0; i < 5; i++) {
            float a = time * 0.4f + i * Mth.TWO_PI / 5f;
            float r = 0.32f + 0.08f * Mth.sin(time * 0.9f + i);
            StormFx.glowSprite(add, m, Mth.cos(a) * r, cy + Mth.sin(a * 1.3f) * r * 0.7f, Mth.sin(a) * r, cam, 0.3f, rgb, 0.45f);
        }
        tail(add, m, entity, cam, cy, rgb, core, 0.9f, 7f);
    }

    private static void streak(ThrownWeaponEntity entity, float partialTicks, PoseStack poseStack, MultiBufferSource buffers,
                               float[] rgb, float alpha) {
        Matrix4f m = poseStack.last().pose();
        Vector3f cam = camera(entity, partialTicks);
        float cy = entity.getBbHeight() * 0.5f;
        tail(buffers.getBuffer(StormFx.ADD), m, entity, cam, cy, rgb, rgb, alpha * 0.3f, 3.5f);
    }

    private static void tail(VertexConsumer add, Matrix4f m, ThrownWeaponEntity entity, Vector3f cam, float cy,
                             float[] rgb, float[] core, float width, float lengthPerSpeed) {
        Vec3 motion = entity.getDeltaMovement();
        double speed = motion.length();
        if (speed < 0.05) return;
        Vector3f back = new Vector3f((float) -motion.x, (float) -motion.y, (float) -motion.z).normalize();
        float length = (float) Math.min(9.0, speed * lengthPerSpeed);
        int n = 10;
        Vector3f[] path = new Vector3f[n];
        float[] w = new float[n];
        int[] col = new int[n];
        int[] colCore = new int[n];
        for (int i = 0; i < n; i++) {
            float f = i / (float) (n - 1);
            path[i] = new Vector3f(back).mul(f * length).add(0, cy, 0);
            w[i] = width * (1f - f) * (1f - f * 0.3f);
            col[i] = WarFx.argb(rgb, 0.55f * (1f - f));
            colCore[i] = WarFx.argb(core, 0.7f * (1f - f) * (1f - f));
        }
        StormFx.ribbon(add, m, path, n, cam, w, col);
        for (int i = 0; i < n; i++) w[i] *= 0.4f;
        StormFx.ribbon(add, m, path, n, cam, w, colCore);
    }
}
