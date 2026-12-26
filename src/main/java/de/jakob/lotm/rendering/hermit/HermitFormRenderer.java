package de.jakob.lotm.rendering.hermit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.beyonders.abilities.hermit.high.Reenactment;
import de.jakob.lotm.rendering.tyrant.StormFx;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class HermitFormRenderer {
   private HermitFormRenderer() {
   }

   public static boolean handles(String path) {
      return "hermit".equals(path) || "hermit_high".equals(path) || "hermit_composite".equals(path);
   }

   public static void render(String path, PoseStack poseStack, MultiBufferSource buffers, LivingEntity entity, float partial, float scale) {
      double ex = Mth.lerp(partial, entity.xo, entity.getX());
      double ey = Mth.lerp(partial, entity.yo, entity.getY());
      double ez = Mth.lerp(partial, entity.zo, entity.getZ());
      Vector3f cam = StormFx.camera(ex, ey, ez).div(Math.max(0.05F, scale));
      float h = entity.getBbHeight() / Math.max(0.05F, scale);
      float time = entity.tickCount + partial;
      Matrix4f m = poseStack.last().pose();
      Vec3 look = entity.getViewVector(partial);
      switch (path) {
         case "hermit":
            StormFx.twoPass(buffers, (blend, add) -> blob(blend, add, m, cam, h, time, entity.getId()));
            break;
         case "hermit_high":
            StormFx.twoPass(buffers, (blend, add) -> eyeball(blend, add, m, cam, h, time, look, entity.getId()));
            break;
         default:
            List<String> tales = HermitHighClient.compositeTales(entity.getId());
            StormFx.twoPass(buffers, (blend, add) -> composite(blend, add, m, cam, h, time, tales, entity.getId()));
      }
   }

   private static void blob(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, float h, float time, int seed) {
      float r = h * 0.4F;
      float cy = h * 0.5F + Mth.sin(time * 0.05F) * h * 0.02F;
      sphereAt(blend, m, cy, r * (1.0F + Mth.sin(time * 0.11F) * 0.02F), HermitDraw.SHADOW, 0.95F, 0.9F);
      sphereAt(blend, m, cy, r * 1.06F, HermitDraw.INK, 0.25F, 0.15F);
      int n = 40;

      for (int i = 0; i < n && add != null; i++) {
         Vector3f a = HermitDraw.fibonacci(i, n, r * 1.01F, 0.3F);
         Vector3f b = HermitDraw.fibonacci((i * 7 + 3) % n, n, r * 1.01F, 0.3F);
         if (!(a.distance(b) > r * 0.9F)) {
            float pulse = 0.35F + 0.35F * Mth.sin(time * 0.08F + i);
            StarFx.line(
               add,
               m,
               new Vector3f(a.x, a.y + cy, a.z),
               new Vector3f(b.x, b.y + cy, b.z),
               cam,
               r * 0.03F,
               HermitDraw.argb(HermitDraw.VIOLET, pulse),
               HermitDraw.argb(HermitDraw.PALE, pulse * 0.6F)
            );
         }
      }

      int eyes = 11;

      for (int ix = 0; ix < eyes && blend != null; ix++) {
         Vector3f p = HermitDraw.fibonacci(ix, eyes, r * 1.04F, time * 0.004F);
         Vector3f toCam = new Vector3f(cam).sub(p.x, p.y + cy, p.z);
         if (!(toCam.dot(p) < 0.0F)) {
            float open = Mth.clamp(Mth.sin(time * 0.05F + ix * 1.7F + seed) * 1.5F + 0.4F, 0.0F, 1.0F);
            HermitDraw.eye(blend, m, p.x, p.y + cy, p.z, cam, r * 0.22F, HermitDraw.WHITE, 0.95F, Mth.sin(time * 0.03F + ix) * 0.5F, 0.0F, open);
         }
      }

      for (int ixx = 0; ixx < 14 && add != null; ixx++) {
         float a = time * 0.02F + ixx * (float) (Math.PI * 2) / 14.0F;
         float rr = r * (1.5F + 0.15F * Mth.sin(time * 0.07F + ixx));
         HermitDraw.rune(
            add,
            m,
            Mth.cos(a) * rr,
            cy + Mth.sin(time * 0.04F + ixx * 2.1F) * r * 0.6F,
            Mth.sin(a) * rr,
            cam,
            r * 0.22F,
            ixx + seed * 31,
            HermitDraw.VIOLET,
            0.45F
         );
      }
   }

   private static void eyeball(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, float h, float time, Vec3 look, int seed) {
      float r = h * 0.44F;
      float cy = h * 0.52F + Mth.sin(time * 0.04F) * h * 0.02F;
      sphereAt(blend, m, cy, r, new float[]{0.9F, 0.88F, 0.86F}, 0.98F, 0.98F);
      if (add != null) {
         for (int i = 0; i < 24; i++) {
            Vector3f a = HermitDraw.fibonacci(i, 24, r * 1.005F, 1.1F);
            Vector3f b = HermitDraw.fibonacci((i * 5 + 2) % 24, 24, r * 1.005F, 1.1F);
            if (!(a.distance(b) > r * 0.8F)) {
               StarFx.line(
                  add,
                  m,
                  new Vector3f(a.x, a.y + cy, a.z),
                  new Vector3f(b.x, b.y + cy, b.z),
                  cam,
                  r * 0.012F,
                  HermitDraw.argb(HermitDraw.BLOOD, 0.25F),
                  HermitDraw.argb(HermitDraw.BLOOD, 0.05F)
               );
            }
         }
      }

      if (blend != null) {
         Vector3f dir = new Vector3f((float)look.x, (float)look.y, (float)look.z).normalize();
         Vector3f c = new Vector3f(dir).mul(r * 1.002F).add(0.0F, cy, 0.0F);
         Vector3f right = new Vector3f(dir).cross(0.0F, 1.0F, 0.0F);
         if (right.lengthSquared() < 1.0E-4F) {
            right.set(1.0F, 0.0F, 0.0F);
         }

         right.normalize();
         Vector3f up = new Vector3f(right).cross(dir).normalize();
         float dilate = 0.45F + 0.05F * Mth.sin(time * 0.1F);
         HermitDraw.disc(
            blend, m, c.x, c.y, c.z, right, up, 0.0F, 0.0F, r * 0.42F, HermitDraw.argb(HermitDraw.VIOLET, 1.0F), HermitDraw.argb(HermitDraw.INK, 1.0F), 24
         );
         Vector3f c2 = new Vector3f(dir).mul(r * 1.006F).add(0.0F, cy, 0.0F);
         HermitDraw.disc(
            blend,
            m,
            c2.x,
            c2.y,
            c2.z,
            right,
            up,
            0.0F,
            0.0F,
            r * 0.42F * dilate,
            HermitDraw.argb(HermitDraw.SHADOW, 1.0F),
            HermitDraw.argb(HermitDraw.SHADOW, 1.0F),
            20
         );
         Vector3f c3 = new Vector3f(dir).mul(r * 1.01F).add(0.0F, cy, 0.0F);
         HermitDraw.disc(
            blend,
            m,
            c3.x,
            c3.y,
            c3.z,
            right,
            up,
            -r * 0.1F,
            r * 0.1F,
            r * 0.05F,
            HermitDraw.argb(HermitDraw.WHITE, 0.9F),
            HermitDraw.argb(HermitDraw.WHITE, 0.9F),
            8
         );
         int eyes = 34;

         for (int ix = 0; ix < eyes; ix++) {
            Vector3f p = HermitDraw.fibonacci(ix, eyes, r * 1.02F, time * 0.002F + seed);
            if (!(new Vector3f(p).normalize().dot(dir) > 0.75F)) {
               Vector3f toCam = new Vector3f(cam).sub(p.x, p.y + cy, p.z);
               if (!(toCam.dot(p) < 0.0F)) {
                  float open = Mth.clamp(Mth.sin(time * 0.04F + ix * 2.3F) * 1.8F + 0.5F, 0.0F, 1.0F);
                  HermitDraw.eye(blend, m, p.x, p.y + cy, p.z, cam, r * 0.13F, ix % 3 == 0 ? HermitDraw.VIOLET : HermitDraw.SHADOW, 0.95F, 0.0F, 0.0F, open);
               }
            }
         }
      }

      if (add != null) {
         for (int ixx = 0; ixx < 20; ixx++) {
            float a = -time * 0.012F + ixx * (float) (Math.PI * 2) / 20.0F;
            HermitDraw.rune(
               add,
               m,
               Mth.cos(a) * r * 1.55F,
               cy + Mth.sin(a * 2.0F + time * 0.02F) * r * 0.15F,
               Mth.sin(a) * r * 1.55F,
               cam,
               r * 0.18F,
               ixx * 13 + seed,
               HermitDraw.PALE,
               0.5F
            );
         }

         HermitDraw.glowRing(add, m, cy - r * 0.02F, r * 1.55F, r * 0.02F, HermitDraw.VIOLET, 0.35F);
      }
   }

   private static void composite(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, float h, float time, List<String> tales, int seed) {
      float r = h * 0.3F;
      float cy = h * 0.55F;
      sphereAt(blend, m, cy, r * 0.7F, HermitDraw.INK, 0.6F, 0.4F);
      if (add != null) {
         int n = 46;

         for (int i = 0; i < n; i++) {
            Vector3f p = HermitDraw.fibonacci(i, n, r * (0.75F + 0.08F * Mth.sin(time * 0.1F + i)), time * 0.01F);
            HermitDraw.rune(
               add, m, p.x, p.y + cy, p.z, cam, r * 0.2F, i * 7 + (int)(time / 8.0F) + seed, i % 4 == 0 ? HermitDraw.GOLD : HermitDraw.VIOLET, 0.75F
            );
         }
      }

      int count = Math.max(1, tales.size());

      for (int i = 0; i < tales.size(); i++) {
         Reenactment tale = Reenactment.byId(tales.get(i));
         float[] rgb = tale == null ? HermitDraw.VIOLET : rgb(tale.color);
         float a = time * 0.025F + i * (float) (Math.PI * 2) / count;
         float x = Mth.cos(a) * r * 1.9F;
         float z = Mth.sin(a) * r * 1.9F;
         float y = cy + r * 0.3F + Mth.sin(time * 0.05F + i) * r * 0.15F;
         int kind = tale == null ? 3 : Math.floorMod(tale.ordinal(), 4);
         image(blend, add, m, cam, x, y, z, r * 0.8F, kind, rgb, time);
      }
   }

   private static float[] rgb(int color) {
      return new float[]{(color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F};
   }

   private static void image(
      VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, float x, float y, float z, float s, int kind, float[] rgb, float time
   ) {
      Vector3f[] b = HermitDraw.facing(x, y, z, cam);
      Vector3f r = b[0];
      Vector3f u = b[1];
      int col = HermitDraw.argb(rgb, 0.9F);
      int glow = HermitDraw.argb(rgb, 0.25F);
      switch (kind) {
         case 0:
            HermitDraw.disc(
               blend, m, x, y, z, r, u, 0.0F, 0.0F, s * 0.42F, HermitDraw.argb(HermitDraw.SHADOW, 0.9F), HermitDraw.argb(HermitDraw.SHADOW, 0.7F), 14
            );
            if (add != null) {
               HermitDraw.stroke(add, m, x, y, z, r, u, -s * 0.3F, s * 0.25F, -s * 0.6F, s * 0.75F, s * 0.08F, col);
               HermitDraw.stroke(add, m, x, y, z, r, u, s * 0.3F, s * 0.25F, s * 0.6F, s * 0.75F, s * 0.08F, col);
               HermitDraw.stroke(add, m, x, y, z, r, u, -s * 0.22F, s * 0.05F, -s * 0.06F, 0.0F, s * 0.05F, HermitDraw.argb(HermitDraw.SCARLET, 0.9F));
               HermitDraw.stroke(add, m, x, y, z, r, u, s * 0.22F, s * 0.05F, s * 0.06F, 0.0F, s * 0.05F, HermitDraw.argb(HermitDraw.SCARLET, 0.9F));
               HermitDraw.stroke(add, m, x, y, z, r, u, -s * 0.25F, -s * 0.25F, s * 0.25F, -s * 0.25F, s * 0.04F, glow);
            }
            break;
         case 1:
            if (add != null) {
               HermitDraw.stroke(add, m, x, y, z, r, u, -s * 0.3F, -s * 0.5F, -s * 0.3F, s * 0.5F, s * 0.07F, col);
               HermitDraw.stroke(add, m, x, y, z, r, u, s * 0.3F, -s * 0.5F, s * 0.3F, s * 0.5F, s * 0.07F, col);
               HermitDraw.stroke(add, m, x, y, z, r, u, -s * 0.3F, -s * 0.05F, s * 0.3F, -s * 0.05F, s * 0.07F, col);
               HermitDraw.stroke(add, m, x, y, z, r, u, -s * 0.3F, s * 0.5F, s * 0.3F, s * 0.5F, s * 0.07F, col);

               for (int i = 0; i < 5; i++) {
                  float fx = -s * 0.24F + i * s * 0.12F;
                  float flick = s * (0.18F + 0.12F * Mth.sin(time * 0.4F + i * 1.7F));
                  HermitDraw.stroke(add, m, x, y, z, r, u, fx, s * 0.5F, fx, s * 0.5F + flick, s * 0.06F, HermitDraw.argb(HermitDraw.EMBER, 0.8F));
               }
            }
            break;
         case 2:
            HermitDraw.disc(
               blend,
               m,
               x,
               y,
               z,
               r,
               u,
               0.0F,
               0.0F,
               s * 0.38F,
               HermitDraw.argb(new float[]{0.92F, 0.9F, 0.88F}, 0.9F),
               HermitDraw.argb(new float[]{0.8F, 0.78F, 0.8F}, 0.6F),
               16
            );
            Vector3f f = new Vector3f(b[2]).mul(s * 0.02F);
            HermitDraw.disc(
               blend,
               m,
               x + f.x,
               y + f.y,
               z + f.z,
               r,
               u,
               -s * 0.13F,
               s * 0.06F,
               s * 0.06F,
               HermitDraw.argb(HermitDraw.SHADOW, 1.0F),
               HermitDraw.argb(HermitDraw.SHADOW, 1.0F),
               8
            );
            HermitDraw.disc(
               blend,
               m,
               x + f.x,
               y + f.y,
               z + f.z,
               r,
               u,
               s * 0.13F,
               s * 0.06F,
               s * 0.06F,
               HermitDraw.argb(HermitDraw.SHADOW, 1.0F),
               HermitDraw.argb(HermitDraw.SHADOW, 1.0F),
               8
            );
            if (add != null) {
               HermitDraw.stroke(add, m, x, y, z, r, u, -s * 0.1F, -s * 0.18F, s * 0.1F, -s * 0.18F, s * 0.025F, glow);
            }
            break;
         default:
            if (add != null) {
               HermitDraw.ringIn(add, m, x, y, z, r, u, s * 0.45F, s * 0.04F, col, 20);

               for (int i = 0; i < 5; i++) {
                  float a0 = (float) (Math.PI / 2) + i * (float) (Math.PI * 2) * 2.0F / 5.0F;
                  float a1 = (float) (Math.PI / 2) + (i + 1) * (float) (Math.PI * 2) * 2.0F / 5.0F;
                  HermitDraw.stroke(
                     add, m, x, y, z, r, u, Mth.cos(a0) * s * 0.4F, Mth.sin(a0) * s * 0.4F, Mth.cos(a1) * s * 0.4F, Mth.sin(a1) * s * 0.4F, s * 0.04F, col
                  );
               }
            }
      }

      if (add != null) {
         StormFx.glowSprite(add, m, x, y, z, cam, s * 0.7F, rgb, 0.18F);
      }
   }

   private static void sphereAt(VertexConsumer blend, Matrix4f m, float cy, float r, float[] rgb, float equator, float poles) {
      if (blend != null) {
         HermitDraw.sphere(blend, m, cy, r, rgb, equator, poles, 10, 20);
      }
   }
}
