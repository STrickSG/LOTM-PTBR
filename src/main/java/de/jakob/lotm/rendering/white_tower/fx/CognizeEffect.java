package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class CognizeEffect extends ScholarEffect {
   public CognizeEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      boolean resisted = this.param(0, 0.0F) > 0.5F;
      float h = this.height();
      float w = this.width();
      float alpha = this.fade(t, 3.0F, 12.0F);
      float close = ScholarFx.smooth(4.0F, resisted ? 30.0F : 20.0F, t) * (resisted ? 0.45F : 1.0F);
      float collapse = resisted ? 0.0F : ScholarFx.smooth(18.0F, 26.0F, t);
      float base = Math.max(0.9F, Math.max(w, h) * 0.65F + 0.4F);
      float r = Mth.lerp(close, base * 1.5F, base * 0.75F) * (1.0F - collapse * 0.9F);
      float cy = h * 0.55F + collapse * (h * 0.45F + 0.5F);
      int seed = e != null ? e.getId() * 29 : 8;
      float[] band = resisted ? ScholarFx.mix(ScholarFx.BLUE, ScholarFx.EMBER, ScholarFx.smooth(14.0F, 26.0F, t)) : ScholarFx.BLUE;
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            float spin = t * (0.05F + 0.25F * close) * (resisted ? 1.0F - ScholarFx.smooth(16.0F, 26.0F, t) * 0.9F : 1.0F);
            float bandAlpha = alpha * (1.0F - collapse);

            for (int k = 0; k < 3; k++) {
               ScholarFx.Frame ring = new ScholarFx.Frame().at(0.0F, cy, 0.0F);
               float tilt = (k - 1) * 0.9F;
               float az = k * 1.1F + spin * 0.3F;
               ring.u.set(Mth.cos(az), 0.0F, Mth.sin(az));
               ring.v.set(-Mth.sin(az) * Mth.cos(tilt), Mth.sin(tilt), Mth.cos(az) * Mth.cos(tilt));
               float sweep = resisted ? (float) (Math.PI * 2) - ScholarFx.smooth(18.0F, 30.0F, t) * 1.6F : (float) (Math.PI * 2);
               ScholarFx.ring(blend, m, ring, r, 0.14F, ScholarFx.argb(ScholarFx.INK, 0.18F * bandAlpha), spin, sweep, 40);
               ScholarFx.ring(add, m, ring, r, 0.018F, ScholarFx.argb(ScholarFx.CORE, 0.8F * bandAlpha), spin, sweep, 40);
               ScholarFx.runeCircle(
                  add,
                  m,
                  ring,
                  r - 0.09F,
                  22,
                  0.05F,
                  spin * (k % 2 == 0 ? 1 : -1),
                  seed + k * 60,
                  0.012F,
                  ScholarFx.argb(band, bandAlpha),
                  resisted ? 1.0F - ScholarFx.smooth(18.0F, 30.0F, t) * 0.4F : 1.0F
               );
            }

            if (!(collapse <= 0.0F)) {
               float cardIn = ScholarFx.smooth(18.0F, 26.0F, t);
               float flash = 1.0F - ScholarFx.smooth(24.0F, 36.0F, t);
               ScholarFx.Frame card = ScholarFx.Frame.billboard(0.0F, h + 0.75F, 0.0F, cam);
               float cw = 0.28F * cardIn;
               float ch = 0.4F * cardIn;
               ScholarFx.panel(blend, m, card, -cw, -ch, cw, ch, ScholarFx.argb(ScholarFx.INK, 0.4F * alpha));
               ScholarFx.panel(add, m, card, -cw, -ch, cw, ch, ScholarFx.argb(ScholarFx.BLUE, 0.15F * alpha), ScholarFx.argb(ScholarFx.CORE, 0.1F * alpha));
               ScholarFx.brackets(add, m, card, cw, ch, cw * 0.4F, 0.015F, ScholarFx.argb(ScholarFx.GOLD, alpha));
               ScholarFx.Frame eyeF = ScholarFx.Frame.billboard(0.0F, h + 0.85F, 0.0F, cam);
               ScholarFx.eye(null, add, m, eyeF, 0.18F, 0.09F, ScholarFx.smooth(22.0F, 28.0F, t), 0.0F, ScholarFx.BLUE, alpha);

               for (int l = 0; l < 3; l++) {
                  float y = -0.1F - l * 0.08F;

                  for (int k = 0; k < 4; k++) {
                     ScholarFx.rune(
                        add, m, card, -0.16F + k * 0.1F, y * cardIn, 0.022F * cardIn, seed + l * 9 + k, 0.007F, ScholarFx.argb(ScholarFx.CORE, 0.8F * alpha)
                     );
                  }
               }

               ScholarFx.glow(add, m, 0.0F, h + 0.75F, 0.0F, cam, 0.9F, ScholarFx.CORE, 0.5F * flash * alpha);
               ScholarFx.sparkle(add, m, card, 0.0F, 0.0F, 0.7F * flash, ScholarFx.argb(ScholarFx.CORE, flash * alpha), ScholarFx.argb(ScholarFx.BLUE, 0.0F));
            }
         }
      );
   }
}
