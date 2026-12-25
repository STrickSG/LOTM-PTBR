package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class TargetMarkEffect extends ScholarEffect {
   public TargetMarkEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      int style = (int)this.param(0, 0.0F);
      float h = this.height();
      float w = this.width();
      float alpha = this.fade(t, 4.0F, 20.0F) * (0.75F + 0.25F * Mth.sin(t * 0.2F));
      float snap = ScholarFx.smooth(0.0F, 6.0F, t);
      float size = Math.max(0.28F, Math.min(w, h) * 0.45F) * (2.2F - 1.2F * snap);
      float cy = h * 0.58F;
      int seed = e != null ? e.getId() * 37 : 9;
      float[] rgb = style == 1 ? ScholarFx.BLUE : ScholarFx.GOLD;
      ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
         ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, cy, 0.0F, cam);
         Vector3f n = f.normal(new Vector3f());
         f.o.add(n.mul(Math.max(0.3F, w * 0.6F)));
         int col = ScholarFx.argb(rgb, alpha);
         int core = ScholarFx.argb(ScholarFx.CORE, alpha);
         ScholarFx.ring(blend, m, f, size, 0.08F, ScholarFx.argb(ScholarFx.INK, 0.25F * alpha), 0.0F, (float) (Math.PI * 2), 28);
         ScholarFx.ring(add, m, f, size, 0.02F, col, t * 0.04F, (float) (Math.PI * 8.0 / 5.0), 28);
         ScholarFx.ring(add, m, f, size * 0.55F, 0.015F, core, -t * 0.06F, (float) Math.PI, 16);

         for (int k = 0; k < 4; k++) {
            float a = k * (float) (Math.PI / 2) + t * 0.04F;
            ScholarFx.stroke(add, m, f, Mth.cos(a) * size * 0.75F, Mth.sin(a) * size * 0.75F, Mth.cos(a) * size * 1.3F, Mth.sin(a) * size * 1.3F, 0.02F, col);
         }

         if (style == 1) {
            int red = ScholarFx.argb(ScholarFx.EMBER, alpha);
            float s = size * 0.5F;
            ScholarFx.stroke(add, m, f, -0.1F * s, s, 0.2F * s, 0.3F * s, 0.022F, red);
            ScholarFx.stroke(add, m, f, 0.2F * s, 0.3F * s, -0.15F * s, -0.2F * s, 0.022F, red);
            ScholarFx.stroke(add, m, f, -0.15F * s, -0.2F * s, 0.1F * s, -s, 0.022F, red);
            ScholarFx.stroke(add, m, f, 0.2F * s, 0.3F * s, 0.6F * s, 0.45F * s, 0.016F, red);
            ScholarFx.glow(add, m, f.o.x, f.o.y, f.o.z, cam, size * 0.6F, ScholarFx.CRIMSON, 0.35F * alpha);
            ScholarFx.Frame body = ScholarFx.Frame.billboard(0.0F, h * 0.5F, 0.0F, cam);
            ScholarFx.brackets(add, m, body, Math.max(0.45F, w * 0.85F), h * 0.6F, 0.2F, 0.018F, ScholarFx.argb(ScholarFx.BLUE, 0.45F * alpha));
         } else {
            ScholarFx.disc(add, m, f, size * 0.18F, core, ScholarFx.argb(ScholarFx.GOLD, 0.4F * alpha), 12);
            float s = size * 0.35F;
            float y = -size * 1.25F;
            ScholarFx.stroke(add, m, f, -s, y - s * 0.6F, s, y - s * 0.6F, 0.02F, col);
            ScholarFx.stroke(add, m, f, -s, y - s * 0.6F, 0.0F, y + s * 0.4F, 0.02F, col);
            ScholarFx.stroke(add, m, f, s, y - s * 0.6F, 0.0F, y + s * 0.4F, 0.02F, col);
         }

         ScholarFx.rune(add, m, f, size * 1.4F, size * 1.1F, size * 0.16F, seed, 0.012F, col);
      });
   }
}
