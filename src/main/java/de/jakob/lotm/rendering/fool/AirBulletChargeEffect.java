package de.jakob.lotm.rendering.fool;

import de.jakob.lotm.rendering.vfxkit.VfxCanvas;
import de.jakob.lotm.rendering.vfxkit.VfxEffect;
import de.jakob.lotm.rendering.vfxkit.VfxFrame;
import de.jakob.lotm.rendering.vfxkit.VfxMath;
import de.jakob.lotm.util.data.Location;

public class AirBulletChargeEffect extends VfxEffect {
   static final float[] AIR = new float[]{0.8F, 0.92F, 1.0F};
   static final float[] DEEP = new float[]{0.4F, 0.6F, 0.95F};
   static final float[] WHITE = new float[]{1.0F, 1.0F, 1.0F};

   public AirBulletChargeEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void draw(VfxCanvas c) {
      float s = this.param(0, 1.0F);
      float need = VfxMath.max(1.0F, this.param(1, 40.0F));
      float t = c.t;
      float k = VfxMath.saturate(t / need);
      float full = VfxMath.smooth(need - 2.0F, need + 3.0F, t);
      float in = VfxMath.smooth(0.0F, 4.0F, t);
      float beat = 0.5F + 0.5F * VfxMath.sin(t * 0.9F);
      float r = s * (0.1F + 0.22F * VfxMath.easeOut(k));
      VfxFrame b = c.frame(4, false, 0.0F, 0.0F, 0.0F, 1, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
      if (c.blend()) {
         c.post(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3F * k * in, 0.0F, 0.0F, 0.35F * full * beat, 0.0F, true, 8.0F);
         c.orb(b, 0.0F, 0.0F, 0.0F, r * 1.08F, c.argb(DEEP, 0.08F * in), c.argb(DEEP, 0.2F * in));
      } else {
         c.orb(b, 0.0F, 0.0F, 0.0F, r, c.argb(WHITE, (0.2F + 0.3F * k) * in), c.argb(AIR, (0.45F + 0.4F * k) * in));
         c.glow(b, 0.0F, 0.0F, 0.0F, s * 0.32F * 2.6F, c.argb(AIR, (0.2F + 0.3F * k) * in));

         for (int i = 0; i < 3; i++) {
            float ph = VfxMath.fract((t + i * 4.0F) / 12.0F);
            float rr = VfxMath.lerp(r * 4.5F, r * 1.05F, VfxMath.easeIn(ph));
            float a = VfxMath.sin((float) Math.PI * ph) * (0.35F + 0.5F * k) * in;
            VfxFrame f = c.frame(4, false, 0.0F, 0.0F, 0.0F, 4, 0.0F, 35.0F + i * 55.0F, i * 40.0F, t * 12.0F + i * 70.0F, 1.0F);
            c.ring(f, rr, 0.025F * s + 0.02F, 0.0F, 360.0F, 40.0F, 1.0F, c.argb(AIR, a), c.argb(WHITE, a));
         }

         VfxFrame f = c.frame(4, false, 0.0F, 0.0F, 0.0F, 4, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
         int streaks = 8 + Math.round(10.0F * k);

         for (int i = 0; i < streaks; i++) {
            float h = VfxMath.hash(i * 3.17F + 0.5F);
            float th = VfxMath.hash(i * 7.31F + 1.1F) * (float) (Math.PI * 2);
            float z = VfxMath.hash(i * 5.13F + 2.3F) * 2.0F - 1.0F;
            float q = VfxMath.sqrt(VfxMath.max(0.0F, 1.0F - z * z));
            float dx = VfxMath.cos(th) * q;
            float dz = VfxMath.sin(th) * q;
            float ph = VfxMath.fract(t / 9.0F + h);
            float d0 = VfxMath.lerp(r * 5.5F, r * 1.1F, ph * ph);
            float d1 = d0 + r * 1.6F * (1.0F - ph);
            float a = VfxMath.sin((float) Math.PI * ph) * (0.3F + 0.6F * k) * in;
            c.line(f, dx * d1, z * d1, dz * d1, dx * d0, z * d0, dz * d0, 0.018F * s + 0.012F, c.argb(AIR, 0.0F), c.argb(WHITE, a));
         }

         if (full > 0.01F) {
            c.sparkle(b, s * 0.32F * 2.5F, t * 6.0F, c.argb(WHITE, 0.8F * full));
            VfxFrame turn = c.frame(4, false, 0.0F, 0.0F, 0.0F, 4, 0.0F, 0.0F, 0.0F, t * 8.0F, 1.0F);
            c.waveRing(turn, r * 1.6F, r * 0.15F, 6.0F, t * 0.6F, 0.02F * s + 0.015F, 48.0F, c.argb(AIR, 0.3F * full), c.argb(WHITE, 0.7F * full));
         }
      }
   }
}
