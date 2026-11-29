package de.jakob.lotm.rendering.red_priest;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class FogOfWarClient {

    private record Zone(float radius, boolean friendly, long expires) {
    }

    private static final ResourceLocation PUFF = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/fx/red_priest/fog_puff.png");
    private static final float[] FOG = {0.31f, 0.26f, 0.26f};
    private static final int BANKS = 36;
    private static final Map<Integer, Zone> ZONES = new HashMap<>();

    private static float depth;
    private static boolean friendlyInside;

    private FogOfWarClient() {
    }

    public static void apply(int casterId, float radius, boolean friendly, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (ticks <= 0) ZONES.remove(casterId);
        else ZONES.put(casterId, new Zone(radius, friendly, mc.level.getGameTime() + ticks));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ZONES.clear();
            depth = 0;
            return;
        }
        long now = mc.level.getGameTime();
        ZONES.values().removeIf(z -> z.expires() < now);

        float target = 0;
        boolean friendly = true;
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        for (Map.Entry<Integer, Zone> entry : ZONES.entrySet()) {
            Entity caster = mc.level.getEntity(entry.getKey());
            if (caster == null) continue;
            double d = caster.getEyePosition().distanceTo(cam);
            float inside = (float) Mth.clamp((entry.getValue().radius() - d) / 5.0, 0, 1);
            if (inside > target) {
                target = inside;
                friendly = entry.getValue().friendly();
            }
        }
        depth = Mth.lerp(0.15f, depth, target);
        if (target > 0) friendlyInside = friendly;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (depth < 0.01f || event.isCanceled()) return;
        float near = friendlyInside ? 4f : 0.5f;
        float far = friendlyInside ? 30f : 7f;
        event.setFogShape(FogShape.SPHERE);
        event.setNearPlaneDistance(Mth.lerp(depth, event.getNearPlaneDistance(), near));
        event.setFarPlaneDistance(Mth.lerp(depth, event.getFarPlaneDistance(), far));
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (depth < 0.01f) return;
        event.setRed(Mth.lerp(depth, event.getRed(), FOG[0]));
        event.setGreen(Mth.lerp(depth, event.getGreen(), FOG[1]));
        event.setBlue(Mth.lerp(depth, event.getBlue(), FOG[2]));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ZONES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = mc.level.getGameTime() + partial;
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Vector3f left = new Vector3f(camera.getLeftVector()), up = new Vector3f(camera.getUpVector());
        PoseStack poseStack = event.getPoseStack();
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RedPriestRenderTypes.soft(PUFF);
        VertexConsumer c = buffers.getBuffer(type);

        for (Map.Entry<Integer, Zone> entry : ZONES.entrySet()) {
            Entity caster = mc.level.getEntity(entry.getKey());
            if (caster == null) continue;
            Vec3 center = caster.getPosition(partial);
            float radius = entry.getValue().radius();
            for (int i = 0; i < BANKS; i++) {
                float seed = entry.getKey() * 0.37f + i * 3.17f;
                float angle = WarFx.hash(seed) * Mth.TWO_PI + time * 0.0025f * (WarFx.hash(seed + 1) - 0.5f);
                float dist = radius * (0.25f + 0.8f * Mth.sqrt(WarFx.hash(seed + 2)));
                float height = 0.5f + 5f * WarFx.hash(seed + 3) + Mth.sin(time * 0.01f + seed) * 0.6f;
                float size = 5f + 5f * WarFx.hash(seed + 4);
                Vec3 p = center.add(Mth.cos(angle) * dist, height, Mth.sin(angle) * dist);
                double toCam = p.distanceTo(cam);
                float near = (float) Mth.clamp((toCam - size * 0.4) / (size * 0.8), 0, 1);
                float alpha = 0.32f * near;
                if (alpha < 0.01f) continue;
                Vector3f rel = new Vector3f((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z));
                puff(c, m, rel, left, up, size, alpha, seed + time * 0.002f);
            }
        }
        buffers.endBatch(type);
    }

    private static void puff(VertexConsumer c, Matrix4f m, Vector3f center, Vector3f left, Vector3f up, float size, float alpha, float roll) {
        float h = size * 0.5f;
        float cr = Mth.cos(roll), sr = Mth.sin(roll);
        Vector3f a = new Vector3f(left).mul(cr).add(new Vector3f(up).mul(sr)).mul(h);
        Vector3f b = new Vector3f(up).mul(cr).sub(new Vector3f(left).mul(sr)).mul(h);
        int r = (int) (FOG[0] * 255 * 1.25f), g = (int) (FOG[1] * 255 * 1.25f), bl = (int) (FOG[2] * 255 * 1.25f), al = (int) (alpha * 255);
        c.addVertex(m, center.x - a.x - b.x, center.y - a.y - b.y, center.z - a.z - b.z).setUv(0, 1).setColor(r, g, bl, al);
        c.addVertex(m, center.x + a.x - b.x, center.y + a.y - b.y, center.z + a.z - b.z).setUv(1, 1).setColor(r, g, bl, al);
        c.addVertex(m, center.x + a.x + b.x, center.y + a.y + b.y, center.z + a.z + b.z).setUv(1, 0).setColor(r, g, bl, al);
        c.addVertex(m, center.x - a.x + b.x, center.y - a.y + b.y, center.z - a.z + b.z).setUv(0, 0).setColor(r, g, bl, al);
    }
}
