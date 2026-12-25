package de.jakob.lotm.rendering.hermit;

import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class HermitDraw {
   public static final float[] VIOLET = StarFx.VIOLET;
   public static final float[] PALE = StarFx.PALE_VIOLET;
   public static final float[] WHITE = new float[]{1.0F, 1.0F, 1.0F};
   public static final float[] GOLD = new float[]{1.0F, 0.82F, 0.38F};
   public static final float[] SUN = new float[]{1.0F, 0.7F, 0.22F};
   public static final float[] SUN_CORE = new float[]{1.0F, 0.96F, 0.8F};
   public static final float[] PINK = new float[]{1.0F, 0.62F, 0.78F};
   public static final float[] PETAL = new float[]{1.0F, 0.8F, 0.88F};
   public static final float[] SILVER = new float[]{0.82F, 0.88F, 0.96F};
   public static final float[] SCARLET = new float[]{1.0F, 0.32F, 0.26F};
   public static final float[] EMBER = new float[]{1.0F, 0.55F, 0.18F};
   public static final float[] SHADOW = new float[]{0.05F, 0.02F, 0.09F};
   public static final float[] INK = new float[]{0.1F, 0.06F, 0.16F};
   public static final float[] BLOOD = new float[]{0.75F, 0.06F, 0.12F};
   public static final float[] DIGIT = new float[]{0.78F, 0.7F, 1.0F};
   public static final float[] LEAF = new float[]{0.45F, 0.92F, 0.42F};
   public static final float[] LUCK = new float[]{0.62F, 1.0F, 0.66F};
   public static final float[] MAGENTA = new float[]{0.95F, 0.3F, 0.78F};
   public static final float[] SKY = new float[]{0.55F, 0.75F, 1.0F};
   private static final float[] SCLERA = new float[]{0.95F, 0.93F, 0.91F};
   private static final float[] CORNER = new float[]{0.78F, 0.52F, 0.54F};
   private static final float[] LID = new float[]{0.07F, 0.03F, 0.11F};
   private static final float[][] IRIS = new float[][]{
      {0.4F, 1.55F, 0.3F}, {0.52F, 1.1F, 0.45F}, {0.76F, 0.8F, 0.4F}, {0.9F, 0.42F, 0.2F}, {1.0F, 0.12F, 0.0F}
   };
   private static final float[] LID_SKIN = new float[]{0.34F, 0.24F, 0.44F};

   private HermitDraw() {
   }

   public static int argb(float[] rgb, float a) {
      return StormFx.argb(rgb, Mth.clamp(a, 0.0F, 1.0F));
   }

   public static Vector3f[] facing(float x, float y, float z, Vector3f cam) {
      Vector3f view = new Vector3f(cam.x - x, cam.y - y, cam.z - z);
      if (view.lengthSquared() < 1.0E-6F) {
         view.set(0.0F, 0.0F, 1.0F);
      }

      view.normalize();
      Vector3f right = new Vector3f(0.0F, 1.0F, 0.0F).cross(view);
      if (right.lengthSquared() < 1.0E-6F) {
         right.set(1.0F, 0.0F, 0.0F);
      }

      right.normalize();
      Vector3f up = new Vector3f(view).cross(right).normalize();
      return new Vector3f[]{right, up, view};
   }

   public static void stroke(
      VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float ax, float ay, float bx, float by, float width, int col
   ) {
      float dx = bx - ax;
      float dy = by - ay;
      float len = Mth.sqrt(dx * dx + dy * dy);
      if (!(len < 1.0E-5F)) {
         float nx = -dy / len * width * 0.5F;
         float ny = dx / len * width * 0.5F;
         float p0x = ax + nx;
         float p0y = ay + ny;
         float p1x = bx + nx;
         float p1y = by + ny;
         float p2x = bx - nx;
         float p2y = by - ny;
         float p3x = ax - nx;
         float p3y = ay - ny;
         StormFx.quad(
            c,
            m,
            x + r.x * p0x + u.x * p0y,
            y + r.y * p0x + u.y * p0y,
            z + r.z * p0x + u.z * p0y,
            col,
            x + r.x * p1x + u.x * p1y,
            y + r.y * p1x + u.y * p1y,
            z + r.z * p1x + u.z * p1y,
            col,
            x + r.x * p2x + u.x * p2y,
            y + r.y * p2x + u.y * p2y,
            z + r.z * p2x + u.z * p2y,
            col,
            x + r.x * p3x + u.x * p3y,
            y + r.y * p3x + u.y * p3y,
            z + r.z * p3x + u.z * p3y,
            col
         );
      }
   }

   public static void rune(VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f cam, float size, int seed, float[] rgb, float alpha) {
      if (add != null && !(alpha <= 0.01F)) {
         Vector3f[] b = facing(x, y, z, cam);
         runeIn(add, m, x, y, z, b[0], b[1], size, seed, rgb, alpha);
      }
   }

   public static void runeIn(VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float size, int seed, float[] rgb, float alpha) {
      HermitGlyphs.sign(add, m, x, y, z, r, u, size, seed, rgb, alpha);
   }

   public static void ringIn(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float radius, float width, int col, int seg) {
      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         stroke(c, m, x, y, z, r, u, Mth.cos(a0) * radius, Mth.sin(a0) * radius, Mth.cos(a1) * radius, Mth.sin(a1) * radius, width, col);
      }
   }

   public static void digit(VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f cam, float size, int digit, float[] rgb, float alpha) {
      if (add != null && !(alpha <= 0.01F)) {
         Vector3f[] b = facing(x, y, z, cam);
         digitIn(add, m, x, y, z, b[0], b[1], size, digit, rgb, alpha);
      }
   }

   public static void digitIn(
      VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float size, int digit, float[] rgb, float alpha
   ) {
      HermitGlyphs.digit(add, m, x, y, z, r, u, size, digit, rgb, alpha);
   }

   private static float upperLid(float t, float h, float open) {
      return Mth.lerp(open, lowerLid(t, h), h * 1.12F * (float)Math.pow(Math.max(0.0F, 1.0F - t * t), 0.72));
   }

   private static float lowerLid(float t, float h) {
      return -h * 0.84F * (float)Math.pow(Math.max(0.0F, 1.0F - t * t), 0.86);
   }

   public static void eye(
      VertexConsumer blend, Matrix4f m, float x, float y, float z, Vector3f cam, float size, float[] iris, float alpha, float lookX, float lookY, float open
   ) {
      if (blend != null && !(alpha <= 0.01F) && !(open < 0.0F)) {
         Vector3f[] b = facing(x, y, z, cam);
         eyeIn(blend, m, x, y, z, b[0], b[1], size, iris, alpha, lookX, lookY, open);
      }
   }

   public static void eyeIn(
      VertexConsumer blend,
      Matrix4f m,
      float x,
      float y,
      float z,
      Vector3f r,
      Vector3f u,
      float size,
      float[] iris,
      float alpha,
      float lookX,
      float lookY,
      float open
   ) {
      if (blend != null && !(alpha <= 0.01F) && !(open < 0.0F)) {
         float px = HermitGlyphs.pixels(m, x, y, z, size);
         int cols = px > 40.0F ? 28 : (px > 12.0F ? 14 : 8);
         int fibres = px > 40.0F ? 40 : (px > 12.0F ? 18 : 8);
         float w = size;
         float h = size * 0.5F;
         open = Math.min(open, 1.0F);
         int[] ball = new int[2];

         for (int i = 0; i < cols; i++) {
            float t0 = i * 2.0F / cols - 1.0F;
            float t1 = (i + 1) * 2.0F / cols - 1.0F;
            float x0 = t0 * w;
            float x1 = t1 * w;
            float up0 = upperLid(t0, h, open);
            float up1 = upperLid(t1, h, open);
            float lo0 = lowerLid(t0, h);
            float lo1 = lowerLid(t1, h);
            if (px > 6.0F) {
               float far = 0.3F * size;
               float f0 = 1.0F - t0 * t0;
               float f1 = 1.0F - t1 * t1;
               float top0 = upperLid(t0, h, 1.0F);
               float top1 = upperLid(t1, h, 1.0F);
               int d0 = argb(LID, 0.55F * alpha * f0);
               int d1 = argb(LID, 0.55F * alpha * f1);
               int clear = argb(LID, 0.0F);
               quadIn(blend, m, x, y, z, r, u, x0, top0, x1, top1, x1 * 1.16F, top1 + far * f1, x0 * 1.16F, top0 + far * f0, d0, d1, clear, clear);
               quadIn(blend, m, x, y, z, r, u, x0, lo0, x1, lo1, x1 * 1.12F, lo1 - far * 0.7F * f1, x0 * 1.12F, lo0 - far * 0.7F * f0, d0, d1, clear, clear);
               if (open < 0.99F) {
                  int skin = argb(LID_SKIN, alpha);
                  int fold = StormFx.argb(LID_SKIN[0] * 0.55F, LID_SKIN[1] * 0.5F, LID_SKIN[2] * 0.6F, alpha);
                  quadIn(blend, m, x, y, z, r, u, x0, up0, x1, up1, x1, top1, x0, top0, skin, skin, fold, fold);
               }
            }

            for (int k = 0; k < 2; k++) {
               float t = k == 0 ? t0 : t1;
               float red = Math.abs(t) * Math.abs(t) * Math.abs(t);
               float shade = 1.0F - 0.35F * t * t;
               ball[k] = StormFx.argb(
                  Mth.lerp(red, SCLERA[0], CORNER[0]) * shade, Mth.lerp(red, SCLERA[1], CORNER[1]) * shade, Mth.lerp(red, SCLERA[2], CORNER[2]) * shade, alpha
               );
            }

            quadIn(blend, m, x, y, z, r, u, x0, lo0, x1, lo1, x1, up1, x0, up0, ball[0], ball[1], ball[1], ball[0]);
         }

         if (px > 60.0F) {
            int vein = argb(BLOOD, 0.4F * alpha);

            for (int i = 0; i < 10; i++) {
               float side = i % 2 == 0 ? 1.0F : -1.0F;
               float y0 = (StormFx.hash(i * 3.1F) - 0.5F) * h * 0.5F;
               float vx = side * w * 0.9F;
               float vy = y0 * 0.4F;

               for (int k = 0; k < 4; k++) {
                  float nx = vx - side * w * 0.09F;
                  float ny = vy + (StormFx.hash(i * 7.3F + k) - 0.4F) * h * 0.28F * Math.signum(y0);
                  if (ny > upperLid(nx / w, h, open) || ny < lowerLid(nx / w, h)) {
                     break;
                  }

                  stroke(blend, m, x, y, z, r, u, vx, vy, nx, ny, size * 0.012F * (1.0F - k * 0.2F), vein);
                  vx = nx;
                  vy = ny;
               }
            }
         }

         float ix = lookX * w * 0.4F;
         float iy = lookY * size * 0.14F + 0.02F * size;
         float ir = size * 0.4F;
         float pupil = 0.4F;
         int black = argb(SHADOW, alpha);

         for (int i = 0; i < fibres; i++) {
            float a0 = (float) (Math.PI * 2) * i / fibres;
            float a1 = (float) (Math.PI * 2) * (i + 1) / fibres;
            float c0 = Mth.cos(a0) * ir;
            float s0 = Mth.sin(a0) * ir;
            float c1 = Mth.cos(a1) * ir;
            float s1 = Mth.sin(a1) * ir;
            lidded(
               blend,
               m,
               x,
               y,
               z,
               r,
               u,
               w,
               h,
               open,
               ix,
               iy,
               ix,
               iy,
               ix + c1 * pupil,
               iy + s1 * pupil,
               ix + c0 * pupil,
               iy + s0 * pupil,
               black,
               black,
               black,
               black
            );

            for (int k = 0; k < IRIS.length - 1; k++) {
               float[] in = IRIS[k];
               float[] out = IRIS[k + 1];
               lidded(
                  blend,
                  m,
                  x,
                  y,
                  z,
                  r,
                  u,
                  w,
                  h,
                  open,
                  ix + c0 * in[0],
                  iy + s0 * in[0],
                  ix + c1 * in[0],
                  iy + s1 * in[0],
                  ix + c1 * out[0],
                  iy + s1 * out[0],
                  ix + c0 * out[0],
                  iy + s0 * out[0],
                  fibre(iris, in, i, alpha),
                  fibre(iris, in, (i + 1) % fibres, alpha),
                  fibre(iris, out, (i + 1) % fibres, alpha),
                  fibre(iris, out, i, alpha)
               );
            }
         }

         int shade = argb(LID, 0.6F * alpha);
         int none = argb(LID, 0.0F);

         for (int i = 0; i < cols; i++) {
            float t0 = i * 2.0F / cols - 1.0F;
            float t1 = (i + 1) * 2.0F / cols - 1.0F;
            float up0 = upperLid(t0, h, open);
            float up1 = upperLid(t1, h, open);
            float d0 = Math.max(lowerLid(t0, h), up0 - size * 0.2F);
            float d1 = Math.max(lowerLid(t1, h), up1 - size * 0.2F);
            quadIn(blend, m, x, y, z, r, u, t0 * w, d0, t1 * w, d1, t1 * w, up1, t0 * w, up0, none, none, shade, shade);
         }

         int white = argb(WHITE, 0.95F * alpha);
         if (iy + ir * 0.4F < upperLid((ix - ir * 0.3F) / w, h, open)) {
            disc(blend, m, x, y, z, r, u, ix - ir * 0.32F, iy + ir * 0.34F, ir * 0.17F, white, argb(WHITE, 0.6F * alpha), px > 12.0F ? 12 : 6);
         }

         if (px > 12.0F && open > 0.6F) {
            disc(blend, m, x, y, z, r, u, ix + ir * 0.34F, iy - ir * 0.38F, ir * 0.08F, argb(WHITE, 0.6F * alpha), argb(WHITE, 0.2F * alpha), 8);
         }

         int line = argb(LID, alpha);
         int crease = argb(LID, 0.55F * alpha);

         for (int i = 0; i < cols; i++) {
            float t0 = i * 2.0F / cols - 1.0F;
            float t1 = (i + 1) * 2.0F / cols - 1.0F;
            float up0 = upperLid(t0, h, open);
            float up1 = upperLid(t1, h, open);
            float lo0 = lowerLid(t0, h);
            float lo1 = lowerLid(t1, h);
            float a = size * 0.085F * (0.35F + 0.65F * Mth.cos(t0 * 1.35F));
            float c = size * 0.085F * (0.35F + 0.65F * Mth.cos(t1 * 1.35F));
            quadIn(blend, m, x, y, z, r, u, t0 * w, up0, t1 * w, up1, t1 * w * 1.03F, up1 + c, t0 * w * 1.03F, up0 + a, line, line, line, line);
            quadIn(blend, m, x, y, z, r, u, t0 * w, lo0, t1 * w, lo1, t1 * w * 1.02F, lo1 - c * 0.45F, t0 * w * 1.02F, lo0 - a * 0.45F, line, line, line, line);
            if (px > 12.0F && Math.abs(t0) < 0.85F && Math.abs(t1) < 0.85F) {
               float lift = size * 0.17F;
               stroke(
                  blend, m, x, y, z, r, u, t0 * w * 1.02F, upperLid(t0, h, 1.0F) + lift, t1 * w * 1.02F, upperLid(t1, h, 1.0F) + lift, size * 0.028F, crease
               );
            }
         }

         for (int side = -1; side <= 1; side += 2) {
            stroke(blend, m, x, y, z, r, u, side * w * 0.96F, 0.0F, side * w * 1.14F, size * 0.05F * side, size * 0.04F, line);
         }
      }
   }

   public static void eyeLight(
      VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float size, float[] rgb, float alpha, float open, float time
   ) {
      if (add != null && !(alpha <= 0.01F)) {
         disc(add, m, x, y, z, r, u, 0.0F, 0.0F, size * 1.9F, argb(rgb, 0.22F * alpha), argb(rgb, 0.0F), 28);
         int rays = 34;

         for (int i = 0; i < rays; i++) {
            float a = (float) (Math.PI * 2) * (i + 0.5F) / rays;
            float t = Mth.cos(a);
            float hash = StormFx.hash(i * 5.7F);
            float y0 = a < (float) Math.PI ? upperLid(t, size * 0.5F, 1.0F) + size * 0.12F : lowerLid(t, size * 0.5F) - size * 0.08F;
            float len = size * (0.35F + 0.55F * hash) * (0.8F + 0.2F * Mth.sin(time * 0.09F + i * 2.3F)) * (a < (float) Math.PI ? 1.0F : 0.55F);
            float dy = Mth.sin(a) * 1.2F;
            float d = Mth.sqrt(t * t + dy * dy);
            float x0 = t * size * 1.1F;
            float x1 = x0 + t / d * len;
            float y1 = y0 + dy / d * len;
            float w = size * 0.022F;
            int near = argb(rgb, 0.75F * alpha);
            int tip = argb(rgb, 0.0F);
            quadIn(add, m, x, y, z, r, u, x0 - dy / d * w, y0 + t / d * w, x0 + dy / d * w, y0 - t / d * w, x1, y1, x1, y1, near, near, tip, tip);
         }
      }
   }

   private static int fibre(float[] iris, float[] ring, int i, float alpha) {
      float k = ring[1] * (1.0F + ring[2] * (StormFx.hash(i * 2.7F + ring[0] * 31.0F) * 2.0F - 1.0F));
      float white = Math.max(0.0F, k - 1.0F) * 0.35F;
      return StormFx.argb(Math.min(1.0F, iris[0] * k + white), Math.min(1.0F, iris[1] * k + white), Math.min(1.0F, iris[2] * k + white), alpha);
   }

   private static void lidded(
      VertexConsumer c,
      Matrix4f m,
      float x,
      float y,
      float z,
      Vector3f r,
      Vector3f u,
      float w,
      float h,
      float open,
      float ax,
      float ay,
      float bx,
      float by,
      float cx,
      float cy,
      float dx,
      float dy,
      int ca,
      int cb,
      int cc,
      int cd
   ) {
      ax = Mth.clamp(ax, -w, w);
      bx = Mth.clamp(bx, -w, w);
      cx = Mth.clamp(cx, -w, w);
      dx = Mth.clamp(dx, -w, w);
      quadIn(
         c,
         m,
         x,
         y,
         z,
         r,
         u,
         ax,
         Mth.clamp(ay, lowerLid(ax / w, h), upperLid(ax / w, h, open)),
         bx,
         Mth.clamp(by, lowerLid(bx / w, h), upperLid(bx / w, h, open)),
         cx,
         Mth.clamp(cy, lowerLid(cx / w, h), upperLid(cx / w, h, open)),
         dx,
         Mth.clamp(dy, lowerLid(dx / w, h), upperLid(dx / w, h, open)),
         ca,
         cb,
         cc,
         cd
      );
   }

   public static void quadIn(
      VertexConsumer c,
      Matrix4f m,
      float x,
      float y,
      float z,
      Vector3f r,
      Vector3f u,
      float ax,
      float ay,
      float bx,
      float by,
      float cx,
      float cy,
      float dx,
      float dy,
      int ca,
      int cb,
      int cc,
      int cd
   ) {
      StormFx.quad(
         c,
         m,
         x + r.x * ax + u.x * ay,
         y + r.y * ax + u.y * ay,
         z + r.z * ax + u.z * ay,
         ca,
         x + r.x * bx + u.x * by,
         y + r.y * bx + u.y * by,
         z + r.z * bx + u.z * by,
         cb,
         x + r.x * cx + u.x * cy,
         y + r.y * cx + u.y * cy,
         z + r.z * cx + u.z * cy,
         cc,
         x + r.x * dx + u.x * dy,
         y + r.y * dx + u.y * dy,
         z + r.z * dx + u.z * dy,
         cd
      );
   }

   public static void disc(
      VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float ox, float oy, float radius, int mid, int rim, int seg
   ) {
      if (c != null) {
         float cx = x + r.x * ox + u.x * oy;
         float cy = y + r.y * ox + u.y * oy;
         float cz = z + r.z * ox + u.z * oy;

         for (int i = 0; i < seg; i++) {
            float a0 = (float) (Math.PI * 2) * i / seg;
            float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
            float c0 = Mth.cos(a0) * radius;
            float s0 = Mth.sin(a0) * radius;
            float c1 = Mth.cos(a1) * radius;
            float s1 = Mth.sin(a1) * radius;
            StormFx.quad(
               c,
               m,
               cx,
               cy,
               cz,
               mid,
               cx,
               cy,
               cz,
               mid,
               cx + r.x * c1 + u.x * s1,
               cy + r.y * c1 + u.y * s1,
               cz + r.z * c1 + u.z * s1,
               rim,
               cx + r.x * c0 + u.x * s0,
               cy + r.y * c0 + u.y * s0,
               cz + r.z * c0 + u.z * s0,
               rim
            );
         }
      }
   }

   public static void hring(VertexConsumer c, Matrix4f m, float y, float radius, float width, int inner, int outer, int seg) {
      if (c != null) {
         float r0 = radius - width * 0.5F;
         float r1 = radius + width * 0.5F;

         for (int i = 0; i < seg; i++) {
            float a0 = (float) (Math.PI * 2) * i / seg;
            float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
            StormFx.quad(
               c,
               m,
               Mth.cos(a0) * r0,
               y,
               Mth.sin(a0) * r0,
               inner,
               Mth.cos(a1) * r0,
               y,
               Mth.sin(a1) * r0,
               inner,
               Mth.cos(a1) * r1,
               y,
               Mth.sin(a1) * r1,
               outer,
               Mth.cos(a0) * r1,
               y,
               Mth.sin(a0) * r1,
               outer
            );
         }
      }
   }

   public static void glowRing(VertexConsumer add, Matrix4f m, float y, float radius, float width, float[] rgb, float alpha) {
      if (add != null && !(alpha <= 0.01F)) {
         int seg = Math.max(24, (int)(radius * 10.0F));
         hring(add, m, y, radius - width, width * 2.0F, argb(rgb, 0.0F), argb(rgb, alpha * 0.3F), seg);
         hring(add, m, y, radius + width, width * 2.0F, argb(rgb, alpha * 0.3F), argb(rgb, 0.0F), seg);
         hring(add, m, y, radius, width * 0.5F, argb(rgb, alpha), argb(rgb, alpha), seg);
      }
   }

   public static void dome(VertexConsumer c, Matrix4f m, float r, float[] rgb, float rimAlpha, float topAlpha, int bands, int seg) {
      if (c != null) {
         for (int b = 0; b < bands; b++) {
            float t0 = (float)b / bands;
            float t1 = (float)(b + 1) / bands;
            float p0 = t0 * (float) (Math.PI / 2);
            float p1 = t1 * (float) (Math.PI / 2);
            float y0 = Mth.sin(p0) * r;
            float y1 = Mth.sin(p1) * r;
            float r0 = Mth.cos(p0) * r;
            float r1 = Mth.cos(p1) * r;
            int c0 = argb(rgb, Mth.lerp(t0, rimAlpha, topAlpha));
            int c1 = argb(rgb, Mth.lerp(t1, rimAlpha, topAlpha));

            for (int s = 0; s < seg; s++) {
               float a0 = (float) (Math.PI * 2) * s / seg;
               float a1 = (float) (Math.PI * 2) * (s + 1) / seg;
               StormFx.quad(
                  c,
                  m,
                  Mth.cos(a0) * r0,
                  y0,
                  Mth.sin(a0) * r0,
                  c0,
                  Mth.cos(a1) * r0,
                  y0,
                  Mth.sin(a1) * r0,
                  c0,
                  Mth.cos(a1) * r1,
                  y1,
                  Mth.sin(a1) * r1,
                  c1,
                  Mth.cos(a0) * r1,
                  y1,
                  Mth.sin(a0) * r1,
                  c1
               );
            }
         }
      }
   }

   public static void sphere(VertexConsumer c, Matrix4f m, float cy, float r, float[] rgb, float equator, float poles, int bands, int seg) {
      if (c != null) {
         for (int b = 0; b < bands; b++) {
            float t0 = (float)b / bands;
            float t1 = (float)(b + 1) / bands;
            float p0 = (t0 - 0.5F) * (float) Math.PI;
            float p1 = (t1 - 0.5F) * (float) Math.PI;
            float y0 = Mth.sin(p0) * r + cy;
            float y1 = Mth.sin(p1) * r + cy;
            float r0 = Mth.cos(p0) * r;
            float r1 = Mth.cos(p1) * r;
            int c0 = argb(rgb, Mth.lerp(Math.abs(Mth.sin(p0)), equator, poles));
            int c1 = argb(rgb, Mth.lerp(Math.abs(Mth.sin(p1)), equator, poles));

            for (int s = 0; s < seg; s++) {
               float a0 = (float) (Math.PI * 2) * s / seg;
               float a1 = (float) (Math.PI * 2) * (s + 1) / seg;
               StormFx.quad(
                  c,
                  m,
                  Mth.cos(a0) * r0,
                  y0,
                  Mth.sin(a0) * r0,
                  c0,
                  Mth.cos(a1) * r0,
                  y0,
                  Mth.sin(a1) * r0,
                  c0,
                  Mth.cos(a1) * r1,
                  y1,
                  Mth.sin(a1) * r1,
                  c1,
                  Mth.cos(a0) * r1,
                  y1,
                  Mth.sin(a0) * r1,
                  c1
               );
            }
         }
      }
   }

   public static Vector3f fibonacci(int i, int n, float r, float spin) {
      double golden = Math.PI * (3.0 - Math.sqrt(5.0));
      float y = 1.0F - (i + 0.5F) / n * 2.0F;
      float rad = Mth.sqrt(Math.max(0.0F, 1.0F - y * y));
      float a = (float)(golden * i) + spin;
      return new Vector3f(Mth.cos(a) * rad * r, y * r, Mth.sin(a) * rad * r);
   }

   public static float fadeInOut(float age, float life, float in, float out) {
      return Mth.clamp(age / in, 0.0F, 1.0F) * Mth.clamp((life - age) / out, 0.0F, 1.0F);
   }

   public static float easeOut(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
   }
}
