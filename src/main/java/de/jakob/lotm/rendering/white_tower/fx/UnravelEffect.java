package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class UnravelEffect extends ScholarEffect {
   public UnravelEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      boolean removed = this.param(0, 1.0F) > 0.5F;
      float h = this.height();
      float w = this.width();
      float alpha = this.fade(t, 3.0F, 12.0F);
      float ravel = removed ? ScholarFx.smooth(8.0F, 30.0F, t) : 0.15F * ScholarFx.smooth(8.0F, 16.0F, t);
      float ry = h * 0.62F + 0.3F;
      float rx = Math.max(0.6F, w * 0.8F + 0.3F);
      float cy = h * 0.5F;
      int seed = e != null ? e.getId() * 47 : 16;
      ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
         int meridians = 10;
         int steps = 16;

         for (int i = 0; i < meridians; i++) {
            float a = (float) (Math.PI * 2) * i / meridians + t * 0.01F;
            float letGo = Mth.clamp(ravel * 1.4F - ScholarFx.hash(seed + i) * 0.4F, 0.0F, 1.0F);
            Vector3f prev = null;

            for (int s = 0; s <= steps; s++) {
               float lat = (float) (-Math.PI / 2) + (float) Math.PI * s / steps;
               float ring = Mth.cos(lat);
               float x = Mth.cos(a) * rx * ring;
               float z = Mth.sin(a) * rx * ring;
               float y = cy + Mth.sin(lat) * ry;
               float loose = Mth.clamp(letGo * 1.3F - (float)s / steps, 0.0F, 1.0F);
               if (loose > 0.0F) {
                  float curl = loose * 2.2F;
                  x += Mth.cos(a + curl) * loose * 0.9F;
                  z += Mth.sin(a + curl) * loose * 0.9F;
                  y -= loose * loose * 0.8F;
               }

               Vector3f p = new Vector3f(x, y, z);
               if (prev != null) {
                  float fa = alpha * (1.0F - loose) * (removed ? 1.0F : 0.7F) * (0.6F + 0.4F * Mth.sin(t * 0.5F + i));
                  ScholarFx.line(add, m, prev, p, cam, 0.016F, ScholarFx.argb(ScholarFx.BLUE, fa), ScholarFx.argb(ScholarFx.CORE, fa));
               }

               prev = p;
            }
         }

         for (int k = 1; k < 5; k++) {
            float latx = (float) (-Math.PI / 2) + (float) Math.PI * k / 5.0F;
            float yx = cy + Mth.sin(latx) * ry - ravel * ravel * 0.6F * k;
            float rr = Mth.cos(latx) * rx * (1.0F + ravel * 0.3F);
            float fa = alpha * (1.0F - ravel);
            ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, yx, 0.0F);
            ScholarFx.ring(add, m, g, rr, 0.014F, ScholarFx.argb(ScholarFx.BLUE, 0.8F * fa), 0.0F, (float) (Math.PI * 2), 32);
         }

         float seam = ScholarFx.smooth(4.0F, 10.0F, t) * (1.0F - ScholarFx.smooth(14.0F, 24.0F, t));
         ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, cy, 0.0F);
         ScholarFx.ring(add, m, g, rx * 1.02F, 0.05F, ScholarFx.argb(ScholarFx.CORE, seam * alpha), t * 0.2F, 3.7699115F * seam, 32);
         ScholarFx.ring(blend, m, g, rx * 1.02F, 0.3F, ScholarFx.argb(ScholarFx.INK, 0.2F * seam * alpha), t * 0.2F, 3.7699115F * seam, 32);
      });
   }
}
