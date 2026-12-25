package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class MoonWingDrawer {
   static final float OPEN_TICKS = 26.0F;
   static final float CLOSE_TICKS = 16.0F;
   private static final int FINGERS = 5;
   private static final int DOWN = 16;
   private static final int ACROSS = 6;
   private static final int TUBE = 6;
   private static final float OVERLAP = 0.035F;
   private static final float[] BONE = new float[]{0.2F, 0.115F, 0.135F};
   private static final float[] CLAW = new float[]{0.62F, 0.55F, 0.5F};
   private final Matrix4f m;
   private final Vector3f center;
   private final Vector3f shoulder;
   private final Vector3f cam;
   private final float radius;
   private final float time;
   private final float open;
   private final float light;
   private final float sin;
   private final float cos;
   private final int side;

   MoonWingDrawer(Matrix4f m, Vector3f center, Vector3f shoulder, float radius, float yaw, float time, float open, float light, int side) {
      this.m = m;
      this.center = center;
      this.shoulder = shoulder;
      this.cam = new Vector3f();
      this.radius = radius;
      this.time = time;
      this.open = open;
      this.light = light;
      this.side = side;
      this.sin = Mth.sin(yaw);
      this.cos = Mth.cos(yaw);
   }

   private Vector3f place(Vector3f p) {
      float grown = Mth.clamp(this.open / 0.6F, 0.0F, 1.0F);
      grown = 1.0F - (1.0F - grown) * (1.0F - grown);
      float x = p.x * this.side * this.radius;
      float y = p.y * this.radius;
      float z = p.z * this.radius;
      Vector3f w = new Vector3f(x * this.cos - z * this.sin, y, x * this.sin + z * this.cos).add(this.center);
      return grown >= 1.0F ? w : new Vector3f(this.shoulder).lerp(w, grown);
   }

   private float sweep() {
      float s = Mth.clamp((this.open - 0.22F) / 0.78F, 0.0F, 1.0F);
      return s * s * (3.0F - 2.0F * s);
   }

   private static Vector3f wrist() {
      return new Vector3f(0.23F, 0.89F, -0.42F).normalize();
   }

   private Vector3f ball(float f, float t) {
      float k = f / 4.0F;
      float gap = Mth.sin((float) Math.PI * (f - Mth.floor(f)));
      float azimuth = Mth.lerp(this.sweep(), (float) Math.PI * (0.8F + 0.2F * k), (float) Math.PI * k);
      float down = 1.7007964F - 0.3F * gap;
      Vector3f from = wrist();
      Vector3f to = new Vector3f(Mth.sin(down) * Mth.sin(azimuth), Mth.cos(down), Mth.sin(down) * Mth.cos(azimuth));
      float angle = (float)Math.acos(Mth.clamp(from.dot(to), -1.0F, 1.0F));
      float s = Mth.sin(angle);
      Vector3f p = s < 0.001F
         ? new Vector3f(from).lerp(to, t)
         : new Vector3f(from).mul(Mth.sin((1.0F - t) * angle) / s).add(new Vector3f(to).mul(Mth.sin(t * angle) / s));
      float edge = Math.max(0.0F, 1.0F - Math.min(f, 4.0F - f)) * this.sweep();
      float seam = Mth.lerp(Mth.clamp(t / 0.24F, 0.0F, 1.0F), p.x, -0.035F);
      p.x = Mth.lerp(edge * edge, p.x, seam);
      p.normalize();
      float in = Mth.sin((float) Math.PI * Math.min(1.0F, t * 1.05F));
      float sag = 0.075F * gap * in;
      float breath = 0.014F * gap * in * Mth.sin(this.time * 0.055F + f * 2.1F + t * 3.0F + this.side);
      float knuckle = 0.022F * (bump(t, 0.36F) + bump(t, 0.7F));
      float beat = (1.0F - this.open) * 0.16F * Mth.sin(this.time * 0.55F) * t;
      return p.mul(1.0F - sag + breath + knuckle * (1.0F - gap) + beat + this.side * 0.004F);
   }

   private static float bump(float t, float at) {
      return Math.max(0.0F, 1.0F - Math.abs(t - at) / 0.2F);
   }

   private Vector3f skin(float f, float t) {
      return this.place(this.ball(f, t));
   }

   private Vector3f arm(float t) {
      Vector3f a = this.shoulder;
      Vector3f d = this.place(wrist());
      Vector3f elbow = new Vector3f(a).lerp(d, 0.42F);
      float out = d.distance(a) * 0.3F;
      float back = d.distance(a) * 0.16F;
      elbow.add(this.side * out * this.cos + back * this.sin, -0.06F * out, this.side * out * this.sin - back * this.cos);
      float at = 0.46F;
      float soft = 0.1F;
      if (t < at - soft) {
         return new Vector3f(a).lerp(elbow, t / at);
      } else if (t > at + soft) {
         return new Vector3f(elbow).lerp(d, (t - at) / (1.0F - at));
      } else {
         Vector3f p = new Vector3f(a).lerp(elbow, (at - soft) / at);
         Vector3f q = new Vector3f(elbow).lerp(d, soft / (1.0F - at));
         float k = (t - at + soft) / (2.0F * soft);
         return new Vector3f(p).lerp(elbow, k).lerp(new Vector3f(elbow).lerp(q, k), k);
      }
   }

   private static float armWidth(float t) {
      return t < 0.46F ? Mth.lerp(t / 0.46F, 0.07F, 0.3F) : Mth.lerp((t - 0.46F) / 0.54F, 0.3F, 0.34F);
   }

   void membrane(VertexConsumer c, float fade) {
      for (int span = 0; span < 4; span++) {
         for (int a = 0; a < 6; a++) {
            for (int d = 0; d < 16; d++) {
               float u0 = a / 6.0F;
               float u1 = (a + 1.0F) / 6.0F;
               float t0 = d / 16.0F;
               float t1 = (d + 1.0F) / 16.0F;
               float f0 = span + u0 * 0.9999F;
               float f1 = span + u1 * 0.9999F;
               this.skinQuad(c, this.skin(f0, t0), this.skin(f1, t0), this.skin(f1, t1), this.skin(f0, t1), u0, u1, t0, t1, fade);
            }
         }
      }

      int rows = 6;

      for (int d = 0; d < rows; d++) {
         float t0 = 0.24F * d / rows;
         float t1 = 0.24F * (d + 1) / rows;
         Vector3f a0 = this.ball(0.0F, t0);
         Vector3f b0 = this.ball(4.0F, t0);
         Vector3f a1 = this.ball(0.0F, t1);
         Vector3f b1 = this.ball(4.0F, t1);

         for (int a = 0; a < 6; a++) {
            float u0 = a / 6.0F;
            float u1 = (a + 1.0F) / 6.0F;
            this.skinQuad(c, this.over(a0, b0, u0), this.over(a0, b0, u1), this.over(a1, b1, u1), this.over(a1, b1, u0), u0, u1, t0, t1, fade);
         }
      }

      for (int a = 0; a < 6; a++) {
         for (int d = 0; d < 16; d++) {
            float u0 = a / 6.0F;
            float u1 = (a + 1.0F) / 6.0F;
            float t00 = curtain(u0) * d / 16.0F;
            float t01 = curtain(u0) * (d + 1) / 16.0F;
            float t10 = curtain(u1) * d / 16.0F;
            float t11 = curtain(u1) * (d + 1) / 16.0F;
            this.skinQuad(c, this.flank(u0, t00), this.flank(u1, t10), this.flank(u1, t11), this.flank(u0, t01), u0, u1, d / 16.0F, (d + 1.0F) / 16.0F, fade);
         }
      }
   }

   private Vector3f over(Vector3f a, Vector3f b, float u) {
      float length = Mth.lerp(u, a.length(), b.length());
      return this.place(new Vector3f(a).lerp(b, u).normalize(length));
   }

   private static float curtain(float u) {
      return 1.0F - 0.3F * Mth.sin((float) Math.PI * u);
   }

   private Vector3f flank(float u, float t) {
      Vector3f p = this.skin(4.0F, t).lerp(this.arm(1.0F - t), u);
      float sway = Mth.sin((float) Math.PI * u) * Mth.sin((float) Math.PI * t) * (0.7F + 0.12F * Mth.sin(this.time * 0.06F + this.side)) * this.radius / 14.0F;
      return p.add(this.side * sway * this.cos, 0.0F, this.side * sway * this.sin);
   }

   private void skinQuad(VertexConsumer c, Vector3f p00, Vector3f p10, Vector3f p11, Vector3f p01, float u0, float u1, float v0, float v1, float fade) {
      Vector3f n = new Vector3f(p11).sub(p00).cross(new Vector3f(p01).sub(p10));
      if (!(n.lengthSquared() < 1.0E-9F)) {
         n.normalize();
         Vector3f mid = new Vector3f(p00).add(p11).mul(0.5F);
         Vector3f view = new Vector3f(this.cam).sub(mid).normalize();
         float shade = this.light * (0.72F + 0.42F * Math.abs(n.x * 0.35F + n.y * 0.8F + n.z * 0.48F));
         float grazing = 1.0F - Math.abs(n.dot(view));
         float a = fade * Math.min(1.0F, 0.93F + 0.07F * grazing);
         this.skinVertex(c, p00, u0, v0, shade, a);
         this.skinVertex(c, p10, u1, v0, shade, a);
         this.skinVertex(c, p11, u1, v1, shade, a);
         this.skinVertex(c, p01, u0, v1, shade, a);
      }
   }

   private void skinVertex(VertexConsumer c, Vector3f p, float u, float v, float shade, float a) {
      c.addVertex(this.m, p.x, p.y, p.z).setUv(u, v).setColor(Math.min(1.0F, shade), Math.min(1.0F, shade), Math.min(1.0F, shade), a);
   }

   void bones(VertexConsumer c) {
      int n = 18;
      Vector3f[] p = new Vector3f[n + 1];
      float[] w = new float[n + 1];
      float scale = this.radius / 14.0F * (0.35F + 0.65F * this.open);

      for (int i = 0; i <= n; i++) {
         float t = (float)i / n;
         p[i] = this.arm(t);
         w[i] = armWidth(t) * (t < 0.3F ? Mth.lerp(t / 0.3F, 1.0F, scale) : scale);
      }

      this.tube(c, p, w, BONE);

      for (int f = 0; f < 5; f++) {
         for (int i = 0; i <= n; i++) {
            float t = (float)i / n;
            p[i] = this.skin(f, t);
            w[i] = scale * (Mth.lerp(t, 0.27F, 0.07F) + 0.07F * (bump(t, 0.36F) + bump(t, 0.7F)) * (1.0F - t * 0.5F));
         }

         this.tube(c, p, w, BONE);
      }

      Vector3f base = wrist();
      this.hook(c, base, new Vector3f(0.5F, 0.75F, 0.1F), new Vector3f(0.1F, -0.25F, 0.9F), 0.17F, 0.3F * scale);
      this.hook(c, base, new Vector3f(-0.15F, 0.9F, -0.3F), new Vector3f(0.0F, -0.1F, 0.8F), 0.1F, 0.2F * scale);
   }

   private void hook(VertexConsumer c, Vector3f base, Vector3f out, Vector3f bend, float length, float width) {
      int n = 8;
      Vector3f[] p = new Vector3f[n + 1];
      float[] w = new float[n + 1];

      for (int i = 0; i <= n; i++) {
         float t = (float)i / n;
         p[i] = this.place(new Vector3f(base).add(new Vector3f(out).mul(length * t)).add(new Vector3f(bend).mul(length * t * t * 0.8F)));
         w[i] = width * (1.0F - t) * (1.0F - 0.3F * t) + 0.01F;
      }

      this.tube(c, p, w, CLAW);
   }

   private void tube(VertexConsumer c, Vector3f[] p, float[] w, float[] rgb) {
      Vector3f u = null;
      Vector3f[] last = null;
      Vector3f[] lastN = null;

      for (int i = 0; i < p.length; i++) {
         Vector3f dir = new Vector3f(p[Math.min(p.length - 1, i + 1)]).sub(p[Math.max(0, i - 1)]);
         if (dir.lengthSquared() < 1.0E-9F) {
            return;
         }

         dir.normalize();
         if (u == null) {
            u = new Vector3f(dir).cross(Math.abs(dir.y) > 0.9F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F));
         }

         u.sub(new Vector3f(dir).mul(u.dot(dir))).normalize();
         Vector3f v = new Vector3f(dir).cross(u);
         Vector3f[] ring = new Vector3f[6];
         Vector3f[] normals = new Vector3f[6];

         for (int k = 0; k < 6; k++) {
            float a = (float) (Math.PI * 2) * k / 6.0F;
            normals[k] = new Vector3f(u).mul(Mth.cos(a)).add(new Vector3f(v).mul(Mth.sin(a)));
            ring[k] = new Vector3f(normals[k]).mul(w[i]).add(p[i]);
         }

         if (last != null) {
            for (int k = 0; k < 6; k++) {
               int l = (k + 1) % 6;
               this.boneVertex(c, last[k], lastN[k], rgb);
               this.boneVertex(c, last[l], lastN[l], rgb);
               this.boneVertex(c, ring[l], normals[l], rgb);
               this.boneVertex(c, ring[k], normals[k], rgb);
            }
         }

         last = ring;
         lastN = normals;
      }
   }

   private void boneVertex(VertexConsumer c, Vector3f p, Vector3f n, float[] rgb) {
      float shade = this.light * (0.62F + 0.55F * Math.max(0.0F, n.x * 0.35F + n.y * 0.8F + n.z * 0.48F));
      MoonDraw.vertex(c, this.m, p.x, p.y, p.z, Math.min(1.0F, rgb[0] * shade), Math.min(1.0F, rgb[1] * shade), Math.min(1.0F, rgb[2] * shade), 1.0F);
   }

   void glow(VertexConsumer c, float fade) {
      int n = 20;

      for (int f = 0; f < 5; f++) {
         for (int i = 0; i < n; i++) {
            float t0 = (float)i / n;
            float t1 = (i + 1.0F) / n;
            float pulse = Math.max(0.0F, Mth.sin(t0 * 9.0F - this.time * 0.12F + f * 1.3F));
            float a = fade * this.open * 0.42F * pulse * pulse * (1.0F - t0 * 0.6F);
            if (!(a < 0.01F)) {
               Vector3f p = this.skin(f, t0);
               Vector3f q = this.skin(f, t1);
               p.lerp(this.cam, 0.35F / Math.max(1.0F, p.length()));
               q.lerp(this.cam, 0.35F / Math.max(1.0F, q.length()));
               Vector3f across = new Vector3f(q).sub(p).cross(new Vector3f(this.cam).sub(p));
               if (!(across.lengthSquared() < 1.0E-8F)) {
                  across.normalize(0.13F * this.radius / 14.0F);
                  MoonDraw.vertex(c, this.m, p.x - across.x, p.y - across.y, p.z - across.z, 0.9F, 0.05F, 0.12F, 0.0F);
                  MoonDraw.vertex(c, this.m, q.x - across.x, q.y - across.y, q.z - across.z, 0.9F, 0.05F, 0.12F, 0.0F);
                  MoonDraw.vertex(c, this.m, q.x, q.y, q.z, 0.9F, 0.05F, 0.12F, a);
                  MoonDraw.vertex(c, this.m, p.x, p.y, p.z, 0.9F, 0.05F, 0.12F, a);
                  MoonDraw.vertex(c, this.m, p.x, p.y, p.z, 0.9F, 0.05F, 0.12F, a);
                  MoonDraw.vertex(c, this.m, q.x, q.y, q.z, 0.9F, 0.05F, 0.12F, a);
                  MoonDraw.vertex(c, this.m, q.x + across.x, q.y + across.y, q.z + across.z, 0.9F, 0.05F, 0.12F, 0.0F);
                  MoonDraw.vertex(c, this.m, p.x + across.x, p.y + across.y, p.z + across.z, 0.9F, 0.05F, 0.12F, 0.0F);
               }
            }
         }
      }
   }
}
