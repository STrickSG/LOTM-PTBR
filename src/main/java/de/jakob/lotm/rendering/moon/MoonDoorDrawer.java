package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class MoonDoorDrawer {
   private static final int ARC = 14;

   private MoonDoorDrawer() {
   }

   private static MoonDoorDrawer.Frame frame(Vector3f base, Vector3f dir, float size, float t) {
      Vector3f fwd = new Vector3f(dir.x, 0.0F, dir.z);
      if (fwd.lengthSquared() < 1.0E-4F) {
         fwd.set(0.0F, 0.0F, 1.0F);
      }

      fwd.normalize();
      Vector3f side = new Vector3f(fwd).cross(0.0F, 1.0F, 0.0F).normalize();
      float w = size * 0.32F;
      float rise = smooth(0.0F, 0.09F, t) * (1.0F - smooth(0.95F, 1.0F, t));
      float open = openness(t);
      return new MoonDoorDrawer.Frame(base, fwd, side, size, w, size * 0.6F, size * 0.085F, size * 0.07F, rise, open);
   }

   private static float[][] outline(float w, float h, float spring) {
      float[][] pts = new float[17][];
      pts[0] = new float[]{-w, 0.0F};

      for (int i = 0; i <= 14; i++) {
         float a = (float) Math.PI * i / 14.0F;
         float x = -Mth.cos(a) * w;
         float y = spring + Mth.sin(a) * (h - spring) + (h - spring) * 0.28F * Mth.sin(a) * Mth.sin(a);
         pts[i + 1] = new float[]{x, y};
      }

      pts[16] = new float[]{w, 0.0F};
      return pts;
   }

   static void solid(VertexConsumer c, Matrix4f m, Vector3f base, Vector3f dir, float size, float t, float time) {
      MoonDoorDrawer.Frame f = frame(base, dir, size, t);
      float[][] outer = outline(f.w, f.h, f.spring);
      float[][] inner = outline(f.w - f.band, f.h - f.band * 1.25F, f.spring);
      float d = f.depth;

      for (int k = 0; k < outer.length - 1; k++) {
         float n0 = 0.9F + 0.1F * hash(k);
         float n1 = 0.9F + 0.1F * hash(k + 1);
         Vector3f o0f = f.at(outer[k][0], outer[k][1], d);
         Vector3f o1f = f.at(outer[k + 1][0], outer[k + 1][1], d);
         Vector3f i0f = f.at(inner[k][0], inner[k][1], d);
         Vector3f i1f = f.at(inner[k + 1][0], inner[k + 1][1], d);
         Vector3f o0b = f.at(outer[k][0], outer[k][1], -d);
         Vector3f o1b = f.at(outer[k + 1][0], outer[k + 1][1], -d);
         Vector3f i0b = f.at(inner[k][0], inner[k][1], -d);
         Vector3f i1b = f.at(inner[k + 1][0], inner[k + 1][1], -d);
         stone(c, m, o0f, o1f, i1f, i0f, n0, n1, 1.0F);
         stone(c, m, o0b, o1b, i1b, i0b, n0, n1, 0.86F);
         stone(c, m, o0f, o1f, o1b, o0b, n0, n1, 0.7F);
         stone(c, m, i0f, i1f, i1b, i0b, n0, n1, 0.52F);
      }

      float pw = f.band * 0.85F;
      float ph = f.h * 0.09F;
      box(c, m, f, -f.w + f.band * 0.5F, ph * 0.5F, 0.0F, pw, ph * 0.5F, d * 1.35F, 0.82F);
      box(c, m, f, f.w - f.band * 0.5F, ph * 0.5F, 0.0F, pw, ph * 0.5F, d * 1.35F, 0.82F);
      box(c, m, f, 0.0F, f.h * 0.012F, 0.0F, f.w - f.band, f.h * 0.012F, d * 0.9F, 0.7F);
      float crown = f.h + (f.h - f.spring) * 0.28F - f.band * 0.55F;
      box(c, m, f, 0.0F, crown, 0.0F, f.band * 0.45F, f.band * 0.75F, d * 1.25F, 0.95F);
      float angle = f.open * 104.0F * (float) (Math.PI / 180.0);
      leaf(c, m, f, inner, -1, angle);
      leaf(c, m, f, inner, 1, angle);
   }

   private static void stone(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f cc, Vector3f d, float n0, float n1, float light) {
      float r = 0.6F * light;
      float g = 0.58F * light;
      float bl = 0.64F * light;
      MoonDraw.vertex(c, m, a.x, a.y, a.z, r * n0, g * n0, bl * n0, 1.0F);
      MoonDraw.vertex(c, m, b.x, b.y, b.z, r * n1, g * n1, bl * n1, 1.0F);
      MoonDraw.vertex(c, m, cc.x, cc.y, cc.z, r * n1, g * n1, bl * n1, 1.0F);
      MoonDraw.vertex(c, m, d.x, d.y, d.z, r * n0, g * n0, bl * n0, 1.0F);
   }

   private static void box(VertexConsumer c, Matrix4f m, MoonDoorDrawer.Frame f, float x, float y, float z, float hx, float hy, float hz, float light) {
      Vector3f[] p = new Vector3f[8];

      for (int i = 0; i < 8; i++) {
         p[i] = f.at(x + ((i & 1) == 0 ? -hx : hx), y + ((i & 2) == 0 ? -hy : hy), z + ((i & 4) == 0 ? -hz : hz));
      }

      int[][] faces = new int[][]{{4, 5, 7, 6}, {0, 1, 3, 2}, {2, 3, 7, 6}, {0, 1, 5, 4}, {1, 3, 7, 5}, {0, 2, 6, 4}};
      float[] shade = new float[]{1.0F, 0.86F, 1.08F, 0.5F, 0.7F, 0.7F};

      for (int k = 0; k < 6; k++) {
         int[] q = faces[k];
         float l = light * shade[k];
         stone(c, m, p[q[0]], p[q[1]], p[q[2]], p[q[3]], 1.0F, 1.0F, l);
      }
   }

   private static void leaf(VertexConsumer c, Matrix4f m, MoonDoorDrawer.Frame f, float[][] inner, int sideSign, float angle) {
      float hingeX = sideSign * (inner[0][0] < 0.0F ? -inner[0][0] : inner[0][0]);
      int mid = inner.length / 2;
      float[][] half = new float[mid + 2][];

      for (int i = 0; i <= mid; i++) {
         float[] p = inner[sideSign < 0 ? i : inner.length - 1 - i];
         half[i] = new float[]{p[0], p[1]};
      }

      half[mid] = new float[]{0.0F, half[mid][1]};
      half[mid + 1] = new float[]{0.0F, 0.0F};
      float thick = f.h * 0.012F;
      float cx = 0.0F;
      float cy = 0.0F;

      for (float[] p : half) {
         cx += p[0];
         cy += p[1];
      }

      cx /= half.length;
      cy /= half.length;

      for (int face = -1; face <= 1; face += 2) {
         float light = face > 0 ? 0.95F : 0.75F;
         Vector3f ctr = leafPoint(f, hingeX, sideSign, angle, cx, cy, face * thick);

         for (int i = 0; i < half.length; i++) {
            float[] a = half[i];
            float[] b = half[(i + 1) % half.length];
            Vector3f pa = leafPoint(f, hingeX, sideSign, angle, a[0], a[1], face * thick);
            Vector3f pb = leafPoint(f, hingeX, sideSign, angle, b[0], b[1], face * thick);
            MoonDraw.vertex(c, m, ctr.x, ctr.y, ctr.z, 0.2F * light, 0.1F * light, 0.08F * light, 1.0F);
            MoonDraw.vertex(c, m, pa.x, pa.y, pa.z, 0.13F * light, 0.07F * light, 0.06F * light, 1.0F);
            MoonDraw.vertex(c, m, pb.x, pb.y, pb.z, 0.13F * light, 0.07F * light, 0.06F * light, 1.0F);
            MoonDraw.vertex(c, m, pb.x, pb.y, pb.z, 0.13F * light, 0.07F * light, 0.06F * light, 1.0F);
         }

         float[] bandsY = new float[]{f.h * 0.16F, f.h * 0.42F, f.spring * 0.98F};

         for (float by : bandsY) {
            float bh = f.h * 0.022F;
            Vector3f a0 = leafPoint(f, hingeX, sideSign, angle, hingeX, by - bh, face * thick * 1.6F);
            Vector3f a1 = leafPoint(f, hingeX, sideSign, angle, 0.0F, by - bh, face * thick * 1.6F);
            Vector3f b1 = leafPoint(f, hingeX, sideSign, angle, 0.0F, by + bh, face * thick * 1.6F);
            Vector3f b0 = leafPoint(f, hingeX, sideSign, angle, hingeX, by + bh, face * thick * 1.6F);
            MoonDraw.quad(c, m, a0, a1, b1, b0, 0.11F * light, 0.1F * light, 0.12F * light, 1.0F, 1.0F, 1.0F, 1.0F);
         }
      }
   }

   private static Vector3f leafPoint(MoonDoorDrawer.Frame f, float hingeX, int sideSign, float angle, float x, float y, float z) {
      float dx = x - hingeX;
      float along = dx * Mth.cos(angle) - z * Mth.sin(angle) * -sideSign;
      float out = Math.abs(dx) * Mth.sin(angle) + z * Mth.cos(angle);
      return f.at(hingeX + along, y, out);
   }

   static void shade(VertexConsumer c, Matrix4f m, Vector3f base, Vector3f dir, float size, float t) {
      MoonDoorDrawer.Frame f = frame(base, dir, size, t);
      if (!(f.open < 0.01F)) {
         float[][] inner = outline(f.w - f.band, f.h - f.band * 1.25F, f.spring);
         Vector3f ctr = f.at(0.0F, f.spring * 0.6F, 0.0F);
         float a = 0.96F * Math.min(1.0F, f.open * 3.0F);

         for (int i = 0; i < inner.length; i++) {
            float[] p = inner[i];
            float[] q = inner[(i + 1) % inner.length];
            Vector3f pa = f.at(p[0], p[1], 0.0F);
            Vector3f pb = f.at(q[0], q[1], 0.0F);
            MoonDraw.quad(c, m, ctr, ctr, pa, pb, 0.03F, 0.0F, 0.03F, a, a, a, a);
         }
      }
   }

   static void glow(VertexConsumer c, Matrix4f m, Vector3f base, Vector3f dir, float size, float t, float time, Vector3f left, Vector3f up) {
      glow(c, m, base, dir, size, t, time, left, up, true);
   }

   static Vector3f point(Vector3f base, Vector3f dir, float size, float t, float x, float y, float z) {
      return frame(base, dir, size, t).at(x, y, z);
   }

   static float openness(float t) {
      return smooth(0.08F, 0.26F, t) * (1.0F - smooth(0.82F, 0.95F, t));
   }

   static void glow(VertexConsumer c, Matrix4f m, Vector3f base, Vector3f dir, float size, float t, float time, Vector3f left, Vector3f up, boolean vortex) {
      MoonDoorDrawer.Frame f = frame(base, dir, size, t);
      float wi = f.w - f.band;
      float hi = f.h - f.band * 1.25F;
      float[][] mid = outline(f.w - f.band * 0.5F, f.h - f.band * 0.62F, f.spring);
      int runes = 11;

      for (int k = 0; k < runes; k++) {
         float s = (k + 0.5F) / runes * (mid.length - 1);
         int i = (int)s;
         float u = s - i;
         float x = Mth.lerp(u, mid[i][0], mid[i + 1][0]);
         float y = Mth.lerp(u, mid[i][1], mid[i + 1][1]);
         float pulse = 0.35F + 0.65F * Math.max(0.0F, Mth.sin(time * 0.12F - k * 0.7F));
         float a = 0.8F * pulse * f.rise;
         float rs = f.band * 0.22F;

         for (int face = -1; face <= 1; face += 2) {
            float z = face * (f.depth + 0.01F);
            MoonDraw.quad(c, m, f.at(x, y - rs, z), f.at(x + rs * 0.6F, y, z), f.at(x, y + rs, z), f.at(x - rs * 0.6F, y, z), 0.95F, 0.12F, 0.22F, a, a, a, a);
         }
      }

      if (!(f.open < 0.01F) && vortex) {
         Vector3f core = f.at(0.0F, f.spring * 0.62F, 0.0F);
         float rx = wi * 0.92F;
         float ry = Math.min(hi * 0.5F, f.spring * 0.62F);
         int seg = 26;

         for (int arm = 0; arm < 3; arm++) {
            for (int j = 0; j < seg; j++) {
               float t0 = (float)j / seg;
               float t1 = (float)(j + 1) / seg;
               Vector3f p0 = spiral(f, core, rx, ry, t0, arm, time);
               Vector3f p1 = spiral(f, core, rx, ry, t1, arm, time);
               float w0 = size * 0.06F * Mth.sin((float) Math.PI * t0) + 0.01F;
               float w1 = size * 0.06F * Mth.sin((float) Math.PI * t1) + 0.01F;
               Vector3f d = new Vector3f(p1).sub(p0);
               Vector3f n = new Vector3f(f.fwd).cross(d).normalize();
               if (Float.isFinite(n.x)) {
                  float a0 = f.open * 0.6F * (1.0F - t0 * 0.7F);
                  float a1 = f.open * 0.6F * (1.0F - t1 * 0.7F);
                  float r = Mth.lerp(t0, 1.0F, 0.8F);
                  float g = Mth.lerp(t0, 0.45F, 0.06F);
                  float b = Mth.lerp(t0, 0.5F, 0.2F);
                  MoonDraw.quad(
                     c, m, new Vector3f(p0).sub(new Vector3f(n).mul(w0)), new Vector3f(p1).sub(new Vector3f(n).mul(w1)), p1, p0, r, g, b, 0.0F, 0.0F, a1, a0
                  );
                  MoonDraw.quad(
                     c, m, p0, p1, new Vector3f(p1).add(new Vector3f(n).mul(w1)), new Vector3f(p0).add(new Vector3f(n).mul(w0)), r, g, b, a0, a1, 0.0F, 0.0F
                  );
               }
            }
         }

         MoonDraw.glowDisc(c, m, core, left, up, size * 0.05F, 3.0F, 1.0F, 0.55F, 0.6F, 0.55F * f.open);
         MoonDraw.glowDisc(c, m, core, left, up, size * 0.2F, 1.8F, 0.45F, 0.04F, 0.2F, 0.18F * f.open);

         for (int k = 0; k < 10; k++) {
            float seed = k * 2.399F;
            float tt = 1.0F - (time * 0.018F + seed * 0.37F) % 1.0F;
            Vector3f p = spiral(f, core, rx, ry, tt, k, time + seed * 9.0F);
            MoonDraw.glowDisc(c, m, p, left, up, size * 0.012F, 3.0F, 1.0F, 0.4F, 0.45F, 0.8F * f.open * Mth.sin((float) Math.PI * tt));
         }

         MoonDraw.groundRing(c, m, f.base.x, f.base.y + 0.05F, f.base.z, size * 0.5F, size * 0.22F, 0.85F, 0.08F, 0.18F, 0.22F * f.open, time * 0.05F);
      }
   }

   private static Vector3f spiral(MoonDoorDrawer.Frame f, Vector3f core, float rx, float ry, float tau, int arm, float time) {
      float a = time * 0.06F + arm * (float) (Math.PI * 2) / 3.0F + tau * 4.4F;
      return new Vector3f(core)
         .add(new Vector3f(f.side).mul(Mth.cos(a) * tau * rx))
         .add(0.0F, Mth.sin(a) * tau * ry, 0.0F)
         .add(new Vector3f(f.fwd).mul(0.004F));
   }

   private static float smooth(float e0, float e1, float x) {
      float t = Mth.clamp((x - e0) / (e1 - e0), 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static float hash(int k) {
      int h = k * 668265261;
      h ^= h >>> 15;
      return (h & 65535) / 65535.0F;
   }

   private record Frame(Vector3f base, Vector3f fwd, Vector3f side, float h, float w, float spring, float band, float depth, float rise, float open) {
      Vector3f at(float x, float y, float z) {
         return new Vector3f(this.base)
            .add(new Vector3f(this.side).mul(x))
            .add(0.0F, y + (this.rise - 1.0F) * this.h * 1.2F, 0.0F)
            .add(new Vector3f(this.fwd).mul(z));
      }
   }
}
