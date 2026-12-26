package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class ProphecyEffect extends ScholarEffect {
   public ProphecyEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      if ((int)this.param(1, 0.0F) == 1) {
         this.place(pose, origin, t);
      } else {
         this.foresight(pose, origin, t);
      }
   }

   private void foresight(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      float h = this.height();
      float alpha = this.fade(t, 4.0F, 12.0F);
      float open = ScholarFx.smooth(2.0F, 12.0F, t) * (1.0F - ScholarFx.smooth(this.maxDuration - 12.0F, this.maxDuration - 4.0F, t));
      boolean self = ScholarFx.firstPersonSelf(e);
      int seed = e != null ? e.getId() * 19 : 4;
      float eyeY = h + 0.75F;
      ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
         ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, eyeY, 0.0F, cam);
         ScholarFx.glow(add, m, 0.0F, eyeY, 0.0F, cam, 0.9F, ScholarFx.BLUE, 0.25F * alpha * open);
         ScholarFx.eye(blend, add, m, f, 0.42F, 0.2F, open, Mth.sin(t * 0.07F) * 0.6F, ScholarFx.BLUE, alpha);
         ScholarFx.ring(add, m, f, 0.62F, 0.015F, ScholarFx.argb(ScholarFx.BLUE, 0.5F * alpha * open), t * 0.03F, (float) (Math.PI * 2), 32);
         ScholarFx.runeCircle(add, m, f, 0.7F, 18, 0.035F, -t * 0.02F, seed, 0.01F, ScholarFx.argb(ScholarFx.CORE, 0.7F * alpha * open), 1.0F);
         int threads = 9;
         float fall = ScholarFx.smooth(6.0F, 20.0F, t);

         for (int i = 0; i < threads; i++) {
            float a = (float) (Math.PI * 2) * i / threads + t * 0.01F;
            float rr = 0.7F + 0.15F * Mth.sin(t * 0.1F + i);
            Vector3f prev = new Vector3f(0.0F, eyeY - 0.15F, 0.0F);
            int steps = 10;

            for (int s = 1; s <= steps; s++) {
               float k = (float)s / steps;
               if (k > fall) {
                  break;
               }

               float y = Mth.lerp(k, eyeY - 0.15F, 0.02F);
               float spread = Mth.sin(k * (float) (Math.PI / 2)) * rr;
               Vector3f p = new Vector3f(Mth.cos(a + k * 0.6F) * spread, y, Mth.sin(a + k * 0.6F) * spread);
               if (!self || !(y > this.eyeHeight() - 0.4F) || !(spread < 0.6F)) {
                  float fa = alpha * 0.55F * (1.0F - k * 0.5F);
                  ScholarFx.line(add, m, prev, p, cam, 0.012F, ScholarFx.argb(ScholarFx.CORE, fa), ScholarFx.argb(ScholarFx.BLUE, fa));
               }

               prev = p;
            }

            if (fall >= 1.0F) {
               ScholarFx.glow(add, m, prev.x, 0.04F, prev.z, cam, 0.12F, ScholarFx.BLUE, 0.5F * alpha);
            }
         }
      });
   }

   private void place(PoseStack pose, Vec3 origin, float t) {
      float alpha = this.fade(t, 10.0F, 30.0F) * (0.8F + 0.2F * Mth.sin(t * 0.15F));
      int seed = (int)(origin.x * 3.0 + origin.z * 11.0);
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.05F, 0.0F);
            ScholarFx.diagram(blend, add, m, g, 1.4F, 6, t * 0.02F, seed, ScholarFx.BLUE, 0.8F * alpha, ScholarFx.smooth(0.0F, 25.0F, t));
            float top = 9.0F * ScholarFx.smooth(0.0F, 20.0F, t);
            ScholarFx.line(
               add,
               m,
               new Vector3f(0.0F, 0.0F, 0.0F),
               new Vector3f(0.0F, top, 0.0F),
               cam,
               0.35F,
               ScholarFx.argb(ScholarFx.BLUE, 0.25F * alpha),
               ScholarFx.argb(ScholarFx.BLUE, 0.0F)
            );
            ScholarFx.line(
               add,
               m,
               new Vector3f(0.0F, 0.0F, 0.0F),
               new Vector3f(0.0F, top, 0.0F),
               cam,
               0.06F,
               ScholarFx.argb(ScholarFx.CORE, alpha),
               ScholarFx.argb(ScholarFx.CORE, 0.1F * alpha)
            );
            ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, top + 0.6F, 0.0F, cam);
            ScholarFx.eye(blend, add, m, f, 0.6F, 0.28F, ScholarFx.smooth(15.0F, 30.0F, t), 0.0F, ScholarFx.BLUE, alpha);
            ScholarFx.glow(add, m, 0.0F, top + 0.6F, 0.0F, cam, 1.2F, ScholarFx.BLUE, 0.2F * alpha);
         }
      );
   }
}
