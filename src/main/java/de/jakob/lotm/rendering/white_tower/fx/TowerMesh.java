package de.jakob.lotm.rendering.white_tower.fx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class TowerMesh {
   static final float HEIGHT = 58.0F;
   static final float ARCADE_TOP = 9.5F;
   static final float GALLERY = 31.8F;
   static final float LANTERN = 45.9F;
   static final float EAVES = 50.3F;
   private static final int SIDES = 8;
   private static final float HALF_STEP = (float) (Math.PI / 8);
   private final List<TowerMesh.Quad> quads = new ArrayList<>();

   private TowerMesh() {
   }

   static List<TowerMesh.Quad> build() {
      TowerMesh mesh = new TowerMesh();
      mesh.foot();
      mesh.shaft();
      mesh.lantern();
      mesh.spire();
      mesh.quads.sort(Comparator.comparing(TowerMesh.Quad::material));
      return List.copyOf(mesh.quads);
   }

   static float radius(float y) {
      if (y < 10.8F) {
         return 7.5F;
      } else if (y < 30.0F) {
         return Mth.lerp((y - 10.8F) / 19.2F, 6.2F, 5.2F);
      } else if (y < 33.0F) {
         return 7.2F;
      } else if (y < 45.9F) {
         return 4.4F;
      } else {
         return y < 51.3F ? 5.3F : Mth.lerp(Mth.clamp((y - 50.3F - 1.0F) / 6.700001F, 0.0F, 1.0F), 4.3F, 0.2F);
      }
   }

   static Vector3f corner(int i, float r, float y) {
      float a = (float) (Math.PI * 2) * i / 8.0F + (float) (Math.PI / 8);
      return new Vector3f(Mth.cos(a) * r, y, Mth.sin(a) * r);
   }

   private void foot() {
      this.revolve(TowerMesh.Material.TRIM, 9.2F, -3.0F, 9.2F, 0.25F);
      this.revolve(TowerMesh.Material.TRIM, 9.2F, 0.25F, 8.3F, 0.25F, 8.3F, 0.5F, 7.6F, 0.5F);
      this.revolve(TowerMesh.Material.TRIM, 5.6F, 0.5F, 5.6F, -1.0F);
      this.revolve(TowerMesh.Material.WALL, 7.6F, 0.5F, 5.6F, 0.5F);
      this.arcade(6.6F, 0.5F, 5.4F, 8.9F, 9.5F, 0.62F, 0.5F);
      this.revolve(TowerMesh.Material.TRIM, 7.05F, 9.5F, 7.6F, 9.9F);
      this.revolve(TowerMesh.Material.GOLD, 7.6F, 9.9F, 7.6F, 10.3F);
      this.revolve(TowerMesh.Material.TRIM, 7.6F, 10.3F, 6.3F, 10.8F);
      this.ceiling(6.3F, 9.4F);

      for (int i = 0; i < 8; i++) {
         this.pinnacle(corner(i, 7.1F, 10.4F), 0.38F, 2.2F, 1.7F);
      }
   }

   private void shaft() {
      this.revolve(TowerMesh.Material.WALL, 6.2F, 10.8F, 5.75F, 19.6F);
      this.revolve(TowerMesh.Material.TRIM, 5.75F, 19.6F, 6.05F, 19.8F);
      this.revolve(TowerMesh.Material.RUNE, 6.05F, 19.8F, 6.05F, 21.3F);
      this.revolve(TowerMesh.Material.TRIM, 6.05F, 21.3F, 5.65F, 21.6F);
      this.revolve(TowerMesh.Material.WALL, 5.65F, 21.6F, 5.2F, 29.6F);
      this.ribs(6.2F, 10.8F, 5.75F, 19.6F, 0.34F);
      this.ribs(5.65F, 21.6F, 5.2F, 29.6F, 0.34F);
      this.windows(6.2F, 10.8F, 5.75F, 19.6F, 12.4F, 2.4F, 6.0F);
      this.windows(5.65F, 21.6F, 5.2F, 29.6F, 22.7F, 2.2F, 5.5F);
      this.revolve(TowerMesh.Material.TRIM, 5.2F, 29.6F, 6.1F, 30.3F, 6.1F, 30.6F, 7.1F, 31.3F);
      this.revolve(TowerMesh.Material.GOLD, 7.1F, 31.3F, 7.1F, 31.8F);
      this.revolve(TowerMesh.Material.WALL, 7.1F, 31.8F, 4.4F, 31.8F);

      for (int i = 0; i < 8; i++) {
         Vector3f a = corner(i, 6.8F, 0.0F);
         Vector3f b = corner(i + 1, 6.8F, 0.0F);

         for (int k = 1; k < 7; k++) {
            Vector3f p = new Vector3f(a).lerp(b, k / 7.0F);
            this.beam(TowerMesh.Material.TRIM, new Vector3f(p.x, 31.8F, p.z), new Vector3f(p.x, 32.8F, p.z), 0.11F, 0.11F, 2.0F);
         }

         this.beam(TowerMesh.Material.TRIM, new Vector3f(a.x, 32.899998F, a.z), new Vector3f(b.x, 32.899998F, b.z), 0.2F, 0.13F, 2.0F);
         this.pinnacle(corner(i, 6.8F, 31.8F), 0.34F, 1.9F, 1.8F);
      }

      this.revolve(TowerMesh.Material.WALL, 4.4F, 31.8F, 4.05F, 43.4F);
      this.ribs(4.4F, 31.8F, 4.05F, 43.4F, 0.28F);
      this.windows(4.4F, 31.8F, 4.05F, 43.4F, 33.6F, 2.0F, 8.0F);
      this.revolve(TowerMesh.Material.TRIM, 4.05F, 43.4F, 4.35F, 43.6F);
      this.revolve(TowerMesh.Material.RUNE, 4.35F, 43.6F, 4.35F, 45.1F);
      this.revolve(TowerMesh.Material.TRIM, 4.35F, 45.1F, 4.95F, 45.5F);
      this.revolve(TowerMesh.Material.GOLD, 4.95F, 45.5F, 4.95F, 45.9F);
      this.revolve(TowerMesh.Material.VAULT, 4.95F, 45.9F, 0.02F, 45.9F);
   }

   private void lantern() {
      this.arcade(4.15F, 45.9F, 48.2F, 49.8F, 50.3F, 0.36F, 0.3F);
      this.ceiling(4.0F, 50.25F);
   }

   private void spire() {
      this.revolve(TowerMesh.Material.TRIM, 4.4F, 50.3F, 5.4F, 50.399998F);
      this.revolve(TowerMesh.Material.GOLD, 5.4F, 50.399998F, 5.4F, 50.75F);
      this.revolve(TowerMesh.Material.SLATE, 5.4F, 50.75F, 3.5F, 51.9F, 2.35F, 53.8F, 0.14F, 58.0F);

      for (int i = 0; i < 8; i++) {
         this.beam(TowerMesh.Material.GOLD, corner(i, 5.4F, 50.75F), corner(i, 3.5F, 51.9F), 0.09F, 0.09F, 1.0F);
         this.beam(TowerMesh.Material.GOLD, corner(i, 3.5F, 51.9F), corner(i, 2.35F, 53.8F), 0.08F, 0.08F, 1.0F);
         this.beam(TowerMesh.Material.GOLD, corner(i, 2.35F, 53.8F), corner(i, 0.14F, 58.0F), 0.06F, 0.06F, 1.0F);
      }

      this.beam(TowerMesh.Material.GOLD, new Vector3f(0.0F, 57.7F, 0.0F), new Vector3f(0.0F, 59.4F, 0.0F), 0.1F, 0.1F, 2.0F);
   }

   private void revolve(TowerMesh.Material material, float... profile) {
      float along = 0.0F;

      for (int k = 0; k + 3 < profile.length; k += 2) {
         float r0 = profile[k];
         float y0 = profile[k + 1];
         float r1 = profile[k + 2];
         float y1 = profile[k + 3];
         float dr = r1 - r0;
         float dy = y1 - y0;
         float length = Mth.sqrt(dr * dr + dy * dy);
         boolean upright = Math.abs(dy) > Math.abs(dr) && material != TowerMesh.Material.RUNE;
         int rows = Math.max(1, Math.round(length / 2.0F));

         for (int row = 0; row < rows; row++) {
            float s0 = (float)row / rows;
            float s1 = (row + 1.0F) / rows;
            float ra = r0 + dr * s0;
            float rb = r0 + dr * s1;
            float ya = y0 + dy * s0;
            float yb = y0 + dy * s1;
            float va = material == TowerMesh.Material.RUNE ? s0 * 1.5F : (upright ? ya : along + length * s0);
            float vb = material == TowerMesh.Material.RUNE ? s1 * 1.5F : (upright ? yb : along + length * s1);

            for (int i = 0; i < 8; i++) {
               float wa = ra * 2.0F * Mth.sin((float) (Math.PI / 8));
               float wb = rb * 2.0F * Mth.sin((float) (Math.PI / 8));
               int cols = Math.max(1, Math.round(Math.max(wa, wb) / 2.0F));
               float mid = (float) (Math.PI * 2) * (i + 1) / 8.0F;
               Vector3f out = new Vector3f(Mth.cos(mid) * dy, -dr, Mth.sin(mid) * dy);
               Vector3f a0 = corner(i, ra, ya);
               Vector3f a1 = corner(i + 1, ra, ya);
               Vector3f b0 = corner(i, rb, yb);
               Vector3f b1 = corner(i + 1, rb, yb);

               for (int c = 0; c < cols; c++) {
                  float t0 = (float)c / cols;
                  float t1 = (c + 1.0F) / cols;
                  Vector3f p = new Vector3f(a0).lerp(a1, t0);
                  Vector3f q = new Vector3f(a0).lerp(a1, t1);
                  Vector3f s = new Vector3f(b0).lerp(b1, t1);
                  Vector3f u = new Vector3f(b0).lerp(b1, t0);
                  if (material == TowerMesh.Material.VAULT) {
                     this.planar(p, q, s, u, out, profile[0]);
                  } else {
                     this.quad(material, out, p, (t0 - 0.5F) * wa, va, q, (t1 - 0.5F) * wa, va, s, (t1 - 0.5F) * wb, vb, u, (t0 - 0.5F) * wb, vb);
                  }
               }
            }
         }

         along += length;
      }
   }

   private void ceiling(float r, float y) {
      for (int i = 0; i < 8; i++) {
         Vector3f a = corner(i, r, y);
         Vector3f b = corner(i + 1, r, y);
         Vector3f a1 = corner(i, r * 0.5F, y);
         Vector3f b1 = corner(i + 1, r * 0.5F, y);
         Vector3f o = new Vector3f(0.0F, y, 0.0F);
         this.planar(a, b, b1, a1, new Vector3f(0.0F, -1.0F, 0.0F), r);
         this.planar(a1, b1, o, o, new Vector3f(0.0F, -1.0F, 0.0F), r);
      }
   }

   private void planar(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f out, float r) {
      float cos = Mth.cos((float) (Math.PI / 8)) / (2.0F * r);
      float sin = Mth.sin((float) (Math.PI / 8)) / (2.0F * r);
      this.quad(
         TowerMesh.Material.VAULT,
         out,
         a,
         0.5F + a.x * cos + a.z * sin,
         0.5F + a.z * cos - a.x * sin,
         b,
         0.5F + b.x * cos + b.z * sin,
         0.5F + b.z * cos - b.x * sin,
         c,
         0.5F + c.x * cos + c.z * sin,
         0.5F + c.z * cos - c.x * sin,
         d,
         0.5F + d.x * cos + d.z * sin,
         0.5F + d.z * cos - d.x * sin
      );
   }

   private void arcade(float r, float y0, float spring, float apex, float top, float pillar, float depth) {
      for (int i = 0; i < 8; i++) {
         this.beam(TowerMesh.Material.TRIM, corner(i, r, y0), corner(i, r, y0 + 0.7F), pillar * 1.35F, pillar * 1.35F, 2.0F);
         this.beam(TowerMesh.Material.WALL, corner(i, r, y0 + 0.7F), corner(i, r, spring - 0.45F), pillar, pillar, 2.0F);
         this.beam(TowerMesh.Material.GOLD, corner(i, r, spring - 0.6F), corner(i, r, spring - 0.45F), pillar * 1.15F, pillar * 1.15F, 2.0F);
         this.beam(TowerMesh.Material.TRIM, corner(i, r, spring - 0.45F), corner(i, r, spring), pillar * 1.4F, pillar * 1.4F, 2.0F);
         Vector3f a = corner(i, r, 0.0F);
         Vector3f b = corner(i + 1, r, 0.0F);
         Vector3f mid = new Vector3f(a).add(b).mul(0.5F);
         Vector3f along = new Vector3f(b).sub(a);
         float half = along.length() / 2.0F;
         along.normalize();
         Vector3f out = new Vector3f(mid).normalize();
         Vector3f in = new Vector3f(out).negate();
         float open = half - pillar * 0.8F;
         int steps = 7;

         for (int side = -1; side <= 1; side += 2) {
            for (int k = -1; k < steps; k++) {
               float t0 = (float)Math.max(0, k) / steps;
               float t1 = (k + 1.0F) / steps;
               float x0 = side * (k < 0 ? half : open * (1.0F - t0));
               float x1 = side * open * (1.0F - t1);
               float h0 = spring + (apex - spring) * arch(t0);
               float h1 = spring + (apex - spring) * arch(t1);

               for (int face = -1; face <= 1; face += 2) {
                  Vector3f shift = new Vector3f(out).mul(face * depth);
                  this.quad(
                     TowerMesh.Material.WALL,
                     face > 0 ? out : in,
                     at(mid, along, x0, h0, shift),
                     x0,
                     h0,
                     at(mid, along, x1, h1, shift),
                     x1,
                     h1,
                     at(mid, along, x1, top, shift),
                     x1,
                     top,
                     at(mid, along, x0, top, shift),
                     x0,
                     top
                  );
               }

               if (k >= 0) {
                  Vector3f front = new Vector3f(out).mul(depth);
                  Vector3f back = new Vector3f(out).mul(-depth);
                  Vector3f under = new Vector3f(along).mul(-side * (h1 - h0)).add(0.0F, -Math.abs(x1 - x0), 0.0F);
                  this.quad(
                     TowerMesh.Material.GOLD,
                     under,
                     at(mid, along, x0, h0, back),
                     0.0F,
                     t0 * 3.0F,
                     at(mid, along, x1, h1, back),
                     0.0F,
                     t1 * 3.0F,
                     at(mid, along, x1, h1, front),
                     2.0F * depth,
                     t1 * 3.0F,
                     at(mid, along, x0, h0, front),
                     2.0F * depth,
                     t0 * 3.0F
                  );
               }
            }
         }
      }
   }

   private static float arch(float t) {
      return Mth.sqrt(Math.max(0.0F, 1.0F - (1.0F - t) * (1.0F - t))) * 0.82F + 0.18F * t;
   }

   private static Vector3f at(Vector3f mid, Vector3f along, float x, float y, Vector3f shift) {
      return new Vector3f(mid.x + along.x * x + shift.x, y, mid.z + along.z * x + shift.z);
   }

   private void ribs(float r0, float y0, float r1, float y1, float half) {
      for (int i = 0; i < 8; i++) {
         this.beam(TowerMesh.Material.TRIM, corner(i, r0, y0), corner(i, r1, y1), half, half * 1.25F, 2.0F);
      }
   }

   private void windows(float r0, float y0, float r1, float y1, float bottom, float width, float height) {
      float cos = Mth.cos((float) (Math.PI / 8));

      for (int i = 0; i < 8; i++) {
         float mid = (float) (Math.PI * 2) * (i + 1) / 8.0F;
         float c = Mth.cos(mid);
         float s = Mth.sin(mid);
         Vector3f out = new Vector3f(c, 0.0F, s);

         for (int layer = 0; layer < 2; layer++) {
            float lift = layer == 0 ? 0.05F : 0.08F;
            float ra = Mth.lerp((bottom - y0) / (y1 - y0), r0, r1) * cos + lift;
            float rb = Mth.lerp((bottom + height - y0) / (y1 - y0), r0, r1) * cos + lift;
            float w = width / 2.0F;
            this.quad(
               layer == 0 ? TowerMesh.Material.WINDOW : TowerMesh.Material.GLASS,
               out,
               new Vector3f(c * ra + s * w, bottom, s * ra - c * w),
               0.0F,
               0.0F,
               new Vector3f(c * ra - s * w, bottom, s * ra + c * w),
               1.0F,
               0.0F,
               new Vector3f(c * rb - s * w, bottom + height, s * rb + c * w),
               1.0F,
               1.0F,
               new Vector3f(c * rb + s * w, bottom + height, s * rb - c * w),
               0.0F,
               1.0F
            );
         }
      }
   }

   private void pinnacle(Vector3f foot, float half, float height, float tip) {
      Vector3f top = new Vector3f(foot).add(0.0F, height, 0.0F);
      this.beam(TowerMesh.Material.WALL, foot, top, half, half, 2.0F);
      this.beam(TowerMesh.Material.TRIM, top, new Vector3f(top).add(0.0F, 0.22F, 0.0F), half * 1.3F, half * 1.3F, 2.0F);
      Vector3f[] axes = axes(foot, top);
      Vector3f base = new Vector3f(top).add(0.0F, 0.22F, 0.0F);
      Vector3f peak = new Vector3f(base).add(0.0F, tip, 0.0F);

      for (int f = 0; f < 4; f++) {
         Vector3f n = axis(axes, f);
         Vector3f w = axis(axes, f + 1);
         Vector3f a = new Vector3f(base).add(new Vector3f(n).mul(half * 1.1F)).add(new Vector3f(w).mul(-half * 1.1F));
         Vector3f b = new Vector3f(base).add(new Vector3f(n).mul(half * 1.1F)).add(new Vector3f(w).mul(half * 1.1F));
         this.quad(TowerMesh.Material.SLATE, new Vector3f(n).add(0.0F, 0.3F, 0.0F), a, 0.0F, 0.0F, b, half * 2.0F, 0.0F, peak, half, tip, peak, half, tip);
      }

      this.beam(TowerMesh.Material.GOLD, new Vector3f(peak).add(0.0F, -0.2F, 0.0F), new Vector3f(peak).add(0.0F, 0.35F, 0.0F), 0.07F, 0.07F, 2.0F);
   }

   private static Vector3f[] axes(Vector3f a, Vector3f b) {
      Vector3f dir = new Vector3f(b).sub(a).normalize();
      Vector3f out = new Vector3f(a.x + b.x, 0.0F, a.z + b.z);
      if (out.lengthSquared() < 1.0E-4F) {
         out.set(1.0F, 0.0F, 0.0F);
      }

      Vector3f across = new Vector3f(dir).cross(out).normalize();
      return new Vector3f[]{across, new Vector3f(across).cross(dir).normalize()};
   }

   private static Vector3f axis(Vector3f[] axes, int f) {
      Vector3f v = new Vector3f(axes[f & 1]);
      return (f & 2) == 0 ? v : v.negate();
   }

   private void beam(TowerMesh.Material material, Vector3f a, Vector3f b, float halfAcross, float halfOut, float piece) {
      Vector3f[] axes = axes(a, b);
      float[] half = new float[]{halfAcross, halfOut};
      float length = a.distance(b);
      int pieces = Math.max(1, Math.round(length / piece));

      for (int f = 0; f < 4; f++) {
         Vector3f n = axis(axes, f);
         Vector3f w = axis(axes, f + 1);
         Vector3f off = new Vector3f(n).mul(half[f & 1]);
         Vector3f side = new Vector3f(w).mul(half[f + 1 & 1]);
         float width = half[f + 1 & 1];

         for (int k = 0; k < pieces; k++) {
            Vector3f p = new Vector3f(a).lerp(b, (float)k / pieces).add(off);
            Vector3f q = new Vector3f(a).lerp(b, (k + 1.0F) / pieces).add(off);
            float v0 = length * k / pieces;
            float v1 = length * (k + 1) / pieces;
            this.quad(
               material,
               n,
               new Vector3f(p).sub(side),
               -width,
               v0,
               new Vector3f(p).add(side),
               width,
               v0,
               new Vector3f(q).add(side),
               width,
               v1,
               new Vector3f(q).sub(side),
               -width,
               v1
            );
         }
      }

      for (int end = 0; end < 2; end++) {
         Vector3f p = end == 0 ? a : b;
         Vector3f n = new Vector3f(b).sub(a).mul(end == 0 ? -1.0F : 1.0F);
         Vector3f u = new Vector3f(axes[0]).mul(halfAcross);
         Vector3f v = new Vector3f(axes[1]).mul(halfOut);
         this.quad(
            material,
            n,
            new Vector3f(p).sub(u).sub(v),
            0.0F,
            0.0F,
            new Vector3f(p).add(u).sub(v),
            2.0F * halfAcross,
            0.0F,
            new Vector3f(p).add(u).add(v),
            2.0F * halfAcross,
            2.0F * halfOut,
            new Vector3f(p).sub(u).add(v),
            0.0F,
            2.0F * halfOut
         );
      }
   }

   private void quad(
      TowerMesh.Material mat,
      Vector3f out,
      Vector3f a,
      float ua,
      float va,
      Vector3f b,
      float ub,
      float vb,
      Vector3f c,
      float uc,
      float vc,
      Vector3f d,
      float ud,
      float vd
   ) {
      Vector3f n = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
      if (!(n.lengthSquared() < 1.0E-9F)) {
         n.normalize();
         boolean flip = n.dot(out) < 0.0F;
         if (flip) {
            n.negate();
         }

         Vector3f[] p = flip ? new Vector3f[]{d, c, b, a} : new Vector3f[]{a, b, c, d};
         float[] u = flip ? new float[]{ud, uc, ub, ua} : new float[]{ua, ub, uc, ud};
         float[] v = flip ? new float[]{vd, vc, vb, va} : new float[]{va, vb, vc, vd};
         float[] data = new float[20];
         Vector3f mid = new Vector3f();

         for (int i = 0; i < 4; i++) {
            mid.add(p[i]);
            data[i * 5] = p[i].x;
            data[i * 5 + 1] = p[i].y;
            data[i * 5 + 2] = p[i].z;
            data[i * 5 + 3] = u[i] / mat.width;
            data[i * 5 + 4] = (mat != TowerMesh.Material.WINDOW && mat != TowerMesh.Material.GLASS ? 0 : 1) - v[i] / mat.height;
         }

         mid.mul(0.25F);
         this.quads.add(new TowerMesh.Quad(mat, data, n.x, n.y, n.z, mid.x, mid.y, mid.z, ScholarFx.hash(this.quads.size() * 0.37F + 3.0F)));
      }
   }

   static enum Material {
      WALL("wall", 4.0F, 4.0F, 0),
      TRIM("trim", 4.0F, 1.0F, 0),
      GOLD("gold", 1.0F, 1.0F, 11),
      SLATE("slate", 2.0F, 2.0F, 0),
      RUNE("rune", 6.0F, 1.5F, 15),
      WINDOW("window", 1.0F, 1.0F, 0),
      VAULT("vault", 1.0F, 1.0F, 9),
      GLASS("glass", 1.0F, 1.0F, 15);

      final String texture;
      final float width;
      final float height;
      final int leastLight;

      private Material(String texture, float width, float height, int leastLight) {
         this.texture = texture;
         this.width = width;
         this.height = height;
         this.leastLight = leastLight;
      }
   }

   record Quad(TowerMesh.Material material, float[] d, float nx, float ny, float nz, float cx, float cy, float cz, float rnd) {
   }
}
