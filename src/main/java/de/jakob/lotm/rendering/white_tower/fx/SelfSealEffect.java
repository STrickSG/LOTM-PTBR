package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class SelfSealEffect extends ScholarEffect {
   public SelfSealEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      float h = this.height();
      float w = this.width();
      float alpha = this.fade(t, 3.0F, 14.0F);
      boolean self = ScholarFx.firstPersonSelf(e);
      float maxY = self ? this.eyeHeight() - 0.35F : h + 0.15F;
      float tighten = ScholarFx.smooth(0.0F, 24.0F, t);
      float lock = ScholarFx.smooth(22.0F, 28.0F, t);
      float r = Mth.lerp(tighten, 1.3F, Math.max(0.5F, w * 0.75F + 0.15F));
      int seed = e != null ? e.getId() * 23 : 6;
      float yaw = this.yaw();
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            float chainAlpha = alpha * (1.0F - 0.75F * lock);

            for (int c = 0; c < 3; c++) {
               float phase = c * (float) (Math.PI * 2) / 3.0F + t * 0.12F * (1.0F - lock * 0.8F);
               int links = 26;
               Vector3f prev = null;

               for (int i = 0; i < links; i++) {
                  float k = (float)i / (links - 1);
                  float y = 0.05F + k * (h + 0.1F);
                  if (y > maxY) {
                     break;
                  }

                  float a = phase + k * (float) (Math.PI * 2) * 1.25F;
                  Vector3f p = new Vector3f(Mth.cos(a) * r, y, Mth.sin(a) * r);
                  if (prev != null) {
                     ScholarFx.line(
                        blend, m, prev, p, cam, 0.06F, ScholarFx.argb(ScholarFx.INK, 0.2F * chainAlpha), ScholarFx.argb(ScholarFx.INK, 0.2F * chainAlpha)
                     );
                     ScholarFx.line(
                        add, m, prev, p, cam, 0.016F, ScholarFx.argb(ScholarFx.BLUE, 0.8F * chainAlpha), ScholarFx.argb(ScholarFx.BLUE, 0.8F * chainAlpha)
                     );
                  }

                  if (i % 2 == 0) {
                     ScholarFx.Frame g = ScholarFx.Frame.upright(p.x, p.y, p.z, -a + (float) (Math.PI / 2));
                     ScholarFx.rune(add, m, g, 0.0F, 0.0F, 0.05F, seed + c * 50 + i, 0.012F, ScholarFx.argb(ScholarFx.CORE, chainAlpha));
                  }

                  prev = p;
               }
            }

            if (!(lock <= 0.0F)) {
               for (int kx = 0; kx < 3; kx++) {
                  float yx = 0.2F + kx * (h * 0.38F);
                  if (!(yx > maxY)) {
                     ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, yx, 0.0F);
                     float rr = r * (1.15F - 0.15F * lock);
                     ScholarFx.ring(add, m, g, rr, 0.03F, ScholarFx.argb(ScholarFx.CORE, alpha * lock), 0.0F, (float) (Math.PI * 2), 36);
                     ScholarFx.ring(
                        add,
                        m,
                        g,
                        rr,
                        0.2F,
                        ScholarFx.argb(ScholarFx.BLUE, 0.25F * alpha * lock),
                        ScholarFx.argb(ScholarFx.BLUE, 0.0F),
                        0.0F,
                        (float) (Math.PI * 2),
                        36
                     );
                  }
               }

               if (!self) {
                  Vector3f fwd = new Vector3f(Mth.sin(yaw), 0.0F, Mth.cos(yaw));
                  ScholarFx.Frame seal = ScholarFx.Frame.facing(fwd.x * (r + 0.05F), h * 0.6F, fwd.z * (r + 0.05F), fwd);
                  ScholarFx.diagram(blend, add, m, seal, 0.38F, 4, t * 0.03F, seed, ScholarFx.GOLD, alpha * lock, ScholarFx.smooth(22.0F, 34.0F, t));
                  ScholarFx.sparkle(
                     add,
                     m,
                     seal,
                     0.0F,
                     0.0F,
                     0.25F * lock * (1.0F - ScholarFx.smooth(28.0F, 40.0F, t)),
                     ScholarFx.argb(ScholarFx.CORE, alpha),
                     ScholarFx.argb(ScholarFx.GOLD, 0.0F)
                  );
               }
            }
         }
      );
   }
}
