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

public class MutualDestructionBlastEffect extends ActiveEffect {
   public static final int DURATION = 60;
   private static final int SEG = 64;
   private final Vector3f[] path = new Vector3f[17];

   public MutualDestructionBlastEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   private float radius() {
      float r = this.params != null && this.params.length > 0 ? this.params[0] : -1.0F;
      return r > 0.0F ? r : 14.0F;
   }

   @Override
   protected void render(PoseStack poseStack, float tick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         float R = this.radius();
         float e = StormFx.smooth(0.0F, 1.0F, Mth.clamp(tick / 16.0F, 0.0F, 1.0F));
         float front = R * 1.8F * (1.0F - (1.0F - e) * (1.0F - e));
         float seed = (float)(this.getX() * 0.07 + this.getZ() * 0.19);
         Vector3f cam = StormFx.camera(this.getX(), this.getY(), this.getZ());
         poseStack.pushPose();
         poseStack.translate(this.getX(), this.getY(), this.getZ());
         Matrix4f m = poseStack.last().pose();
         BufferSource buffers = mc.renderBuffers().bufferSource();
         StormFx.twoPass(buffers, (blend, add) -> {
            if (blend != null) {
               this.scorch(blend, m, tick, R, seed);
               this.spray(blend, m, tick, front);
            } else {
               this.flash(add, m, cam, tick, R);
               this.dome(add, m, tick, front);
               this.shockRing(add, m, tick, front);
               this.groundBolts(add, m, cam, tick, front, seed);
            }
         });
         buffers.endBatch(StormFx.BLEND);
         buffers.endBatch(StormFx.ADD);
         poseStack.popPose();
      }
   }

   private void flash(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float R) {
      float swell = 0.6F + 0.4F * StormFx.smooth(0.0F, 3.0F, t);
      StormFx.glowSprite(add, m, 0.0F, 2.0F, 0.0F, cam, R * 1.1F * swell, StormFx.BOLT_CORE, 0.95F * (1.0F - StormFx.smooth(0.0F, 7.0F, t)));
      StormFx.glowSprite(add, m, 0.0F, 2.0F, 0.0F, cam, R * 2.2F * swell, StormFx.BOLT_GLOW, 0.5F * (1.0F - StormFx.smooth(0.0F, 16.0F, t)));
      StormFx.glowDisc(add, m, 0.0F, 0.1F, 0.0F, R * 0.55F, StormFx.BOLT_GLOW, 0.35F * (1.0F - StormFx.smooth(8.0F, 60.0F, t)));
   }

   private void dome(VertexConsumer add, Matrix4f m, float t, float front) {
      float a = 0.32F * StormFx.smooth(0.0F, 2.0F, t) * (1.0F - StormFx.smooth(3.0F, 15.0F, t));
      if (!(a <= 0.01F)) {
         float r = front * 0.8F;
         int lat = 8;

         for (int j = 0; j < lat; j++) {
            float p0 = j * (float) (Math.PI / 2) / lat;
            float p1 = (j + 1) * (float) (Math.PI / 2) / lat;
            int c0 = StormFx.argb(StormFx.BOLT_GLOW, a * (1.0F - p0 / (float) (Math.PI / 2) * 0.8F));
            int c1 = StormFx.argb(StormFx.BOLT_GLOW, a * (1.0F - p1 / (float) (Math.PI / 2) * 0.8F));
            float y0 = Mth.sin(p0) * r;
            float y1 = Mth.sin(p1) * r;
            float q0 = Mth.cos(p0) * r;
            float q1 = Mth.cos(p1) * r;

            for (int i = 0; i < 32; i++) {
               float a0 = i * (float) (Math.PI * 2) / 32.0F;
               float a1 = (i + 1) * (float) (Math.PI * 2) / 32.0F;
               StormFx.quad(
                  add,
                  m,
                  Mth.cos(a0) * q0,
                  y0,
                  Mth.sin(a0) * q0,
                  c0,
                  Mth.cos(a1) * q0,
                  y0,
                  Mth.sin(a1) * q0,
                  c0,
                  Mth.cos(a1) * q1,
                  y1,
                  Mth.sin(a1) * q1,
                  c1,
                  Mth.cos(a0) * q1,
                  y1,
                  Mth.sin(a0) * q1,
                  c1
               );
            }
         }
      }
   }

   private void shockRing(VertexConsumer add, Matrix4f m, float t, float front) {
      float a = StormFx.smooth(0.0F, 1.5F, t) * (1.0F - StormFx.smooth(8.0F, 24.0F, t));
      if (!(a <= 0.01F)) {
         float w = 1.2F + front * 0.08F;
         int clear = StormFx.argb(StormFx.FOAM, 0.0F);
         int mid = StormFx.argb(StormFx.FOAM, 0.75F * a);
         int glow = StormFx.argb(StormFx.BOLT_GLOW, 0.4F * a);

         for (int i = 0; i < 64; i++) {
            float a0 = i * (float) (Math.PI * 2) / 64.0F;
            float a1 = (i + 1) * (float) (Math.PI * 2) / 64.0F;
            float c0 = Mth.cos(a0);
            float s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1);
            float s1 = Mth.sin(a1);
            float ri = Math.max(0.0F, front - w);
            float ro = front + w * 0.4F;
            float rg = front + w * 2.5F;
            StormFx.quad(
               add, m, c0 * ri, 0.12F, s0 * ri, clear, c1 * ri, 0.12F, s1 * ri, clear, c1 * front, 0.12F, s1 * front, mid, c0 * front, 0.12F, s0 * front, mid
            );
            StormFx.quad(
               add, m, c0 * front, 0.12F, s0 * front, mid, c1 * front, 0.12F, s1 * front, mid, c1 * ro, 0.12F, s1 * ro, clear, c0 * ro, 0.12F, s0 * ro, clear
            );
            StormFx.quad(
               add, m, c0 * front, 0.1F, s0 * front, glow, c1 * front, 0.1F, s1 * front, glow, c1 * rg, 0.1F, s1 * rg, clear, c0 * rg, 0.1F, s0 * rg, clear
            );
         }
      }
   }

   private void groundBolts(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float front, float seed) {
      float k = StormFx.smooth(0.0F, 1.0F, t) * (1.0F - StormFx.smooth(10.0F, 34.0F, t));
      if (!(k <= 0.01F)) {
         float bucket = Mth.floor(t / 2.0F);
         int count = 10;

         for (int i = 0; i < count; i++) {
            float s = bucket * 3.71F + i * 9.13F + seed;
            float a = i * (float) (Math.PI * 2) / count + (StormFx.hash(s) - 0.5F) * 0.5F;
            float len = front * (0.6F + 0.35F * StormFx.hash(s + 1.0F));
            Vector3f from = new Vector3f(Mth.cos(a) * 1.2F, 0.15F, Mth.sin(a) * 1.2F);
            Vector3f to = new Vector3f(Mth.cos(a) * len, 0.15F, Mth.sin(a) * len);
            StormFx.jag(from, to, 16, 0.4F + len * 0.06F, s * 1.3F, this.path);

            for (int j = 0; j < 17; j++) {
               this.path[j].y = 0.15F + 0.4F * Math.abs(Mth.sin(j * 0.9F + s));
            }

            StormFx.bolt(add, m, this.path, 17, cam, 0.09F, k * (0.6F + 0.4F * StormFx.hash(s + 3.0F)));
         }
      }
   }

   private void spray(VertexConsumer c, Matrix4f m, float t, float front) {
      float a = StormFx.smooth(1.0F, 4.0F, t) * (1.0F - StormFx.smooth(14.0F, 42.0F, t));
      if (!(a <= 0.01F)) {
         float r = front * 0.92F;
         float rise = 4.5F * StormFx.smooth(0.0F, 10.0F, t) * (1.0F - 0.6F * StormFx.smooth(14.0F, 40.0F, t));
         int clear = StormFx.argb(StormFx.FOAM, 0.0F);

         for (int i = 0; i < 64; i++) {
            float a0 = i * (float) (Math.PI * 2) / 64.0F;
            float a1 = (i + 1) * (float) (Math.PI * 2) / 64.0F;
            float n0 = StormFx.noise(i * 16.0F / 64.0F, t * 0.1F, 16);
            float n1 = StormFx.noise((i + 1) * 16.0F / 64.0F, t * 0.1F, 16);
            float h0 = Math.max(0.3F, rise * (0.6F + 0.6F * n0));
            float h1 = Math.max(0.3F, rise * (0.6F + 0.6F * n1));
            int b0 = StormFx.argb(StormFx.WATER, 0.45F * a);
            int b1 = StormFx.argb(StormFx.WATER, 0.45F * a);
            int f0 = StormFx.argb(StormFx.FOAM, 0.55F * a * n0);
            int f1 = StormFx.argb(StormFx.FOAM, 0.55F * a * n1);
            float c0 = Mth.cos(a0);
            float s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1);
            float s1 = Mth.sin(a1);
            float out0 = r + h0 * 0.5F;
            float out1 = r + h1 * 0.5F;
            StormFx.quad(c, m, c0 * r, 0.05F, s0 * r, b0, c1 * r, 0.05F, s1 * r, b1, c1 * out1, h1 * 0.6F, s1 * out1, f1, c0 * out0, h0 * 0.6F, s0 * out0, f0);
            StormFx.quad(
               c,
               m,
               c0 * out0,
               h0 * 0.6F,
               s0 * out0,
               f0,
               c1 * out1,
               h1 * 0.6F,
               s1 * out1,
               f1,
               c1 * (out1 + 0.6F),
               h1,
               s1 * (out1 + 0.6F),
               clear,
               c0 * (out0 + 0.6F),
               h0,
               s0 * (out0 + 0.6F),
               clear
            );
         }
      }
   }

   private void scorch(VertexConsumer c, Matrix4f m, float t, float R, float seed) {
      float a = StormFx.smooth(0.0F, 4.0F, t) * (1.0F - StormFx.smooth(30.0F, 60.0F, t));
      if (!(a <= 0.01F)) {
         int rings = 8;
         float maxR = R * 1.1F;

         for (int ri = 0; ri < rings; ri++) {
            float f0 = (float)ri / rings;
            float f1 = (float)(ri + 1) / rings;

            for (int i = 0; i < 64; i++) {
               float a0 = i * (float) (Math.PI * 2) / 64.0F;
               float a1 = (i + 1) * (float) (Math.PI * 2) / 64.0F;
               int c00 = scorchColor(i, f0, a, seed);
               int c01 = scorchColor(i + 1, f0, a, seed);
               int c11 = scorchColor(i + 1, f1, a, seed);
               int c10 = scorchColor(i, f1, a, seed);
               float r0 = f0 * maxR;
               float r1 = f1 * maxR;
               StormFx.quad(
                  c,
                  m,
                  Mth.cos(a0) * r0,
                  0.04F,
                  Mth.sin(a0) * r0,
                  c00,
                  Mth.cos(a1) * r0,
                  0.04F,
                  Mth.sin(a1) * r0,
                  c01,
                  Mth.cos(a1) * r1,
                  0.04F,
                  Mth.sin(a1) * r1,
                  c11,
                  Mth.cos(a0) * r1,
                  0.04F,
                  Mth.sin(a0) * r1,
                  c10
               );
            }
         }
      }
   }

   private static int scorchColor(int i, float f, float a, float seed) {
      float streak = StormFx.noise(i * 22.0F / 64.0F, seed, 22);
      float reach = 0.35F + 0.65F * streak;
      float density = (1.0F - StormFx.smooth(reach * 0.6F, reach, f)) * (0.55F + 0.45F * (1.0F - f));
      return StormFx.argb(0.03F, 0.03F, 0.05F, 0.6F * a * density);
   }
}
