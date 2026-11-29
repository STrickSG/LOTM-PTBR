package de.jakob.lotm.rendering.paragon;

import de.jakob.lotm.LOTMCraft;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draws all active effects in the world in passes: opaque, models, blending, glow, text. */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class VfxRenderer {

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        List<VfxEffects.Effect> list = VfxManager.all();
        if (list.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = mc.level.getGameTime();
        for (Iterator<VfxEffects.Effect> it = list.iterator(); it.hasNext(); ) {
            VfxEffects.Effect f = it.next();
            if (((now - f.start) + partial) / 20f >= f.duration) {
                f.dispose(mc);
                it.remove();
            }
        }
        if (list.isEmpty()) {
            return;
        }

        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VfxCtx c = new VfxCtx(mc, event.getPoseStack(), cam, partial, buffers, event.getCamera());
        c.modelView = new org.joml.Matrix4f(event.getModelViewMatrix());
        c.projection = new org.joml.Matrix4f(event.getProjectionMatrix());
        VfxGeo.setCamera(event.getCamera());

        // 0. opaque parts (hatch, locks)
        c.vc = buffers.getBuffer(HoloRenderTypes.HOLO_SOLID);
        for (VfxEffects.Effect f : list) {
            f.renderSolid(c, age(f, now, partial));
        }
        buffers.endBatch(HoloRenderTypes.HOLO_SOLID);
        // 1. models (golem)
        for (VfxEffects.Effect f : list) {
            f.renderModel(c, age(f, now, partial));
        }
        // 2. normal blending (dark shapes)
        c.vc = buffers.getBuffer(HoloRenderTypes.HOLO_ALPHA);
        for (VfxEffects.Effect f : list) {
            f.renderAlpha(c, age(f, now, partial));
            c.addPass = false;
            f.renderScript(c, age(f, now, partial));
        }
        buffers.endBatch(HoloRenderTypes.HOLO_ALPHA);
        // 3. additive glow
        c.vc = buffers.getBuffer(HoloRenderTypes.HOLO_QUADS);
        for (VfxEffects.Effect f : list) {
            f.renderAdd(c, age(f, now, partial));
            c.addPass = true;
            f.renderScript(c, age(f, now, partial));
        }
        buffers.endBatch(HoloRenderTypes.HOLO_QUADS);
        // 4. words
        for (VfxEffects.Effect f : list) {
            f.renderText(c, age(f, now, partial));
        }
        buffers.endBatch();
    }

    private static float age(VfxEffects.Effect f, long now, float partial) {
        return Math.max(0f, ((now - f.start) + partial) / 20f);
    }
}
