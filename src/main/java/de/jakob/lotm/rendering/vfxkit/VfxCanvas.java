package de.jakob.lotm.rendering.vfxkit;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.rendering.effectRendering.VFXRenderer;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class VfxCanvas {
   public static final int TEXT_TOP = 0;
   public static final int TEXT_MIDDLE = 1;
   public static final int TEXT_BOTTOM = 2;
   public static final int ORIGIN = 0;
   public static final int CHEST = 1;
   public static final int EYE = 2;
   public static final int TOP = 3;
   public static final int HAND = 4;
   public static final int END = 5;
   public static final int GROUND = 0;
   public static final int BILLBOARD = 1;
   public static final int AXIS_BILLBOARD = 2;
   public static final int FACING = 3;
   public static final int LOOK = 4;
   public static final int PATH = 5;
   public float t;
   public float T;
   public float life;
   public float seed;
   public float height = 1.8F;
   public float width = 0.6F;
   public float eye = 1.62F;
   public float yaw;
   public float lookX;
   public float lookY;
   public float lookZ = 1.0F;
   public float endX;
   public float endY;
   public float endZ;
   public boolean infinite;
   private VertexConsumer vc;
   private Matrix4f m;
   private boolean additive;
   private boolean xrayPass;
   private boolean texturedPass;
   private boolean texAdd;
   private String texModel;
   private float cx;
   private float cy;
   private float cz = 5.0F;
   private float gSize = 1.0F;
   private float gOpacity = 1.0F;
   private float lOpacity = 1.0F;
   private float wobAmp;
   private float wobScale = 1.0F;
   private float wobSpeed;
   private float dashOn;
   private float dashOff;
   private float dashShift;
   private float dashPos;
   private float haloW;
   private float haloA = 1.0F;
   private boolean stroking;
   private final float[] qa = new float[3];
   private final float[] qb = new float[3];
   private final float[] qc = new float[3];
   private final float[] qd = new float[3];
   private float fRx;
   private float fRz;
   private float fUx;
   private float fUy;
   private float fUz;
   private static final int CRACK_SEGS = 8;
   private final float[] ckX = new float[9];
   private final float[] ckY = new float[9];
   private final float[] ckA = new float[9];
   private final float[] cbX = new float[9];
   private final float[] cbY = new float[9];
   private final float[] cbA = new float[9];
   boolean firstPass;
   float prevT = -1.0F;
   double worldX;
   double worldY;
   double worldZ;
   LivingEntity followed;
   private static final int HIST = 256;
   private final double[] hx = new double[256];
   private final double[] hy = new double[256];
   private final double[] hz = new double[256];
   private int histFirst;
   private int histLast = Integer.MIN_VALUE;
   private final float[] tp = new float[3];
   private final float[] pa = new float[3];
   private final float[] pb = new float[3];
   private final float[] pc = new float[3];
   private final float[] pd = new float[3];
   private boolean hasPrev;
   private float prevX;
   private float prevY;
   private float prevZ;
   private float prevW;
   private int prevC;
   private static final int[] GX = new int[]{-1, 0, 1, -1, 0, 1, -1, 0, 1};
   private static final int[] GY = new int[]{-1, -1, -1, 0, 0, 0, 1, 1, 1};
   public static final int MODEL_UP = 0;
   public static final int MODEL_DOWN = 1;
   public static final int MODEL_OUT = 2;
   public static final int MODEL_RANDOM = 3;
   private static final float LIGHT_X;
   private static final float LIGHT_Y;
   private static final float LIGHT_Z;

   void camera(float x, float y, float z) {
      this.cx = x;
      this.cy = y;
      this.cz = z;
   }

   void pass(VertexConsumer consumer, Matrix4f matrix, boolean add, boolean xray) {
      this.vc = consumer;
      this.m = matrix;
      this.additive = add;
      this.xrayPass = xray;
      this.texturedPass = false;
      this.plain();
   }

   void texPass(VertexConsumer consumer, Matrix4f matrix, String model, boolean add) {
      this.vc = consumer;
      this.m = matrix;
      this.additive = false;
      this.xrayPass = false;
      this.texturedPass = true;
      this.texModel = model;
      this.texAdd = add;
      this.plain();
   }

   void clearPass() {
      this.vc = null;
      this.m = null;
   }

   public boolean blend() {
      return !this.additive;
   }

   public boolean is(boolean blend, boolean xray) {
      return !this.texturedPass && blend == !this.additive && xray == this.xrayPass;
   }

   public boolean textured() {
      return this.texturedPass;
   }

   public boolean xray() {
      return this.xrayPass;
   }

   public void global(float size, float opacity) {
      this.gSize = size;
      this.gOpacity = Math.max(0.0F, opacity);
   }

   public void opacity(float k) {
      this.lOpacity = Math.max(0.0F, k);
   }

   public void wobble(float amount, float scale, float speed) {
      this.wobAmp = amount;
      this.wobScale = scale;
      this.wobSpeed = speed;
   }

   public void dash(float on, float off, float shift) {
      this.dashOn = Math.max(0.0F, on);
      this.dashOff = Math.max(0.0F, off);
      this.dashShift = shift;
      this.dashPos = 0.0F;
   }

   public void halo(float width, float alpha) {
      this.haloW = Math.max(0.0F, width);
      this.haloA = Math.max(0.0F, alpha);
      this.dashPos = 0.0F;
   }

   public void plain() {
      this.lOpacity = 1.0F;
      this.wobAmp = 0.0F;
      this.dashOn = 0.0F;
      this.dashOff = 0.0F;
      this.dashPos = 0.0F;
      this.haloW = 0.0F;
      this.haloA = 1.0F;
   }

   public void sound(String id, float tick, float volume, float pitch, float every) {
      if (this.firstPass && this.crossed(tick, every)) {
         VfxScreenFx.playSound(id, this.worldX, this.worldY, this.worldZ, volume, pitch);
      }
   }

   public void shake(float degrees, float radius) {
      if (this.firstPass && degrees > 0.0F) {
         VfxScreenFx.shake(degrees * this.reach(radius));
      }
   }

   public void flash(int argb, float radius) {
      if (this.firstPass && !clear(argb)) {
         VfxScreenFx.flash(VfxMath.fadeArgb(argb, this.reach(radius)));
      }
   }

   public void text(String title, String sub, float tick, float length, int argb, int pos, float size, float radius) {
      if (!this.firstPass || length <= 0.0F || this.t < tick || this.t >= tick + length) {
         return;
      }
      float fadeT = Math.min(6.0F, length / 3.0F);
      float k = fadeT <= 0.0F ? 1.0F : Math.min(1.0F, Math.min((this.t - tick) / fadeT, (tick + length - this.t) / fadeT));
      int c = VfxMath.fadeArgb(argb, k * this.reach(radius));
      if (!clear(c)) {
         VfxScreenFx.text(title, sub, c, pos, size);
      }
   }

   public void vignette(int argb, float radius) {
      if (this.firstPass && !clear(argb)) {
         VfxScreenFx.vignette(VfxMath.fadeArgb(argb, this.reach(radius)));
      }
   }

   public void post(
      float grey,
      float invert,
      float impact,
      float lines,
      float zoom,
      float warp,
      float shock,
      float shockAmt,
      float chroma,
      float cracks,
      boolean atEffect,
      float radius
   ) {
      if (!this.firstPass) {
         return;
      }
      float k = this.reach(radius);
      if (k <= 0.0F) {
         return;
      }
      float[] values = new float[]{grey * k, invert * k, impact * k, lines * k, zoom * k, warp * k, shock, shockAmt * k, chroma * k, cracks * k};
      boolean any = false;

      for (int i = 0; i < values.length; i++) {
         if (i == 6) {
            continue;
         }
         if (values[i] < 0.0F) {
            values[i] = 0.0F;
         }

         if (values[i] > 0.001F) {
            any = true;
         }
      }

      if (!any) {
         return;
      }
      float centerX = 0.5F;
      float centerY = 0.5F;
      if (atEffect && this.m != null) {
         Vector4f p = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F);
         this.m.transform(p);
         RenderSystem.getModelViewMatrix().transform(p);
         RenderSystem.getProjectionMatrix().transform(p);
         if (p.w > 0.01F) {
            centerX = VfxMath.clamp(p.x / p.w * 0.5F + 0.5F, -0.5F, 1.5F);
            centerY = VfxMath.clamp(p.y / p.w * 0.5F + 0.5F, -0.5F, 1.5F);
         }
      }

      VfxScreenFx.post(values, centerX, centerY);
   }

   public void spawn(int id, float tick, float every, float x, float y, float z, float duration, boolean follow) {
      if (!this.firstPass || id < 0 || !this.crossed(tick, every)) {
         return;
      }
      boolean onEntity = follow && this.followed != null && !this.followed.isRemoved();
      int d = Math.round(duration);
      VFXRenderer.addActiveEffect(
         UUID.randomUUID(),
         id,
         this.worldX + x,
         this.worldY + y,
         this.worldZ + z,
         onEntity ? this.followed : null,
         onEntity,
         d > 0 ? EffectParams.ofDuration(d) : EffectParams.defaults()
      );
   }

   boolean crossed(float tick, float every) {
      if (this.t < tick) {
         return false;
      } else if (every <= 0.0F) {
         return this.prevT < tick;
      } else {
         float k1 = (float)Math.floor((this.t - tick) / every);
         float k0 = this.prevT < tick ? -1.0F : (float)Math.floor((this.prevT - tick) / every);
         return k1 > k0;
      }
   }

   private float reach(float radius) {
      if (radius <= 0.0F) {
         return 1.0F;
      } else {
         float d = (float)Math.sqrt(this.cx * this.cx + this.cy * this.cy + this.cz * this.cz);
         return 1.0F - VfxMath.smooth(radius * 0.5F, radius, d);
      }
   }

   public int count(float n) {
      int c = (int)Math.floor(n + 0.5F);
      return c < 0 ? 0 : Math.min(c, 4096);
   }

   public float fade(float in, float out) {
      float a = in <= 0.0F ? 1.0F : VfxMath.smooth(0.0F, in, this.t);
      if (this.infinite || out <= 0.0F) {
         return a;
      }
      return Math.min(a, 1.0F - VfxMath.smooth(this.T - out, this.T, this.t));
   }

   public int argb(float[] rgb, float alpha) {
      return VfxMath.argb(rgb, alpha);
   }

   public VfxFrame frame(int anchor, boolean facing, float x, float y, float z, int orient, float turn, float tilt, float roll, float spin, float scale) {
      VfxFrame f = new VfxFrame();
      if (this.gSize != 1.0F) {
         x *= this.gSize;
         y *= this.gSize;
         z *= this.gSize;
         scale *= this.gSize;
      }

      float yr = this.yaw * (float) (Math.PI / 180.0);
      float fx = -((float)Math.sin(yr));
      float fz = (float)Math.cos(yr);
      float rx = -fz;
      float rz = fx;
      switch (anchor) {
         case 1:
            f.oy = this.height * 0.6F;
            break;
         case 2:
            f.oy = this.eye;
            break;
         case 3:
            f.oy = this.height;
            break;
         case 4:
            f.ox = this.lookX * 0.75F;
            f.oy = this.eye + this.lookY * 0.75F - 0.38F;
            f.oz = this.lookZ * 0.75F;
            break;
         case 5:
            f.ox = this.endX;
            f.oy = this.endY;
            f.oz = this.endZ;
            break;
         default:
            break;
      }

      if (facing) {
         f.ox += rx * x + fx * z;
         f.oy += y;
         f.oz += rz * x + fz * z;
      } else {
         f.ox += x;
         f.oy += y;
         f.oz += z;
      }

      switch (orient) {
         case 1: {
            float tx = this.cx - f.ox;
            float ty = this.cy - f.oy;
            float tz = this.cz - f.oz;
            float l = (float)Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (l < 1.0E-5F) {
               tx = 0.0F;
               ty = 0.0F;
               tz = 1.0F;
            } else {
               tx /= l;
               ty /= l;
               tz /= l;
            }

            float ux = tz;
            float uy = 0.0F;
            float uz = -tx;
            float ul = (float)Math.sqrt(ux * ux + uz * uz);
            if (ul < 1.0E-5F) {
               ux = 1.0F;
               uz = 0.0F;
            } else {
               ux /= ul;
               uz /= ul;
            }

            f.setU(ux, uy, uz);
            f.setV(ty * uz - tz * uy, tz * ux - tx * uz, tx * uy - ty * ux);
            break;
         }
         case 2: {
            float hx = this.cx - f.ox;
            float hz = this.cz - f.oz;
            float l = (float)Math.sqrt(hx * hx + hz * hz);
            if (l < 1.0E-5F) {
               hx = 0.0F;
               hz = 1.0F;
            } else {
               hx /= l;
               hz /= l;
            }

            f.setU(hz, 0.0F, -hx);
            f.setV(0.0F, 1.0F, 0.0F);
            break;
         }
         case 3:
            f.setU(rx, 0.0F, rz);
            f.setV(0.0F, 1.0F, 0.0F);
            break;
         case 4:
            axesAlong(f, this.lookX, this.lookY, this.lookZ);
            break;
         case 5:
            axesAlong(f, this.endX, this.endY, this.endZ);
            break;
         default:
            f.setU(1.0F, 0.0F, 0.0F);
            f.setV(0.0F, 0.0F, 1.0F);
      }

      f.updateW();
      if (tilt != 0.0F) {
         f.rotate(f.ux, f.uy, f.uz, tilt);
      }

      if (roll != 0.0F) {
         f.rotate(f.vx, f.vy, f.vz, roll);
      }

      if (spin != 0.0F) {
         f.rotate(f.wx, f.wy, f.wz, -spin);
      }

      if (turn != 0.0F) {
         f.rotate(0.0F, 1.0F, 0.0F, turn);
      }

      if (scale != 1.0F) {
         f.mulAxes(scale);
      }

      return f;
   }

   private static void axesAlong(VfxFrame f, float dx, float dy, float dz) {
      float l = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (l < 1.0E-5F) {
         dx = 0.0F;
         dy = 0.0F;
         dz = 1.0F;
      } else {
         dx /= l;
         dy /= l;
         dz /= l;
      }

      float ux = -dz;
      float uy = 0.0F;
      float uz = dx;
      float ul = (float)Math.sqrt(ux * ux + uz * uz);
      if (ul < 1.0E-5F) {
         ux = 1.0F;
         uz = 0.0F;
      } else {
         ux /= ul;
         uz /= ul;
      }

      f.setU(ux, uy, uz);
      f.setV(uy * dz - uz * dy, uz * dx - ux * dz, ux * dy - uy * dx);
   }

   private void quad(float[] a, int ca, float[] b, int cb, float[] c, int cc, float[] d, int cd) {
      if (this.vc == null || this.texturedPass) {
         return;
      }
      boolean halo = this.haloW > 0.0F;
      if (halo && !this.stroking) {
         return;
      }
      float k = this.gOpacity * this.lOpacity * (halo ? this.haloA : 1.0F);
      if (k <= 0.0F) {
         return;
      }
      if (k < 1.0F) {
         ca = VfxMath.fadeArgb(ca, k);
         cb = VfxMath.fadeArgb(cb, k);
         cc = VfxMath.fadeArgb(cc, k);
         cd = VfxMath.fadeArgb(cd, k);
      }

      if (this.wobAmp != 0.0F) {
         this.wob(a, this.qa);
         this.wob(b, this.qb);
         this.wob(c, this.qc);
         this.wob(d, this.qd);
         a = this.qa;
         b = this.qb;
         c = this.qc;
         d = this.qd;
      }

      this.vc.addVertex(this.m, a[0], a[1], a[2]).setColor(ca);
      this.vc.addVertex(this.m, b[0], b[1], b[2]).setColor(cb);
      this.vc.addVertex(this.m, c[0], c[1], c[2]).setColor(cc);
      this.vc.addVertex(this.m, d[0], d[1], d[2]).setColor(cd);
   }

   private void texTri(float[] a, float au, float av, int ca, float[] b, float bu, float bv, int cb, float[] c, float cu, float cv, int cc) {
      if (this.vc == null || this.haloW > 0.0F) {
         return;
      }
      float k = this.gOpacity * this.lOpacity;
      if (k <= 0.0F) {
         return;
      }
      if (k < 1.0F) {
         ca = VfxMath.fadeArgb(ca, k);
         cb = VfxMath.fadeArgb(cb, k);
         cc = VfxMath.fadeArgb(cc, k);
      }

      if (this.wobAmp != 0.0F) {
         this.wob(a, this.qa);
         this.wob(b, this.qb);
         this.wob(c, this.qc);
         a = this.qa;
         b = this.qb;
         c = this.qc;
      }

      this.vc.addVertex(this.m, a[0], a[1], a[2]).setUv(au, av).setColor(ca);
      this.vc.addVertex(this.m, b[0], b[1], b[2]).setUv(bu, bv).setColor(cb);
      this.vc.addVertex(this.m, c[0], c[1], c[2]).setUv(cu, cv).setColor(cc);
      this.vc.addVertex(this.m, c[0], c[1], c[2]).setUv(cu, cv).setColor(cc);
   }

   private void strokeQuad(float[] a, int ca, float[] b, int cb, float[] c, int cc, float[] d, int cd) {
      this.stroking = true;
      this.quad(a, ca, b, cb, c, cc, d, cd);
      this.stroking = false;
   }

   private void wob(float[] p, float[] out) {
      float k = this.wobScale;
      float ph = this.t * this.wobSpeed;
      float h = this.wobAmp * 0.5F;
      float x = p[0];
      float y = p[1];
      float z = p[2];
      out[0] = x + h * ((float)Math.sin(y * k * 1.31F + ph * 1.7F + 0.5F) + (float)Math.sin(z * k * 0.83F - ph * 1.1F + 2.1F));
      out[1] = y + h * ((float)Math.sin(z * k * 1.13F + ph * 1.3F + 1.7F) + (float)Math.sin(x * k * 0.91F - ph * 0.9F + 0.3F));
      out[2] = z + h * ((float)Math.sin(x * k * 1.27F + ph * 1.5F + 2.9F) + (float)Math.sin(y * k * 0.77F - ph * 1.2F + 1.1F));
   }

   private static boolean clear(int c) {
      return c >>> 24 == 0;
   }

   private void flat(VfxFrame f, float x0, float y0, float x1, float y1, float w0, float w1, int c0, int c1) {
      if (this.dashOn <= 0.0F || this.dashOff <= 0.0F) {
         this.flatPiece(f, x0, y0, x1, y1, w0, w1, c0, c1);
         return;
      }
      float dx = x1 - x0;
      float dy = y1 - y0;
      float len = (float)Math.sqrt(dx * dx + dy * dy) * f.scale;
      if (len < 1.0E-6F) {
         return;
      }
      float period = this.dashOn + this.dashOff;
      float s = 0.0F;

      for (int guard = 0; s < len && guard < 512; guard++) {
         float ph = VfxMath.mod(this.dashPos + s - this.dashShift, period);
         if (ph < this.dashOn) {
            float e = Math.min(len, s + this.dashOn - ph);
            float k0 = s / len;
            float k1 = e / len;
            if (e - s > 1.0E-4F) {
               this.flatPiece(
                  f,
                  VfxMath.lerp(x0, x1, k0),
                  VfxMath.lerp(y0, y1, k0),
                  VfxMath.lerp(x0, x1, k1),
                  VfxMath.lerp(y0, y1, k1),
                  VfxMath.lerp(w0, w1, k0),
                  VfxMath.lerp(w0, w1, k1),
                  VfxMath.lerpArgb(c0, c1, k0),
                  VfxMath.lerpArgb(c0, c1, k1)
               );
            }

            s = Math.max(e, s + 1.0E-4F);
         } else {
            s = Math.max(s + period - ph, s + 1.0E-4F);
         }
      }

      this.dashPos += len;
   }

   private void flatPiece(VfxFrame f, float x0, float y0, float x1, float y1, float w0, float w1, int c0, int c1) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float l = (float)Math.sqrt(dx * dx + dy * dy);
      if (l < 1.0E-6F) {
         return;
      }
      float nx = -dy / l;
      float ny = dx / l;
      if (this.haloW > 0.0F) {
         float h0 = w0 * this.haloW * 0.5F;
         float h1 = w1 * this.haloW * 0.5F;
         int e0 = VfxMath.fadeArgb(c0, 0.0F);
         int e1 = VfxMath.fadeArgb(c1, 0.0F);
         f.p(x0 - nx * h0, y0 - ny * h0, this.pa);
         f.p(x1 - nx * h1, y1 - ny * h1, this.pb);
         f.p(x1, y1, this.pc);
         f.p(x0, y0, this.pd);
         this.strokeQuad(this.pa, e0, this.pb, e1, this.pc, c1, this.pd, c0);
         f.p(x0, y0, this.pa);
         f.p(x1, y1, this.pb);
         f.p(x1 + nx * h1, y1 + ny * h1, this.pc);
         f.p(x0 + nx * h0, y0 + ny * h0, this.pd);
         this.strokeQuad(this.pa, c0, this.pb, c1, this.pc, e1, this.pd, e0);
         return;
      }
      float h0 = w0 * 0.5F;
      float h1 = w1 * 0.5F;
      f.p(x0 - nx * h0, y0 - ny * h0, this.pa);
      f.p(x1 - nx * h1, y1 - ny * h1, this.pb);
      f.p(x1 + nx * h1, y1 + ny * h1, this.pc);
      f.p(x0 + nx * h0, y0 + ny * h0, this.pd);
      this.strokeQuad(this.pa, c0, this.pb, c1, this.pc, c1, this.pd, c0);
   }

   private void ribbon(float ax, float ay, float az, float bx, float by, float bz, float wa, float wb, int ca, int cb) {
      if (this.dashOn <= 0.0F || this.dashOff <= 0.0F) {
         this.ribbonPiece(ax, ay, az, bx, by, bz, wa, wb, ca, cb);
         return;
      }
      float dx = bx - ax;
      float dy = by - ay;
      float dz = bz - az;
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 1.0E-6F) {
         return;
      }
      float period = this.dashOn + this.dashOff;
      float s = 0.0F;

      for (int guard = 0; s < len && guard < 512; guard++) {
         float ph = VfxMath.mod(this.dashPos + s - this.dashShift, period);
         if (ph < this.dashOn) {
            float e = Math.min(len, s + this.dashOn - ph);
            float k0 = s / len;
            float k1 = e / len;
            if (e - s > 1.0E-4F) {
               this.ribbonPiece(
                  ax + dx * k0,
                  ay + dy * k0,
                  az + dz * k0,
                  ax + dx * k1,
                  ay + dy * k1,
                  az + dz * k1,
                  VfxMath.lerp(wa, wb, k0),
                  VfxMath.lerp(wa, wb, k1),
                  VfxMath.lerpArgb(ca, cb, k0),
                  VfxMath.lerpArgb(ca, cb, k1)
               );
            }

            s = Math.max(e, s + 1.0E-4F);
         } else {
            s = Math.max(s + period - ph, s + 1.0E-4F);
         }
      }

      this.dashPos += len;
   }

   private void ribbonPiece(float ax, float ay, float az, float bx, float by, float bz, float wa, float wb, int ca, int cb) {
      float dx = bx - ax;
      float dy = by - ay;
      float dz = bz - az;
      float mx = (ax + bx) * 0.5F;
      float my = (ay + by) * 0.5F;
      float mz = (az + bz) * 0.5F;
      float tx = this.cx - mx;
      float ty = this.cy - my;
      float tz = this.cz - mz;
      float sx = dy * tz - dz * ty;
      float sy = dz * tx - dx * tz;
      float sz = dx * ty - dy * tx;
      float l = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (l < 1.0E-7F) {
         return;
      }
      sx /= l;
      sy /= l;
      sz /= l;
      if (this.haloW > 0.0F) {
         float ha = wa * this.haloW * 0.5F;
         float hb = wb * this.haloW * 0.5F;
         int ea = VfxMath.fadeArgb(ca, 0.0F);
         int eb = VfxMath.fadeArgb(cb, 0.0F);
         this.pa[0] = ax - sx * ha;
         this.pa[1] = ay - sy * ha;
         this.pa[2] = az - sz * ha;
         this.pb[0] = bx - sx * hb;
         this.pb[1] = by - sy * hb;
         this.pb[2] = bz - sz * hb;
         this.pc[0] = bx;
         this.pc[1] = by;
         this.pc[2] = bz;
         this.pd[0] = ax;
         this.pd[1] = ay;
         this.pd[2] = az;
         this.strokeQuad(this.pa, ea, this.pb, eb, this.pc, cb, this.pd, ca);
         this.pa[0] = ax;
         this.pa[1] = ay;
         this.pa[2] = az;
         this.pb[0] = bx;
         this.pb[1] = by;
         this.pb[2] = bz;
         this.pc[0] = bx + sx * hb;
         this.pc[1] = by + sy * hb;
         this.pc[2] = bz + sz * hb;
         this.pd[0] = ax + sx * ha;
         this.pd[1] = ay + sy * ha;
         this.pd[2] = az + sz * ha;
         this.strokeQuad(this.pa, ca, this.pb, cb, this.pc, eb, this.pd, ea);
         return;
      }
      float ha = wa * 0.5F;
      float hb = wb * 0.5F;
      this.pa[0] = ax - sx * ha;
      this.pa[1] = ay - sy * ha;
      this.pa[2] = az - sz * ha;
      this.pb[0] = bx - sx * hb;
      this.pb[1] = by - sy * hb;
      this.pb[2] = bz - sz * hb;
      this.pc[0] = bx + sx * hb;
      this.pc[1] = by + sy * hb;
      this.pc[2] = bz + sz * hb;
      this.pd[0] = ax + sx * ha;
      this.pd[1] = ay + sy * ha;
      this.pd[2] = az + sz * ha;
      this.strokeQuad(this.pa, ca, this.pb, cb, this.pc, cb, this.pd, ca);
   }

   private boolean facing(float x, float y, float z) {
      float vx = this.cx - x;
      float vy = this.cy - y;
      float vz = this.cz - z;
      float l = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
      if (l < 1.0E-5F) {
         return false;
      }
      vx /= l;
      vy /= l;
      vz /= l;
      float rx = -vz;
      float rz = vx;
      float rl = (float)Math.sqrt(rx * rx + rz * rz);
      if (rl < 1.0E-5F) {
         rx = 1.0F;
         rz = 0.0F;
      } else {
         rx /= rl;
         rz /= rl;
      }

      this.fRx = rx;
      this.fRz = rz;
      this.fUx = -rz * vy;
      this.fUy = rz * vx - rx * vz;
      this.fUz = rx * vy;
      return true;
   }

   private void facingPoint(float x, float y, float z, float a, float b, float[] out) {
      out[0] = x + this.fRx * a + this.fUx * b;
      out[1] = y + this.fUy * b;
      out[2] = z + this.fRz * a + this.fUz * b;
   }

   private void sprite(float x, float y, float z, float r, int col) {
      if (r <= 0.0F || clear(col)) {
         return;
      }
      if (!this.facing(x, y, z)) {
         return;
      }
      int rim = VfxMath.fadeArgb(col, 0.0F);
      this.pa[0] = x;
      this.pa[1] = y;
      this.pa[2] = z;
      int seg = 16;

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         this.facingPoint(x, y, z, (float)Math.cos(a1) * r, (float)Math.sin(a1) * r, this.pc);
         this.facingPoint(x, y, z, (float)Math.cos(a0) * r, (float)Math.sin(a0) * r, this.pd);
         this.quad(this.pa, col, this.pa, col, this.pc, rim, this.pd, rim);
      }
   }

   private void facingBand(float x, float y, float z, float r0, float r1, int c0, int c1) {
      if (r1 <= r0 || clear(c0) && clear(c1)) {
         return;
      }
      int seg = 24;

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         float co0 = (float)Math.cos(a0);
         float si0 = (float)Math.sin(a0);
         float co1 = (float)Math.cos(a1);
         float si1 = (float)Math.sin(a1);
         this.facingPoint(x, y, z, co0 * r0, si0 * r0, this.pa);
         this.facingPoint(x, y, z, co1 * r0, si1 * r0, this.pb);
         this.facingPoint(x, y, z, co1 * r1, si1 * r1, this.pc);
         this.facingPoint(x, y, z, co0 * r1, si0 * r1, this.pd);
         this.quad(this.pa, c0, this.pb, c0, this.pc, c1, this.pd, c1);
      }
   }

   public void ring(VfxFrame f, float r, float w, float start, float sweep, float segments, float soft, int colA, int colB) {
      if (r <= 0.0F || w <= 0.0F || clear(colA) && clear(colB)) {
         return;
      }
      if (this.haloW > 0.0F) {
         w *= this.haloW;
         soft = 1.0F;
      }

      int seg = Math.max(1, Math.min(512, this.count(segments)));
      float rin = Math.max(0.0F, r - w * 0.5F);
      float rout = r + w * 0.5F;
      float edge = 1.0F - VfxMath.saturate(soft);
      boolean dashed = this.dashOn > 0.0F && this.dashOff > 0.0F;
      float arc = Math.abs(sweep) * (float) (Math.PI / 180.0) * r * f.scale;
      float period = this.dashOn + this.dashOff;
      this.stroking = true;

      for (int i = 0; i < seg; i++) {
         if (dashed && VfxMath.mod(this.dashPos + arc * (i + 0.5F) / seg - this.dashShift, period) >= this.dashOn) {
            continue;
         }
         float k0 = (float)i / seg;
         float k1 = (float)(i + 1) / seg;
         float a0 = (start + sweep * k0) * (float) (Math.PI / 180.0);
         float a1 = (start + sweep * k1) * (float) (Math.PI / 180.0);
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         int col0 = VfxMath.lerpArgb(colA, colB, k0);
         int col1 = VfxMath.lerpArgb(colA, colB, k1);
         if (soft <= 0.0F) {
            f.p(c0 * rin, s0 * rin, this.pa);
            f.p(c1 * rin, s1 * rin, this.pb);
            f.p(c1 * rout, s1 * rout, this.pc);
            f.p(c0 * rout, s0 * rout, this.pd);
            this.quad(this.pa, col0, this.pb, col1, this.pc, col1, this.pd, col0);
         } else {
            int e0 = VfxMath.fadeArgb(col0, edge);
            int e1 = VfxMath.fadeArgb(col1, edge);
            f.p(c0 * rin, s0 * rin, this.pa);
            f.p(c1 * rin, s1 * rin, this.pb);
            f.p(c1 * r, s1 * r, this.pc);
            f.p(c0 * r, s0 * r, this.pd);
            this.quad(this.pa, e0, this.pb, e1, this.pc, col1, this.pd, col0);
            f.p(c0 * r, s0 * r, this.pa);
            f.p(c1 * r, s1 * r, this.pb);
            f.p(c1 * rout, s1 * rout, this.pc);
            f.p(c0 * rout, s0 * rout, this.pd);
            this.quad(this.pa, col0, this.pb, col1, this.pc, e1, this.pd, e0);
         }
      }

      this.stroking = false;
      if (dashed) {
         this.dashPos += arc;
      }
   }

   public void disc(VfxFrame f, float r, float segments, int colCenter, int colEdge) {
      if (r <= 0.0F || clear(colCenter) && clear(colEdge)) {
         return;
      }
      int seg = Math.max(3, Math.min(512, this.count(segments)));
      f.p(0.0F, 0.0F, this.pa);

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         f.p((float)Math.cos(a1) * r, (float)Math.sin(a1) * r, this.pc);
         f.p((float)Math.cos(a0) * r, (float)Math.sin(a0) * r, this.pd);
         this.quad(this.pa, colCenter, this.pa, colCenter, this.pc, colEdge, this.pd, colEdge);
      }
   }

   public void polygon(VfxFrame f, float r, float sides, float step, float rotation, float w, int col) {
      if (r <= 0.0F || clear(col)) {
         return;
      }
      int n = Math.max(2, Math.min(256, this.count(sides)));
      int s = Math.max(1, this.count(step));

      for (int i = 0; i < n; i++) {
         float a0 = (rotation + 360.0F * i / n) * (float) (Math.PI / 180.0);
         float a1 = (rotation + 360.0F * ((i + s) % n) / n) * (float) (Math.PI / 180.0);
         this.flat(f, (float)Math.cos(a0) * r, (float)Math.sin(a0) * r, (float)Math.cos(a1) * r, (float)Math.sin(a1) * r, w, w, col, col);
      }
   }

   public void rect(VfxFrame f, float w, float h, int colBottom, int colTop) {
      if (w <= 0.0F || h <= 0.0F || clear(colBottom) && clear(colTop)) {
         return;
      }
      float x = w * 0.5F;
      float y = h * 0.5F;
      f.p(-x, -y, this.pa);
      f.p(x, -y, this.pb);
      f.p(x, y, this.pc);
      f.p(-x, y, this.pd);
      this.quad(this.pa, colBottom, this.pb, colBottom, this.pc, colTop, this.pd, colTop);
   }

   public void stroke(VfxFrame f, float x0, float y0, float x1, float y1, float w, int col0, int col1) {
      if (w <= 0.0F || clear(col0) && clear(col1)) {
         return;
      }
      this.flat(f, x0, y0, x1, y1, w, w, col0, col1);
   }

   public void rune(VfxFrame f, float x, float y, float size, float rotation, float seed, float w, int col) {
      if (size <= 0.0F || clear(col)) {
         return;
      }
      int s = (int)Math.floor(seed);
      int strokes = 3 + (int)(VfxMath.ihash(s * 7 + 1) * 2.0F);
      int prev = (int)(VfxMath.ihash(s * 7 + 2) * 9.0F) % 9;
      float sx = size * 0.31F;
      float sy = size * 0.5F;
      float a = rotation * (float) (Math.PI / 180.0);
      float ca = (float)Math.cos(a);
      float sa = (float)Math.sin(a);

      for (int k = 0; k < strokes; k++) {
         int next = (int)(VfxMath.ihash(s * 31 + k * 7 + 3) * 9.0F) % 9;
         if (next == prev) {
            next = (next + 4) % 9;
         }

         int from = VfxMath.ihash(s * 31 + k * 7 + 4) > 0.35F ? prev : (int)(VfxMath.ihash(s * 31 + k * 7 + 5) * 9.0F) % 9;
         if (from == next) {
            from = (from + 2) % 9;
         }

         float gx0 = GX[from] * sx;
         float gy0 = -GY[from] * sy;
         float gx1 = GX[next] * sx;
         float gy1 = -GY[next] * sy;
         this.flat(f, x + gx0 * ca - gy0 * sa, y + gx0 * sa + gy0 * ca, x + gx1 * ca - gy1 * sa, y + gx1 * sa + gy1 * ca, w, w, col, col);
         prev = next;
      }
   }

   public void runeCircle(VfxFrame f, float r, float count, float size, float rotation, float seed, float w, float fill, int col) {
      if (r <= 0.0F || clear(col)) {
         return;
      }
      int n = Math.min(512, this.count(count));
      float shown = n * VfxMath.saturate(fill);

      for (int i = 0; i < n; i++) {
         if (i >= shown) {
            break;
         }
         float a = rotation + 360.0F * i / n;
         float ar = a * (float) (Math.PI / 180.0);
         this.rune(f, (float)Math.cos(ar) * r, (float)Math.sin(ar) * r, size, a - 90.0F, seed + i * 7, w, col);
      }
   }

   public void diagram(VfxFrame f, float r, float points, float rotation, float seed, float draw, float w, int col) {
      if (r <= 0.0F || clear(col)) {
         return;
      }
      int seg = Math.max(24, Math.min(160, (int)(r * 16.0F)));
      float lw = Math.max(0.02F, r * 0.012F) * (w <= 0.0F ? 1.0F : w);
      float sweep = 360.0F * VfxMath.smooth(0.0F, 0.6F, draw);
      int core = VfxMath.fadeArgb(VfxMath.lightenArgb(col, 0.6F), 0.8F);
      int dim = VfxMath.fadeArgb(col, 0.55F);
      this.ring(f, r, lw * 1.6F, rotation, sweep, seg, 0.0F, core, core);
      this.ring(f, r * 0.94F, lw, rotation, sweep, seg, 0.0F, col, col);
      this.ring(f, r * 0.78F, lw, -rotation, sweep, seg, 0.0F, dim, dim);
      int haze = VfxMath.fadeArgb(col, 0.18F);
      this.ring(f, r * 0.94F, lw * 7.0F, rotation, sweep, seg, 1.0F, haze, haze);
      int runes = Math.max(8, (int)(r * 5.5F));
      this.runeCircle(f, r * 0.86F, runes, r * 0.09F, rotation * 1.3F, seed, lw * 0.9F, VfxMath.smooth(0.15F, 0.85F, draw), col);
      int ticks = runes * 2;
      float shown = ticks * VfxMath.smooth(0.1F, 0.7F, draw);

      for (int i = 0; i < ticks; i++) {
         if (i > shown) {
            break;
         }
         float a = (rotation + 360.0F * i / ticks) * (float) (Math.PI / 180.0);
         float len = i % 4 == 0 ? 0.07F : 0.035F;
         float c = (float)Math.cos(a);
         float s = (float)Math.sin(a);
         this.flat(f, c * r, s * r, c * r * (1.0F + len), s * r * (1.0F + len), lw, lw, dim, dim);
      }

      float star = VfxMath.smooth(0.4F, 1.0F, draw);
      int np = this.count(points);
      if (star > 0.0F && np >= 3) {
         int step = np >= 5 ? 2 : 1;
         float r2 = r * 0.78F;

         for (int i = 0; i < np; i++) {
            float a0 = (-rotation * 0.7F + 360.0F * i / np) * (float) (Math.PI / 180.0);
            float a1 = (-rotation * 0.7F + 360.0F * ((i + step) % np) / np) * (float) (Math.PI / 180.0);
            float x0 = (float)Math.cos(a0) * r2;
            float y0 = (float)Math.sin(a0) * r2;
            float x1 = VfxMath.lerp(x0, (float)Math.cos(a1) * r2, star);
            float y1 = VfxMath.lerp(y0, (float)Math.sin(a1) * r2, star);
            this.flat(f, x0, y0, x1, y1, lw, lw, col, col);
         }

         int inner = VfxMath.fadeArgb(col, 0.8F * star);
         this.ring(f, r * 0.32F, lw, rotation * 2.0F, 360.0F, seg / 2.0F, 0.0F, inner, inner);
      }
   }

   public void eyeMark(VfxFrame f, float w, float h, float open, float look, int col, int colIris) {
      if (w <= 0.0F || clear(col)) {
         return;
      }
      int seg = 20;
      float hw = w * 0.5F;
      float oh = h * 0.5F * Math.max(0.04F, open);
      float lw = Math.max(0.02F, w * 0.0175F);

      for (int s = -1; s <= 1; s += 2) {
         for (int i = 0; i < seg; i++) {
            float t0 = (float)i / seg;
            float t1 = (float)(i + 1) / seg;
            this.flat(
               f,
               (t0 * 2.0F - 1.0F) * hw,
               s * (float)Math.sin(t0 * (float) Math.PI) * oh,
               (t1 * 2.0F - 1.0F) * hw,
               s * (float)Math.sin(t1 * (float) Math.PI) * oh,
               lw,
               lw,
               col,
               col
            );
         }
      }

      if (open < 0.15F) {
         return;
      }
      float ir = Math.min(oh * 0.85F, h * 0.35F);
      VfxFrame iris = f.copy();
      f.p(look * hw * 0.35F, 0.0F, this.pa);
      iris.ox = this.pa[0];
      iris.oy = this.pa[1];
      iris.oz = this.pa[2];
      this.disc(iris, ir, 20.0F, VfxMath.fadeArgb(colIris, 0.55F), VfxMath.fadeArgb(colIris, 0.15F));
      int core = VfxMath.lightenArgb(col, 0.6F);
      this.ring(iris, ir, lw, 0.0F, 360.0F, 20.0F, 0.0F, core, core);
      this.disc(iris, ir * 0.38F, 12.0F, core, VfxMath.fadeArgb(core, 0.6F));
   }

   public void brackets(VfxFrame f, float w, float h, float len, float lineW, int col) {
      if (clear(col)) {
         return;
      }
      float hw = w * 0.5F;
      float hh = h * 0.5F;

      for (int sx = -1; sx <= 1; sx += 2) {
         for (int sy = -1; sy <= 1; sy += 2) {
            float x = sx * hw;
            float y = sy * hh;
            this.flat(f, x, y, x - sx * len, y, lineW, lineW, col, col);
            this.flat(f, x, y, x, y - sy * len, lineW, lineW, col, col);
         }
      }
   }

   public void sparkle(VfxFrame f, float size, float rotation, int col) {
      if (size <= 0.0F || clear(col)) {
         return;
      }
      int tip = VfxMath.fadeArgb(col, 0.0F);
      f.p(0.0F, 0.0F, this.pa);

      for (int k = 0; k < 4; k++) {
         float a = (rotation + k * 90) * (float) (Math.PI / 180.0);
         f.p((float)Math.cos(a + 0.5F) * size * 0.16F, (float)Math.sin(a + 0.5F) * size * 0.16F, this.pb);
         f.p((float)Math.cos(a) * size, (float)Math.sin(a) * size, this.pc);
         f.p((float)Math.cos(a - 0.5F) * size * 0.16F, (float)Math.sin(a - 0.5F) * size * 0.16F, this.pd);
         this.quad(this.pa, col, this.pb, col, this.pc, tip, this.pd, col);
      }
   }

   public void glow(VfxFrame f, float x, float y, float z, float size, int col) {
      f.p3(x, y, z, this.pb);
      this.sprite(this.pb[0], this.pb[1], this.pb[2], size * f.scale, col);
   }

   public void line(VfxFrame f, float x0, float y0, float z0, float x1, float y1, float z1, float w, int col0, int col1) {
      if (w <= 0.0F || clear(col0) && clear(col1)) {
         return;
      }
      float[] a = new float[3];
      float[] b = new float[3];
      f.p3(x0, y0, z0, a);
      f.p3(x1, y1, z1, b);
      this.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], w * f.scale, w * f.scale, col0, col1);
   }

   public void pathBegin() {
      this.hasPrev = false;
   }

   public void pathTo(VfxFrame f, float x, float y, float z, float w, int col) {
      float[] p = new float[3];
      f.p3(x, y, z, p);
      float ws = w * f.scale;
      if (this.hasPrev && (!clear(this.prevC) || !clear(col))) {
         this.ribbon(this.prevX, this.prevY, this.prevZ, p[0], p[1], p[2], this.prevW, ws, this.prevC, col);
      }

      this.hasPrev = true;
      this.prevX = p[0];
      this.prevY = p[1];
      this.prevZ = p[2];
      this.prevW = ws;
      this.prevC = col;
   }

   void record(float tick, double x, double y, double z) {
      int k = (int)Math.floor(tick);
      if (this.histLast == Integer.MIN_VALUE || k < this.histLast || k - this.histLast > 256) {
         this.histFirst = this.histLast = k;
         this.putHist(k, x, y, z);
         return;
      }
      if (k == this.histLast) {
         return;
      }
      int i0 = Math.floorMod(this.histLast, 256);
      double lx = this.hx[i0];
      double ly = this.hy[i0];
      double lz = this.hz[i0];

      for (int j = this.histLast + 1; j <= k; j++) {
         double a = (double)(j - this.histLast) / (k - this.histLast);
         this.putHist(j, lx + (x - lx) * a, ly + (y - ly) * a, lz + (z - lz) * a);
      }

      this.histLast = k;
      this.histFirst = Math.max(this.histFirst, this.histLast - 256 + 1);
   }

   private void putHist(int k, double x, double y, double z) {
      int i = Math.floorMod(k, 256);
      this.hx[i] = x;
      this.hy[i] = y;
      this.hz[i] = z;
   }

   public void past(float age, float[] out) {
      out[0] = 0.0F;
      out[1] = 0.0F;
      out[2] = 0.0F;
      if (this.histLast == Integer.MIN_VALUE || age <= 0.0F) {
         return;
      }
      float when = this.t - age;
      double x;
      double y;
      double z;
      if (when >= this.histLast) {
         int i = Math.floorMod(this.histLast, 256);
         float span = this.t - this.histLast;
         double a = span <= 1.0E-4F ? 1.0 : (when - this.histLast) / span;
         x = this.hx[i] + (this.worldX - this.hx[i]) * a;
         y = this.hy[i] + (this.worldY - this.hy[i]) * a;
         z = this.hz[i] + (this.worldZ - this.hz[i]) * a;
      } else if (when <= this.histFirst) {
         int i = Math.floorMod(this.histFirst, 256);
         x = this.hx[i];
         y = this.hy[i];
         z = this.hz[i];
      } else {
         int k = (int)Math.floor(when);
         double a = when - k;
         int i = Math.floorMod(k, 256);
         int j = Math.floorMod(k + 1, 256);
         x = this.hx[i] + (this.hx[j] - this.hx[i]) * a;
         y = this.hy[i] + (this.hy[j] - this.hy[i]) * a;
         z = this.hz[i] + (this.hz[j] - this.hz[i]) * a;
      }

      out[0] = (float)(x - this.worldX);
      out[1] = (float)(y - this.worldY);
      out[2] = (float)(z - this.worldZ);
   }

   public void trail(VfxFrame f, float length, float samples, float w, float taper, int colHead, int colTail) {
      int m = Math.max(1, Math.min(256, this.count(samples)));
      float[] o = this.tp;
      boolean has = false;
      float lx = 0.0F;
      float ly = 0.0F;
      float lz = 0.0F;
      float lw = 0.0F;
      int lc = 0;

      for (int k = 0; k <= m; k++) {
         float s = (float)k / m;
         this.past(length * s, o);
         float x = f.ox + o[0];
         float y = f.oy + o[1];
         float z = f.oz + o[2];
         float ws = w * f.scale * Math.max(0.0F, 1.0F - taper * s);
         int col = VfxMath.lerpArgb(colHead, colTail, s);
         if (has) {
            float dx = x - lx;
            float dy = y - ly;
            float dz = z - lz;
            if (dx * dx + dy * dy + dz * dz < 1.0E-6F) {
               continue;
            }

            if (!clear(lc) || !clear(col)) {
               this.ribbon(lx, ly, lz, x, y, z, lw, ws, lc, col);
            }
         }

         has = true;
         lx = x;
         ly = y;
         lz = z;
         lw = ws;
         lc = col;
      }
   }

   public void bolt(
      VfxFrame f, float x0, float y0, float z0, float x1, float y1, float z1, float segments, float jag, float w, float seed, int colCore, int colGlow
   ) {
      int n = Math.max(1, Math.min(128, this.count(segments)));
      float[] a = new float[3];
      float[] b = new float[3];
      f.p3(x0, y0, z0, a);
      f.p3(x1, y1, z1, b);
      float dx = b[0] - a[0];
      float dy = b[1] - a[1];
      float dz = b[2] - a[2];
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 1.0E-5F) {
         return;
      }
      float ux;
      float uy;
      float uz;
      if (Math.abs(dy) > 0.9F * len) {
         ux = 0.0F;
         uy = dz;
         uz = -dy;
      } else {
         ux = -dz;
         uy = 0.0F;
         uz = dx;
      }

      float ul = (float)Math.sqrt(ux * ux + uy * uy + uz * uz);
      ux /= ul;
      uy /= ul;
      uz /= ul;
      float vx = (dy * uz - dz * uy) / len;
      float vy = (dz * ux - dx * uz) / len;
      float vz = (dx * uy - dy * ux) / len;
      float amp = jag * f.scale;
      float[] px = new float[n + 1];
      float[] py = new float[n + 1];
      float[] pz = new float[n + 1];

      for (int i = 0; i <= n; i++) {
         float k = (float)i / n;
         float env = (float)Math.sin(k * (float) Math.PI);
         float ou = (VfxMath.hash(seed + i * 3.17F) - 0.5F) * 2.0F * amp * env;
         float ov = (VfxMath.hash(seed + i * 5.71F + 1.3F) - 0.5F) * 2.0F * amp * env;
         px[i] = a[0] + dx * k + ux * ou + vx * ov;
         py[i] = a[1] + dy * k + uy * ou + vy * ov;
         pz[i] = a[2] + dz * k + uz * ou + vz * ov;
      }

      float ws = w * f.scale;

      for (int pass = 0; pass < 2; pass++) {
         int col = pass == 0 ? colGlow : colCore;
         if (clear(col)) {
            continue;
         }
         float wide = pass == 0 ? ws * 5.0F : ws;

         for (int i = 0; i < n; i++) {
            float t0 = 1.0F - 0.6F * i / n;
            float t1 = 1.0F - 0.6F * (i + 1) / n;
            this.ribbon(px[i], py[i], pz[i], px[i + 1], py[i + 1], pz[i + 1], wide * t0, wide * t1, col, col);
         }
      }
   }

   public void curtain(VfxFrame f, float r, float h, float segments, float noise, float flow, int colBottom, int colTop) {
      if (r <= 0.0F || h == 0.0F || clear(colBottom) && clear(colTop)) {
         return;
      }
      int seg = Math.max(3, Math.min(512, this.count(segments)));
      float nz = VfxMath.saturate(noise);
      float[] k = new float[seg + 1];

      for (int i = 0; i <= seg; i++) {
         float a = (float) (Math.PI * 2) * i / seg;
         k[i] = nz <= 0.0F ? 1.0F : 1.0F - nz + nz * VfxMath.noise2((float)Math.cos(a) * 3.0F + flow, (float)Math.sin(a) * 3.0F + flow * 0.7F);
      }

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         float c0 = (float)Math.cos(a0) * r;
         float s0 = (float)Math.sin(a0) * r;
         float c1 = (float)Math.cos(a1) * r;
         float s1 = (float)Math.sin(a1) * r;
         f.p3(c0, 0.0F, s0, this.pa);
         f.p3(c1, 0.0F, s1, this.pb);
         f.p3(c1, h, s1, this.pc);
         f.p3(c0, h, s0, this.pd);
         this.quad(
            this.pa,
            VfxMath.fadeArgb(colBottom, k[i]),
            this.pb,
            VfxMath.fadeArgb(colBottom, k[i + 1]),
            this.pc,
            VfxMath.fadeArgb(colTop, k[i + 1]),
            this.pd,
            VfxMath.fadeArgb(colTop, k[i])
         );
      }
   }

   public void runeBand(VfxFrame f, float r, float y, float count, float size, float rotation, float seed, float w, float fill, int col) {
      if (r <= 0.0F || clear(col)) {
         return;
      }
      int n = Math.min(512, this.count(count));
      float shown = n * VfxMath.saturate(fill);
      float[] c = new float[3];

      for (int i = 0; i < n; i++) {
         if (i >= shown) {
            break;
         }
         float a = (rotation + 360.0F * i / n) * (float) (Math.PI / 180.0);
         float ca = (float)Math.cos(a);
         float sa = (float)Math.sin(a);
         f.p3(ca * r, y, sa * r, c);
         VfxFrame g = new VfxFrame();
         g.ox = c[0];
         g.oy = c[1];
         g.oz = c[2];
         g.setU(f.ux * -sa + f.vx * ca, f.uy * -sa + f.vy * ca, f.uz * -sa + f.vz * ca);
         g.setV(f.wx, f.wy, f.wz);
         g.updateW();
         this.rune(g, 0.0F, 0.0F, size, 0.0F, seed + i * 7, w * f.scale, col);
      }
   }

   public void dome(VfxFrame f, float r, float meridians, float parallels, float draw, float w, float rotation, float sphere, int col) {
      if (r <= 0.0F || clear(col) || draw <= 0.0F) {
         return;
      }
      int mer = Math.min(256, this.count(meridians));
      int par = Math.min(128, this.count(parallels));
      boolean full = sphere > 0.5F;
      float lat0 = full ? -90.0F : 0.0F;
      int steps = full ? 32 : 16;
      float d = VfxMath.saturate(draw);
      float ws = w * f.scale;
      float[] a = new float[3];
      float[] b = new float[3];

      for (int i = 0; i < mer; i++) {
         float az = (rotation + 360.0F * i / mer) * (float) (Math.PI / 180.0);
         float ca = (float)Math.cos(az);
         float sa = (float)Math.sin(az);
         float reach = steps * d;

         for (int s = 0; s < steps; s++) {
            if (s >= reach) {
               break;
            }
            float k0 = (float)s / steps;
            float k1 = Math.min(reach, (float)(s + 1)) / steps;
            float l0 = (lat0 + (90.0F - lat0) * k0) * (float) (Math.PI / 180.0);
            float l1 = (lat0 + (90.0F - lat0) * k1) * (float) (Math.PI / 180.0);
            f.p3(ca * (float)Math.cos(l0) * r, (float)Math.sin(l0) * r, sa * (float)Math.cos(l0) * r, a);
            f.p3(ca * (float)Math.cos(l1) * r, (float)Math.sin(l1) * r, sa * (float)Math.cos(l1) * r, b);
            this.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], ws, ws, col, col);
         }
      }

      for (int k = 1; k <= par; k++) {
         float frac = (float)k / (par + 1);
         if (frac > d) {
            break;
         }

         float lat = (lat0 + (90.0F - lat0) * frac) * (float) (Math.PI / 180.0);
         float rr = (float)Math.cos(lat) * r;
         float y = (float)Math.sin(lat) * r;
         int seg = 48;

         for (int s = 0; s < seg; s++) {
            float a0 = rotation * (float) (Math.PI / 180.0) + (float) (Math.PI * 2) * s / seg;
            float a1 = rotation * (float) (Math.PI / 180.0) + (float) (Math.PI * 2) * (s + 1) / seg;
            f.p3((float)Math.cos(a0) * rr, y, (float)Math.sin(a0) * rr, a);
            f.p3((float)Math.cos(a1) * rr, y, (float)Math.sin(a1) * rr, b);
            this.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], ws, ws, col, col);
         }
      }
   }

   public void prism(VfxFrame f, float sides, float r0, float r1, float h, float rotation, int colBottom, int colTop, float edgeW, int colEdge) {
      int n = Math.max(3, Math.min(128, this.count(sides)));
      float[] a = new float[3];
      float[] b = new float[3];
      boolean faces = !clear(colBottom) || !clear(colTop);
      boolean edges = edgeW > 0.0F && !clear(colEdge);
      float ws = edgeW * f.scale;

      for (int i = 0; i < n; i++) {
         float a0 = (rotation + 360.0F * i / n) * (float) (Math.PI / 180.0);
         float a1 = (rotation + 360.0F * (i + 1) / n) * (float) (Math.PI / 180.0);
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         if (faces) {
            f.p3(c0 * r0, 0.0F, s0 * r0, this.pa);
            f.p3(c1 * r0, 0.0F, s1 * r0, this.pb);
            f.p3(c1 * r1, h, s1 * r1, this.pc);
            f.p3(c0 * r1, h, s0 * r1, this.pd);
            this.quad(this.pa, colBottom, this.pb, colBottom, this.pc, colTop, this.pd, colTop);
         }

         if (edges) {
            f.p3(c0 * r0, 0.0F, s0 * r0, a);
            f.p3(c0 * r1, h, s0 * r1, b);
            this.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], ws, ws, colEdge, colEdge);
            f.p3(c1 * r0, 0.0F, s1 * r0, b);
            this.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], ws, ws, colEdge, colEdge);
            f.p3(c0 * r1, h, s0 * r1, a);
            f.p3(c1 * r1, h, s1 * r1, b);
            this.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], ws, ws, colEdge, colEdge);
         }
      }
   }

   public void motes(VfxFrame f, float count, float radius, float h, float speed, float size, float seed, int col) {
      if (clear(col) || size <= 0.0F) {
         return;
      }
      int n = Math.min(2048, this.count(count));
      float[] p = new float[3];
      float sp = Math.abs(speed);

      for (int i = 0; i < n; i++) {
         float s = seed + i * 3.71F;
         float lifeK = VfxMath.fract(this.t * sp * (0.6F + 0.8F * VfxMath.hash(s + 1.0F)) + VfxMath.hash(s + 2.0F));
         float y = speed >= 0.0F ? lifeK * h : (1.0F - lifeK) * h;
         float a = VfxMath.hash(s) * (float) (Math.PI * 2) + lifeK * 1.4F;
         float rr = radius * VfxMath.sqrt(VfxMath.hash(s + 3.0F));
         f.p3((float)Math.cos(a) * rr, y, (float)Math.sin(a) * rr, p);
         this.sprite(
            p[0], p[1], p[2], size * f.scale * (0.6F + 0.6F * VfxMath.hash(s + 4.0F)), VfxMath.fadeArgb(col, (float)Math.sin(lifeK * (float) Math.PI))
         );
      }
   }

   public void rays(VfxFrame f, float count, float r0, float r1, float w, float taper, float jitter, float rotation, float seed, int colIn, int colOut) {
      int n = Math.min(512, this.count(count));
      if (n == 0 || w <= 0.0F || clear(colIn) && clear(colOut)) {
         return;
      }
      float jit = VfxMath.saturate(jitter);
      float tp = VfxMath.saturate(taper);

      for (int i = 0; i < n; i++) {
         float s = seed + i * 1.93F;
         float a = (rotation + (i + (VfxMath.hash(s) - 0.5F) * jit) * 360.0F / n) * (float) (Math.PI / 180.0);
         float len = r1 - (r1 - r0) * jit * VfxMath.hash(s + 0.71F);
         float c = (float)Math.cos(a);
         float sn = (float)Math.sin(a);
         this.flat(f, c * r0, sn * r0, c * len, sn * len, w, w * (1.0F - tp), colIn, colOut);
      }
   }

   public void spiral(VfxFrame f, float turns, float r0, float r1, float w, float segments, float rotation, int colIn, int colOut) {
      if (w <= 0.0F || clear(colIn) && clear(colOut)) {
         return;
      }
      int n = Math.max(2, Math.min(1024, this.count(segments)));
      float px = 0.0F;
      float py = 0.0F;
      int pcol = 0;

      for (int i = 0; i <= n; i++) {
         float k = (float)i / n;
         float a = (rotation + 360.0F * turns * k) * (float) (Math.PI / 180.0);
         float r = VfxMath.lerp(r0, r1, k);
         float x = (float)Math.cos(a) * r;
         float y = (float)Math.sin(a) * r;
         int col = VfxMath.lerpArgb(colIn, colOut, k);
         if (i > 0) {
            this.flat(f, px, py, x, y, w, w, pcol, col);
         }

         px = x;
         py = y;
         pcol = col;
      }
   }

   public void waveRing(VfxFrame f, float r, float amp, float waves, float phase, float w, float segments, int colLow, int colHigh) {
      if (r <= 0.0F || w <= 0.0F || clear(colLow) && clear(colHigh)) {
         return;
      }
      int n = Math.max(3, Math.min(1024, this.count(segments)));
      float px = 0.0F;
      float py = 0.0F;
      int pcol = 0;

      for (int i = 0; i <= n; i++) {
         float a = (float) (Math.PI * 2) * i / n;
         float wv = (float)Math.sin(a * waves + phase * (float) (Math.PI / 180.0));
         float rr = r + amp * wv;
         float x = (float)Math.cos(a) * rr;
         float y = (float)Math.sin(a) * rr;
         int col = VfxMath.lerpArgb(colLow, colHigh, 0.5F + 0.5F * wv);
         if (i > 0) {
            this.flat(f, px, py, x, y, w, w, pcol, col);
         }

         px = x;
         py = y;
         pcol = col;
      }
   }

   public void grid(VfxFrame f, float w, float h, float cellsX, float cellsY, float lineW, float fadeEdge, int col) {
      int nx = Math.max(1, Math.min(64, this.count(cellsX)));
      int ny = Math.max(1, Math.min(64, this.count(cellsY)));
      if (lineW <= 0.0F || clear(col)) {
         return;
      }
      float hw = w * 0.5F;
      float hh = h * 0.5F;
      float fe = VfxMath.saturate(fadeEdge);

      for (int i = 0; i <= nx; i++) {
         float x = -hw + w * i / nx;

         for (int j = 0; j < ny; j++) {
            float y0 = -hh + h * j / ny;
            float y1 = -hh + h * (j + 1) / ny;
            this.flat(f, x, y0, x, y1, lineW, lineW, gridCol(col, x, y0, hw, hh, fe), gridCol(col, x, y1, hw, hh, fe));
         }
      }

      for (int j = 0; j <= ny; j++) {
         float y = -hh + h * j / ny;

         for (int i = 0; i < nx; i++) {
            float x0 = -hw + w * i / nx;
            float x1 = -hw + w * (i + 1) / nx;
            this.flat(f, x0, y, x1, y, lineW, lineW, gridCol(col, x0, y, hw, hh, fe), gridCol(col, x1, y, hw, hh, fe));
         }
      }
   }

   private static int gridCol(int col, float x, float y, float hw, float hh, float fe) {
      if (fe <= 0.0F) {
         return col;
      } else {
         float dx = hw > 0.0F ? x / hw : 0.0F;
         float dy = hh > 0.0F ? y / hh : 0.0F;
         float d = (float)Math.sqrt(dx * dx + dy * dy);
         return VfxMath.fadeArgb(col, 1.0F - VfxMath.smooth(1.0F - fe, 1.0F, d));
      }
   }

   public void crescent(VfxFrame f, float r, float thick, float start, float sweep, float segments, float soft, int colA, int colB) {
      if (r <= 0.0F || thick <= 0.0F || clear(colA) && clear(colB)) {
         return;
      }
      int n = Math.max(2, Math.min(512, this.count(segments)));
      float sf = VfxMath.saturate(soft);
      boolean halo = this.haloW > 0.0F;
      this.stroking = true;

      for (int i = 0; i < n; i++) {
         float k0 = (float)i / n;
         float k1 = (float)(i + 1) / n;
         float a0 = (start + sweep * k0) * (float) (Math.PI / 180.0);
         float a1 = (start + sweep * k1) * (float) (Math.PI / 180.0);
         float e0 = (float)Math.sin(k0 * (float) Math.PI) * thick;
         float e1 = (float)Math.sin(k1 * (float) Math.PI) * thick;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         int col0 = VfxMath.lerpArgb(colA, colB, k0);
         int col1 = VfxMath.lerpArgb(colA, colB, k1);
         if (halo) {
            float m0 = r - e0 * 0.5F;
            float m1 = r - e1 * 0.5F;
            float g0 = e0 * this.haloW * 0.5F;
            float g1 = e1 * this.haloW * 0.5F;
            int z0 = VfxMath.fadeArgb(col0, 0.0F);
            int z1 = VfxMath.fadeArgb(col1, 0.0F);
            f.p(c0 * m0, s0 * m0, this.pa);
            f.p(c1 * m1, s1 * m1, this.pb);
            f.p(c1 * (m1 + g1), s1 * (m1 + g1), this.pc);
            f.p(c0 * (m0 + g0), s0 * (m0 + g0), this.pd);
            this.quad(this.pa, col0, this.pb, col1, this.pc, z1, this.pd, z0);
            float i0 = Math.max(0.0F, m0 - g0);
            float i1 = Math.max(0.0F, m1 - g1);
            f.p(c0 * i0, s0 * i0, this.pa);
            f.p(c1 * i1, s1 * i1, this.pb);
            f.p(c1 * m1, s1 * m1, this.pc);
            f.p(c0 * m0, s0 * m0, this.pd);
            this.quad(this.pa, z0, this.pb, z1, this.pc, col1, this.pd, col0);
         } else {
            float i0 = r - e0;
            float i1 = r - e1;
            f.p(c0 * r, s0 * r, this.pa);
            f.p(c1 * r, s1 * r, this.pb);
            f.p(c1 * i1, s1 * i1, this.pc);
            f.p(c0 * i0, s0 * i0, this.pd);
            this.quad(this.pa, col0, this.pb, col1, this.pc, VfxMath.fadeArgb(col1, 1.0F - sf), this.pd, VfxMath.fadeArgb(col0, 1.0F - sf));
         }
      }

      this.stroking = false;
   }

   public void star(VfxFrame f, float points, float r0, float r1, float rotation, int colCenter, int colEdge) {
      int n = Math.max(2, Math.min(64, this.count(points)));
      if (r1 <= 0.0F || clear(colCenter) && clear(colEdge)) {
         return;
      }
      int notch = VfxMath.lerpArgb(colCenter, colEdge, r1 > 0.0F ? VfxMath.saturate(r0 / r1) : 0.0F);
      f.p(0.0F, 0.0F, this.pa);

      for (int i = 0; i < n * 2; i++) {
         float a0 = (rotation + 180.0F * i / n) * (float) (Math.PI / 180.0);
         float a1 = (rotation + 180.0F * (i + 1) / n) * (float) (Math.PI / 180.0);
         float ra = i % 2 == 0 ? r1 : r0;
         float rb = i % 2 == 0 ? r0 : r1;
         f.p((float)Math.cos(a0) * ra, (float)Math.sin(a0) * ra, this.pc);
         f.p((float)Math.cos(a1) * rb, (float)Math.sin(a1) * rb, this.pd);
         this.quad(this.pa, colCenter, this.pa, colCenter, this.pc, i % 2 == 0 ? colEdge : notch, this.pd, i % 2 == 0 ? notch : colEdge);
      }
   }

   public void cracks(VfxFrame f, float count, float len, float branches, float jag, float seed, float w, float grow, int col) {
      int n = Math.min(64, this.count(count));
      int nb = Math.min(8, this.count(branches));
      if (n == 0 || w <= 0.0F || grow <= 0.0F || clear(col)) {
         return;
      }
      float g = VfxMath.saturate(grow);

      for (int i = 0; i < n; i++) {
         float s = seed + i * 7.31F;
         float a = (i + VfxMath.hash(s) * 0.8F) * (float) (Math.PI * 2) / n;
         float l = len * (0.6F + 0.4F * VfxMath.hash(s + 1.1F));
         crackArm(0.0F, 0.0F, a, l, jag, s, this.ckX, this.ckY, this.ckA);
         this.crackDraw(f, this.ckX, this.ckY, w, g, col);

         for (int b = 0; b < nb; b++) {
            float sb = s + 31.7F + b * 5.3F;
            int j = 1 + (int)Math.floor(VfxMath.hash(sb) * 6.0F);
            float k0 = j / 8.0F;
            if (g <= k0) {
               continue;
            }
            float side = VfxMath.hash(sb + 0.5F) < 0.5F ? -1.0F : 1.0F;
            float ab = this.ckA[j] + side * (0.5F + 0.5F * VfxMath.hash(sb + 1.3F));
            float lb = l * 0.45F * (0.5F + 0.5F * VfxMath.hash(sb + 2.1F));
            crackArm(this.ckX[j], this.ckY[j], ab, lb, jag, sb, this.cbX, this.cbY, this.cbA);
            this.crackDraw(f, this.cbX, this.cbY, w * 0.6F * (1.0F - 0.8F * k0), (g - k0) / (1.0F - k0), col);
         }
      }
   }

   private static void crackArm(float x, float y, float a, float len, float jag, float s, float[] xs, float[] ys, float[] as) {
      float step = len / 8.0F;
      xs[0] = x;
      ys[0] = y;
      as[0] = a;

      for (int j = 1; j <= 8; j++) {
         a += (VfxMath.hash(s + j * 1.37F) - 0.5F) * jag * 1.2F;
         x += (float)Math.cos(a) * step;
         y += (float)Math.sin(a) * step;
         xs[j] = x;
         ys[j] = y;
         as[j] = a;
      }
   }

   private void crackDraw(VfxFrame f, float[] xs, float[] ys, float w, float g, int col) {
      float reach = g * 8.0F;

      for (int j = 0; j < 8 && j < reach; j++) {
         float part = Math.min(1.0F, reach - j);
         float x1 = xs[j] + (xs[j + 1] - xs[j]) * part;
         float y1 = ys[j] + (ys[j + 1] - ys[j]) * part;
         float k0 = j / 8.0F;
         float k1 = (j + part) / 8.0F;
         this.flat(f, xs[j], ys[j], x1, y1, w * (1.0F - 0.8F * k0), w * (1.0F - 0.8F * k1), col, col);
      }
   }

   public void orb(VfxFrame f, float x, float y, float z, float r, int colCore, int colRim) {
      if (r <= 0.0F || clear(colCore) && clear(colRim)) {
         return;
      }
      float[] o = new float[3];
      f.p3(x, y, z, o);
      if (!this.facing(o[0], o[1], o[2])) {
         return;
      }
      float rs = r * f.scale;
      this.facingBand(o[0], o[1], o[2], 0.0F, rs * 0.6F, colCore, colCore);
      this.facingBand(o[0], o[1], o[2], rs * 0.6F, rs * 0.92F, colCore, colRim);
      this.facingBand(o[0], o[1], o[2], rs * 0.92F, rs, colRim, colRim);
      this.facingBand(o[0], o[1], o[2], rs, rs * 1.18F, colRim, VfxMath.fadeArgb(colRim, 0.0F));
   }

   public void tube(VfxFrame f, float x0, float y0, float z0, float x1, float y1, float z1, float r0, float r1, float sides, float rotation, int col0, int col1) {
      if (clear(col0) && clear(col1)) {
         return;
      }
      int n = Math.max(3, Math.min(64, this.count(sides)));
      float[] a = new float[3];
      float[] b = new float[3];
      f.p3(x0, y0, z0, a);
      f.p3(x1, y1, z1, b);
      float dx = b[0] - a[0];
      float dy = b[1] - a[1];
      float dz = b[2] - a[2];
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 1.0E-5F) {
         return;
      }
      float ux;
      float uy;
      float uz;
      if (Math.abs(dy) > 0.9F * len) {
         ux = 0.0F;
         uy = dz;
         uz = -dy;
      } else {
         ux = -dz;
         uy = 0.0F;
         uz = dx;
      }

      float ul = (float)Math.sqrt(ux * ux + uy * uy + uz * uz);
      ux /= ul;
      uy /= ul;
      uz /= ul;
      float vx = (dy * uz - dz * uy) / len;
      float vy = (dz * ux - dx * uz) / len;
      float vz = (dx * uy - dy * ux) / len;
      float ra = r0 * f.scale;
      float rb = r1 * f.scale;

      for (int i = 0; i < n; i++) {
         float a0 = (rotation + 360.0F * i / n) * (float) (Math.PI / 180.0);
         float a1 = (rotation + 360.0F * (i + 1) / n) * (float) (Math.PI / 180.0);
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         float ox0 = ux * c0 + vx * s0;
         float oy0 = uy * c0 + vy * s0;
         float oz0 = uz * c0 + vz * s0;
         float ox1 = ux * c1 + vx * s1;
         float oy1 = uy * c1 + vy * s1;
         float oz1 = uz * c1 + vz * s1;
         this.pa[0] = a[0] + ox0 * ra;
         this.pa[1] = a[1] + oy0 * ra;
         this.pa[2] = a[2] + oz0 * ra;
         this.pb[0] = a[0] + ox1 * ra;
         this.pb[1] = a[1] + oy1 * ra;
         this.pb[2] = a[2] + oz1 * ra;
         this.pc[0] = b[0] + ox1 * rb;
         this.pc[1] = b[1] + oy1 * rb;
         this.pc[2] = b[2] + oz1 * rb;
         this.pd[0] = b[0] + ox0 * rb;
         this.pd[1] = b[1] + oy0 * rb;
         this.pd[2] = b[2] + oz0 * rb;
         this.quad(this.pa, col0, this.pb, col0, this.pc, col1, this.pd, col1);
      }
   }

   public void helix(VfxFrame f, float r0, float r1, float h, float turns, float w, float segments, float rotation, int col0, int col1) {
      if (w <= 0.0F || clear(col0) && clear(col1)) {
         return;
      }
      int n = Math.max(2, Math.min(1024, this.count(segments)));
      float[] p = new float[3];
      float[] q = new float[3];
      float ws = w * f.scale;
      int pcol = 0;

      for (int i = 0; i <= n; i++) {
         float k = (float)i / n;
         float a = (rotation + 360.0F * turns * k) * (float) (Math.PI / 180.0);
         float r = VfxMath.lerp(r0, r1, k);
         f.p3((float)Math.cos(a) * r, h * k, (float)Math.sin(a) * r, p);
         int col = VfxMath.lerpArgb(col0, col1, k);
         if (i > 0) {
            this.ribbon(q[0], q[1], q[2], p[0], p[1], p[2], ws, ws, pcol, col);
         }

         q[0] = p[0];
         q[1] = p[1];
         q[2] = p[2];
         pcol = col;
      }
   }

   public void sparks(
      VfxFrame f,
      float count,
      float age,
      float speed,
      float spread,
      float gravity,
      float drag,
      float life,
      float len,
      float w,
      float seed,
      int colHead,
      int colTail
   ) {
      int n = Math.min(2048, this.count(count));
      if (n == 0 || w <= 0.0F || age < 0.0F || life <= 0.0F || clear(colHead) && clear(colTail)) {
         return;
      }
      float capCos = (float)Math.cos(Math.min(360.0F, Math.max(0.0F, spread)) * 0.5F * (float) (Math.PI / 180.0));
      float ws = w * f.scale;
      float[] a = new float[3];
      float[] b = new float[3];
      float tb = Math.max(0.0F, age - Math.max(0.0F, len));

      for (int i = 0; i < n; i++) {
         float s = seed + i * 4.13F;
         float lifeI = life * (0.6F + 0.4F * VfxMath.hash(s + 0.3F));
         if (age >= lifeI) {
            continue;
         }
         float cosT = 1.0F - (1.0F - capCos) * VfxMath.hash(s + 1.7F);
         float sinT = (float)Math.sqrt(Math.max(0.0F, 1.0F - cosT * cosT));
         float ph = VfxMath.hash(s + 2.9F) * (float) (Math.PI * 2);
         float dx = sinT * (float)Math.cos(ph);
         float dy = cosT;
         float dz = sinT * (float)Math.sin(ph);
         float v = speed * (0.5F + 0.5F * VfxMath.hash(s + 3.3F));
         float da = sparkDist(v, drag, age);
         float db = sparkDist(v, drag, tb);
         f.p3(dx * da, dy * da - 0.5F * gravity * age * age, dz * da, a);
         f.p3(dx * db, dy * db - 0.5F * gravity * tb * tb, dz * db, b);
         float k = 1.0F - age / lifeI;
         this.ribbon(b[0], b[1], b[2], a[0], a[1], a[2], ws * 0.4F, ws, VfxMath.fadeArgb(colTail, k), VfxMath.fadeArgb(colHead, k));
      }
   }

   private static float sparkDist(float v, float drag, float t) {
      return drag > 1.0E-4F ? v * (1.0F - (float)Math.exp(-drag * t)) / drag : v * t;
   }

   public void smoke(VfxFrame f, float count, float radius, float rise, float life, float grow, float drift, float size, float seed, int col) {
      int n = Math.min(1024, this.count(count));
      if (n == 0 || size <= 0.0F || life <= 0.0F || clear(col)) {
         return;
      }
      float[] p = new float[3];

      for (int i = 0; i < n; i++) {
         float s = seed + i * 2.97F;
         float k = VfxMath.fract(this.t / (life * (0.7F + 0.6F * VfxMath.hash(s + 0.9F))) + VfxMath.hash(s));
         float a = VfxMath.hash(s + 1.3F) * (float) (Math.PI * 2);
         float rr = radius * (float)Math.sqrt(VfxMath.hash(s + 2.2F));
         float ox = (VfxMath.hash(s + 3.1F) - 0.5F) * 2.0F * drift * k;
         float oz = (VfxMath.hash(s + 4.7F) - 0.5F) * 2.0F * drift * k;
         f.p3((float)Math.cos(a) * rr + ox, rise * k, (float)Math.sin(a) * rr + oz, p);
         float sz = size * f.scale * (0.5F + 0.5F * VfxMath.hash(s + 5.3F)) * (1.0F + grow * k);
         this.sprite(p[0], p[1], p[2], sz, VfxMath.fadeArgb(col, (float)Math.sin(k * (float) Math.PI)));
      }
   }

   public void shards(VfxFrame f, float count, float radius, float len, float width, float spread, float rotation, float seed, int colBase, int colTip) {
      int n = Math.min(512, this.count(count));
      if (n == 0 || len == 0.0F || clear(colBase) && clear(colTip)) {
         return;
      }
      float capCos = (float)Math.cos(Math.min(360.0F, Math.max(0.0F, spread)) * 0.5F * (float) (Math.PI / 180.0));
      int colMid = VfxMath.lerpArgb(colBase, colTip, 0.3F);
      float[] bp = new float[3];
      float[] tp = new float[3];
      float[] m = new float[12];

      for (int i = 0; i < n; i++) {
         float s = seed + i * 5.77F;
         float cosT = 1.0F - (1.0F - capCos) * VfxMath.hash(s + 0.4F);
         float sinT = (float)Math.sqrt(Math.max(0.0F, 1.0F - cosT * cosT));
         float ph = VfxMath.hash(s + 1.9F) * (float) (Math.PI * 2) + rotation * (float) (Math.PI / 180.0);
         float dx = sinT * (float)Math.cos(ph);
         float dy = cosT;
         float dz = sinT * (float)Math.sin(ph);
         float l = len * (0.6F + 0.4F * VfxMath.hash(s + 2.6F));
         float wd = width * (0.7F + 0.6F * VfxMath.hash(s + 3.4F)) * 0.5F;
         float e1x;
         float e1y = 0.0F;
         float e1z;
         if (Math.abs(dy) > 0.95F) {
            e1x = 1.0F;
            e1z = 0.0F;
         } else {
            float el = (float)Math.sqrt(dx * dx + dz * dz);
            e1x = -dz / el;
            e1z = dx / el;
         }

         float e2x = dy * e1z - dz * e1y;
         float e2y = dz * e1x - dx * e1z;
         float e2z = dx * e1y - dy * e1x;
         float bx = dx * radius;
         float by = dy * radius;
         float bz = dz * radius;
         float mx = bx + dx * l * 0.3F;
         float my = by + dy * l * 0.3F;
         float mz = bz + dz * l * 0.3F;
         f.p3(bx, by, bz, bp);
         f.p3(bx + dx * l, by + dy * l, bz + dz * l, tp);

         for (int k = 0; k < 4; k++) {
            float ca = k == 0 ? 1.0F : (k == 2 ? -1.0F : 0.0F);
            float sa = k == 1 ? 1.0F : (k == 3 ? -1.0F : 0.0F);
            f.p3(mx + (e1x * ca + e2x * sa) * wd, my + (e1y * ca + e2y * sa) * wd, mz + (e1z * ca + e2z * sa) * wd, this.pb);
            m[k * 3] = this.pb[0];
            m[k * 3 + 1] = this.pb[1];
            m[k * 3 + 2] = this.pb[2];
         }

         for (int k = 0; k < 4; k++) {
            float sh = k == 0 ? 1.0F : (k == 1 ? 0.72F : (k == 2 ? 0.5F : 0.82F));
            int k2 = (k + 1) % 4;
            this.pa[0] = bp[0];
            this.pa[1] = bp[1];
            this.pa[2] = bp[2];
            this.pb[0] = m[k * 3];
            this.pb[1] = m[k * 3 + 1];
            this.pb[2] = m[k * 3 + 2];
            this.pc[0] = tp[0];
            this.pc[1] = tp[1];
            this.pc[2] = tp[2];
            this.pd[0] = m[k2 * 3];
            this.pd[1] = m[k2 * 3 + 1];
            this.pd[2] = m[k2 * 3 + 2];
            int cm = VfxMath.shadeArgb(colMid, sh);
            this.quad(this.pa, VfxMath.shadeArgb(colBase, sh), this.pb, cm, this.pc, VfxMath.shadeArgb(colTip, sh), this.pd, cm);
         }
      }
   }

   public void chain(
      VfxFrame f, float x0, float y0, float z0, float x1, float y1, float z1, float links, float w, float sag, float rotation, int colA, int colB
   ) {
      int n = Math.max(1, Math.min(256, this.count(links)));
      if (w <= 0.0F || clear(colA) && clear(colB)) {
         return;
      }
      float dx = x1 - x0;
      float dy = y1 - y0;
      float dz = z1 - z0;
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 1.0E-4F) {
         return;
      }
      float seg = len / n;
      float hl = seg * 0.62F;
      float hw = seg * 0.32F;
      float ws = w * f.scale;
      float[] p = new float[3];
      float[] q = new float[3];

      for (int i = 0; i < n; i++) {
         float k0 = (float)i / n;
         float k1 = (float)(i + 1) / n;
         float km = (i + 0.5F) / n;
         float ax = x0 + dx * k0;
         float ay = y0 + dy * k0 - sag * 4.0F * k0 * (1.0F - k0);
         float az = z0 + dz * k0;
         float bx = x0 + dx * k1;
         float by = y0 + dy * k1 - sag * 4.0F * k1 * (1.0F - k1);
         float bz = z0 + dz * k1;
         float mx = (ax + bx) * 0.5F;
         float my = (ay + by) * 0.5F;
         float mz = (az + bz) * 0.5F;
         float ex = bx - ax;
         float ey = by - ay;
         float ez = bz - az;
         float el = (float)Math.sqrt(ex * ex + ey * ey + ez * ez);
         if (el < 1.0E-6F) {
            continue;
         }
         ex /= el;
         ey /= el;
         ez /= el;
         float sx;
         float sz;
         if (Math.abs(ey) > 0.95F) {
            sx = 1.0F;
            sz = 0.0F;
         } else {
            float l = (float)Math.sqrt(ex * ex + ez * ez);
            sx = -ez / l;
            sz = ex / l;
         }

         float tx = ey * sz;
         float ty = ez * sx - ex * sz;
         float tz = -ey * sx;
         float r = (rotation + i * 90.0F) * (float) (Math.PI / 180.0);
         float cr = (float)Math.cos(r);
         float sr = (float)Math.sin(r);
         float px = sx * cr + tx * sr;
         float py = ty * sr;
         float pz = sz * cr + tz * sr;
         int col = VfxMath.lerpArgb(colA, colB, km);

         for (int j = 0; j <= 12; j++) {
            float a = j * (float) (Math.PI * 2) / 12.0F;
            float ca = (float)Math.cos(a) * hl;
            float sa = (float)Math.sin(a) * hw;
            f.p3(mx + ex * ca + px * sa, my + ey * ca + py * sa, mz + ez * ca + pz * sa, p);
            if (j > 0) {
               this.ribbon(q[0], q[1], q[2], p[0], p[1], p[2], ws, ws, col, col);
            }

            q[0] = p[0];
            q[1] = p[1];
            q[2] = p[2];
         }
      }
   }

   public void petals(VfxFrame f, float count, float radius, float h, float fall, float size, float sway, float seed, int colA, int colB) {
      int n = Math.min(1024, this.count(count));
      if (n == 0 || size <= 0.0F || h <= 0.0F || clear(colA) && clear(colB)) {
         return;
      }
      float sp = Math.abs(fall);

      for (int i = 0; i < n; i++) {
         float s = seed + i * 6.17F;
         float k = VfxMath.fract(this.t * sp * (0.7F + 0.6F * VfxMath.hash(s + 0.5F)) / h + VfxMath.hash(s));
         float y = fall >= 0.0F ? (1.0F - k) * h : k * h;
         float a = VfxMath.hash(s + 1.1F) * (float) (Math.PI * 2);
         float rr = radius * VfxMath.sqrt(VfxMath.hash(s + 2.3F));
         float ph = VfxMath.hash(s + 3.7F) * (float) (Math.PI * 2);
         float px = (float)Math.cos(a) * rr + sway * (float)Math.sin(this.t * 0.07F + ph);
         float pz = (float)Math.sin(a) * rr + sway * (float)Math.cos(this.t * 0.05F + ph * 1.3F);
         float th = ph + this.t * 0.06F * (0.5F + VfxMath.hash(s + 4.4F));
         float fi = this.t * 0.11F + ph * 2.0F;
         float ct = (float)Math.cos(th);
         float st = (float)Math.sin(th);
         float cf = (float)Math.cos(fi);
         float sf = (float)Math.sin(fi);
         float sz = size * (0.6F + 0.6F * VfxMath.hash(s + 5.9F));
         float nw = sz * 0.45F;
         float ux = ct * sz;
         float uz = st * sz;
         float vx = -st * cf * nw;
         float vy = sf * nw;
         float vz = ct * cf * nw;
         int col = VfxMath.fadeArgb(VfxMath.lerpArgb(colA, colB, VfxMath.hash(s + 6.6F)), Math.min(1.0F, (float)Math.sin(k * (float) Math.PI) * 3.0F));
         if (clear(col)) {
            continue;
         }
         f.p3(px + ux, y, pz + uz, this.pa);
         f.p3(px + vx, y + vy, pz + vz, this.pb);
         f.p3(px - ux, y, pz - uz, this.pc);
         f.p3(px - vx, y - vy, pz - vz, this.pd);
         this.quad(this.pa, col, this.pb, col, this.pc, col, this.pd, col);
      }
   }

   public void ripples(VfxFrame f, float count, float r, float period, float w, float soft, int colA, int colB) {
      int n = Math.min(64, this.count(count));
      if (n == 0 || r <= 0.0F || period <= 0.0F || w <= 0.0F) {
         return;
      }
      for (int i = 0; i < n; i++) {
         float k = VfxMath.fract(this.t / period + (float)i / n);
         int col = VfxMath.fadeArgb(VfxMath.lerpArgb(colA, colB, k), (1.0F - k) * Math.min(1.0F, k * 10.0F));
         if (!clear(col)) {
            this.ring(f, r * k, w * (1.0F - k * 0.5F), 0.0F, 360.0F, 64.0F, soft, col, col);
         }
      }
   }

   public void tendrils(VfxFrame f, float count, float radius, float h, float curl, float sway, float w, float seed, int colRoot, int colTip) {
      int n = Math.min(128, this.count(count));
      if (n == 0 || w <= 0.0F || clear(colRoot) && clear(colTip)) {
         return;
      }
      float[] p = new float[3];
      float[] q = new float[3];

      for (int i = 0; i < n; i++) {
         float s = seed + i * 2.53F;
         float a0 = (i + (VfxMath.hash(s) - 0.5F) * 0.6F) * (float) (Math.PI * 2) / n;
         float ph = VfxMath.hash(s + 1.7F) * (float) (Math.PI * 2);
         float hi = h * (0.7F + 0.3F * VfxMath.hash(s + 2.9F));
         float pw = 0.0F;
         int pcol = 0;

         for (int j = 0; j <= 24; j++) {
            float k = j / 24.0F;
            float a = a0 + curl * (float) (Math.PI * 2) * k * k + sway * k * (float)Math.sin(this.t * 0.07F + k * 4.0F + ph);
            float rr = radius * (1.0F - 0.7F * k);
            f.p3((float)Math.cos(a) * rr, hi * k, (float)Math.sin(a) * rr, p);
            float ws = w * f.scale * (1.0F - k);
            int col = VfxMath.lerpArgb(colRoot, colTip, k);
            if (j > 0) {
               this.ribbon(q[0], q[1], q[2], p[0], p[1], p[2], pw, ws, pcol, col);
            }

            q[0] = p[0];
            q[1] = p[1];
            q[2] = p[2];
            pw = ws;
            pcol = col;
         }
      }
   }

   public void vortex(VfxFrame f, float strands, float r0, float r1, float h, float twist, float spin, float flow, float w, int colBottom, int colTop) {
      int n = Math.min(64, this.count(strands));
      if (n == 0 || w <= 0.0F || clear(colBottom) && clear(colTop)) {
         return;
      }
      float[] p = new float[3];
      float[] q = new float[3];
      float ws = w * f.scale;

      for (int i = 0; i < n; i++) {
         float base = i * (float) (Math.PI * 2) / n + this.t * spin * (float) (Math.PI / 180.0);
         int pcol = 0;

         for (int j = 0; j <= 48; j++) {
            float k = j / 48.0F;
            float a = base + twist * (float) (Math.PI * 2) * k;
            float r = VfxMath.lerp(r0, r1, k);
            f.p3((float)Math.cos(a) * r, h * k, (float)Math.sin(a) * r, p);
            float band = 1.0F;
            if (flow != 0.0F) {
               float b = 0.5F + 0.5F * (float)Math.sin((k * 3.0F - this.t * flow) * (float) (Math.PI * 2) + i * 1.7F);
               band = 0.25F + 0.75F * b * b * b;
            }

            int col = VfxMath.fadeArgb(VfxMath.lerpArgb(colBottom, colTop, k), band);
            if (j > 0) {
               this.ribbon(q[0], q[1], q[2], p[0], p[1], p[2], ws, ws, pcol, col);
            }

            q[0] = p[0];
            q[1] = p[1];
            q[2] = p[2];
            pcol = col;
         }
      }
   }

   public void dial(VfxFrame f, float r, float marks, float hand1, float hand2, float w, int colFace, int colHands) {
      if (r <= 0.0F || w <= 0.0F) {
         return;
      }
      this.ring(f, r, w, 0.0F, 360.0F, 96.0F, 0.0F, colFace, colFace);
      this.ring(f, r * 0.9F, w * 0.5F, 0.0F, 360.0F, 96.0F, 0.0F, colFace, colFace);
      int n = Math.min(120, this.count(marks));

      for (int i = 0; i < n; i++) {
         float a = i * (float) (Math.PI * 2) / n;
         float sx = (float)Math.sin(a);
         float cy = (float)Math.cos(a);
         boolean major = i % 3 == 0;
         float in = major ? 0.68F : 0.76F;
         float mw = w * (major ? 1.4F : 0.8F);
         this.flat(f, sx * r * in, cy * r * in, sx * r * 0.86F, cy * r * 0.86F, mw, mw, colFace, colFace);
      }

      float a1 = hand1 * (float) (Math.PI / 180.0);
      float a2 = hand2 * (float) (Math.PI / 180.0);
      this.flat(f, 0.0F, 0.0F, (float)Math.sin(a1) * r * 0.5F, (float)Math.cos(a1) * r * 0.5F, w * 2.2F, w * 0.8F, colHands, colHands);
      this.flat(f, 0.0F, 0.0F, (float)Math.sin(a2) * r * 0.78F, (float)Math.cos(a2) * r * 0.78F, w * 1.4F, w * 0.5F, colHands, colHands);
      this.ring(f, w * 1.2F, w * 2.4F, 0.0F, 360.0F, 24.0F, 0.0F, colHands, colHands);
   }

   public void orbits(VfxFrame f, float count, float r, float tilt, float speed, float size, float seed, int colBody, int colLine) {
      int n = Math.min(64, this.count(count));
      if (n == 0 || r <= 0.0F) {
         return;
      }
      float[] p = new float[3];
      float[] q = new float[3];
      float lw = size * 0.25F * f.scale;

      for (int i = 0; i < n; i++) {
         float s = seed + i * 3.31F;
         float ri = r * (0.6F + 0.4F * VfxMath.hash(s));
         float ti = tilt * (VfxMath.hash(s + 1.3F) * 2.0F - 1.0F) * (float) (Math.PI / 180.0);
         float yi = i * (float) Math.PI / n + VfxMath.hash(s + 2.1F) * 0.5F;
         float ct = (float)Math.cos(ti);
         float st = (float)Math.sin(ti);
         float cy = (float)Math.cos(yi);
         float sy = (float)Math.sin(yi);
         if (!clear(colLine) && lw > 0.0F) {
            for (int j = 0; j <= 48; j++) {
               orbitPoint(f, ri, j * (float) (Math.PI * 2) / 48.0F, ct, st, cy, sy, p);
               if (j > 0) {
                  this.ribbon(q[0], q[1], q[2], p[0], p[1], p[2], lw, lw, colLine, colLine);
               }

               q[0] = p[0];
               q[1] = p[1];
               q[2] = p[2];
            }
         }

         float ph = VfxMath.hash(s + 3.7F) * (float) (Math.PI * 2) + this.t * speed * (float) (Math.PI / 180.0) * (0.7F + 0.6F * VfxMath.hash(s + 4.9F));
         orbitPoint(f, ri, ph, ct, st, cy, sy, p);
         this.sprite(p[0], p[1], p[2], size * f.scale, colBody);
      }
   }

   private static void orbitPoint(VfxFrame f, float r, float a, float ct, float st, float cy, float sy, float[] out) {
      float x = (float)Math.cos(a) * r;
      float z = (float)Math.sin(a) * r;
      float y = -z * st;
      z *= ct;
      f.p3(x * cy + z * sy, y, -x * sy + z * cy, out);
   }

   public void wings(VfxFrame f, float span, float feathers, float flap, float fold, float w, int colRoot, int colTip) {
      int n = Math.max(4, Math.min(64, this.count(feathers)));
      if (span <= 0.0F || w <= 0.0F || clear(colRoot) && clear(colTip)) {
         return;
      }
      int np = Math.max(2, (n * 9 + 10) / 20);
      int ns = Math.max(2, n - np);
      float fl = flap * (float) (Math.PI / 180.0);
      float fo = fold * (float) (Math.PI / 180.0);
      float cf = (float)Math.cos(fl);
      float sf = (float)Math.sin(fl);
      float co = (float)Math.cos(fo);
      float so = (float)Math.sin(fo);

      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < ns; i++) {
            float k = (i + 0.5F) / ns;
            float ax = span * (0.09F + 0.31F * k);
            float ay = span * 0.3F * (float)Math.sin(k * (float) Math.PI * 0.5F);
            this.feather(
               f,
               side,
               ax,
               ay,
               (-88.0F + 18.0F * k) * (float) (Math.PI / 180.0),
               span * (0.36F + 0.12F * k),
               w,
               0.25F,
               0.9F,
               span,
               cf,
               sf,
               co,
               so,
               colRoot,
               colTip
            );
         }

         for (int i = 0; i < np; i++) {
            float k = (float)i / (np - 1);
            float hx = span * (0.4F + 0.1F * k);
            float hy = span * (0.3F + 0.02F * k);
            this.feather(
               f,
               side,
               hx,
               hy,
               (-75.0F + 68.0F * k) * (float) (Math.PI / 180.0),
               span * (0.42F + 0.12F * k),
               w * 0.9F,
               0.3F,
               1.0F,
               span,
               cf,
               sf,
               co,
               so,
               colRoot,
               colTip
            );
         }

         for (int i = 0; i < ns; i++) {
            float k = (i + 0.25F) / ns;
            float ax = span * (0.09F + 0.31F * k);
            float ay = span * 0.3F * (float)Math.sin(k * (float) Math.PI * 0.5F);
            this.feather(
               f,
               side,
               ax,
               ay,
               (-100.0F + 30.0F * k) * (float) (Math.PI / 180.0),
               span * (0.17F + 0.06F * k),
               w * 1.1F,
               0.0F,
               0.45F,
               span,
               cf,
               sf,
               co,
               so,
               colRoot,
               colTip
            );
         }
      }
   }

   private void feather(
      VfxFrame f,
      int side,
      float bx,
      float by,
      float ang,
      float len,
      float wd,
      float m0,
      float m1,
      float span,
      float cf,
      float sf,
      float co,
      float so,
      int colRoot,
      int colTip
   ) {
      float dx = (float)Math.cos(ang);
      float dy = (float)Math.sin(ang);
      float nx = -dy;
      float ny = dx;
      float plx = 0.0F;
      float ply = 0.0F;
      float prx = 0.0F;
      float pry = 0.0F;
      int pcol = 0;

      for (int j = 0; j <= 6; j++) {
         float k = j / 6.0F;
         float px = bx + dx * len * k;
         float py = by + dy * len * k;
         float h = wd * 0.5F * (float)Math.sqrt(Math.max(0.0, Math.sin((float) Math.PI * (0.1F + 0.9F * k))));
         float lx = px + nx * h;
         float ly = py + ny * h;
         float rx = px - nx * h;
         float ry = py - ny * h;
         int col = VfxMath.lerpArgb(colRoot, colTip, m0 + (m1 - m0) * k);
         if (j > 0) {
            wingPoint(f, side, plx, ply, span, cf, sf, co, so, this.pa);
            wingPoint(f, side, prx, pry, span, cf, sf, co, so, this.pb);
            wingPoint(f, side, rx, ry, span, cf, sf, co, so, this.pc);
            wingPoint(f, side, lx, ly, span, cf, sf, co, so, this.pd);
            this.quad(this.pa, pcol, this.pb, pcol, this.pc, col, this.pd, col);
         }

         plx = lx;
         ply = ly;
         prx = rx;
         pry = ry;
         pcol = col;
      }
   }

   private static void wingPoint(VfxFrame f, int side, float x, float y, float span, float cf, float sf, float co, float so, float[] out) {
      float x1 = x * cf - y * sf;
      float y1 = x * sf + y * cf;
      float back = x1 * so + 0.12F * x1 * x1 / span;
      f.p3(side * x1 * co, -back, y1, out);
   }

   public void constellation(VfxFrame f, float count, float r, float reveal, float starSize, float twinkle, float lw, float seed, int colStar, int colLine) {
      int n = Math.min(96, this.count(count));
      if (n == 0 || r <= 0.0F) {
         return;
      }
      float[] sx = new float[n];
      float[] sy = new float[n];

      for (int i = 0; i < n; i++) {
         float s = seed + i * 4.79F;
         float a = VfxMath.hash(s) * (float) (Math.PI * 2);
         float rr = r * VfxMath.sqrt(VfxMath.hash(s + 1.9F));
         sx[i] = (float)Math.cos(a) * rr;
         sy[i] = (float)Math.sin(a) * rr;
      }

      if (lw > 0.0F && n > 1 && !clear(colLine)) {
         float shown = reveal * (n - 1);

         for (int i = 1; i < n; i++) {
            float k = Math.max(0.0F, Math.min(1.0F, shown - (i - 1)));
            if (k <= 0.0F) {
               break;
            }

            int best = 0;
            float bd = Float.MAX_VALUE;

            for (int j = 0; j < i; j++) {
               float dx = sx[j] - sx[i];
               float dy = sy[j] - sy[i];
               float d = dx * dx + dy * dy;
               if (d < bd) {
                  bd = d;
                  best = j;
               }
            }

            this.flat(f, sx[best], sy[best], VfxMath.lerp(sx[best], sx[i], k), VfxMath.lerp(sy[best], sy[i], k), lw, lw, colLine, colLine);
         }
      }

      if (starSize <= 0.0F || clear(colStar)) {
         return;
      }
      float[] p = new float[3];

      for (int i = 0; i < n; i++) {
         float s = seed + i * 4.79F;
         float tw = 1.0F
            - twinkle
               * (0.5F + 0.5F * (float)Math.sin(this.t * (0.15F + 0.25F * VfxMath.hash(s + 2.7F)) + VfxMath.hash(s + 3.3F) * (float) (Math.PI * 2)));
         float sz = starSize * (0.6F + 0.8F * VfxMath.hash(s + 4.1F)) * tw;
         f.p(sx[i], sy[i], p);
         this.sprite(p[0], p[1], p[2], sz * f.scale, colStar);
      }
   }

   public void bloom(VfxFrame f, float petals, float rings, float r, float open, float cup, float rotation, int colBase, int colTip) {
      int n = Math.min(48, this.count(petals));
      int m = Math.max(1, Math.min(6, this.count(rings)));
      if (n == 0 || r <= 0.0F || clear(colBase) && clear(colTip)) {
         return;
      }
      float lift = (1.0F - Math.max(0.0F, Math.min(1.0F, open))) * 80.0F * (float) (Math.PI / 180.0);

      for (int ring = m - 1; ring >= 0; ring--) {
         float len = r * (1.0F - 0.3F * ring);
         float li = lift + ring * 12.0F * (float) (Math.PI / 180.0);
         float cl = (float)Math.cos(li);
         float sl = (float)Math.sin(li);

         for (int i = 0; i < n; i++) {
            float a = (rotation + (i + ring * 0.5F) * 360.0F / n) * (float) (Math.PI / 180.0);
            float ca = (float)Math.cos(a);
            float sa = (float)Math.sin(a);
            float hw0 = 0.0F;
            float ax0 = 0.0F;
            float ay0 = 0.0F;
            float az0 = 0.0F;
            int c0 = colBase;

            for (int j = 0; j <= 8; j++) {
               float k = j / 8.0F;
               float u = len * k;
               float h = u * cl;
               float y = u * sl + cup * len * k * k;
               float hw = len * 0.3F * (float)Math.pow(Math.max(0.0, Math.sin(k * (float) Math.PI)), 0.7F);
               float ax = ca * h;
               float az = sa * h;
               int c1 = VfxMath.lerpArgb(colBase, colTip, k);
               if (j > 0) {
                  f.p3(ax0 - sa * hw0, ay0, az0 + ca * hw0, this.pa);
                  f.p3(ax - sa * hw, y, az + ca * hw, this.pb);
                  f.p3(ax + sa * hw, y, az - ca * hw, this.pc);
                  f.p3(ax0 + sa * hw0, ay0, az0 - ca * hw0, this.pd);
                  this.quad(this.pa, c0, this.pb, c1, this.pc, c1, this.pd, c0);
               }

               hw0 = hw;
               ax0 = ax;
               ay0 = y;
               az0 = az;
               c0 = c1;
            }
         }
      }
   }

   public void blades(VfxFrame f, float count, float r, float len, float w, float aim, float spin, float bob, float rotation, int colHilt, int colTip) {
      int n = Math.min(64, this.count(count));
      if (n == 0 || len <= 0.0F || w <= 0.0F || clear(colHilt) && clear(colTip)) {
         return;
      }
      float am = aim * (float) (Math.PI / 180.0);
      float cm = (float)Math.cos(am);
      float sm = (float)Math.sin(am);
      int mid = VfxMath.lerpArgb(colHilt, colTip, 0.4F);

      for (int i = 0; i < n; i++) {
         float a = (rotation + i * 360.0F / n + this.t * spin) * (float) (Math.PI / 180.0);
         float ca = (float)Math.cos(a);
         float sa = (float)Math.sin(a);
         float by = bob * (float)Math.sin(this.t * 0.1F + i * 2.1F);
         float px = ca * r;
         float py = by;
         float pz = sa * r;
         float dx = ca * cm;
         float dy = -sm;
         float dz = sa * cm;
         float cx = ca * sm;
         float cy = cm;
         float cz = sa * sm;
         float hw = w * 0.5F;
         float b = len * 0.84F;
         this.bladeQuad(
            f,
            px - cx * hw,
            py - cy * hw,
            pz - cz * hw,
            px + cx * hw,
            py + cy * hw,
            pz + cz * hw,
            px + dx * b + cx * hw,
            py + dy * b + cy * hw,
            pz + dz * b + cz * hw,
            px + dx * b - cx * hw,
            py + dy * b - cy * hw,
            pz + dz * b - cz * hw,
            colHilt,
            mid
         );
         float tx = px + dx * len;
         float ty = py + dy * len;
         float tz = pz + dz * len;
         this.bladeQuad(
            f,
            px + dx * b - cx * hw,
            py + dy * b - cy * hw,
            pz + dz * b - cz * hw,
            px + dx * b + cx * hw,
            py + dy * b + cy * hw,
            pz + dz * b + cz * hw,
            tx,
            ty,
            tz,
            tx,
            ty,
            tz,
            mid,
            colTip
         );
         float gw = w * 1.6F;
         float gt = w * 0.18F;
         this.bladeQuad(
            f,
            px - cx * gw - dx * gt,
            py - cy * gw - dy * gt,
            pz - cz * gw - dz * gt,
            px + cx * gw - dx * gt,
            py + cy * gw - dy * gt,
            pz + cz * gw - dz * gt,
            px + cx * gw + dx * gt,
            py + cy * gw + dy * gt,
            pz + cz * gw + dz * gt,
            px - cx * gw + dx * gt,
            py - cy * gw + dy * gt,
            pz - cz * gw + dz * gt,
            colHilt,
            colHilt
         );
         float gr = w * 0.18F;
         float gl = len * 0.24F;
         this.bladeQuad(
            f,
            px - cx * gr,
            py - cy * gr,
            pz - cz * gr,
            px + cx * gr,
            py + cy * gr,
            pz + cz * gr,
            px + cx * gr - dx * gl,
            py + cy * gr - dy * gl,
            pz + cz * gr - dz * gl,
            px - cx * gr - dx * gl,
            py - cy * gr - dy * gl,
            pz - cz * gr - dz * gl,
            colHilt,
            colHilt
         );
      }
   }

   private void bladeQuad(
      VfxFrame f, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int colAB, int colCD
   ) {
      f.p3(ax, ay, az, this.pa);
      f.p3(bx, by, bz, this.pb);
      f.p3(cx, cy, cz, this.pc);
      f.p3(dx, dy, dz, this.pd);
      this.quad(this.pa, colAB, this.pb, colAB, this.pc, colCD, this.pd, colCD);
   }

   public void flames(VfxFrame f, float count, float r, float h, float w, float flicker, float seed, int colBase, int colTip) {
      int n = Math.min(128, this.count(count));
      if (n == 0 || h <= 0.0F || w <= 0.0F || clear(colBase) && clear(colTip)) {
         return;
      }
      float[] p = new float[3];
      float[] q = new float[3];

      for (int i = 0; i < n; i++) {
         float s = seed + i * 3.97F;
         float a = (i + VfxMath.hash(s) * 0.8F) * (float) (Math.PI * 2) / n;
         float rr = r * (0.4F + 0.6F * VfxMath.sqrt(VfxMath.hash(s + 1.3F)));
         float ph = VfxMath.hash(s + 2.2F) * (float) (Math.PI * 2);
         float sp = 0.8F + 0.5F * VfxMath.hash(s + 2.9F);
         float hi = h * (0.55F + 0.45F * VfxMath.hash(s + 3.6F)) * (1.0F - flicker * 0.35F * (0.5F + 0.5F * (float)Math.sin(this.t * 0.45F * sp + ph)));
         float bx = (float)Math.cos(a) * rr;
         float bz = (float)Math.sin(a) * rr;
         float wi = w * (0.7F + 0.3F * VfxMath.hash(s + 4.4F));
         float pw = 0.0F;
         int pcol = 0;

         for (int j = 0; j <= 10; j++) {
            float k = j / 10.0F;
            float sw = flicker * 0.3F * hi * k * k;
            float x = bx * (1.0F - 0.5F * k) + sw * (float)Math.sin(this.t * 0.3F * sp + k * 3.0F + ph);
            float z = bz * (1.0F - 0.5F * k) + sw * (float)Math.cos(this.t * 0.23F * sp + k * 2.4F + ph);
            f.p3(x, hi * k, z, p);
            float ws = wi * f.scale * (float)Math.sin(Math.min(1.0F, k * 1.6F + 0.12F) * (float) Math.PI * 0.5F) * (1.0F - k);
            int col = VfxMath.lerpArgb(colBase, colTip, k);
            if (j > 0) {
               this.ribbon(q[0], q[1], q[2], p[0], p[1], p[2], pw, ws, pcol, col);
            }

            q[0] = p[0];
            q[1] = p[1];
            q[2] = p[2];
            pw = ws;
            pcol = col;
         }
      }
   }

   public void butterflies(VfxFrame f, float count, float r, float h, float speed, float size, float seed, int colA, int colB) {
      int n = Math.min(256, this.count(count));
      if (n == 0 || size <= 0.0F || clear(colA) && clear(colB)) {
         return;
      }
      for (int i = 0; i < n; i++) {
         float s = seed + i * 5.23F;
         float dir = VfxMath.hash(s) < 0.5F ? -1.0F : 1.0F;
         float ph = VfxMath.hash(s + 1.7F) * (float) (Math.PI * 2);
         float sp = 0.7F + 0.6F * VfxMath.hash(s + 2.3F);
         float a = ph + dir * this.t * speed * sp * (float) (Math.PI / 180.0) + 0.4F * (float)Math.sin(this.t * 0.04F + ph);
         float rr = r * (0.55F + 0.45F * VfxMath.hash(s + 3.1F)) + r * 0.2F * (float)Math.sin(this.t * 0.031F * sp + ph * 2.0F);
         float flap = (float)Math.sin(this.t * 1.1F * sp + ph * 3.0F) * 1.05F + 0.25F;
         float y = h * (0.2F + 0.7F * VfxMath.hash(s + 4.3F)) + 0.25F * (float)Math.sin(this.t * 0.05F + ph) + 0.03F * (float)Math.sin(flap);
         float ca = (float)Math.cos(a);
         float sa = (float)Math.sin(a);
         float px = ca * rr;
         float pz = sa * rr;
         float fx = -sa * dir;
         float fz = ca * dir;
         float sz = size * (0.7F + 0.6F * VfxMath.hash(s + 5.5F)) * 0.5F;
         int col = VfxMath.lerpArgb(colA, colB, VfxMath.hash(s + 6.2F));
         int edge = VfxMath.fadeArgb(col, 0.55F);
         float cf = (float)Math.cos(flap);
         float sf = (float)Math.sin(flap);

         for (int side = -1; side <= 1; side += 2) {
            float ox = -fz * side * cf * sz;
            float oy = sf * sz;
            float oz = fx * side * cf * sz;
            f.p3(px + fx * sz * 0.25F, y, pz + fz * sz * 0.25F, this.pa);
            f.p3(px + ox + fx * sz * 0.6F, y + oy, pz + oz + fz * sz * 0.6F, this.pb);
            f.p3(px + ox * 0.8F - fx * sz * 0.45F, y + oy * 0.8F, pz + oz * 0.8F - fz * sz * 0.45F, this.pc);
            f.p3(px - fx * sz * 0.3F, y, pz - fz * sz * 0.3F, this.pd);
            this.quad(this.pa, col, this.pb, edge, this.pc, edge, this.pd, col);
         }
      }
   }

   public void featherBurst(VfxFrame f, float count, float age, float speed, float fall, float life, float size, float seed, int colA, int colB) {
      int n = Math.min(512, this.count(count));
      if (n == 0 || size <= 0.0F || life <= 0.0F || age < 0.0F || clear(colA) && clear(colB)) {
         return;
      }
      for (int i = 0; i < n; i++) {
         float s = seed + i * 4.71F;
         float li = life * (0.7F + 0.6F * VfxMath.hash(s + 0.9F));
         float k = age / li;
         if (k >= 1.0F) {
            continue;
         }
         float a = VfxMath.hash(s) * (float) (Math.PI * 2);
         float up = 0.15F + 0.85F * VfxMath.hash(s + 1.3F);
         float v = speed * (0.5F + 0.9F * VfxMath.hash(s + 2.1F));
         float d = v * (1.0F - (float)Math.exp(-age * 0.12F)) / 0.12F;
         float ph = VfxMath.hash(s + 3.7F) * (float) (Math.PI * 2);
         float sw = size * 0.8F * Math.min(1.0F, age * 0.05F);
         float px = (float)Math.cos(a) * d + sw * (float)Math.sin(age * 0.09F + ph);
         float pz = (float)Math.sin(a) * d + sw * (float)Math.cos(age * 0.07F + ph * 1.3F);
         float y = up * d * 0.6F - fall * age;
         float th = a + ph + age * 0.05F * (0.5F + VfxMath.hash(s + 4.4F));
         float fi = age * 0.08F + ph * 2.0F;
         float ct = (float)Math.cos(th);
         float st = (float)Math.sin(th);
         float cf = (float)Math.cos(fi);
         float sf = (float)Math.sin(fi);
         float sz = size * (0.6F + 0.6F * VfxMath.hash(s + 5.9F)) * 0.5F;
         float nw = sz * 0.28F;
         float ux = ct * sz;
         float uz = st * sz;
         float vx = -st * cf * nw;
         float vy = sf * nw;
         float vz = ct * cf * nw;
         int col = VfxMath.fadeArgb(VfxMath.lerpArgb(colA, colB, VfxMath.hash(s + 6.6F)), Math.min(1.0F, (1.0F - k) * 3.0F));
         if (clear(col)) {
            continue;
         }
         int quill = VfxMath.fadeArgb(col, 0.6F);
         f.p3(px + ux, y, pz + uz, this.pa);
         f.p3(px + vx + ux * 0.15F, y + vy, pz + vz + uz * 0.15F, this.pb);
         f.p3(px - ux * 0.8F, y, pz - uz * 0.8F, this.pc);
         f.p3(px - vx + ux * 0.15F, y - vy, pz - vz + uz * 0.15F, this.pd);
         this.quad(this.pa, col, this.pb, col, this.pc, quill, this.pd, col);
      }
   }

   public void pillar(VfxFrame f, float r, float h, float core, float flicker, int colBase, int colTop) {
      if (r <= 0.0F || h <= 0.0F || clear(colBase) && clear(colTop)) {
         return;
      }
      float[] p = new float[3];
      float[] q = new float[3];
      float pw = 0.0F;
      int pcol = 0;

      for (int j = 0; j <= 12; j++) {
         float k = j / 12.0F;
         f.p3(0.0F, h * k, 0.0F, p);
         float ws = r * f.scale * (1.0F - 0.55F * k) * (1.0F + flicker * 0.2F * (float)Math.sin(this.t * 0.21F + k * 5.0F));
         int col = VfxMath.lerpArgb(colBase, colTop, k);
         if (j > 0) {
            this.softStrip(q[0], q[1], q[2], p[0], p[1], p[2], pw, ws, pcol, col);
            if (core > 0.0F) {
               this.softStrip(q[0], q[1], q[2], p[0], p[1], p[2], pw * core, ws * core, pcol, col);
            }
         }

         q[0] = p[0];
         q[1] = p[1];
         q[2] = p[2];
         pw = ws;
         pcol = col;
      }
   }

   private void softStrip(float ax, float ay, float az, float bx, float by, float bz, float wa, float wb, int ca, int cb) {
      float dx = bx - ax;
      float dy = by - ay;
      float dz = bz - az;
      float mx = (ax + bx) * 0.5F;
      float my = (ay + by) * 0.5F;
      float mz = (az + bz) * 0.5F;
      float tx = this.cx - mx;
      float ty = this.cy - my;
      float tz = this.cz - mz;
      float sx = dy * tz - dz * ty;
      float sy = dz * tx - dx * tz;
      float sz = dx * ty - dy * tx;
      float l = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (l < 1.0E-7F) {
         return;
      }
      sx /= l;
      sy /= l;
      sz /= l;
      int ea = VfxMath.fadeArgb(ca, 0.0F);
      int eb = VfxMath.fadeArgb(cb, 0.0F);

      for (int side = -1; side <= 1; side += 2) {
         this.pa[0] = ax;
         this.pa[1] = ay;
         this.pa[2] = az;
         this.pb[0] = bx;
         this.pb[1] = by;
         this.pb[2] = bz;
         this.pc[0] = bx + sx * wb * side;
         this.pc[1] = by + sy * wb * side;
         this.pc[2] = bz + sz * wb * side;
         this.pd[0] = ax + sx * wa * side;
         this.pd[1] = ay + sy * wa * side;
         this.pd[2] = az + sz * wa * side;
         this.quad(this.pa, ca, this.pb, cb, this.pc, eb, this.pd, ea);
      }
   }

   public void shockwave(VfxFrame f, float r, float height, float age, float life, float w, int colSurface, int colRing) {
      if (r <= 0.0F || life <= 0.0F || age < 0.0F || age >= life) {
         return;
      }
      float k = age / life;
      float e = 1.0F - (1.0F - k) * (1.0F - k);
      float rr = r * e;
      float fade = 1.0F - k;
      if (rr <= 1.0E-4F) {
         return;
      }
      if (!clear(colSurface) && height > 0.0F) {
         int segs = 32;
         int rows = 6;

         for (int j = 0; j < rows; j++) {
            float f0 = (float)j / rows;
            float f1 = (float)(j + 1) / rows;
            float p0 = f0 * (float) Math.PI * 0.5F;
            float p1 = f1 * (float) Math.PI * 0.5F;
            float c0 = (float)Math.cos(p0);
            float s0 = (float)Math.sin(p0);
            float c1 = (float)Math.cos(p1);
            float s1 = (float)Math.sin(p1);
            int col0 = VfxMath.fadeArgb(colSurface, fade * (1.0F - f0 * 0.85F));
            int col1 = VfxMath.fadeArgb(colSurface, fade * (1.0F - f1 * 0.85F));

            for (int i = 0; i < segs; i++) {
               float a0 = (float) (Math.PI * 2) * i / segs;
               float a1 = (float) (Math.PI * 2) * (i + 1) / segs;
               float ca0 = (float)Math.cos(a0);
               float sa0 = (float)Math.sin(a0);
               float ca1 = (float)Math.cos(a1);
               float sa1 = (float)Math.sin(a1);
               f.p3(ca0 * rr * c0, rr * height * s0, sa0 * rr * c0, this.pa);
               f.p3(ca1 * rr * c0, rr * height * s0, sa1 * rr * c0, this.pb);
               f.p3(ca1 * rr * c1, rr * height * s1, sa1 * rr * c1, this.pc);
               f.p3(ca0 * rr * c1, rr * height * s1, sa0 * rr * c1, this.pd);
               this.quad(this.pa, col0, this.pb, col0, this.pc, col1, this.pd, col1);
            }
         }
      }

      if (w > 0.0F && !clear(colRing)) {
         int col = VfxMath.fadeArgb(colRing, fade);
         this.ring(f, rr, w * (1.0F - k * 0.5F), 0.0F, 360.0F, 64.0F, 1.0F, col, col);
      }
   }

   public void sigil(VfxFrame f, float r, float strokes, float draw, float w, float seed, int colLine, int colPen) {
      int n = Math.min(64, this.count(strokes));
      if (n == 0 || r <= 0.0F || w <= 0.0F || draw <= 0.0F) {
         return;
      }
      float shown = n * VfxMath.saturate(draw);
      int prev = (int)Math.floor(VfxMath.hash(seed + 0.31F) * 17.0F) % 17;
      float px = nodeX(prev, r);
      float py = nodeY(prev, r);
      float[] p = new float[3];

      for (int i = 0; i < n && i < shown; i++) {
         int next = (int)Math.floor(VfxMath.hash(seed + i * 1.37F + 0.77F) * 17.0F) % 17;
         if (next == prev) {
            next = (next + 5) % 17;
         }

         float nx = nodeX(next, r);
         float ny = nodeY(next, r);
         float k = Math.min(1.0F, shown - i);
         float ex = px + (nx - px) * k;
         float ey = py + (ny - py) * k;
         int c0 = shown - i < 2.0F ? VfxMath.lerpArgb(colLine, colPen, Math.max(0.0F, 1.0F - (shown - i - 1.0F))) : colLine;
         int c1 = shown - i < 1.5F ? colPen : colLine;
         this.flat(f, px, py, ex, ey, w, w, c0, c1);
         if (k < 1.0F || i == n - 1) {
            f.p(ex, ey, p);
            this.sprite(p[0], p[1], p[2], w * 2.5F * f.scale, VfxMath.fadeArgb(colPen, k < 1.0F ? 1.0F : 0.6F));
         }

         px = nx;
         py = ny;
         prev = next;
      }
   }

   private static float nodeX(int node, float r) {
      if (node == 0) {
         return 0.0F;
      } else {
         float rr = node <= 8 ? r : r * 0.5F;
         return rr * (float)Math.cos((node - 1) * (float) (Math.PI * 2) / 8.0F + (node > 8 ? (float) (Math.PI / 8) : 0.0F));
      }
   }

   private static float nodeY(int node, float r) {
      if (node == 0) {
         return 0.0F;
      } else {
         float rr = node <= 8 ? r : r * 0.5F;
         return rr * (float)Math.sin((node - 1) * (float) (Math.PI * 2) / 8.0F + (node > 8 ? (float) (Math.PI / 8) : 0.0F));
      }
   }

   public void embers(VfxFrame f, float count, float r, float h, float speed, float size, float sway, float seed, int colA, int colB) {
      int n = Math.min(512, this.count(count));
      if (n == 0 || h <= 0.0F || size <= 0.0F || clear(colA) && clear(colB)) {
         return;
      }
      float[] p = new float[3];

      for (int i = 0; i < n; i++) {
         float s = seed + i * 3.31F;
         float k = VfxMath.fract(this.t * speed * (0.6F + 0.8F * VfxMath.hash(s + 0.5F)) / h + VfxMath.hash(s));
         float a = VfxMath.hash(s + 1.1F) * (float) (Math.PI * 2);
         float rr = r * VfxMath.sqrt(VfxMath.hash(s + 2.3F));
         float ph = VfxMath.hash(s + 3.7F) * (float) (Math.PI * 2);
         float px = (float)Math.cos(a) * rr + sway * k * (float)Math.sin(this.t * 0.06F + ph);
         float pz = (float)Math.sin(a) * rr + sway * k * (float)Math.cos(this.t * 0.05F + ph * 1.7F);
         float tw = 0.65F + 0.35F * (float)Math.sin(this.t * 0.5F + ph * 3.0F);
         int col = VfxMath.fadeArgb(VfxMath.lerpArgb(colA, colB, k), Math.min(1.0F, (1.0F - k) * 2.0F) * Math.min(1.0F, k * 8.0F) * tw);
         if (clear(col)) {
            continue;
         }
         f.p3(px, k * h, pz, p);
         this.sprite(p[0], p[1], p[2], size * 0.5F * f.scale * (1.0F - 0.6F * k) * (0.6F + 0.6F * VfxMath.hash(s + 5.1F)), col);
      }
   }

   private static float modelKey(VfxModel md, int dir, float x, float y, float z, float rnd) {
      switch (dir) {
         case 0:
            return md.top > 0.0F ? y / md.top : 0.0F;
         case 1:
            return md.top > 0.0F ? 1.0F - y / md.top : 0.0F;
         case 2:
            float dy = y - md.top * 0.5F;
            float d = (float)Math.sqrt(x * x + dy * dy + z * z);
            return md.radius > 0.0F ? d / md.radius : 0.0F;
         default:
            return rnd;
      }
   }

   private static int frontCol(int colLine, int colFront, float past, float g) {
      if (g <= 0.0F) {
         return colLine;
      }
      return VfxMath.lerpArgb(colFront, colLine, Math.min(1.0F, past / g));
   }

   public void modelWire(VfxFrame f, String name, float size, float build, float dir, float glow, float w, float dots, int colLine, int colFront) {
      VfxModel md = VfxModels.get(name);
      if (md.edges == 0 || size <= 0.0F || build <= 0.0F || clear(colLine) && clear(colFront)) {
         return;
      }
      int d = (int)dir;
      float g = Math.max(0.0F, glow);
      float b = build * (1.0F + g);
      float ws = w * f.scale;
      float[] p = new float[3];
      float[] q = new float[3];
      if (ws > 0.0F) {
         for (int e = 0; e < md.edges; e++) {
            int o = e * 6;
            float ax = md.ep[o];
            float ay = md.ep[o + 1];
            float az = md.ep[o + 2];
            float bx = md.ep[o + 3];
            float by = md.ep[o + 4];
            float bz = md.ep[o + 5];
            float rnd = d == 3 ? VfxMath.hash(e * 0.37F + 3.1F) : 0.0F;
            float ka = modelKey(md, d, ax, ay, az, rnd);
            float kb = modelKey(md, d, bx, by, bz, rnd);
            if (kb < ka) {
               float tx = ax;
               float ty = ay;
               float tz = az;
               float tk = ka;
               ax = bx;
               ay = by;
               az = bz;
               ka = kb;
               bx = tx;
               by = ty;
               bz = tz;
               kb = tk;
            }

            if (b <= ka) {
               continue;
            }
            float fr = kb > ka ? Math.min(1.0F, (b - ka) / (kb - ka)) : 1.0F;
            float ex = ax + (bx - ax) * fr;
            float ey = ay + (by - ay) * fr;
            float ez = az + (bz - az) * fr;
            float ke = ka + (kb - ka) * fr;
            f.p3(ax * size, ay * size, az * size, p);
            f.p3(ex * size, ey * size, ez * size, q);
            this.ribbon(p[0], p[1], p[2], q[0], q[1], q[2], ws, ws, frontCol(colLine, colFront, b - ka, g), frontCol(colLine, colFront, b - ke, g));
         }
      }

      if (dots > 0.0F) {
         for (int v = 0; v < md.verts; v++) {
            float x = md.vp[v * 3];
            float y = md.vp[v * 3 + 1];
            float z = md.vp[v * 3 + 2];
            float k = modelKey(md, d, x, y, z, d == 3 ? VfxMath.hash(v * 0.37F + 5.3F) : 0.0F);
            if (b <= k) {
               continue;
            }
            f.p3(x * size, y * size, z * size, p);
            this.sprite(p[0], p[1], p[2], dots * f.scale, frontCol(colLine, colFront, b - k, g));
         }
      }
   }

   public void modelSolid(
      VfxFrame f,
      String name,
      float size,
      float light,
      float useTex,
      float shade,
      float rimPow,
      float dissolve,
      float dir,
      float edgeW,
      int colTint,
      int colRim,
      int colEdge
   ) {
      VfxModel md = VfxModels.get(name);
      if (md.tris == 0 || size <= 0.0F) {
         return;
      }
      boolean add = light > 0.5F;
      boolean tex = useTex > 0.5F && md.textured;
      boolean body = this.texturedPass ? tex && this.texAdd == add && name.equals(this.texModel) : !tex && !this.xrayPass && this.additive == add;
      boolean glowPass = !this.texturedPass && this.additive && !this.xrayPass;
      boolean rim = glowPass && !clear(colRim);
      boolean edge = glowPass && dissolve > 0.0F && edgeW > 0.0F && !clear(colEdge);
      if (body && clear(colTint)) {
         body = false;
      }

      if (!body && !rim && !edge) {
         return;
      }
      int d = (int)dir;
      float sh = Math.max(0.0F, Math.min(1.0F, shade));
      float[] tp = md.tp;
      float[] tn = md.tn;
      float[] uv = md.tuv;
      float[][] pts = new float[][]{this.pa, this.pb, this.pc};
      int[] bc = new int[3];
      int[] rc = new int[3];

      for (int t3 = 0; t3 < md.tris; t3++) {
         int o = t3 * 9;
         float key = 0.0F;
         if (dissolve > 0.0F) {
            float gx = (tp[o] + tp[o + 3] + tp[o + 6]) / 3.0F;
            float gy = (tp[o + 1] + tp[o + 4] + tp[o + 7]) / 3.0F;
            float gz = (tp[o + 2] + tp[o + 5] + tp[o + 8]) / 3.0F;
            key = modelKey(md, d, gx, gy, gz, d == 3 ? VfxMath.hash(t3 * 0.37F + 1.7F) : 0.0F);
            if (key < dissolve) {
               continue;
            }
         }

         boolean inEdge = edge && key < dissolve + edgeW;
         if (!body && !rim && !inEdge) {
            continue;
         }
         for (int k = 0; k < 3; k++) {
            int i = o + k * 3;
            f.p3(tp[i] * size, tp[i + 1] * size, tp[i + 2] * size, pts[k]);
            if (!body && !rim) {
               continue;
            }
            float nx = f.ux * tn[i] + f.wx * tn[i + 1] + f.vx * tn[i + 2];
            float ny = f.uy * tn[i] + f.wy * tn[i + 1] + f.vy * tn[i + 2];
            float nz = f.uz * tn[i] + f.wz * tn[i + 1] + f.vz * tn[i + 2];
            if (body) {
               float ndl = Math.max(0.0F, nx * LIGHT_X + ny * LIGHT_Y + nz * LIGHT_Z);
               bc[k] = sh > 0.0F ? VfxMath.shadeArgb(colTint, 1.0F - sh + sh * (0.45F + 0.55F * ndl)) : colTint;
            }

            if (rim) {
               float vx = this.cx - pts[k][0];
               float vy = this.cy - pts[k][1];
               float vz = this.cz - pts[k][2];
               float vl = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
               float ndv = vl > 1.0E-6F ? Math.abs(nx * vx + ny * vy + nz * vz) / vl : 1.0F;
               rc[k] = VfxMath.fadeArgb(colRim, (float)Math.pow(Math.max(0.0F, 1.0F - ndv), Math.max(0.1F, rimPow)));
            }
         }

         if (body) {
            if (this.texturedPass) {
               int u = t3 * 6;
               this.texTri(this.pa, uv[u], uv[u + 1], bc[0], this.pb, uv[u + 2], uv[u + 3], bc[1], this.pc, uv[u + 4], uv[u + 5], bc[2]);
            } else {
               this.quad(this.pa, bc[0], this.pb, bc[1], this.pc, bc[2], this.pc, bc[2]);
            }
         }

         if (rim) {
            this.quad(this.pa, rc[0], this.pb, rc[1], this.pc, rc[2], this.pc, rc[2]);
         }

         if (inEdge) {
            int ce = VfxMath.fadeArgb(colEdge, 1.0F - (key - dissolve) / edgeW);
            this.quad(this.pa, ce, this.pb, ce, this.pc, ce, this.pc, ce);
         }
      }
   }

   static {
      float lx = 0.33F;
      float ly = 0.88F;
      float lz = 0.34F;
      float l = (float)Math.sqrt(lx * lx + ly * ly + lz * lz);
      LIGHT_X = lx / l;
      LIGHT_Y = ly / l;
      LIGHT_Z = lz / l;
   }
}
