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

public class MutualDestructionChargeEffect extends ActiveEffect {
   private static final int WALL_SEG = 72;
   private final Vector3f[] path = new Vector3f[15];

   public MutualDestructionChargeEffect(Location location, int duration, boolean infinite) {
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
         float p = Mth.clamp(tick / Math.max(1.0F, (float)this.maxDuration), 0.0F, 1.0F);
         float alpha = StormFx.smooth(0.0F, 15.0F, tick);
         if (!(alpha <= 0.01F)) {
            float seed = (float)(this.getX() * 0.11 + this.getZ() * 0.17);
            float wallR = R * (1.05F - 0.22F * p * p);
            Vector3f cam = StormFx.camera(this.getX(), this.getY(), this.getZ());
            poseStack.pushPose();
            poseStack.translate(this.getX(), this.getY(), this.getZ());
            Matrix4f m = poseStack.last().pose();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            float deckAlpha = alpha * StormFx.smooth(0.0F, 70.0F, tick);
            StormFx.twoPass(buffers, (blend, add) -> {
               StormFx.cloudDeck(blend, add, m, cam, 17.0F + R * 0.3F, R * 2.4F, tick, deckAlpha, seed, 0.25F + 0.65F * p);
               if (blend != null) {
                  this.surge(blend, m, tick, p, wallR, alpha);
               } else {
                  this.arcs(add, m, cam, tick, p, wallR, alpha, seed);
                  this.core(add, m, cam, tick, p, alpha);
                  this.cracks(add, m, cam, tick, R, alpha, seed);
               }
            });
            buffers.endBatch(StormFx.BLEND);
            buffers.endBatch(StormFx.ADD);
            poseStack.popPose();
         }
      }
   }

   private void surge(VertexConsumer c, Matrix4f m, float t, float p, float wallR, float alpha) {
      float baseH = 0.8F + 3.6F * StormFx.smooth(0.0F, 0.8F, p);
      int clear = StormFx.argb(StormFx.WATER, 0.0F);

      for (int i = 0; i < 72; i++) {
         float a0 = i * (float) (Math.PI * 2) / 72.0F;
         float a1 = (i + 1) * (float) (Math.PI * 2) / 72.0F;
         float h0 = height(a0, t, baseH);
         float h1 = height(a1, t, baseH);
         float lean0 = h0 * 0.45F;
         float lean1 = h1 * 0.45F;
         float c0 = Mth.cos(a0);
         float s0 = Mth.sin(a0);
         float c1 = Mth.cos(a1);
         float s1 = Mth.sin(a1);
         float n0 = StormFx.noise(a0 * 6.0F / (float) (Math.PI * 2) * 4.0F - t * 0.08F, t * 0.03F, 24);
         float n1 = StormFx.noise(a1 * 6.0F / (float) (Math.PI * 2) * 4.0F - t * 0.08F, t * 0.03F, 24);
         int bottom0 = StormFx.argb(StormFx.WATER[0] * 0.7F, StormFx.WATER[1] * 0.7F, StormFx.WATER[2] * 0.8F, 0.62F * alpha);
         int top0 = StormFx.argb(StormFx.WATER[0] * (1.2F + n0), StormFx.WATER[1] * (1.2F + n0 * 0.6F), StormFx.WATER[2] * 1.25F, 0.5F * alpha);
         int top1 = StormFx.argb(StormFx.WATER[0] * (1.2F + n1), StormFx.WATER[1] * (1.2F + n1 * 0.6F), StormFx.WATER[2] * 1.25F, 0.5F * alpha);
         StormFx.quad(
            c,
            m,
            c0 * wallR,
            0.05F,
            s0 * wallR,
            bottom0,
            c1 * wallR,
            0.05F,
            s1 * wallR,
            bottom0,
            c1 * (wallR - lean1),
            h1,
            s1 * (wallR - lean1),
            top1,
            c0 * (wallR - lean0),
            h0,
            s0 * (wallR - lean0),
            top0
         );
         int foam0 = StormFx.argb(StormFx.FOAM, (0.45F + 0.35F * n0) * alpha);
         int foam1 = StormFx.argb(StormFx.FOAM, (0.45F + 0.35F * n1) * alpha);
         float lip = 0.5F + 0.4F * p;
         StormFx.quad(
            c,
            m,
            c0 * (wallR - lean0),
            h0,
            s0 * (wallR - lean0),
            foam0,
            c1 * (wallR - lean1),
            h1,
            s1 * (wallR - lean1),
            foam1,
            c1 * (wallR - lean1 - lip * 1.6F),
            h1 - lip,
            s1 * (wallR - lean1 - lip * 1.6F),
            clear,
            c0 * (wallR - lean0 - lip * 1.6F),
            h0 - lip,
            s0 * (wallR - lean0 - lip * 1.6F),
            clear
         );
         StormFx.quad(
            c,
            m,
            c0 * wallR,
            0.05F,
            s0 * wallR,
            StormFx.argb(StormFx.FOAM, 0.3F * alpha),
            c1 * wallR,
            0.05F,
            s1 * wallR,
            StormFx.argb(StormFx.FOAM, 0.3F * alpha),
            c1 * (wallR + 2.5F),
            0.05F,
            s1 * (wallR + 2.5F),
            clear,
            c0 * (wallR + 2.5F),
            0.05F,
            s0 * (wallR + 2.5F),
            clear
         );
      }
   }

   private static float height(float a, float t, float baseH) {
      float roll = 0.5F + 0.5F * Mth.sin(a * 3.0F - t * 0.12F);
      return baseH * (0.65F + 0.35F * roll) + 0.5F * StormFx.noise(a * 12.0F / (float) (Math.PI * 2) - t * 0.05F, 0.0F, 12);
   }

   private void arcs(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float p, float wallR, float alpha, float seed) {
      int count = 1 + (int)(p * 6.0F);
      float bucket = Mth.floor(t / 3.0F);

      for (int k = 0; k < count; k++) {
         float s = bucket * 7.13F + k * 3.31F + seed;
         if (!(StormFx.hash(s + 0.5F) > 0.35F + 0.6F * p)) {
            float a = StormFx.hash(s) * (float) (Math.PI * 2);
            float local = t - bucket * 3.0F;
            float flicker = (1.0F - local / 3.0F) * (0.6F + 0.4F * StormFx.hash(s + 2.0F));
            Vector3f from = new Vector3f(Mth.cos(a) * wallR * 0.95F, 0.15F, Mth.sin(a) * wallR * 0.95F);
            Vector3f to = new Vector3f(Mth.cos(a + 0.7F) * 1.2F, 0.9F + p, Mth.sin(a + 0.7F) * 1.2F);
            StormFx.jag(from, to, 14, 0.6F + 0.5F * p, s * 1.9F, this.path);

            for (int i = 1; i < 14; i++) {
               this.path[i].y = Math.max(0.1F, this.path[i].y * 0.35F + 0.1F + (i > 10 ? (i - 10) * 0.3F * p : 0.0F));
            }

            StormFx.bolt(add, m, this.path, 15, cam, 0.05F + 0.06F * p, flicker * alpha * (0.45F + 0.55F * p));
         }
      }
   }

   private void core(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float p, float alpha) {
      float pulse = 0.75F + 0.25F * Mth.sin(t * (0.25F + 1.1F * p));
      float pp = p * p;
      StormFx.glowSprite(add, m, 0.0F, 1.1F, 0.0F, cam, (1.5F + 4.5F * pp) * pulse, StormFx.BOLT_GLOW, (0.18F + 0.45F * p) * alpha);
      StormFx.glowSprite(add, m, 0.0F, 1.1F, 0.0F, cam, (0.5F + 1.6F * pp) * pulse, StormFx.BOLT_CORE, (0.2F + 0.6F * p) * alpha);
      StormFx.glowDisc(add, m, 0.0F, 0.08F, 0.0F, 2.5F + 4.0F * pp, StormFx.BOLT_GLOW, (0.12F + 0.3F * p) * alpha * pulse);
   }

   private void cracks(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float R, float alpha, float seed) {
      float k = StormFx.smooth(this.maxDuration - 24.0F, this.maxDuration - 2.0F, t);
      if (!(k <= 0.01F)) {
         int lines = 11;

         for (int i = 0; i < lines; i++) {
            float s = i * 4.77F + seed;
            float a = i * (float) (Math.PI * 2) / lines + (StormFx.hash(s) - 0.5F) * 0.4F;
            float len = R * (0.55F + 0.4F * StormFx.hash(s + 1.0F)) * k;
            Vector3f from = new Vector3f(0.0F, 0.06F, 0.0F);
            Vector3f to = new Vector3f(Mth.cos(a) * len, 0.06F, Mth.sin(a) * len);
            StormFx.jag(from, to, 14, 0.5F, s * 2.3F, this.path);

            for (int j = 0; j < 15; j++) {
               this.path[j].y = 0.06F;
            }

            StormFx.bolt(add, m, this.path, 15, cam, 0.08F, k * alpha * (0.7F + 0.3F * Mth.sin(t * 1.7F + i)));
         }
      }
   }
}
