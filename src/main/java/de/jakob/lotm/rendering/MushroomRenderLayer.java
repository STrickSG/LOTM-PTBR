package de.jakob.lotm.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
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
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mutated: clusters of real 3D mushrooms burst out of the body. They sit on the model's own cubes (so they
 * follow head, arms and legs as they animate), grow in over the first seconds of the effect, sway a little,
 * and come in three kinds - red amanitas, brown caps and pale sickly ones - each rising from a fleshy boil.
 * Models without accessible parts fall back to the bounding box.
 */
public class MushroomRenderLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mushroom_atlas.png");

    // atlas regions (pixels of the 64x64 atlas)
    private static final float[][] CAP_UV = {{0, 0}, {32, 0}, {0, 32}};
    private static final float GILL_U = 32, GILL_V = 32, STEM_U = 48, STEM_V = 32, BOIL_U = 32, BOIL_V = 48;

    private static Method headParts, bodyParts;

    private final Random random = new Random();
    private final List<PoseStack.Pose> cubePoses = new ArrayList<>();
    private final List<ModelPart.Cube> cubes = new ArrayList<>();

    public MushroomRenderLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        float growth = MutationVisuals.growth(entity, partialTick);
        if (growth <= 0) return;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        random.setSeed(entity.getUUID().getLeastSignificantBits() ^ 0x5DEECE66DL);

        collectCubes(poseStack);
        float size = Mth.clamp((entity.getBbWidth() + entity.getBbHeight()) / 2.6f, 0.45f, 2.2f);
        int spots = Mth.clamp((int) (6 + size * 4), 5, 16);

        for (int s = 0; s < spots; s++) {
            Anchor anchor = cubes.isEmpty() ? boxAnchor(poseStack, entity) : cubeAnchor();
            int count = 1 + (random.nextFloat() < 0.55f ? 1 : 0) + (random.nextFloat() < 0.25f ? 1 : 0);
            int kind = random.nextFloat() < 0.5f ? 0 : random.nextFloat() < 0.5f ? 1 : 2;
            float delay = random.nextFloat() * 0.45f;
            for (int c = 0; c < count; c++) {
                float g = Mth.clamp((growth - delay - c * 0.12f) / 0.4f, 0f, 1f);
                float scale = (c == 0 ? 1f : 0.55f + random.nextFloat() * 0.3f) * (0.7f + random.nextFloat() * 0.6f) * size;
                float offA = c == 0 ? 0 : (random.nextFloat() - 0.5f) * 0.14f * size;
                float offB = c == 0 ? 0 : (random.nextFloat() - 0.5f) * 0.14f * size;
                float tilt = (c == 0 ? 12f : 30f) * (random.nextFloat() - 0.5f) * 2f;
                float spin = random.nextFloat() * 360f;
                float sway = Mth.sin(ageInTicks * 0.07f + s * 1.7f + c) * 4f;
                if (g <= 0) continue;
                renderMushroom(consumer, anchor, offA, offB, tilt + sway, spin, scale * easeOut(g), kind, packedLight, overlay);
            }
        }
    }

    private static float easeOut(float t) {
        float u = 1 - t;
        return 1 - u * u * u;
    }

    // ------------------------------------------------------------------ anchors

    private record Anchor(PoseStack.Pose pose, Vector3f point, Vector3f normal, Vector3f tangent) {}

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
        // weight cubes by surface area so big body parts carry more growths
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
        PoseStack.Pose pose = cubePoses.get(idx);

        float a = 0.15f + random.nextFloat() * 0.7f, b = 0.15f + random.nextFloat() * 0.7f;
        float x = Mth.lerp(a, c.minX, c.maxX), y = Mth.lerp(b, c.minY, c.maxY), z = Mth.lerp(random.nextFloat() * 0.7f + 0.15f, c.minZ, c.maxZ);
        Vector3f n, t;
        // faces: never the underside (+y in model space)
        switch (random.nextInt(5)) {
            case 0 -> { x = c.maxX; n = new Vector3f(1, 0, 0); t = new Vector3f(0, 0, 1); }
            case 1 -> { x = c.minX; n = new Vector3f(-1, 0, 0); t = new Vector3f(0, 0, 1); }
            case 2 -> { z = c.maxZ; n = new Vector3f(0, 0, 1); t = new Vector3f(1, 0, 0); }
            case 3 -> { z = c.minZ; n = new Vector3f(0, 0, -1); t = new Vector3f(1, 0, 0); }
            default -> { y = c.minY; n = new Vector3f(0, -1, 0); t = new Vector3f(1, 0, 0); }
        }
        return new Anchor(pose, new Vector3f(x / 16f, y / 16f, z / 16f), n, t);
    }

    private Anchor boxAnchor(PoseStack poseStack, T entity) {
        // model space: y points down from 1.5 blocks above the feet
        float w = entity.getBbWidth(), h = entity.getBbHeight();
        float x = (random.nextFloat() - 0.5f) * w * 0.9f, z = (random.nextFloat() - 0.5f) * w * 0.9f;
        float y = 1.501f - random.nextFloat() * h * 0.9f;
        Vector3f n, t;
        switch (random.nextInt(5)) {
            case 0 -> { x = w / 2; n = new Vector3f(1, 0, 0); t = new Vector3f(0, 0, 1); }
            case 1 -> { x = -w / 2; n = new Vector3f(-1, 0, 0); t = new Vector3f(0, 0, 1); }
            case 2 -> { z = w / 2; n = new Vector3f(0, 0, 1); t = new Vector3f(1, 0, 0); }
            case 3 -> { z = -w / 2; n = new Vector3f(0, 0, -1); t = new Vector3f(1, 0, 0); }
            default -> { y = 1.501f - h; n = new Vector3f(0, -1, 0); t = new Vector3f(1, 0, 0); }
        }
        return new Anchor(poseStack.last().copy(), new Vector3f(x, y, z), n, t);
    }

    // ------------------------------------------------------------------ geometry

    private final PoseStack local = new PoseStack();

    private void renderMushroom(VertexConsumer vc, Anchor anchor, float offA, float offB, float tilt, float spin,
                                float scale, int kind, int light, int overlay) {
        PoseStack ps = local;
        ps.pushPose();
        ps.last().pose().set(anchor.pose().pose());
        ps.last().normal().set(anchor.pose().normal());
        Vector3f bit = new Vector3f(anchor.normal()).cross(anchor.tangent());
        ps.translate(anchor.point().x + anchor.tangent().x * offA + bit.x * offB,
                anchor.point().y + anchor.tangent().y * offA + bit.y * offB,
                anchor.point().z + anchor.tangent().z * offA + bit.z * offB);
        ps.mulPose(new Quaternionf().rotationTo(0, 1, 0, anchor.normal().x, anchor.normal().y, anchor.normal().z));
        ps.mulPose(Axis.YP.rotationDegrees(spin));
        ps.mulPose(Axis.XP.rotationDegrees(tilt));
        ps.scale(scale, scale, scale);
        PoseStack.Pose pose = ps.last();

        // proportions per kind: stem height, stem radius, cap radius, cap height, cap droop
        float stemH, stemR, capR, capH, droop, bend;
        switch (kind) {
            case 0 -> { stemH = 0.12f; stemR = 0.036f; capR = 0.12f; capH = 0.08f; droop = 0.025f; bend = 0.015f; }
            case 1 -> { stemH = 0.09f; stemR = 0.038f; capR = 0.14f; capH = 0.04f; droop = 0.008f; bend = 0.02f; }
            default -> { stemH = 0.15f; stemR = 0.03f; capR = 0.085f; capH = 0.1f; droop = 0.03f; bend = 0.035f; }
        }

        boil(vc, pose, stemR * 2.6f, light, overlay);
        float topX = stem(vc, pose, stemH, stemR, bend, light, overlay);
        cap(vc, pose, topX, stemH, capR, capH, droop, CAP_UV[kind], stemR, light, overlay);
        ps.popPose();
    }

    private static final int SEG = 10;

    private void boil(VertexConsumer vc, PoseStack.Pose p, float r, int light, int overlay) {
        float h = r * 0.35f;
        for (int i = 0; i < SEG; i++) {
            float a0 = Mth.TWO_PI * i / SEG, a1 = Mth.TWO_PI * (i + 1) / SEG;
            for (int k = 0; k < 2; k++) {
                float r0 = r * (k == 0 ? 1f : 0.6f), r1 = r * (k == 0 ? 0.6f : 0f);
                float y0 = h * (k == 0 ? -0.2f : 0.75f), y1 = h * (k == 0 ? 0.75f : 1f);
                quad(vc, p,
                        Mth.cos(a0) * r0, y0, Mth.sin(a0) * r0, uvPolar(BOIL_U, 16, a0, r0 / r),
                        Mth.cos(a1) * r0, y0, Mth.sin(a1) * r0, uvPolar(BOIL_U, 16, a1, r0 / r),
                        Mth.cos(a1) * r1, y1, Mth.sin(a1) * r1, uvPolar(BOIL_U, 16, a1, r1 / r),
                        Mth.cos(a0) * r1, y1, Mth.sin(a0) * r1, uvPolar(BOIL_U, 16, a0, r1 / r),
                        BOIL_V, light, overlay);
            }
        }
    }

    /** Tapered, slightly bent stem; returns the x offset of its top. */
    private float stem(VertexConsumer vc, PoseStack.Pose p, float h, float r, float bend, int light, int overlay) {
        int rings = 4;
        for (int k = 0; k < rings; k++) {
            float t0 = (float) k / rings, t1 = (float) (k + 1) / rings;
            float y0 = h * t0, y1 = h * t1;
            float r0 = r * (1.25f - 0.35f * t0), r1 = r * (1.25f - 0.35f * t1);
            float x0 = bend * t0 * t0, x1 = bend * t1 * t1;
            for (int i = 0; i < SEG; i++) {
                float a0 = Mth.TWO_PI * i / SEG, a1 = Mth.TWO_PI * (i + 1) / SEG;
                float u0 = (STEM_U + 16f * i / SEG) / 64f, u1 = (STEM_U + 16f * (i + 1) / SEG) / 64f;
                float v0 = (STEM_V + 32f * (1 - t0)) / 64f, v1 = (STEM_V + 32f * (1 - t1)) / 64f;
                vertex(vc, p, x0 + Mth.cos(a0) * r0, y0, Mth.sin(a0) * r0, u0, v0, Mth.cos(a0), 0, Mth.sin(a0), light, overlay);
                vertex(vc, p, x0 + Mth.cos(a1) * r0, y0, Mth.sin(a1) * r0, u1, v0, Mth.cos(a1), 0, Mth.sin(a1), light, overlay);
                vertex(vc, p, x1 + Mth.cos(a1) * r1, y1, Mth.sin(a1) * r1, u1, v1, Mth.cos(a1), 0, Mth.sin(a1), light, overlay);
                vertex(vc, p, x1 + Mth.cos(a0) * r1, y1, Mth.sin(a0) * r1, u0, v1, Mth.cos(a0), 0, Mth.sin(a0), light, overlay);
            }
        }
        return bend;
    }

    private void cap(VertexConsumer vc, PoseStack.Pose p, float cx, float baseY, float r, float h, float droop,
                     float[] uv, float stemR, int light, int overlay) {
        int rings = 4;
        // dome: ring k at radial fraction f, height follows a squashed sphere, rim droops below the base
        for (int k = 0; k < rings; k++) {
            float f0 = 1f - (float) k / rings, f1 = 1f - (float) (k + 1) / rings;
            float y0 = baseY + capProfile(f0, h, droop), y1 = baseY + capProfile(f1, h, droop);
            for (int i = 0; i < SEG; i++) {
                float a0 = Mth.TWO_PI * i / SEG, a1 = Mth.TWO_PI * (i + 1) / SEG;
                float ny = 0.4f + 0.6f * (1 - f0);
                vertex(vc, p, cx + Mth.cos(a0) * r * f0, y0, Mth.sin(a0) * r * f0, polarU(uv[0], 32, a0, f0), polarV(uv[1], 32, a0, f0), Mth.cos(a0) * f0, ny, Mth.sin(a0) * f0, light, overlay);
                vertex(vc, p, cx + Mth.cos(a1) * r * f0, y0, Mth.sin(a1) * r * f0, polarU(uv[0], 32, a1, f0), polarV(uv[1], 32, a1, f0), Mth.cos(a1) * f0, ny, Mth.sin(a1) * f0, light, overlay);
                vertex(vc, p, cx + Mth.cos(a1) * r * f1, y1, Mth.sin(a1) * r * f1, polarU(uv[0], 32, a1, f1), polarV(uv[1], 32, a1, f1), Mth.cos(a1) * f1, ny, Mth.sin(a1) * f1, light, overlay);
                vertex(vc, p, cx + Mth.cos(a0) * r * f1, y1, Mth.sin(a0) * r * f1, polarU(uv[0], 32, a0, f1), polarV(uv[1], 32, a0, f1), Mth.cos(a0) * f1, ny, Mth.sin(a0) * f1, light, overlay);
            }
        }
        // gills underneath, from the rim in to the stem
        float rimY = baseY - droop, innerY = baseY + h * 0.1f;
        for (int i = 0; i < SEG; i++) {
            float a0 = Mth.TWO_PI * i / SEG, a1 = Mth.TWO_PI * (i + 1) / SEG;
            float fi = stemR / r;
            vertex(vc, p, cx + Mth.cos(a0) * r, rimY, Mth.sin(a0) * r, polarU(GILL_U, 16, a0, 1), polarV(GILL_V, 16, a0, 1), 0, -1, 0, light, overlay);
            vertex(vc, p, cx + Mth.cos(a0) * stemR, innerY, Mth.sin(a0) * stemR, polarU(GILL_U, 16, a0, fi), polarV(GILL_V, 16, a0, fi), 0, -1, 0, light, overlay);
            vertex(vc, p, cx + Mth.cos(a1) * stemR, innerY, Mth.sin(a1) * stemR, polarU(GILL_U, 16, a1, fi), polarV(GILL_V, 16, a1, fi), 0, -1, 0, light, overlay);
            vertex(vc, p, cx + Mth.cos(a1) * r, rimY, Mth.sin(a1) * r, polarU(GILL_U, 16, a1, 1), polarV(GILL_V, 16, a1, 1), 0, -1, 0, light, overlay);
        }
    }

    private static float capProfile(float f, float h, float droop) {
        // f = 1 at the rim, 0 at the top
        return h * Mth.sqrt(Math.max(0, 1 - f * f)) - droop * f * f * f;
    }

    private static float polarU(float u0, float size, float a, float f) {
        return (u0 + size * 0.5f + Mth.cos(a) * f * size * 0.47f) / 64f;
    }

    private static float polarV(float v0, float size, float a, float f) {
        return (v0 + size * 0.5f + Mth.sin(a) * f * size * 0.47f) / 64f;
    }

    private static float[] uvPolar(float u0, float size, float a, float f) {
        return new float[]{polarU(u0, size, a, f), 0};
    }

    private void quad(VertexConsumer vc, PoseStack.Pose p,
                      float x0, float y0, float z0, float[] t0, float x1, float y1, float z1, float[] t1,
                      float x2, float y2, float z2, float[] t2, float x3, float y3, float z3, float[] t3,
                      float v0, int light, int overlay) {
        float vv = (v0 + 8) / 64f;
        vertex(vc, p, x0, y0, z0, t0[0], vv, 0, 1, 0, light, overlay);
        vertex(vc, p, x1, y1, z1, t1[0], vv, 0, 1, 0, light, overlay);
        vertex(vc, p, x2, y2, z2, t2[0], vv + 2 / 64f, 0, 1, 0, light, overlay);
        vertex(vc, p, x3, y3, z3, t3[0], vv + 2 / 64f, 0, 1, 0, light, overlay);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v,
                               float nx, float ny, float nz, int light, int overlay) {
        float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-4f) { nx /= len; ny /= len; nz /= len; } else { ny = 1; }
        vc.addVertex(p.pose(), x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(p, nx, ny, nz);
    }
}
