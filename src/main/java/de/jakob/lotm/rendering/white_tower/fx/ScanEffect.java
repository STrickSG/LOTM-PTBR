package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class ScanEffect extends ScholarEffect {
   public ScanEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      float scan = Math.max(10.0F, this.param(0, 30.0F));
      float h = this.height();
      float w = this.width();
      float alpha = ScholarFx.smooth(0.0F, 5.0F, t) * (1.0F - ScholarFx.smooth(scan, scan + 12.0F, t));
      if (!(alpha <= 0.01F)) {
         float snap = ScholarFx.smooth(0.0F, 7.0F, t);
         float hw = Math.max(0.45F, w * 0.85F) * (1.6F - 0.6F * snap);
         float hh = h * 0.6F * (1.6F - 0.6F * snap);
         float cy = h * 0.5F;
         int seed = e != null ? e.getId() * 17 : 3;
         ScholarFx.draw(
            pose,
            origin,
            (blend, add, m, cam) -> {
               ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, cy, 0.0F, cam);
               int col = ScholarFx.argb(ScholarFx.BLUE, 0.9F * alpha);
               int core = ScholarFx.argb(ScholarFx.CORE, alpha);
               ScholarFx.brackets(blend, m, f, hw, hh, Math.min(hw, hh) * 0.35F, 0.07F, ScholarFx.argb(ScholarFx.INK, 0.3F * alpha));
               ScholarFx.brackets(add, m, f, hw, hh, Math.min(hw, hh) * 0.35F, 0.03F, core);
               float sweep = t % 20.0F / 20.0F;
               float y = hh - sweep * hh * 2.0F;
               ScholarFx.panel(
                  add, m, f, -hw * 0.92F, y, hw * 0.92F, y + hh * 0.35F, ScholarFx.argb(ScholarFx.BLUE, 0.22F * alpha), ScholarFx.argb(ScholarFx.BLUE, 0.0F)
               );
               ScholarFx.stroke(add, m, f, -hw * 0.92F, y, hw * 0.92F, y, 0.018F, core);

               for (int i = 0; i <= 8; i++) {
                  float ty = -hh + hh * 2.0F * i / 8.0F;
                  ScholarFx.stroke(add, m, f, -hw - 0.04F, ty, -hw - (i % 4 == 0 ? 0.16F : 0.09F), ty, 0.012F, ScholarFx.argb(ScholarFx.BLUE, 0.6F * alpha));
               }

               int lines = Math.min(6, (int)(t / 4.0F));

               for (int l = 0; l < lines; l++) {
                  float ly = hh * 0.8F - l * 0.17F;
                  float written = Mth.clamp((t - l * 4.0F) / 4.0F, 0.0F, 1.0F);
                  int words = 3 + (int)(ScholarFx.hash(seed + l) * 3.0F);
                  ScholarFx.stroke(add, m, f, hw + 0.12F, ly, hw + 0.2F, ly, 0.014F, ScholarFx.argb(ScholarFx.GOLD, 0.8F * alpha));

                  for (int k = 0; k < words * written; k++) {
                     ScholarFx.rune(add, m, f, hw + 0.3F + k * 0.11F, ly, 0.04F, seed + l * 11 + k, 0.012F, col);
                  }
               }

               ScholarFx.Frame top = ScholarFx.Frame.billboard(0.0F, h + 0.35F, 0.0F, cam);
               ScholarFx.ring(add, m, top, 0.13F, 0.015F, col, t * 0.12F, (float) (Math.PI * 3.0 / 2.0), 18);
               ScholarFx.ring(add, m, top, 0.07F, 0.012F, core, -t * 0.2F, (float) Math.PI, 12);
            }
         );
      }
   }
}
