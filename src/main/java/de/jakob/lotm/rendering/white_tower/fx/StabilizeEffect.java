package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class StabilizeEffect extends ScholarEffect {
   public StabilizeEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      float h = this.height();
      float w = this.width();
      float alpha = this.fade(t, 4.0F, 14.0F);
      boolean self = ScholarFx.firstPersonSelf(e);
      int seed = e != null ? e.getId() * 5 : 2;
      float r = Math.max(0.55F, w * 0.9F + 0.25F);
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            float seal = ScholarFx.smooth(0.0F, 10.0F, t) * (1.0F - ScholarFx.smooth(18.0F, 30.0F, t));
            if (!self) {
               ScholarFx.Frame top = ScholarFx.Frame.ground(0.0F, h + 0.45F, 0.0F);
               ScholarFx.diagram(blend, add, m, top, r * 0.85F, 4, t * 0.02F, seed, ScholarFx.CORE, seal * alpha, ScholarFx.smooth(0.0F, 12.0F, t));
            }

            for (int k = 0; k < 3; k++) {
               float start = 6.0F + k * 5.0F;
               float p = ScholarFx.smooth(start, start + 18.0F, t);
               if (!(p <= 0.0F)) {
                  float rest = 0.05F + k * 0.06F;
                  float y = Mth.lerp(p, h + 0.3F, rest);
                  if (!self || !(y > this.eyeHeight() - 0.3F)) {
                     float rr = r * (1.1F - 0.15F * p);
                     float a = alpha * (0.6F + 0.4F * (1.0F - p));
                     ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, y, 0.0F);
                     ScholarFx.ring(blend, m, g, rr, 0.12F, ScholarFx.argb(ScholarFx.INK, 0.2F * a), 0.0F, (float) (Math.PI * 2), 40);
                     ScholarFx.ring(add, m, g, rr, 0.02F, ScholarFx.argb(ScholarFx.CORE, a), 0.0F, (float) (Math.PI * 2), 40);
                     ScholarFx.ring(
                        add, m, g, rr, 0.25F, ScholarFx.argb(ScholarFx.BLUE, 0.18F * a), ScholarFx.argb(ScholarFx.BLUE, 0.0F), 0.0F, (float) (Math.PI * 2), 40
                     );
                     ScholarFx.runeBand(
                        add,
                        m,
                        rr + 0.02F,
                        y + 0.07F,
                        14,
                        0.05F,
                        t * 0.01F * (k % 2 == 0 ? 1 : -1),
                        seed + k * 30,
                        0.012F,
                        ScholarFx.argb(ScholarFx.BLUE, 0.85F * a),
                        1.0F
                     );
                  }
               }
            }

            float col = ScholarFx.smooth(4.0F, 14.0F, t) * alpha;

            for (int i = 0; i < 24; i++) {
               float a0 = (float) (Math.PI * 2) * i / 24.0F;
               float a1 = (float) (Math.PI * 2) * (i + 1) / 24.0F;
               float rr = r * 0.8F;
               int bottom = ScholarFx.argb(ScholarFx.BLUE, 0.12F * col);
               int top = ScholarFx.argb(ScholarFx.BLUE, 0.0F);
               StormFx.quad(
                  add,
                  m,
                  Mth.cos(a0) * rr,
                  0.02F,
                  Mth.sin(a0) * rr,
                  bottom,
                  Mth.cos(a1) * rr,
                  0.02F,
                  Mth.sin(a1) * rr,
                  bottom,
                  Mth.cos(a1) * rr,
                  h * 1.1F,
                  Mth.sin(a1) * rr,
                  top,
                  Mth.cos(a0) * rr,
                  h * 1.1F,
                  Mth.sin(a0) * rr,
                  top
               );
            }

            ScholarFx.motes(add, m, cam, r * 0.8F, 0.1F, h, 10, t, seed, ScholarFx.CORE, 0.6F * alpha, 0.05F);
         }
      );
   }
}
