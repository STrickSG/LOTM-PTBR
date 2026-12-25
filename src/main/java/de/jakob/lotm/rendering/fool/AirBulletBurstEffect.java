package de.jakob.lotm.rendering.fool;

import de.jakob.lotm.rendering.vfxkit.VfxCanvas;
import de.jakob.lotm.rendering.vfxkit.VfxEffect;
import de.jakob.lotm.rendering.vfxkit.VfxFrame;
import de.jakob.lotm.rendering.vfxkit.VfxMath;
import de.jakob.lotm.util.data.Location;

public class AirBulletBurstEffect extends VfxEffect {
   public AirBulletBurstEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void draw(VfxCanvas c) {
      float s = this.param(0, 1.0F);
      float p = VfxMath.saturate(this.param(1, 0.0F));
      float t = c.t;
      float life = c.T;
      float k = VfxMath.saturate(t / (life * 0.7F));
      float grow = VfxMath.easeOut(k);
      float fade = 1.0F - VfxMath.smooth(life * 0.35F, life, t);
      float r = s * (0.6F + 0.5F * p);
      float big = VfxMath.smooth(0.95F, 1.0F, p);
      VfxFrame b = c.frame(0, false, 0.0F, 0.0F, 0.0F, 1, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
      if (c.blend()) {
         c.shake(1.2F + 3.0F * p, 10.0F + 14.0F * p);
         c.post(
            0.0F,
            0.0F,
            big * (t < 2.0F ? 1.0F : 0.0F),
            big * (1.0F - VfxMath.smooth(1.0F, 6.0F, t)),
            0.35F * p * (1.0F - VfxMath.smooth(0.0F, 6.0F, t)),
            0.0F,
            VfxMath.easeOut(VfxMath.linear(0.0F, 12.0F, t)) * (0.8F + 0.6F * p),
            (0.35F + 0.5F * p) * (1.0F - VfxMath.smooth(3.0F, 14.0F, t)),
            (0.2F + 0.5F * p) * (1.0F - VfxMath.smooth(0.0F, 10.0F, t)),
            0.0F,
            true,
            16.0F + 16.0F * p
         );
         c.disc(b, r * (1.5F + 2.5F * grow), 32.0F, c.argb(AirBulletChargeEffect.DEEP, 0.12F * fade), c.argb(AirBulletChargeEffect.DEEP, 0.0F));
      } else {
         c.glow(b, 0.0F, 0.0F, 0.0F, r * (2.5F + 2.0F * p), c.argb(AirBulletChargeEffect.WHITE, 0.9F * (1.0F - VfxMath.smooth(0.0F, 5.0F, t))));
         c.ring(
            b,
            r * (0.5F + 4.0F * grow),
            r * 0.25F * (1.0F - k) + 0.04F,
            0.0F,
            360.0F,
            48.0F,
            1.0F,
            c.argb(AirBulletChargeEffect.WHITE, 0.8F * fade),
            c.argb(AirBulletChargeEffect.AIR, 0.8F * fade)
         );
         c.ring(
            b,
            r * (0.3F + 2.6F * grow),
            r * 0.6F,
            0.0F,
            360.0F,
            48.0F,
            1.0F,
            c.argb(AirBulletChargeEffect.AIR, 0.25F * fade),
            c.argb(AirBulletChargeEffect.AIR, 0.25F * fade)
         );

         for (int i = 0; i < 3; i++) {
            VfxFrame f = c.frame(0, false, 0.0F, 0.0F, 0.0F, 0, i * 60.0F + VfxMath.hash(c.seed + i) * 40.0F, 60.0F + i * 40.0F, i * 25.0F, 0.0F, 1.0F);
            float g = VfxMath.easeOut(VfxMath.saturate((t - i) / (life * 0.6F)));
            c.ring(
               f,
               r * (0.4F + 3.0F * g),
               0.04F * s + 0.03F,
               0.0F,
               360.0F,
               40.0F,
               1.0F,
               c.argb(AirBulletChargeEffect.AIR, 0.6F * fade),
               c.argb(AirBulletChargeEffect.WHITE, 0.6F * fade)
            );
         }

         VfxFrame up = c.frame(0, false, 0.0F, 0.0F, 0.0F, 0, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
         c.sparks(
            up,
            14.0F + 16.0F * p,
            t,
            0.25F * s + 0.2F,
            360.0F,
            0.0F,
            0.12F,
            12.0F,
            2.5F,
            0.03F * s + 0.02F,
            c.seed,
            c.argb(AirBulletChargeEffect.WHITE, 0.8F),
            c.argb(AirBulletChargeEffect.AIR, 0.0F)
         );
      }
   }
}
