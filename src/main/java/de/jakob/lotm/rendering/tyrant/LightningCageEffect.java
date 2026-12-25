package de.jakob.lotm.rendering.tyrant;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class LightningCageEffect extends ActiveEffect {
   private static final float FORM = 8.0F;
   private static final float BAR_SPACING = 0.8F;
   private static final float[] GLOW = LightningBranchEffect.GLOW;
   private static final float[] CORE = LightningBranchEffect.CORE;
   private final Vector3f[] path = new Vector3f[33];

   public LightningCageEffect(Location location, int duration, boolean infinite) {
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
         float fade = 1.0F - StormFx.smooth(this.maxDuration - 12.0F, this.maxDuration, tick);
         if (!(fade <= 0.01F)) {
            float h = this.param(0, 2.0F);
            float height = this.param(1, 3.0F);
            float seed = this.params != null && this.params.length > 2 ? this.params[2] : 0.0F;
            float form = StormFx.smooth(0.0F, 8.0F, tick + 1.0F);
            float bucket = Mth.floor(tick / 2.0F);
            Vector3f cam = StormFx.camera(this.getX(), this.getY(), this.getZ());
            poseStack.pushPose();
            poseStack.translate(this.getX(), this.getY(), this.getZ());
            Matrix4f m = poseStack.last().pose();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer add = buffers.getBuffer(StormFx.ADD);
            float[] xs = new float[]{-h, h, h, -h};
            float[] zs = new float[]{-h, -h, h, h};
            float low = height * (1.0F - form);

            for (int i = 0; i < 4; i++) {
               int j = (i + 1) % 4;
               this.edge(add, m, cam, xs[i], height, zs[i], xs[j], height, zs[j], seed + i, bucket, fade, 0.06F);
               this.edge(add, m, cam, xs[i], height, zs[i], xs[i], low, zs[i], seed + 10.0F + i, bucket, fade, 0.07F);
               if (form >= 0.98F) {
                  this.edge(add, m, cam, xs[i], 0.02F, zs[i], xs[j], 0.02F, zs[j], seed + 20.0F + i, bucket, fade, 0.06F);
               }
            }

            for (int side = 0; side < 4; side++) {
               int next = (side + 1) % 4;
               float sideLength = 2.0F * h;
               int bars = Math.max(1, Math.round(sideLength / 0.8F) - 1);

               for (int b = 1; b <= bars; b++) {
                  float f = (float)b / (bars + 1);
                  float x = Mth.lerp(f, xs[side], xs[next]);
                  float z = Mth.lerp(f, zs[side], zs[next]);
                  float s = seed + side * 50 + b * 3.3F;
                  float on = StormFx.hash(s + bucket * 1.7F) < 0.18F ? 0.15F : 0.55F + 0.35F * StormFx.hash(s + bucket * 2.9F);
                  float barLow = Math.max(low, height * (1.0F - StormFx.smooth(0.0F, 8.0F, tick + 1.0F - b * 0.6F)));
                  this.edge(add, m, cam, x, height, z, x, barLow, z, s, bucket, fade * on, 0.035F);
               }

               float s = seed + side * 7.7F + bucket * 2.3F;
               if (form >= 0.98F && StormFx.hash(s) < 0.12F) {
                  boolean down = StormFx.hash(s + 1.0F) < 0.5F;
                  this.edge(add, m, cam, xs[side], down ? height : 0.1F, zs[side], xs[next], down ? 0.1F : height, zs[next], s * 3.1F, bucket, fade, 0.05F);
               }
            }

            float hum = 0.2F + 0.08F * Mth.sin(tick * 0.7F + seed);
            StormFx.glowDisc(add, m, 0.0F, 0.04F, 0.0F, h * 1.5F, GLOW, hum * fade * form);
            StormFx.glowDisc(add, m, 0.0F, height, 0.0F, h * 1.5F, GLOW, hum * 0.7F * fade);

            for (int ix = 0; ix < 4; ix++) {
               StormFx.glowSprite(add, m, xs[ix], height, zs[ix], cam, 0.45F, CORE, 0.5F * fade);
               if (form >= 0.98F) {
                  StormFx.glowSprite(add, m, xs[ix], 0.05F, zs[ix], cam, 0.4F, GLOW, 0.5F * fade);
               }
            }

            float strike = 1.0F - StormFx.smooth(0.0F, 6.0F, tick);
            StormFx.glowSprite(add, m, 0.0F, height * 0.5F, 0.0F, cam, h * 1.8F, GLOW, 0.5F * strike);
            buffers.endBatch(StormFx.ADD);
            poseStack.popPose();
         }
      }
   }

   private void edge(
      VertexConsumer add,
      Matrix4f m,
      Vector3f cam,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float seed,
      float bucket,
      float intensity,
      float width
   ) {
      if (!(intensity <= 0.01F)) {
         Vector3f a = new Vector3f(x0, y0, z0);
         Vector3f b = new Vector3f(x1, y1, z1);
         float length = a.distance(b);
         if (!(length < 0.05F)) {
            int segs = Math.max(3, Math.min(32, (int)(length / 0.35F)));
            StormFx.jag(a, b, segs, 0.09F, seed * 2.3F + bucket * 6.1F, this.path);
            StormFx.bolt(add, m, this.path, segs + 1, cam, width, intensity, GLOW, CORE);
         }
      }
   }
}
