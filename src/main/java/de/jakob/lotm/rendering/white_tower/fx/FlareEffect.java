package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class FlareEffect extends ScholarEffect {
   public FlareEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      float s = this.param(0, 1.0F);
      int variant = (int)this.param(1, 0.0F);
      float life = this.maxDuration;
      float k = Mth.clamp(t / life, 0.0F, 1.0F);
      float burst = 1.0F - (1.0F - k) * (1.0F - k);
      float alpha = 1.0F - ScholarFx.smooth(0.45F, 1.0F, k);

      float[] rgb = switch (variant) {
         case 1 -> ScholarFx.GOLD;
         case 2 -> ScholarFx.EMBER;
         case 3 -> new float[]{0.42F, 0.44F, 0.55F};
         default -> ScholarFx.BLUE;
      };
      int seed = (int)(origin.x * 13.0 + origin.z * 7.0 + origin.y * 3.0);
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, 0.0F, 0.0F, cam);
            if (variant == 3) {
               ScholarFx.disc(
                  blend, m, f, 0.55F * s * (0.6F + 0.4F * burst), ScholarFx.argb(ScholarFx.INK, 0.4F * alpha), ScholarFx.argb(ScholarFx.INK, 0.0F), 18
               );

               for (int i = 0; i < 3; i++) {
                  float a = i * 2.1F + seed;
                  float d = burst * 0.35F * s;
                  ScholarFx.rune(
                     add, m, f, Mth.cos(a) * d, Mth.sin(a) * d - burst * 0.2F * s, 0.12F * s, seed + i, 0.03F * s, ScholarFx.argb(rgb, 0.8F * alpha)
                  );
               }

               ScholarFx.stroke(add, m, f, -0.22F * s, -0.22F * s, 0.22F * s, 0.22F * s, 0.035F * s, ScholarFx.argb(ScholarFx.EMBER, 0.7F * alpha));
               ScholarFx.stroke(add, m, f, -0.22F * s, 0.22F * s, 0.22F * s, -0.22F * s, 0.035F * s, ScholarFx.argb(ScholarFx.EMBER, 0.7F * alpha));
            } else {
               ScholarFx.disc(blend, m, f, 0.5F * s * burst, ScholarFx.argb(ScholarFx.INK, 0.18F * alpha), ScholarFx.argb(ScholarFx.INK, 0.0F), 18);
               ScholarFx.glow(add, m, 0.0F, 0.0F, 0.0F, cam, 0.7F * s * (1.2F - 0.6F * k), rgb, 0.55F * (1.0F - k));
               ScholarFx.ring(add, m, f, 0.75F * s * burst, 0.035F * s, ScholarFx.argb(ScholarFx.CORE, alpha), 0.0F, (float) (Math.PI * 2), 28);
               ScholarFx.ring(
                  add,
                  m,
                  f,
                  0.75F * s * burst,
                  0.3F * s * (1.0F - k),
                  ScholarFx.argb(rgb, 0.3F * alpha),
                  ScholarFx.argb(rgb, 0.0F),
                  0.0F,
                  (float) (Math.PI * 2),
                  28
               );
               ScholarFx.sparkle(add, m, f, 0.0F, 0.0F, 0.6F * s * (1.0F - 0.7F * k), ScholarFx.argb(ScholarFx.CORE, alpha), ScholarFx.argb(rgb, 0.0F));

               for (int i = 0; i < 7; i++) {
                  float a = (float) (Math.PI * 2) * i / 7.0F + ScholarFx.hash(seed + i) * 0.6F;
                  float d = (0.35F + 0.75F * burst) * s;
                  ScholarFx.rune(add, m, f, Mth.cos(a) * d, Mth.sin(a) * d, 0.07F * s, seed + i * 5, 0.022F * s, ScholarFx.argb(rgb, alpha));
               }
            }
         }
      );
   }
}
