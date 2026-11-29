package de.jakob.lotm.rendering.paragon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Frame context for effects. vc - the buffer of the current pass (alpha or additive). */
final class VfxCtx {
    final Minecraft mc;
    final PoseStack pose;
    final Vec3 cam;
    final float partial;
    final MultiBufferSource.BufferSource buffers;
    final Camera camera;
    VertexConsumer vc;
    /** true - the additive pass is running (for words: the glowing line), false - alpha (the dark underlay). */
    boolean addPass;
    /** Frame matrices (needed to project the world into screen coordinates). */
    Matrix4f modelView = new Matrix4f();
    Matrix4f projection = new Matrix4f();

    VfxCtx(Minecraft mc, PoseStack pose, Vec3 cam, float partial, MultiBufferSource.BufferSource buffers, Camera camera) {
        this.mc = mc;
        this.pose = pose;
        this.cam = cam;
        this.partial = partial;
        this.buffers = buffers;
        this.camera = camera;
    }

    /** Switches to the local coordinates of the point origin (in the world). Returns the matrix for vertices. */
    Matrix4f begin(Vec3 origin) {
        pose.pushPose();
        pose.translate(origin.x - cam.x, origin.y - cam.y, origin.z - cam.z);
        VfxGeo.setOrigin(cam, origin);
        return pose.last().pose();
    }

    void end() {
        pose.popPose();
    }
}
