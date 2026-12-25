package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.EntityLocation;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ScholarFx {
   public static final float[] BLUE = new float[]{0.55F, 0.68F, 1.0F};
   public static final float[] CORE = new float[]{0.9F, 0.94F, 1.0F};
   public static final float[] DEEP = new float[]{0.22F, 0.32F, 0.78F};
   public static final float[] INK = new float[]{0.04F, 0.06F, 0.15F};
   public static final float[] GOLD = new float[]{1.0F, 0.82F, 0.46F};
   public static final float[] CRIMSON = new float[]{0.86F, 0.16F, 0.16F};
   public static final float[] EMBER = new float[]{1.0F, 0.42F, 0.36F};
   public static final float[] VIOLET = new float[]{0.66F, 0.46F, 1.0F};
   public static final float[] PARCH = new float[]{0.98F, 0.92F, 0.78F};
   private static final Vector3f TA = new Vector3f();
   private static final Vector3f TB = new Vector3f();
   private static final Vector3f TS = new Vector3f();
   private static final Vector3f TC = new Vector3f();
   private static final float[][] GRID = new float[][]{
      {-1.0F, -1.0F}, {0.0F, -1.0F}, {1.0F, -1.0F}, {-1.0F, 0.0F}, {0.0F, 0.0F}, {1.0F, 0.0F}, {-1.0F, 1.0F}, {0.0F, 1.0F}, {1.0F, 1.0F}
   };

   private ScholarFx() {
   }

   public static int argb(float[] rgb, float a) {
      return StormFx.argb(rgb, Mth.clamp(a, 0.0F, 1.0F));
   }

   public static float[] rgb(int color) {
      return new float[]{(color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F};
   }

   public static float[] mix(float[] a, float[] b, float t) {
      return new float[]{Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2])};
   }

   public static float hash(float seed) {
      return StormFx.hash(seed);
   }

   public static float smooth(float e0, float e1, float x) {
      return StormFx.smooth(e0, e1, x);
   }

   public static float envelope(float t, float life, float in, float out) {
      return smooth(0.0F, in, t) * (1.0F - smooth(life - out, life, t));
   }

   public static void draw(PoseStack pose, Vec3 origin, ScholarFx.Painter painter) {
      Minecraft mc = Minecraft.getInstance();
      Vector3f cam = StormFx.camera(origin.x, origin.y, origin.z);
      pose.pushPose();
      pose.translate(origin.x, origin.y, origin.z);
      Matrix4f m = pose.last().pose();
      BufferSource buffers = mc.renderBuffers().bufferSource();
      painter.paint(buffers.getBuffer(StormFx.BLEND), null, m, cam);
      buffers.endBatch(StormFx.BLEND);
      painter.paint(null, buffers.getBuffer(StormFx.ADD), m, cam);
      buffers.endBatch(StormFx.ADD);
      pose.popPose();
   }

   public static Entity follow(Location location) {
      if (!(location instanceof EntityLocation el)) {
         return null;
      } else {
         Entity e = el.getEntity();
         return e != null && !e.isRemoved() ? e : null;
      }
   }

   public static boolean lostEntity(Location location) {
      return location instanceof EntityLocation && follow(location) == null;
   }

   public static float partial() {
      return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
   }

   public static Vec3 pos(Location location) {
      Entity e = follow(location);
      return e != null ? e.getPosition(partial()) : location.getPosition();
   }

   public static boolean firstPersonSelf(Entity e) {
      Minecraft mc = Minecraft.getInstance();
      return e != null && e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
   }

   public static void line(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f cam, float width, int colA, int colB) {
      if (c != null) {
         Vector3f dir = new Vector3f(b).sub(a);
         Vector3f mid = new Vector3f(a).add(b).mul(0.5F);
         Vector3f toCam = new Vector3f(cam).sub(mid);
         Vector3f side = dir.cross(toCam, new Vector3f());
         if (!(side.lengthSquared() < 1.0E-9F)) {
            side.normalize(width * 0.5F);
            StormFx.quad(
               c,
               m,
               a.x - side.x,
               a.y - side.y,
               a.z - side.z,
               colA,
               b.x - side.x,
               b.y - side.y,
               b.z - side.z,
               colB,
               b.x + side.x,
               b.y + side.y,
               b.z + side.z,
               colB,
               a.x + side.x,
               a.y + side.y,
               a.z + side.z,
               colA
            );
         }
      }
   }

   public static void flatLine(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f n, float width, int colA, int colB) {
      if (c != null) {
         Vector3f side = new Vector3f(b).sub(a).cross(n);
         if (!(side.lengthSquared() < 1.0E-9F)) {
            side.normalize(width * 0.5F);
            StormFx.quad(
               c,
               m,
               a.x - side.x,
               a.y - side.y,
               a.z - side.z,
               colA,
               b.x - side.x,
               b.y - side.y,
               b.z - side.z,
               colB,
               b.x + side.x,
               b.y + side.y,
               b.z + side.z,
               colB,
               a.x + side.x,
               a.y + side.y,
               a.z + side.z,
               colA
            );
         }
      }
   }

   public static void stroke(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float x0, float y0, float x1, float y1, float width, int col) {
      if (c != null) {
         f.p(x0, y0, TA);
         f.p(x1, y1, TB);
         f.normal(TC);
         flatLine(c, m, new Vector3f(TA), new Vector3f(TB), new Vector3f(TC), width, col, col);
      }
   }

   public static void ring(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float r, float width, int col, float start, float sweep, int seg) {
      ring(c, m, f, r, width, col, col, start, sweep, seg);
   }

   public static void ring(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float r, float width, int inner, int outer, float start, float sweep, int seg) {
      if (c != null && !(r <= 0.0F)) {
         float r0 = Math.max(0.0F, r - width * 0.5F);
         float r1 = r + width * 0.5F;
         Vector3f a = new Vector3f();
         Vector3f b = new Vector3f();
         Vector3f d = new Vector3f();
         Vector3f e = new Vector3f();

         for (int i = 0; i < seg; i++) {
            float a0 = start + sweep * i / seg;
            float a1 = start + sweep * (i + 1) / seg;
            f.p(Mth.cos(a0) * r0, Mth.sin(a0) * r0, a);
            f.p(Mth.cos(a1) * r0, Mth.sin(a1) * r0, b);
            f.p(Mth.cos(a1) * r1, Mth.sin(a1) * r1, d);
            f.p(Mth.cos(a0) * r1, Mth.sin(a0) * r1, e);
            StormFx.quad(c, m, a.x, a.y, a.z, inner, b.x, b.y, b.z, inner, d.x, d.y, d.z, outer, e.x, e.y, e.z, outer);
         }
      }
   }

   public static void disc(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float r, int mid, int rim, int seg) {
      if (c != null && !(r <= 0.0F)) {
         Vector3f a = new Vector3f();
         Vector3f b = new Vector3f();

         for (int i = 0; i < seg; i++) {
            float a0 = (float) (Math.PI * 2) * i / seg;
            float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
            f.p(Mth.cos(a0) * r, Mth.sin(a0) * r, a);
            f.p(Mth.cos(a1) * r, Mth.sin(a1) * r, b);
            StormFx.quad(c, m, f.o.x, f.o.y, f.o.z, mid, f.o.x, f.o.y, f.o.z, mid, b.x, b.y, b.z, rim, a.x, a.y, a.z, rim);
         }
      }
   }

   public static void panel(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float x0, float y0, float x1, float y1, int col) {
      panel(c, m, f, x0, y0, x1, y1, col, col);
   }

   public static void panel(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float x0, float y0, float x1, float y1, int bottom, int top) {
      if (c != null) {
         Vector3f a = f.p(x0, y0, new Vector3f());
         Vector3f b = f.p(x1, y0, new Vector3f());
         Vector3f d = f.p(x1, y1, new Vector3f());
         Vector3f e = f.p(x0, y1, new Vector3f());
         StormFx.quad(c, m, a.x, a.y, a.z, bottom, b.x, b.y, b.z, bottom, d.x, d.y, d.z, top, e.x, e.y, e.z, top);
      }
   }

   public static void glow(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f cam, float r, float[] rgb, float alpha) {
      StormFx.glowSprite(c, m, x, y, z, cam, r, rgb, Mth.clamp(alpha, 0.0F, 1.0F));
   }

   public static void rune(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float x, float y, float size, int seed, float width, int col) {
      if (c != null) {
         int strokes = 3 + (int)(hash(seed * 1.31F + 0.7F) * 2.0F);
         int prev = (int)(hash(seed * 0.71F) * 9.0F) % 9;
         float sx = size * 0.62F;

         for (int k = 0; k < strokes; k++) {
            int next = (int)(hash(seed * 2.17F + k * 5.3F) * 9.0F) % 9;
            if (next == prev) {
               next = (next + 4) % 9;
            }

            int from = hash(seed + k * 9.1F) > 0.35F ? prev : (int)(hash(seed * 3.3F + k) * 9.0F) % 9;
            if (from == next) {
               from = (from + 2) % 9;
            }

            stroke(c, m, f, x + GRID[from][0] * sx, y - GRID[from][1] * size, x + GRID[next][0] * sx, y - GRID[next][1] * size, width, col);
            prev = next;
         }
      }
   }

   public static void inkRune(
      VertexConsumer blend, VertexConsumer add, Matrix4f m, ScholarFx.Frame f, float x, float y, float size, int seed, float width, float[] rgb, float alpha
   ) {
      rune(blend, m, f, x, y, size, seed, width * 2.6F, argb(INK, 0.35F * alpha));
      rune(add, m, f, x, y, size, seed, width, argb(rgb, alpha));
   }

   public static void runeCircle(
      VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float r, int count, float size, float rot, int seed, float width, int col, float visible
   ) {
      if (c != null) {
         for (int i = 0; i < count && !(i >= count * visible); i++) {
            float a = rot + (float) (Math.PI * 2) * i / count;
            ScholarFx.Frame g = new ScholarFx.Frame();
            f.p(Mth.cos(a) * r, Mth.sin(a) * r, g.o);
            g.u.set(f.u).mul(-Mth.sin(a)).add(new Vector3f(f.v).mul(Mth.cos(a)));
            g.v.set(f.u).mul(Mth.cos(a)).add(new Vector3f(f.v).mul(Mth.sin(a)));
            rune(c, m, g, 0.0F, 0.0F, size, seed + i * 7, width, col);
         }
      }
   }

   public static void runeBand(VertexConsumer c, Matrix4f m, float r, float y, int count, float size, float rot, int seed, float width, int col, float visible) {
      if (c != null) {
         for (int i = 0; i < count && !(i >= count * visible); i++) {
            float a = rot + (float) (Math.PI * 2) * i / count;
            ScholarFx.Frame g = ScholarFx.Frame.upright(Mth.cos(a) * r, y, Mth.sin(a) * r, -a + (float) (Math.PI / 2));
            rune(c, m, g, 0.0F, 0.0F, size, seed + i * 7, width, col);
         }
      }
   }

   public static void diagram(
      VertexConsumer blend, VertexConsumer add, Matrix4f m, ScholarFx.Frame f, float r, int points, float rot, int seed, float[] rgb, float alpha, float draw
   ) {
      if (!(alpha <= 0.005F)) {
         int seg = Math.max(24, Math.min(160, (int)(r * 16.0F)));
         float w = Math.max(0.02F, r * 0.012F);
         float sweep = (float) (Math.PI * 2) * smooth(0.0F, 0.6F, draw);
         int col = argb(rgb, alpha);
         int dim = argb(rgb, alpha * 0.55F);
         int core = argb(CORE, alpha * 0.8F);
         ring(blend, m, f, r * 0.92F, r * 0.2F, argb(INK, 0.16F * alpha), argb(INK, 0.0F), rot, sweep, seg);
         ring(add, m, f, r, w * 1.6F, core, rot, sweep, seg);
         ring(add, m, f, r * 0.94F, w, col, rot, sweep, seg);
         ring(add, m, f, r * 0.78F, w, dim, -rot, sweep, seg);
         ring(add, m, f, r * 0.94F, w * 7.0F, argb(rgb, alpha * 0.18F), argb(rgb, 0.0F), rot, sweep, seg);
         int runes = Math.max(8, (int)(r * 5.5F));
         runeCircle(add, m, f, r * 0.86F, runes, r * 0.045F, rot * 1.3F, seed, w * 0.9F, col, smooth(0.15F, 0.85F, draw));
         int ticks = runes * 2;

         for (int i = 0; i < ticks && !(i > ticks * smooth(0.1F, 0.7F, draw)); i++) {
            float a = rot + (float) (Math.PI * 2) * i / ticks;
            float len = i % 4 == 0 ? 0.07F : 0.035F;
            stroke(add, m, f, Mth.cos(a) * r, Mth.sin(a) * r, Mth.cos(a) * r * (1.0F + len), Mth.sin(a) * r * (1.0F + len), w, dim);
         }

         float star = smooth(0.4F, 1.0F, draw);
         if (star > 0.0F && points >= 3) {
            int step = points >= 5 ? 2 : 1;

            for (int i = 0; i < points; i++) {
               float a0 = -rot * 0.7F + (float) (Math.PI * 2) * i / points;
               float a1 = -rot * 0.7F + (float) (Math.PI * 2) * ((i + step) % points) / points;
               float x0 = Mth.cos(a0) * r * 0.78F;
               float y0 = Mth.sin(a0) * r * 0.78F;
               float x1 = Mth.lerp(star, x0, Mth.cos(a1) * r * 0.78F);
               float y1 = Mth.lerp(star, y0, Mth.sin(a1) * r * 0.78F);
               stroke(add, m, f, x0, y0, x1, y1, w, col);
            }

            ring(add, m, f, r * 0.32F, w, argb(rgb, alpha * 0.8F * star), rot * 2.0F, (float) (Math.PI * 2), seg / 2);
         }
      }
   }

   public static void brackets(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float hw, float hh, float len, float width, int col) {
      if (c != null) {
         for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
               float x = sx * hw;
               float y = sy * hh;
               stroke(c, m, f, x, y, x - sx * len, y, width, col);
               stroke(c, m, f, x, y, x, y - sy * len, width, col);
            }
         }
      }
   }

   public static void eye(
      VertexConsumer blend, VertexConsumer add, Matrix4f m, ScholarFx.Frame f, float w, float h, float open, float look, float[] rgb, float alpha
   ) {
      if (!(alpha <= 0.005F)) {
         int seg = 20;
         float oh = h * Math.max(0.04F, open);
         float lw = Math.max(0.025F, w * 0.035F);
         int col = argb(rgb, alpha);
         int core = argb(CORE, alpha);
         if (blend != null) {
            Vector3f a = new Vector3f();
            Vector3f b = new Vector3f();
            Vector3f d = new Vector3f();
            Vector3f e = new Vector3f();
            int ink = argb(INK, 0.45F * alpha);

            for (int i = 0; i < seg; i++) {
               float t0 = (float)i / seg;
               float t1 = (float)(i + 1) / seg;
               float x0 = (t0 * 2.0F - 1.0F) * w;
               float x1 = (t1 * 2.0F - 1.0F) * w;
               float y0 = Mth.sin(t0 * (float) Math.PI) * oh;
               float y1 = Mth.sin(t1 * (float) Math.PI) * oh;
               f.p(x0, -y0, a);
               f.p(x1, -y1, b);
               f.p(x1, y1, d);
               f.p(x0, y0, e);
               StormFx.quad(blend, m, a.x, a.y, a.z, ink, b.x, b.y, b.z, ink, d.x, d.y, d.z, ink, e.x, e.y, e.z, ink);
            }
         }

         for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < seg; i++) {
               float t0 = (float)i / seg;
               float t1 = (float)(i + 1) / seg;
               stroke(
                  add,
                  m,
                  f,
                  (t0 * 2.0F - 1.0F) * w,
                  s * Mth.sin(t0 * (float) Math.PI) * oh,
                  (t1 * 2.0F - 1.0F) * w,
                  s * Mth.sin(t1 * (float) Math.PI) * oh,
                  lw,
                  col
               );
            }
         }

         if (!(open < 0.15F)) {
            float ir = Math.min(oh * 0.85F, h * 0.7F);
            ScholarFx.Frame iris = new ScholarFx.Frame();
            iris.u.set(f.u);
            iris.v.set(f.v);
            f.p(look * w * 0.35F, 0.0F, iris.o);
            disc(add, m, iris, ir, argb(rgb, alpha * 0.55F), argb(rgb, alpha * 0.15F), 20);
            ring(add, m, iris, ir, lw, core, 0.0F, (float) (Math.PI * 2), 20);
            disc(add, m, iris, ir * 0.38F, core, argb(CORE, alpha * 0.6F), 12);
         }
      }
   }

   public static void sparkle(VertexConsumer c, Matrix4f m, ScholarFx.Frame f, float x, float y, float r, int col, int rim) {
      if (c != null) {
         Vector3f o = f.p(x, y, new Vector3f());

         for (int k = 0; k < 4; k++) {
            float a = k * (float) (Math.PI / 2);
            Vector3f tip = f.p(x + Mth.cos(a) * r, y + Mth.sin(a) * r, new Vector3f());
            Vector3f s0 = f.p(x + Mth.cos(a + 0.5F) * r * 0.16F, y + Mth.sin(a + 0.5F) * r * 0.16F, new Vector3f());
            Vector3f s1 = f.p(x + Mth.cos(a - 0.5F) * r * 0.16F, y + Mth.sin(a - 0.5F) * r * 0.16F, new Vector3f());
            StormFx.quad(c, m, o.x, o.y, o.z, col, s0.x, s0.y, s0.z, col, tip.x, tip.y, tip.z, rim, s1.x, s1.y, s1.z, col);
         }
      }
   }

   public static void motes(
      VertexConsumer add, Matrix4f m, Vector3f cam, float r, float y0, float h, int count, float t, int seed, float[] rgb, float alpha, float size
   ) {
      if (add != null && !(alpha <= 0.005F)) {
         for (int i = 0; i < count; i++) {
            float s = seed + i * 3.71F;
            float speed = 0.012F + 0.02F * hash(s + 1.0F);
            float life = (t * speed + hash(s + 2.0F)) % 1.0F;
            float a = hash(s) * (float) (Math.PI * 2) + life * 1.4F;
            float rr = r * Mth.sqrt(hash(s + 3.0F));
            float y = y0 + life * h;
            float fade = Mth.sin(life * (float) Math.PI);
            glow(add, m, Mth.cos(a) * rr, y, Mth.sin(a) * rr, cam, size * (0.6F + 0.6F * hash(s + 4.0F)), rgb, alpha * fade);
         }
      }
   }

   public static final class Frame {
      public final Vector3f o = new Vector3f();
      public final Vector3f u = new Vector3f(1.0F, 0.0F, 0.0F);
      public final Vector3f v = new Vector3f(0.0F, 0.0F, 1.0F);

      public ScholarFx.Frame at(float x, float y, float z) {
         this.o.set(x, y, z);
         return this;
      }

      public Vector3f p(float x, float y, Vector3f out) {
         return out.set(this.o.x + this.u.x * x + this.v.x * y, this.o.y + this.u.y * x + this.v.y * y, this.o.z + this.u.z * x + this.v.z * y);
      }

      public Vector3f normal(Vector3f out) {
         return out.set(this.u).cross(this.v).normalize();
      }

      public static ScholarFx.Frame ground(float x, float y, float z) {
         return new ScholarFx.Frame().at(x, y, z);
      }

      public static ScholarFx.Frame billboard(float x, float y, float z, Vector3f cam) {
         ScholarFx.Frame f = new ScholarFx.Frame().at(x, y, z);
         Vector3f view = new Vector3f(cam.x - x, cam.y - y, cam.z - z);
         if (view.lengthSquared() < 1.0E-6F) {
            view.set(0.0F, 0.0F, 1.0F);
         }

         view.normalize();
         f.u.set(view).cross(0.0F, 1.0F, 0.0F);
         if (f.u.lengthSquared() < 1.0E-6F) {
            f.u.set(1.0F, 0.0F, 0.0F);
         }

         f.u.normalize().negate();
         f.v.set(f.u).cross(view).normalize().negate();
         if (f.v.y < 0.0F) {
            f.v.negate();
         }

         return f;
      }

      public static ScholarFx.Frame upright(float x, float y, float z, float yaw) {
         ScholarFx.Frame f = new ScholarFx.Frame().at(x, y, z);
         f.u.set(Mth.cos(yaw), 0.0F, -Mth.sin(yaw));
         f.v.set(0.0F, 1.0F, 0.0F);
         return f;
      }

      public static ScholarFx.Frame facing(float x, float y, float z, Vector3f dir) {
         ScholarFx.Frame f = new ScholarFx.Frame().at(x, y, z);
         Vector3f d = new Vector3f(dir).normalize();
         Vector3f up = Math.abs(d.y) > 0.95F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
         f.u.set(up).cross(d).normalize();
         f.v.set(d).cross(f.u).normalize();
         return f;
      }

      public ScholarFx.Frame spin(float angle) {
         float c = Mth.cos(angle);
         float s = Mth.sin(angle);
         Vector3f nu = new Vector3f(this.u).mul(c).add(new Vector3f(this.v).mul(s));
         Vector3f nv = new Vector3f(this.v).mul(c).sub(new Vector3f(this.u).mul(s));
         this.u.set(nu);
         this.v.set(nv);
         return this;
      }
   }

   public interface Painter {
      void paint(VertexConsumer var1, VertexConsumer var2, Matrix4f var3, Vector3f var4);
   }
}
