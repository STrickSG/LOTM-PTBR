package de.jakob.lotm.rendering.tyrant;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class LightningBranchEffect extends ActiveEffect {
   public static final int DURATION = 14;
   private static final int GROW = 3;
   private static final int BOUGHS = 4;
   static final float[] GLOW = new float[]{0.07F, 0.62F, 0.95F};
   static final float[] CORE = new float[]{0.88F, 0.97F, 1.0F};

   public LightningBranchEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   private float param(int i, float fallback) {
      return this.params != null && this.params.length > i && this.params[i] != -1.0F ? this.params[i] : fallback;
   }

   @Override
   protected void render(PoseStack poseStack, float tick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         float fade = 1.0F - StormFx.smooth(4.0F, this.maxDuration, tick);
         if (!(fade <= 0.01F)) {
            Vec3 start = this.getStartPos();
            Vec3 end = this.getEndPos();
            Vector3f span = new Vector3f((float)(end.x - start.x), (float)(end.y - start.y), (float)(end.z - start.z));
            float length = span.length();
            if (!(length < 0.1F)) {
               Vector3f dir = new Vector3f(span).normalize();
               float seed = this.param(6, 0.0F);
               boolean arc = this.param(7, 0.0F) > 0.5F;
               float reveal = StormFx.smooth(0.0F, 3.0F, tick + 1.0F);
               float bucket = Mth.floor(tick / 2.0F);
               float flicker = 0.7F + 0.3F * StormFx.hash(bucket * 3.1F + seed);
               Vector3f cam = StormFx.camera(this.getX(), this.getY(), this.getZ());
               poseStack.pushPose();
               poseStack.translate(this.getX(), this.getY(), this.getZ());
               Matrix4f m = poseStack.last().pose();
               BufferSource buffers = mc.renderBuffers().bufferSource();
               VertexConsumer add = buffers.getBuffer(StormFx.ADD);
               float intensity = fade * flicker;
               Vector3f origin = new Vector3f();
               if (arc) {
                  branch(add, m, cam, origin, dir, length, 1, seed, bucket, reveal, intensity, 0.05F);
                  if (reveal >= 1.0F) {
                     float hit = StormFx.smooth(3.0F, 4.0F, tick) * (1.0F - StormFx.smooth(4.0F, this.maxDuration, tick));
                     StormFx.glowSprite(add, m, span.x, span.y, span.z, cam, 0.9F, GLOW, 0.55F * hit);
                     StormFx.glowSprite(add, m, span.x, span.y, span.z, cam, 0.35F, CORE, 0.8F * hit);
                     crawl(add, m, cam, span, this.param(8, 1.8F), seed, bucket, hit);
                  }
               } else {
                  Vector3f u = new Vector3f();
                  Vector3f v = new Vector3f();
                  basis(dir, u, v);
                  branch(add, m, cam, origin, dir, length, 2, seed, bucket, reveal, intensity, 0.07F);

                  for (int b = 0; b < 4; b++) {
                     float s = seed + b * 13.7F;
                     float angle = (b + StormFx.hash(s) * 0.6F) * (float) (Math.PI * 2) / 4.0F;
                     float spread = 0.22F + 0.2F * StormFx.hash(s + 1.3F);
                     Vector3f bough = new Vector3f(dir)
                        .add(
                           u.x * Mth.cos(angle) * spread + v.x * Mth.sin(angle) * spread,
                           u.y * Mth.cos(angle) * spread + v.y * Mth.sin(angle) * spread,
                           u.z * Mth.cos(angle) * spread + v.z * Mth.sin(angle) * spread
                        )
                        .normalize();
                     float boughLength = length * (0.65F + 0.3F * StormFx.hash(s + 2.1F));
                     branch(add, m, cam, origin, bough, boughLength, 2, s, bucket, reveal, intensity * 0.85F, 0.055F);
                  }
               }

               float flash = 1.0F - StormFx.smooth(0.0F, 6.0F, tick);
               StormFx.glowSprite(add, m, 0.0F, 0.0F, 0.0F, cam, 1.4F, GLOW, 0.6F * flash + 0.15F * fade);
               StormFx.glowSprite(add, m, 0.0F, 0.0F, 0.0F, cam, 0.45F, CORE, 0.9F * flash + 0.3F * fade);
               buffers.endBatch(StormFx.ADD);
               poseStack.popPose();
            }
         }
      }
   }

   private static void branch(
      VertexConsumer add,
      Matrix4f m,
      Vector3f cam,
      Vector3f a,
      Vector3f dir,
      float length,
      int depth,
      float seed,
      float bucket,
      float reveal,
      float intensity,
      float width
   ) {
      if (!(intensity <= 0.01F) && !(reveal <= 0.01F)) {
         int segs = Math.max(4, Math.min(32, (int)(length / 0.7F)));
         Vector3f b = new Vector3f(dir).mul(length * reveal).add(a);
         Vector3f[] path = new Vector3f[segs + 1];
         StormFx.jag(a, b, segs, Math.min(0.9F, length * 0.07F), seed * 1.7F + bucket * 7.3F, path);
         StormFx.bolt(add, m, path, segs + 1, cam, width, intensity, GLOW, CORE);
         if (depth > 0) {
            Vector3f u = new Vector3f();
            Vector3f v = new Vector3f();
            basis(dir, u, v);
            int forks = depth == 2 ? 3 : 2;

            for (int i = 0; i < forks; i++) {
               float s = seed + 31.1F * (i + 1);
               float at = 0.2F + 0.65F * (i + StormFx.hash(s)) / forks;
               if (!(at > reveal)) {
                  Vector3f from = path[Math.min(segs, Math.round(at / reveal * segs))];
                  float angle = StormFx.hash(s + 0.7F) * (float) (Math.PI * 2);
                  float spread = 0.45F + 0.45F * StormFx.hash(s + 1.9F);
                  Vector3f forkDir = new Vector3f(dir)
                     .add(
                        u.x * Mth.cos(angle) * spread + v.x * Mth.sin(angle) * spread,
                        u.y * Mth.cos(angle) * spread + v.y * Mth.sin(angle) * spread,
                        u.z * Mth.cos(angle) * spread + v.z * Mth.sin(angle) * spread
                     )
                     .normalize();
                  float forkLength = length * (1.0F - at) * (0.45F + 0.35F * StormFx.hash(s + 2.6F));
                  float forkReveal = Mth.clamp((reveal - at) / Math.max(0.05F, 1.0F - at), 0.0F, 1.0F);
                  branch(add, m, cam, from, forkDir, forkLength, depth - 1, s, bucket, forkReveal, intensity * 0.75F, width * 0.6F);
               }
            }
         }
      }
   }

   private static void crawl(VertexConsumer add, Matrix4f m, Vector3f cam, Vector3f hit, float height, float seed, float bucket, float intensity) {
      if (!(intensity <= 0.01F)) {
         Vector3f[] path = new Vector3f[7];
         float radius = Math.max(0.35F, height * 0.25F);
         float bottom = hit.y - height * 0.6F;

         for (int k = 0; k < 3; k++) {
            float s = seed + bucket * 4.1F + k * 9.3F;
            float a0 = StormFx.hash(s) * (float) (Math.PI * 2);
            float a1 = a0 + 1.2F + StormFx.hash(s + 1.0F) * 1.5F;
            Vector3f from = new Vector3f(hit.x + Mth.cos(a0) * radius, bottom + height * StormFx.hash(s + 2.0F), hit.z + Mth.sin(a0) * radius);
            Vector3f to = new Vector3f(hit.x + Mth.cos(a1) * radius, bottom + height * StormFx.hash(s + 3.0F), hit.z + Mth.sin(a1) * radius);
            StormFx.jag(from, to, 6, 0.15F, s * 1.3F, path);
            StormFx.bolt(add, m, path, 7, cam, 0.03F, intensity * 0.8F, GLOW, CORE);
         }
      }
   }

   private static void basis(Vector3f dir, Vector3f u, Vector3f v) {
      u.set(dir).cross(Math.abs(dir.y) > 0.9F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
      v.set(dir).cross(u).normalize();
   }
}
