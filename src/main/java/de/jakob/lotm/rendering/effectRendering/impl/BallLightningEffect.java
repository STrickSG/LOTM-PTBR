package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class BallLightningEffect extends ActiveEffect {
   public static final int BURST = 16;
   private final Vector3f[] path = new Vector3f[13];

   public BallLightningEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   private float param(int i, float fallback) {
      float v = this.params != null && this.params.length > i ? this.params[i] : -1.0F;
      return v > 0.0F ? v : fallback;
   }

   @Override
   protected void render(PoseStack poseStack, float tick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         float R = this.param(6, 4.0F);
         float speed = this.param(7, 3.0F);
         boolean wrath = this.param(8, 0.0F) > 0.5F;
         float sx = (float)this.getStartPos().x;
         float sy = (float)this.getStartPos().y;
         float sz = (float)this.getStartPos().z;
         Vector3f d = new Vector3f((float)this.getEndPos().x - sx, (float)this.getEndPos().y - sy, (float)this.getEndPos().z - sz);
         float dist = d.length();
         if (dist > 1.0E-4F) {
            d.div(dist);
         }

         float flight = dist / speed;
         float seed = sx * 0.31F + sz * 0.17F;
         Vector3f cam = StormFx.camera(sx, sy, sz);
         poseStack.pushPose();
         poseStack.translate(sx, sy, sz);
         Matrix4f m = poseStack.last().pose();
         BufferSource buffers = mc.renderBuffers().bufferSource();
         VertexConsumer add = buffers.getBuffer(StormFx.ADD);
         if (tick < flight) {
            float travelled = Math.min(dist, tick * speed);
            float grow = StormFx.smooth(0.0F, 3.0F, tick);
            float x = d.x * travelled;
            float y = d.y * travelled;
            float z = d.z * travelled;
            StormFx.ballLightning(add, m, cam, x, y, z, R * (0.5F + 0.5F * grow), tick, grow, seed, wrath ? 6 : 3, false);
            this.wake(add, m, cam, d, travelled, R, tick, seed);
         } else {
            this.burst(add, m, cam, d.mul(dist), R * (wrath ? 1.5F : 1.0F), tick - flight, seed);
         }

         buffers.endBatch(StormFx.ADD);
         poseStack.popPose();
         if (tick >= flight + 16.0F) {
            this.cancel();
         }
      }
   }

   private void wake(VertexConsumer add, Matrix4f m, Vector3f cam, Vector3f d, float travelled, float R, float t, float seed) {
      float len = Math.min(travelled, R * 3.0F);
      if (!(len < 0.5F)) {
         float bucket = Mth.floor(t);

         for (int k = 0; k < 3; k++) {
            float s = bucket * 3.1F + k * 7.3F + seed;
            float off = (StormFx.hash(s) - 0.5F) * R * 0.9F;
            float off2 = (StormFx.hash(s + 1.0F) - 0.5F) * R * 0.9F;
            Vector3f side = new Vector3f(d).cross(0.0F, 1.0F, 0.0F);
            if (side.lengthSquared() < 1.0E-4F) {
               side.set(1.0F, 0.0F, 0.0F);
            }

            side.normalize();
            Vector3f up = new Vector3f(side).cross(d).normalize();
            Vector3f from = new Vector3f(d)
               .mul(travelled - R * 0.6F)
               .add(side.x * off * 0.5F + up.x * off2 * 0.5F, side.y * off * 0.5F + up.y * off2 * 0.5F, side.z * off * 0.5F + up.z * off2 * 0.5F);
            Vector3f to = new Vector3f(d).mul(travelled - len).add(side.x * off + up.x * off2, side.y * off + up.y * off2, side.z * off + up.z * off2);
            StormFx.jag(from, to, 12, R * 0.2F, s * 2.1F, this.path);
            StormFx.bolt(add, m, this.path, 13, cam, 0.06F, 0.55F);
         }
      }
   }

   private void burst(VertexConsumer add, Matrix4f m, Vector3f cam, Vector3f at, float R, float t, float seed) {
      float fade = 1.0F - StormFx.smooth(0.0F, 16.0F, t);
      if (!(fade <= 0.01F)) {
         float swell = 1.0F + 1.5F * StormFx.smooth(0.0F, 4.0F, t);
         StormFx.glowSprite(add, m, at.x, at.y, at.z, cam, R * 1.2F * swell, StormFx.BOLT_CORE, 0.9F * (1.0F - StormFx.smooth(0.0F, 5.0F, t)));
         StormFx.glowSprite(add, m, at.x, at.y, at.z, cam, R * 2.4F * swell, StormFx.BOLT_GLOW, 0.4F * fade);
         float bucket = Mth.floor(t / 2.0F);
         Vector3f dir = new Vector3f();

         for (int k = 0; k < 10; k++) {
            float s = bucket * 5.7F + k * 3.9F + seed;
            float zz = StormFx.hash(s) * 2.0F - 1.0F;
            float a = StormFx.hash(s + 7.7F) * (float) (Math.PI * 2);
            float r = Mth.sqrt(Math.max(0.0F, 1.0F - zz * zz));
            dir.set(Mth.cos(a) * r, zz, Mth.sin(a) * r);
            float len = R * swell * (0.9F + 0.6F * StormFx.hash(s + 2.0F));
            Vector3f from = new Vector3f(dir).mul(R * 0.3F).add(at);
            Vector3f to = new Vector3f(dir).mul(len).add(at);
            StormFx.jag(from, to, 12, len * 0.15F, s * 1.7F, this.path);
            StormFx.bolt(add, m, this.path, 13, cam, 0.08F, fade * (0.6F + 0.4F * StormFx.hash(s + 3.0F)));
         }
      }
   }
}
