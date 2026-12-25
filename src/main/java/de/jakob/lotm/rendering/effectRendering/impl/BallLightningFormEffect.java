package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.EntityLocation;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class BallLightningFormEffect extends ActiveEffect {
   private static final float RADIUS = 1.3F;
   private static final int PULSE = 20;

   public BallLightningFormEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void render(PoseStack poseStack, float tick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (!(this.location instanceof EntityLocation owner && (owner.getEntity() == null || owner.getEntity().isRemoved()))) {
            Vec3 pos = this.getPosition(mc);
            if (pos != null) {
               Entity entity = this.location instanceof EntityLocation el ? el.getEntity() : null;
               float height = entity != null ? entity.getBbHeight() : 1.8F;
               boolean inside = entity != null && entity == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
               float grow = StormFx.smooth(0.0F, 6.0F, tick);
               float sincePulse = tick % 20.0F;
               int tendrils = sincePulse < 4.0F ? 8 : 2;
               float seed = entity != null ? entity.getId() * 0.37F : 0.0F;
               Vector3f cam = StormFx.camera(pos.x, pos.y, pos.z);
               poseStack.pushPose();
               poseStack.translate(pos.x, pos.y, pos.z);
               Matrix4f m = poseStack.last().pose();
               BufferSource buffers = mc.renderBuffers().bufferSource();
               VertexConsumer add = buffers.getBuffer(StormFx.ADD);
               StormFx.ballLightning(add, m, cam, 0.0F, height * 0.5F, 0.0F, 1.3F * (0.4F + 0.6F * grow), tick, grow, seed, tendrils, inside);
               buffers.endBatch(StormFx.ADD);
               poseStack.popPose();
            }
         } else {
            this.cancel();
         }
      }
   }

   private Vec3 getPosition(Minecraft mc) {
      return this.location instanceof EntityLocation el && el.getEntity() != null
         ? el.getEntity().getPosition(mc.getTimer().getGameTimeDeltaPartialTick(true))
         : this.location.getPosition();
   }
}
