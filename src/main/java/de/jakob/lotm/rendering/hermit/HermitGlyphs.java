package de.jakob.lotm.rendering.hermit;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class HermitGlyphs {
   private static final String[] NUMERALS = new String[]{
      "c 0,50 27,24 28,-20 0,-50 -28,-20 -27,24 0,50",
      "l -20,28 2,50 2,-50|l -18,-50 22,-50",
      "c -27,24 -20,45 2,50 24,38 22,12 0,-16 -20,-36 -28,-50|l -28,-50 28,-50 31,-34",
      "c -25,36 -4,51 20,42 19,16 -4,4|c -4,4 25,-4 26,-34 2,-51 -20,-46 -28,-30",
      "l 14,-50 14,50 -30,-18 30,-18",
      "l 25,50 -18,50 -21,6|c -21,6 4,16 26,-4 24,-38 -2,-51 -27,-36",
      "c 22,46 -8,38 -27,2 -24,-36 0,-51 25,-32 22,-4 0,6 -24,-14",
      "l -28,36 -26,50 28,50 -6,-50",
      "c 0,2 -22,14 -20,40 0,50 20,40 22,14 0,2 -26,-12 -26,-38 0,-51 26,-38 26,-12 0,2",
      "c -22,-46 8,-38 27,-2 24,36 0,51 -25,32 -22,4 0,-6 24,14"
   };
   private static final String[] SIGNS = new String[]{
      "l 0,50 0,-50|c -30,18 0,44 30,18",
      "c 0,48 24,28 0,2 -24,28 0,48|l 0,2 0,-50|l -20,-28 20,-28",
      "l -26,50 -26,-50|c -26,46 22,42 22,8 -26,0|l -4,2 28,-50",
      "l -30,-50 0,50 30,-50|l -18,-12 18,-12",
      "c 28,40 -18,48 -24,14 6,0 26,-22 -2,-50 -30,-36",
      "l 0,50 0,-50|l -28,30 0,8 28,30|l -28,-8 0,-30 28,-8",
      "c -32,0 0,28 32,0 0,-28 -32,0|l 0,50 0,14|l 0,-14 0,-50",
      "l -26,50 28,50 -28,-50 26,-50",
      "c -26,50 -26,4 0,-18 26,4 26,50|l 0,-18 0,-50",
      "l -26,-50 -26,50 26,-50 26,50",
      "c 26,46 -26,38 -28,0 -26,-38 26,-46|l -28,0 16,0",
      "l 0,50 26,0 0,-50 -26,0 0,50|l 0,20 0,-20",
      "l -22,50 -22,-50|l 22,50 22,-50|c -22,12 0,-12 22,12",
      "c 2,50 28,30 0,0 -28,-30 -2,-50|l -28,0 28,0",
      "l -28,28 28,28|l -28,-28 28,-28|l 10,50 -10,-50",
      "c -28,-18 -22,42 22,42 28,-18|l -34,-18 34,-18|l 0,-18 0,-50",
      "l -26,50 0,10 26,50|l 0,10 0,-50|c -20,-28 0,-44 20,-28",
      "c 0,-2 12,10 18,-6 -2,-24 -24,-8 -20,24 8,40 32,18",
      "l 0,50 -28,-28 28,-28 0,50|l 0,-28 0,-50",
      "c -26,46 10,32 12,0 10,-32 -26,-46|l 28,50 28,-50"
   };
   private static final float[][][][] DIGITS = new float[10][][][];
   private static final float[][][][] RUNES = new float[SIGNS.length][][][];

   private HermitGlyphs() {
   }

   private static float[][][] parse(String source) {
      String[] strokes = source.split("\\|");
      float[][][] out = new float[strokes.length * 2][][];

      for (int s = 0; s < strokes.length; s++) {
         String[] parts = strokes[s].trim().split(" ");
         boolean curved = parts[0].equals("c");
         float[][] p = new float[parts.length - 1][2];

         for (int i = 0; i < p.length; i++) {
            String[] xy = parts[i + 1].split(",");
            p[i][0] = Integer.parseInt(xy[0]) / 100.0F;
            p[i][1] = Integer.parseInt(xy[1]) / 100.0F;
         }

         out[s] = pen(curved ? curve(p, 2) : p, curved);
         out[strokes.length + s] = pen(curved ? curve(p, 7) : p, curved);
      }

      return out;
   }

   private static float[][] curve(float[][] p, int pieces) {
      int n = p.length;
      boolean closed = p[0][0] == p[n - 1][0] && p[0][1] == p[n - 1][1];
      List<float[]> out = new ArrayList<>();

      for (int i = 0; i < n - 1; i++) {
         float[] a = i > 0 ? p[i - 1] : (closed ? p[n - 2] : p[0]);
         float[] b = p[i];
         float[] c = p[i + 1];
         float[] d = i + 2 < n ? p[i + 2] : (closed ? p[1] : p[n - 1]);

         for (int k = 0; k < pieces; k++) {
            out.add(new float[]{spline(a[0], b[0], c[0], d[0], (float)k / pieces), spline(a[1], b[1], c[1], d[1], (float)k / pieces)});
         }
      }

      out.add(p[n - 1]);
      return out.toArray(new float[0][]);
   }

   private static float spline(float a, float b, float c, float d, float t) {
      return 0.5F * (2.0F * b + (c - a) * t + (2.0F * a - 5.0F * b + 4.0F * c - d) * t * t + (3.0F * b - a - 3.0F * c + d) * t * t * t);
   }

   private static float[][] pen(float[][] line, boolean curved) {
      List<float[]> out = new ArrayList<>();

      for (int i = 0; i < line.length - 1; i++) {
         float dx = line[i + 1][0] - line[i][0];
         float dy = line[i + 1][1] - line[i][1];
         float len = Mth.sqrt(dx * dx + dy * dy);
         if (!(len < 1.0E-5F)) {
            float w = 0.42F + 0.58F * Math.abs(Mth.sin((float)Mth.atan2(dy, dx) - 0.55F));
            out.add(new float[]{line[i][0], line[i][1], line[i + 1][0], line[i + 1][1], -dy / len * w, dx / len * w});
         }
      }

      float[][] segments = out.toArray(new float[0][]);
      float[][] result = new float[segments.length][];

      for (int ix = 0; ix < segments.length; ix++) {
         float[] s = segments[ix];
         float[] before = curved && ix > 0 ? segments[ix - 1] : s;
         float[] after = curved && ix < segments.length - 1 ? segments[ix + 1] : s;
         result[ix] = new float[]{
            s[0], s[1], s[2], s[3], (s[4] + before[4]) / 2.0F, (s[5] + before[5]) / 2.0F, (s[4] + after[4]) / 2.0F, (s[5] + after[5]) / 2.0F
         };
      }

      return result;
   }

   static float pixels(Matrix4f m, float x, float y, float z, float size) {
      return size * 770.0F / Math.max(0.5F, m.transformPosition(new Vector3f(x, y, z)).length());
   }

   private static void ink(
      VertexConsumer c,
      Matrix4f m,
      float x,
      float y,
      float z,
      Vector3f r,
      Vector3f u,
      float[][][] glyph,
      boolean fine,
      float size,
      float width,
      float mirror,
      int col
   ) {
      int half = glyph.length / 2;
      int s = fine ? half : 0;

      for (int end = s + half; s < end; s++) {
         for (float[] q : glyph[s]) {
            float ax = q[0] * size * mirror;
            float ay = q[1] * size;
            float bx = q[2] * size * mirror;
            float by = q[3] * size;
            float nx = q[4] * width * mirror;
            float ny = q[5] * width;
            float ox = q[6] * width * mirror;
            float oy = q[7] * width;
            corner(c, m, x, y, z, r, u, ax + nx, ay + ny, col);
            corner(c, m, x, y, z, r, u, bx + ox, by + oy, col);
            corner(c, m, x, y, z, r, u, bx - ox, by - oy, col);
            corner(c, m, x, y, z, r, u, ax - nx, ay - ny, col);
         }
      }
   }

   private static void corner(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float a, float b, int col) {
      c.addVertex(m, x + r.x * a + u.x * b, y + r.y * a + u.y * b, z + r.z * a + u.z * b).setColor(col);
   }

   private static void glowing(
      VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float[][][] glyph, float size, float mirror, float[] rgb, float alpha
   ) {
      float px = pixels(m, x, y, z, size);
      boolean fine = px > 26.0F;
      float width = Math.max(size * 0.062F, size * 0.7F / Math.max(4.0F, px));
      if (px > 9.0F) {
         ink(add, m, x, y, z, r, u, glyph, fine, size, width * 3.4F, mirror, HermitDraw.argb(rgb, alpha * 0.1F));
         ink(add, m, x, y, z, r, u, glyph, fine, size, width * 1.9F, mirror, HermitDraw.argb(rgb, alpha * 0.22F));
      }

      ink(add, m, x, y, z, r, u, glyph, fine, size, width, mirror, HermitDraw.argb(rgb, alpha));
      if (px > 60.0F) {
         ink(add, m, x, y, z, r, u, glyph, true, size, width * 0.35F, mirror, HermitDraw.argb(HermitDraw.WHITE, alpha * 0.6F));
      }
   }

   public static void digit(VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float size, int digit, float[] rgb, float alpha) {
      glowing(add, m, x, y, z, r, u, DIGITS[Math.floorMod(digit, 10)], size, 1.0F, rgb, alpha);
   }

   public static void sign(VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float size, int seed, float[] rgb, float alpha) {
      float[][][] glyph = RUNES[Math.floorMod(seed * 7 + (seed >> 3), RUNES.length)];
      glowing(add, m, x, y, z, r, u, glyph, size, (seed & 1) == 0 ? 1.0F : -1.0F, rgb, alpha);
   }

   public static void plainDigit(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f r, Vector3f u, float size, float width, int digit, int col) {
      ink(c, m, x, y, z, r, u, DIGITS[Math.floorMod(digit, 10)], true, size, width, 1.0F, col);
   }

   static {
      for (int i = 0; i < NUMERALS.length; i++) {
         DIGITS[i] = parse(NUMERALS[i]);
      }

      for (int i = 0; i < SIGNS.length; i++) {
         RUNES[i] = parse(SIGNS[i]);
      }
   }
}
