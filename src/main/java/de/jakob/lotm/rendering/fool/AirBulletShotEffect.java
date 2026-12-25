package de.jakob.lotm.rendering.fool;

import de.jakob.lotm.rendering.vfxkit.VfxCanvas;
import de.jakob.lotm.rendering.vfxkit.VfxEffect;
import de.jakob.lotm.rendering.vfxkit.VfxFrame;
import de.jakob.lotm.rendering.vfxkit.VfxMath;
import de.jakob.lotm.util.data.Location;

public class AirBulletShotEffect extends VfxEffect {
   private final float[] past = new float[3];
   private static final float[] NOSE_Y = new float[]{0.15F, 0.27F, 0.36F, 0.43F, 0.48F, 0.5F};
   private static final float[] NOSE_R = new float[]{1.0F, 0.9F, 0.72F, 0.5F, 0.25F, 0.0F};

   public AirBulletShotEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   private static void bullet(VfxCanvas c, float r, float t, float in) {
      float radius = r * 0.7F;
      float length = r * 5.0F;
      float spin = t * 45.0F;
      VfxFrame fwd = c.frame(0, false, 0.0F, 0.0F, 0.0F, 4, 0.0F, 0.0F, 0.0F, spin, 1.0F);
      int rim = c.argb(AirBulletChargeEffect.AIR, 0.6F * in);
      int core = c.argb(AirBulletChargeEffect.WHITE, 0.8F * in);
      c.tube(
         fwd,
         0.0F,
         -length * 0.5F,
         0.0F,
         0.0F,
         -length * 0.42F,
         0.0F,
         radius * 0.8F,
         radius * 0.95F,
         14.0F,
         spin,
         c.argb(AirBulletChargeEffect.AIR, 0.35F * in),
         rim
      );
      c.tube(fwd, 0.0F, -length * 0.42F, 0.0F, 0.0F, length * NOSE_Y[0], 0.0F, radius * 0.95F, radius, 14.0F, spin, rim, core);

      for (int i = 0; i < NOSE_Y.length - 1; i++) {
         c.tube(
            fwd,
            0.0F,
            length * NOSE_Y[i],
            0.0F,
            0.0F,
            length * NOSE_Y[i + 1],
            0.0F,
            radius * NOSE_R[i],
            radius * NOSE_R[i + 1],
            14.0F,
            spin,
            core,
            c.argb(AirBulletChargeEffect.WHITE, (0.8F + 0.2F * i / (NOSE_Y.length - 1)) * in)
         );
      }

      for (int i = 0; i < 3; i++) {
         float y = -length * 0.3F + i * length * 0.15F;
         float a = 0.5F + 0.5F * VfxMath.sin(t * 2.0F - i * 1.4F);
         VfxFrame band = c.frame(0, false, 0.0F, 0.0F, 0.0F, 4, 0.0F, 0.0F, 0.0F, spin, 1.0F);
         c.tube(
            band,
            0.0F,
            y,
            0.0F,
            0.0F,
            y + length * 0.03F,
            0.0F,
            radius * 1.04F,
            radius * 1.04F,
            14.0F,
            spin + i * 20.0F,
            c.argb(AirBulletChargeEffect.WHITE, 0.5F * a * in),
            c.argb(AirBulletChargeEffect.WHITE, 0.5F * a * in)
         );
      }
   }

   @Override
   protected void draw(VfxCanvas c) {
      float s = this.param(0, 1.0F);
      float p = VfxMath.saturate(this.param(1, 0.0F));
      float t = c.t;
      float in = VfxMath.smooth(0.0F, 1.5F, t);
      float r = s * 0.16F * (1.0F + 0.6F * p);
      VfxFrame b = c.frame(0, false, 0.0F, 0.0F, 0.0F, 1, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
      VfxFrame back = c.frame(0, false, 0.0F, 0.0F, 0.0F, 4, 0.0F, 180.0F, 0.0F, t * 50.0F, 1.0F);
      if (c.blend()) {
         c.tube(
            back,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            r * (5.0F + 4.0F * p),
            0.0F,
            r * 1.1F,
            r * (2.4F + p),
            12.0F,
            t * 20.0F,
            c.argb(AirBulletChargeEffect.DEEP, 0.16F * in),
            c.argb(AirBulletChargeEffect.DEEP, 0.0F)
         );
      } else {
         bullet(c, r, t, in);
         c.glow(b, 0.0F, 0.0F, 0.0F, r * (3.0F + 1.5F * p), c.argb(AirBulletChargeEffect.AIR, (0.35F + 0.25F * p) * in));
         c.trail(b, 5.0F + 3.0F * p, 14.0F, r * 1.4F, 1.0F, c.argb(AirBulletChargeEffect.AIR, 0.45F * in), c.argb(AirBulletChargeEffect.AIR, 0.0F));
         c.helix(
            back,
            r * 1.2F,
            r * (2.2F + p),
            r * (6.0F + 4.0F * p),
            2.0F + p,
            0.02F * s + 0.015F,
            48.0F,
            t * 40.0F,
            c.argb(AirBulletChargeEffect.WHITE, 0.55F * in),
            c.argb(AirBulletChargeEffect.AIR, 0.0F)
         );
         int rings = 3 + Math.round(3.0F * p);

         for (int i = 0; i < rings; i++) {
            float age = 1.0F + i * 2.0F + VfxMath.fract(t / 2.0F) * 2.0F;
            c.past(age, this.past);
            if (this.past[0] != 0.0F || this.past[1] != 0.0F || this.past[2] != 0.0F) {
               float fade = 1.0F - age / (rings * 2.0F + 2.0F);
               VfxFrame f = c.frame(0, false, this.past[0], this.past[1], this.past[2], 4, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
               c.ring(
                  f,
                  r * (1.3F + age * (0.35F + 0.25F * p)),
                  0.03F * s + 0.02F,
                  0.0F,
                  360.0F,
                  36.0F,
                  1.0F,
                  c.argb(AirBulletChargeEffect.AIR, 0.5F * fade * in),
                  c.argb(AirBulletChargeEffect.WHITE, 0.5F * fade * in)
               );
            }
         }

         if (p > 0.5F) {
            VfxFrame front = c.frame(0, false, 0.0F, 0.0F, 0.0F, 4, 0.0F, 0.0F, 0.0F, t * 30.0F, 1.0F);
            c.rays(
               front,
               6.0F,
               r * 1.1F,
               r * (2.2F + 1.5F * p),
               0.03F * s + 0.02F,
               0.8F,
               0.4F,
               t * 25.0F,
               3.0F,
               c.argb(AirBulletChargeEffect.WHITE, (p - 0.5F) * 1.2F * in),
               c.argb(AirBulletChargeEffect.AIR, 0.0F)
            );
         }
      }
   }
}
