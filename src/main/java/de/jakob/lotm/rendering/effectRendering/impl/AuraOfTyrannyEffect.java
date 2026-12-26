package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.EntityLocation;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class AuraOfTyrannyEffect extends ActiveEffect {
   private static final int SEG = 144;
   private static final float BOTTOM = -2.0F;
   private static final float TOP = 4.5F;
   private final Vector3f[] path = new Vector3f[17];

   public AuraOfTyrannyEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   private float radius() {
      float r = this.params != null && this.params.length > 0 ? this.params[0] : -1.0F;
      return r > 0.0F ? r : 32.0F;
   }

   @Override
   protected void render(PoseStack poseStack, float tick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) return;
      if (this.location instanceof EntityLocation owner && (owner.getEntity() == null || owner.getEntity().isRemoved())) {
         this.cancel();
         return;
      }
      float alpha = StormFx.smooth(0.0F, 25.0F, tick);
      if (alpha <= 0.01F) return;
      Vec3 pos = this.location instanceof EntityLocation el && el.getEntity() != null
         ? el.getEntity().getPosition(mc.getTimer().getGameTimeDeltaPartialTick(true))
         : this.location.getPosition();
      float R = this.radius();
      float seed = this.location instanceof EntityLocation el && el.getEntity() != null ? el.getEntity().getId() * 0.53F : 0.0F;
      Vector3f cam = StormFx.camera(pos.x, pos.y, pos.z);
      poseStack.pushPose();
      poseStack.translate(pos.x, pos.y, pos.z);
      Matrix4f m = poseStack.last().pose();
      BufferSource buffers = mc.renderBuffers().bufferSource();
      StormFx.twoPass(buffers, (blend, add) -> {
         if (blend != null) {
            this.foot(blend, m, R, tick, alpha);
         } else {
            this.curtain(add, m, R, tick, alpha);
            this.arcs(add, m, cam, R, tick, alpha, seed);
         }
      });
      buffers.endBatch(StormFx.BLEND);
      buffers.endBatch(StormFx.ADD);
      poseStack.popPose();
   }

   private void curtain(VertexConsumer add, Matrix4f m, float R, float t, float alpha) {
      float[] ys = new float[]{-2.0F, 0.0F, 1.2F, 4.5F};
      float[] weight = new float[]{0.0F, 1.0F, 0.8F, 0.0F};

      for (int i = 0; i < 144; i++) {
         float a0 = i * (float) (Math.PI * 2) / 144.0F;
         float a1 = (i + 1) * (float) (Math.PI * 2) / 144.0F;
         float s0 = streak(i, t);
         float s1 = streak(i + 1, t);
         float c0 = Mth.cos(a0) * R;
         float z0 = Mth.sin(a0) * R;
         float c1 = Mth.cos(a1) * R;
         float z1 = Mth.sin(a1) * R;

         for (int j = 0; j < ys.length - 1; j++) {
            int b0 = StormFx.argb(StormFx.BOLT_GLOW, 0.2F * alpha * s0 * weight[j]);
            int b1 = StormFx.argb(StormFx.BOLT_GLOW, 0.2F * alpha * s1 * weight[j]);
            int t0 = StormFx.argb(StormFx.BOLT_GLOW, 0.2F * alpha * s0 * weight[j + 1]);
            int t1 = StormFx.argb(StormFx.BOLT_GLOW, 0.2F * alpha * s1 * weight[j + 1]);
            StormFx.quad(add, m, c0, ys[j], z0, b0, c1, ys[j], z1, b1, c1, ys[j + 1], z1, t1, c0, ys[j + 1], z0, t0);
         }
      }
   }

   private static float streak(int i, float t) {
      float n = StormFx.noise(i * 48.0F / 144.0F + t * 0.02F, t * 0.015F, 48);
      return 0.25F + 0.75F * StormFx.smooth(0.35F, 0.85F, n);
   }

   private void foot(VertexConsumer blend, Matrix4f m, float R, float t, float alpha) {
      int clear = StormFx.argb(StormFx.CLOUD, 0.0F);

      for (int i = 0; i < 144; i++) {
         float a0 = i * (float) (Math.PI * 2) / 144.0F;
         float a1 = (i + 1) * (float) (Math.PI * 2) / 144.0F;
         float n0 = 0.6F + 0.4F * streak(i, t * 0.5F);
         float n1 = 0.6F + 0.4F * streak(i + 1, t * 0.5F);
         int d0 = StormFx.argb(StormFx.CLOUD, 0.28F * alpha * n0);
         int d1 = StormFx.argb(StormFx.CLOUD, 0.28F * alpha * n1);
         float c0 = Mth.cos(a0) * R;
         float z0 = Mth.sin(a0) * R;
         float c1 = Mth.cos(a1) * R;
         float z1 = Mth.sin(a1) * R;
         StormFx.quad(blend, m, c0, -2.0F, z0, clear, c1, -2.0F, z1, clear, c1, -0.3F, z1, d1, c0, -0.3F, z0, d0);
         StormFx.quad(blend, m, c0, -0.3F, z0, d0, c1, -0.3F, z1, d1, c1, 1.6F, z1, clear, c0, 1.6F, z0, clear);
      }
   }

   private void arcs(VertexConsumer add, Matrix4f m, Vector3f cam, float R, float t, float alpha, float seed) {
      float bucket = Mth.floor(t / 4.0F);
      float local = (t - bucket * 4.0F) / 4.0F;

      for (int k = 0; k < 2; k++) {
         float s = bucket * 3.37F + k * 11.1F + seed;
         if (!(StormFx.hash(s + 0.9F) > 0.6F)) {
            float a = StormFx.hash(s) * (float) (Math.PI * 2);
            float span = (5.0F + 5.0F * StormFx.hash(s + 1.0F)) / R;
            float y0 = 0.3F + 2.0F * StormFx.hash(s + 2.0F);
            float y1 = 0.3F + 2.0F * StormFx.hash(s + 3.0F);

            for (int i = 0; i < 17; i++) {
               float f = i / 16.0F;
               float ang = a + span * f;
               float jitter = (StormFx.hash(s + i * 1.7F) - 0.5F) * 0.9F * Mth.sin(f * (float) Math.PI);
               if (this.path[i] == null) {
                  this.path[i] = new Vector3f();
               }

               this.path[i].set(Mth.cos(ang) * R, Mth.lerp(f, y0, y1) + jitter, Mth.sin(ang) * R);
            }

            StormFx.bolt(add, m, this.path, 17, cam, 0.07F, alpha * (1.0F - local) * (0.6F + 0.4F * StormFx.hash(s + 4.0F)));
         }
      }
   }
}
