package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class MoonDraw {
   private MoonDraw() {
   }

   public static void vertex(VertexConsumer c, Matrix4f m, float x, float y, float z, float r, float g, float b, float a) {
      c.addVertex(m, x, y, z).setColor(r, g, b, Mth.clamp(a, 0.0F, 1.0F));
   }

   public static void glowDisc(
      VertexConsumer c, Matrix4f m, Vector3f center, Vector3f left, Vector3f up, float radius, float outer, float r, float g, float b, float coreAlpha
   ) {
      int seg = 40;

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         Vector3f d0 = dir(left, up, a0);
         Vector3f d1 = dir(left, up, a1);
         quad(c, m, center, center, add(center, d1, radius), add(center, d0, radius), r, g, b, coreAlpha, coreAlpha, coreAlpha, coreAlpha);
         quad(
            c,
            m,
            add(center, d0, radius),
            add(center, d1, radius),
            add(center, d1, radius * outer),
            add(center, d0, radius * outer),
            r,
            g,
            b,
            coreAlpha,
            coreAlpha,
            0.0F,
            0.0F
         );
      }
   }

   public static void halo(
      VertexConsumer c, Matrix4f m, Vector3f center, Vector3f left, Vector3f up, float inner, float outer, float r, float g, float b, float alpha
   ) {
      int seg = 48;

      for (int i = 0; i < seg; i++) {
         Vector3f d0 = dir(left, up, (float) (Math.PI * 2) * i / seg);
         Vector3f d1 = dir(left, up, (float) (Math.PI * 2) * (i + 1) / seg);
         quad(c, m, add(center, d0, inner), add(center, d1, inner), add(center, d1, outer), add(center, d0, outer), r, g, b, alpha, alpha, 0.0F, 0.0F);
      }
   }

   public static void ring(
      VertexConsumer c, Matrix4f m, Vector3f center, Vector3f left, Vector3f up, float inner, float outer, float r, float g, float b, float alpha
   ) {
      int seg = 48;
      float mid = (inner + outer) * 0.5F;

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         Vector3f d0 = dir(left, up, a0);
         Vector3f d1 = dir(left, up, a1);
         quad(c, m, add(center, d0, inner), add(center, d1, inner), add(center, d1, mid), add(center, d0, mid), r, g, b, 0.0F, 0.0F, alpha, alpha);
         quad(c, m, add(center, d0, mid), add(center, d1, mid), add(center, d1, outer), add(center, d0, outer), r, g, b, alpha, alpha, 0.0F, 0.0F);
      }
   }

   public static void groundRing(
      VertexConsumer c, Matrix4f m, float cx, float cy, float cz, float radius, float width, float r, float g, float b, float alpha, float phase
   ) {
      int seg = Math.max(32, (int)(radius * 6.0F));

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         float w0 = alpha * (0.65F + 0.35F * Mth.sin(a0 * 6.0F + phase));
         float w1 = alpha * (0.65F + 0.35F * Mth.sin(a1 * 6.0F + phase));
         float c0 = Mth.cos(a0);
         float s0 = Mth.sin(a0);
         float c1 = Mth.cos(a1);
         float s1 = Mth.sin(a1);
         float ri = radius - width;
         vertex(c, m, cx + c0 * ri, cy, cz + s0 * ri, r, g, b, 0.0F);
         vertex(c, m, cx + c1 * ri, cy, cz + s1 * ri, r, g, b, 0.0F);
         vertex(c, m, cx + c1 * radius, cy, cz + s1 * radius, r, g, b, w1);
         vertex(c, m, cx + c0 * radius, cy, cz + s0 * radius, r, g, b, w0);
      }
   }

   public static void shell(
      VertexConsumer c,
      Matrix4f m,
      float cx,
      float cy,
      float cz,
      float radius,
      Vector3f camRel,
      float r,
      float g,
      float b,
      float baseAlpha,
      float rimAlpha,
      boolean upperOnly
   ) {
      int lat = 18;
      int lon = 36;
      int latEnd = upperOnly ? lat / 2 : lat;

      for (int i = 0; i < latEnd; i++) {
         float t0 = (float) Math.PI * i / lat;
         float t1 = (float) Math.PI * (i + 1) / lat;

         for (int j = 0; j < lon; j++) {
            float p0 = (float) (Math.PI * 2) * j / lon;
            float p1 = (float) (Math.PI * 2) * (j + 1) / lon;
            float[][] pts = new float[][]{{t0, p0}, {t1, p0}, {t1, p1}, {t0, p1}};

            for (float[] pt : pts) {
               float nx = Mth.sin(pt[0]) * Mth.cos(pt[1]);
               float ny = Mth.cos(pt[0]);
               float nz = Mth.sin(pt[0]) * Mth.sin(pt[1]);
               float vx = camRel.x - nx * radius;
               float vy = camRel.y - ny * radius;
               float vz = camRel.z - nz * radius;
               float len = Mth.sqrt(vx * vx + vy * vy + vz * vz);
               float facing = len < 1.0E-4F ? 1.0F : Math.abs((nx * vx + ny * vy + nz * vz) / len);
               float a = baseAlpha + rimAlpha * (float)Math.pow(1.0F - facing, 2.5);
               vertex(c, m, cx + nx * radius, cy + ny * radius, cz + nz * radius, r, g, b, a);
            }
         }
      }
   }

   public static void moonSphere(
      VertexConsumer c, Matrix4f m, float cx, float cy, float cz, float radius, Vector3f light, float r, float g, float b, float alpha, float time
   ) {
      int lat = 16;
      int lon = 32;

      for (int i = 0; i < lat; i++) {
         float t0 = (float) Math.PI * i / lat;
         float t1 = (float) Math.PI * (i + 1) / lat;

         for (int j = 0; j < lon; j++) {
            float p0 = (float) (Math.PI * 2) * j / lon;
            float p1 = (float) (Math.PI * 2) * (j + 1) / lon;
            float[][] pts = new float[][]{{t0, p0}, {t1, p0}, {t1, p1}, {t0, p1}};

            for (float[] pt : pts) {
               float nx = Mth.sin(pt[0]) * Mth.cos(pt[1]);
               float ny = Mth.cos(pt[0]);
               float nz = Mth.sin(pt[0]) * Mth.sin(pt[1]);
               float lambert = Math.max(0.0F, nx * light.x + ny * light.y + nz * light.z);
               float maria = 0.82F + 0.18F * Mth.sin(nx * 5.1F + time * 0.002F) * Mth.cos(nz * 4.3F + ny * 3.7F);
               float shade = (0.35F + 0.65F * lambert) * maria;
               vertex(c, m, cx + nx * radius, cy + ny * radius, cz + nz * radius, r * shade, g * shade, b * shade, alpha);
            }
         }
      }
   }

   public static void quad(
      VertexConsumer c, Matrix4f m, Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float r, float g, float b, float a0, float a1, float a2, float a3
   ) {
      vertex(c, m, p0.x, p0.y, p0.z, r, g, b, a0);
      vertex(c, m, p1.x, p1.y, p1.z, r, g, b, a1);
      vertex(c, m, p2.x, p2.y, p2.z, r, g, b, a2);
      vertex(c, m, p3.x, p3.y, p3.z, r, g, b, a3);
   }

   public static Vector3f dir(Vector3f left, Vector3f up, float angle) {
      return new Vector3f(left).mul(Mth.cos(angle)).add(new Vector3f(up).mul(Mth.sin(angle)));
   }

   public static Vector3f add(Vector3f base, Vector3f dir, float scale) {
      return new Vector3f(dir).mul(scale).add(base);
   }

   public static float r(int rgb) {
      return (rgb >> 16 & 0xFF) / 255.0F;
   }

   public static float g(int rgb) {
      return (rgb >> 8 & 0xFF) / 255.0F;
   }

   public static float b(int rgb) {
      return (rgb & 0xFF) / 255.0F;
   }
}
