package de.jakob.lotm.rendering.mother;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.effect.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MotherTraitLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation BONE = ResourceLocation.withDefaultNamespace("textures/block/bone_block_side.png");
    private static final ResourceLocation BONE_TOP = ResourceLocation.withDefaultNamespace("textures/block/bone_block_top.png");
    private static final ItemStack[] GROWTHS = {
            new ItemStack(Items.APPLE), new ItemStack(Items.POPPY), new ItemStack(Items.DANDELION), new ItemStack(Items.WHEAT),
            new ItemStack(Items.SWEET_BERRIES), new ItemStack(Items.CARROT), new ItemStack(Items.MELON), new ItemStack(Items.PUMPKIN),
            new ItemStack(Items.FLOWERING_AZALEA), new ItemStack(Items.OXEYE_DAISY), new ItemStack(Items.ALLIUM), new ItemStack(Items.GLOW_BERRIES),
            new ItemStack(Items.BEETROOT), new ItemStack(Items.SUNFLOWER), new ItemStack(Items.PEONY), new ItemStack(Items.LILY_OF_THE_VALLEY)};
    private static final int OVERGROWN_SPOTS = 30;
    private static final ResourceLocation[] OVERGROWTH_SKIN = {
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mother/overgrowth_0.png"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mother/overgrowth_1.png"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mother/overgrowth_2.png"),
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mother/overgrowth_3.png")};

    private static Method headParts, bodyParts;

    private final Random random = new Random();
    private final List<PoseStack.Pose> cubePoses = new ArrayList<>();
    private final List<ModelPart.Cube> cubes = new ArrayList<>();
    private final PoseStack local = new PoseStack();

    public MotherTraitLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean bone = entity.hasEffect(ModEffects.BONE_PLATED);
        MobEffectInstance overgrown = entity.getEffect(ModEffects.OVERGROWN);
        if (!bone && overgrown == null || entity.isInvisible()) return;

        collectCubes(poseStack);
        float size = Mth.clamp((entity.getBbWidth() + entity.getBbHeight()) / 2.4f, 0.5f, 2.4f);
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);

        if (bone) {
            random.setSeed(entity.getUUID().getMostSignificantBits() ^ 0xB0E5L);
            VertexConsumer side = buffer.getBuffer(RenderType.entityCutoutNoCull(BONE));
            int plates = Mth.clamp((int) (10 + size * 6), 8, 26);
            for (int i = 0; i < plates; i++) {
                Anchor anchor = cubes.isEmpty() ? boxAnchor(poseStack, entity) : cubeAnchor();
                plate(side, anchor, size, light, overlay);
            }
        }

        if (overgrown != null) {
            random.setSeed(entity.getUUID().getLeastSignificantBits() ^ 0x0F1A2L);
            float growth = Mth.clamp((overgrown.getDuration() > 0 ? (20 * 15 - overgrown.getDuration() + partialTick) : 300) / 80f, 0.05f, 1f);
            int stage = Mth.clamp((int) (growth * OVERGROWTH_SKIN.length), 0, OVERGROWTH_SKIN.length - 1);
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityDecal(OVERGROWTH_SKIN[stage])), light, overlay, 0xFFFFFFFF);
            var itemRenderer = Minecraft.getInstance().getItemRenderer();
            for (int i = 0; i < OVERGROWN_SPOTS; i++) {
                Anchor anchor = cubes.isEmpty() ? boxAnchor(poseStack, entity) : cubeAnchor();
                ItemStack stack = GROWTHS[random.nextInt(GROWTHS.length)];
                float delay = random.nextFloat() * 0.5f;
                float g = Mth.clamp((growth - delay) / 0.5f, 0f, 1f);
                float scale = (0.75f + random.nextFloat() * 0.75f) * size * (0.2f + 0.8f * easeOut(g));
                float spin = random.nextFloat() * 360f, tilt = (random.nextFloat() - 0.5f) * 50f;
                float sway = Mth.sin(ageInTicks * 0.09f + i) * 5f;
                if (g <= 0) continue;
                PoseStack ps = place(anchor, 0.06f * size);
                ps.mulPose(Axis.YP.rotationDegrees(spin));
                ps.mulPose(Axis.XP.rotationDegrees(tilt + sway));
                ps.translate(0, scale * 0.35f, 0);
                ps.scale(scale, scale, scale);
                itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, ps, buffer, entity.level(), i);
                ps.popPose();
            }
        }
    }

    private static float easeOut(float t) {
        float u = 1 - t;
        return 1 - u * u * u;
    }

    private void plate(VertexConsumer vc, Anchor anchor, float size, int light, int overlay) {
        float w = (0.12f + random.nextFloat() * 0.1f) * size, l = (0.14f + random.nextFloat() * 0.12f) * size, t = 0.035f * size;
        PoseStack ps = place(anchor, 0);
        ps.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360f));
        ps.mulPose(Axis.XP.rotationDegrees((random.nextFloat() - 0.5f) * 20f));
        PoseStack.Pose pose = ps.last();
        float u0 = random.nextInt(8) / 16f, v0 = random.nextInt(8) / 16f, du = 0.45f, dv = 0.45f;
        quad(vc, pose, -w, t, -l, w, t, -l, w, t, l, -w, t, l, u0, v0, du, dv, 0, 1, 0, light, overlay);
        quad(vc, pose, -w, 0, -l, -w, t, -l, -w, t, l, -w, 0, l, u0, v0, 0.06f, dv, -1, 0, 0, light, overlay);
        quad(vc, pose, w, 0, l, w, t, l, w, t, -l, w, 0, -l, u0, v0, 0.06f, dv, 1, 0, 0, light, overlay);
        quad(vc, pose, -w, 0, l, -w, t, l, w, t, l, w, 0, l, u0, v0, du, 0.06f, 0, 0, 1, light, overlay);
        quad(vc, pose, w, 0, -l, w, t, -l, -w, t, -l, -w, 0, -l, u0, v0, du, 0.06f, 0, 0, -1, light, overlay);
        ps.popPose();
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3, float u, float v, float du, float dv,
                             float nx, float ny, float nz, int light, int overlay) {
        Matrix4f m = pose.pose();
        vc.addVertex(m, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u + du, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u + du, v + dv).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u, v + dv).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private record Anchor(PoseStack.Pose pose, Vector3f point, Vector3f normal) {}

    private PoseStack place(Anchor anchor, float lift) {
        PoseStack ps = local;
        ps.pushPose();
        ps.last().pose().set(anchor.pose().pose());
        ps.last().normal().set(anchor.pose().normal());
        ps.translate(anchor.point().x + anchor.normal().x * lift, anchor.point().y + anchor.normal().y * lift, anchor.point().z + anchor.normal().z * lift);
        ps.mulPose(new Quaternionf().rotationTo(0, 1, 0, anchor.normal().x, anchor.normal().y, anchor.normal().z));
        return ps;
    }

    private void collectCubes(PoseStack poseStack) {
        cubePoses.clear();
        cubes.clear();
        ModelPart.Visitor visitor = (pose, path, index, cube) -> {
            cubePoses.add(pose.copy());
            cubes.add(cube);
        };
        M model = getParentModel();
        if (model instanceof HierarchicalModel<?> hierarchical) {
            hierarchical.root().visit(poseStack, visitor);
        } else if (model instanceof AgeableListModel<?> ageable) {
            try {
                if (headParts == null) {
                    headParts = AgeableListModel.class.getDeclaredMethod("headParts");
                    bodyParts = AgeableListModel.class.getDeclaredMethod("bodyParts");
                    headParts.setAccessible(true);
                    bodyParts.setAccessible(true);
                }
                for (Method m : new Method[]{headParts, bodyParts}) {
                    for (Object part : (Iterable<?>) m.invoke(ageable)) {
                        if (part instanceof ModelPart p && p.visible) p.visit(poseStack, visitor);
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                cubePoses.clear();
                cubes.clear();
            }
        }
    }

    private Anchor cubeAnchor() {
        float total = 0;
        float[] areas = new float[cubes.size()];
        for (int i = 0; i < cubes.size(); i++) {
            ModelPart.Cube c = cubes.get(i);
            float w = c.maxX - c.minX, h = c.maxY - c.minY, d = c.maxZ - c.minZ;
            areas[i] = w * h + h * d + w * d + 0.01f;
            total += areas[i];
        }
        float pick = random.nextFloat() * total;
        int idx = 0;
        while (idx < areas.length - 1 && (pick -= areas[idx]) > 0) idx++;
        ModelPart.Cube c = cubes.get(idx);
        float x = Mth.lerp(0.1f + random.nextFloat() * 0.8f, c.minX, c.maxX);
        float y = Mth.lerp(0.1f + random.nextFloat() * 0.8f, c.minY, c.maxY);
        float z = Mth.lerp(0.1f + random.nextFloat() * 0.8f, c.minZ, c.maxZ);
        Vector3f n;
        switch (random.nextInt(5)) {
            case 0 -> { x = c.maxX; n = new Vector3f(1, 0, 0); }
            case 1 -> { x = c.minX; n = new Vector3f(-1, 0, 0); }
            case 2 -> { z = c.maxZ; n = new Vector3f(0, 0, 1); }
            case 3 -> { z = c.minZ; n = new Vector3f(0, 0, -1); }
            default -> { y = c.minY; n = new Vector3f(0, -1, 0); }
        }
        return new Anchor(cubePoses.get(idx), new Vector3f(x / 16f, y / 16f, z / 16f), n);
    }

    private Anchor boxAnchor(PoseStack poseStack, T entity) {
        float w = entity.getBbWidth(), h = entity.getBbHeight();
        float x = (random.nextFloat() - 0.5f) * w * 0.9f, z = (random.nextFloat() - 0.5f) * w * 0.9f;
        float y = 1.501f - random.nextFloat() * h * 0.9f;
        Vector3f n;
        switch (random.nextInt(5)) {
            case 0 -> { x = w / 2; n = new Vector3f(1, 0, 0); }
            case 1 -> { x = -w / 2; n = new Vector3f(-1, 0, 0); }
            case 2 -> { z = w / 2; n = new Vector3f(0, 0, 1); }
            case 3 -> { z = -w / 2; n = new Vector3f(0, 0, -1); }
            default -> { y = 1.501f - h; n = new Vector3f(0, -1, 0); }
        }
        return new Anchor(poseStack.last().copy(), new Vector3f(x, y, z), n);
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
            if (renderer instanceof LivingEntityRenderer living) living.addLayer(new MotherTraitLayer(living));
        }
    }
}
