package de.jakob.lotm.rendering.sun;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.attachments.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static de.jakob.lotm.rendering.sun.SunStarDrawer.*;

@OnlyIn(Dist.CLIENT)
public final class SunFormRenderer {
    private SunFormRenderer() {}

    public static final String ENVOY = "envoy", SUN = "sun", EMBODIMENT = "embodiment";
    private static final int IGNITE_TICKS = 20;

    private static final Look ENVOY_LOOK = new Look(CORE_HOT, GOLD, EMBER, 0.03f, 0, 0.85f, 1f, 0.016f);
    private static final Look SUN_LOOK = new Look(PALE, GOLD, AMBER, 0.022f, 0, 1.05f, 1.1f, 0.013f);
    private static final Look EMBODIMENT_LOOK = new Look(WHITE, PALE, GOLD, 0.018f, 0, 1.25f, 1.2f, 0.011f);

    private static final Map<Integer, int[]> SEEN = new HashMap<>();

    public static float radius(String tier) {
        return switch (tier == null ? "" : tier) {
            case SUN -> 2.6f;
            case EMBODIMENT -> 3.6f;
            default -> 1.9f;
        };
    }

    public static float cameraDistance(LivingEntity entity) {
        return radius(entity.getData(ModAttachments.TRANSFORMATION_COMPONENT).getAdditionalData()) * 2.4f + 3f;
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, float partialTick) {
        String tier = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT).getAdditionalData();
        float r = radius(tier);
        Look look = switch (tier == null ? "" : tier) {
            case SUN -> SUN_LOOK;
            case EMBODIMENT -> EMBODIMENT_LOOK;
            default -> ENVOY_LOOK;
        };

        int now = entity.tickCount;
        if (SEEN.size() > 256) SEEN.clear();
        int[] seen = SEEN.computeIfAbsent(entity.getId(), id -> new int[]{now, now});
        if (now - seen[1] > 10 || now < seen[0]) seen[0] = now;
        seen[1] = now;
        float age = now - seen[0] + partialTick;
        float ignite = smooth(age / IGNITE_TICKS);

        float t = (entity.tickCount + partialTick) / 20f;
        float cy = entity.getBbHeight() * 0.5f;
        Vec3 cam = Minecraft.getInstance().getEntityRenderDispatcher().camera.getPosition()
                .subtract(entity.getPosition(partialTick)).subtract(0, cy, 0);
        Vector3f eye = new Vector3f((float) cam.x, (float) cam.y, (float) cam.z);
        long seed = entity.getUUID().getLeastSignificantBits();

        pose.pushPose();
        pose.translate(0, cy, 0);
        float rr = r * (0.3f + 0.7f * ignite);
        star(pose, buffers, rr, t, eye, seed, look.withBrightness(look.brightness() * (0.5f + 0.5f * ignite)));
        if (SUN.equals(tier)) {
            crowns(buffers, pose, rr, t, 1, 1.55f, GOLD, 0.4f * ignite);
        } else if (EMBODIMENT.equals(tier)) {
            crowns(buffers, pose, rr, t, 2, 1.6f, PALE, 0.4f * ignite);
            billboard(glow(buffers, BLOOM), pose, 0, 0, 0, rr * 11f, GOLD, 0.08f * ignite, 0);
        }
        if (age < IGNITE_TICKS) {
            billboard(glow(buffers, BLOOM), pose, 0, 0, 0, r * 7f, CORE_HOT, Mth.sin(age / IGNITE_TICKS * Mth.PI) * 0.9f, 0);
        }
        pose.popPose();
    }

    public static void sunbird(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, float partialTick, float scale) {
        float t = (entity.tickCount + partialTick) / 20f;
        float cy = 46f / 16f * scale;
        float r = 1.1f * scale;
        Look look = new Look(CORE_HOT, GOLD, EMBER, 0, 0, 0.8f, 0.9f, 0);
        pose.pushPose();
        pose.translate(0, cy, 0);
        corona(buffers, pose, r, t, look, 1f);
        VertexConsumer motes = glow(buffers, MOTE);
        Random rnd = new Random(entity.getId() * 31L);
        for (int k = 0; k < 28; k++) {
            float cycle = (t * (0.25f + rnd.nextFloat() * 0.25f) + rnd.nextFloat()) % 1f;
            float a = rnd.nextFloat() * Mth.TWO_PI + t * 0.3f;
            float d = r * (0.6f + rnd.nextFloat() * 1.6f) * (1 + cycle * 0.4f);
            float y = (cycle * 3.2f - 0.8f) * scale;
            billboard(motes, pose, Mth.cos(a) * d, y, Mth.sin(a) * d, 0.12f * scale * (1.2f - cycle * 0.6f),
                    lerp(CORE_HOT, EMBER, cycle), 0.8f * Mth.sin(cycle * Mth.PI), 0);
        }
        VertexConsumer bloom = glow(buffers, BLOOM);
        billboard(bloom, pose, 0, 0, 0, r * 7f, GOLD, 0.16f + 0.03f * Mth.sin(t * 1.7f), 0);
        billboard(bloom, pose, 0, 0, 0, r * 3f, CORE_HOT, 0.22f, 0);
        pose.popPose();
    }
}
