package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class DomainEffect extends ScholarEffect {
   public DomainEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      float R = this.param(0, 64.0F);
      float alpha = this.fade(t, 20.0F, 40.0F);
      float rise = ScholarFx.smooth(0.0F, 50.0F, t);
      int seed = (int)(origin.x + origin.z * 3.0);
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.08F, 0.0F);
            ScholarFx.diagram(blend, add, m, g, R, 8, t * 0.001F, seed, ScholarFx.BLUE, 0.8F * alpha, ScholarFx.smooth(0.0F, 40.0F, t));
            ScholarFx.diagram(null, add, m, g, 4.0F, 8, -t * 0.01F, seed + 3, ScholarFx.CORE, 0.6F * alpha, ScholarFx.smooth(0.0F, 30.0F, t));
            int meridians = 16;
            int steps = 24;
            float turn = t * 0.0015F;

            for (int i = 0; i < meridians; i++) {
               float a = (float) (Math.PI * 2) * i / meridians + turn;
               Vector3f prev = new Vector3f(Mth.cos(a) * R, 0.1F, Mth.sin(a) * R);
               float pulse = (t * 0.012F + ScholarFx.hash(seed + i)) % 1.0F;

               for (int s = 1; s <= steps; s++) {
                  float k = (float)s / steps;
                  if (k > rise) {
                     break;
                  }

                  float lat = k * (float) (Math.PI / 2);
                  Vector3f p = new Vector3f(Mth.cos(a) * R * Mth.cos(lat), R * Mth.sin(lat), Mth.sin(a) * R * Mth.cos(lat));
                  float glowK = Math.max(0.0F, 1.0F - Math.abs(k - pulse) * 8.0F);
                  float fa = alpha * (0.16F + 0.5F * glowK) * (1.0F - 0.5F * k);
                  ScholarFx.line(add, m, prev, p, cam, 0.12F + 0.2F * glowK, ScholarFx.argb(ScholarFx.BLUE, fa), ScholarFx.argb(ScholarFx.BLUE, fa));
                  prev = p;
               }
            }

            for (int k = 1; k <= 4; k++) {
               float lat = k * (float) (Math.PI / 2) / 5.0F;
               if (lat / (float) (Math.PI / 2) > rise) {
                  break;
               }

               ScholarFx.Frame ring = ScholarFx.Frame.ground(0.0F, R * Mth.sin(lat), 0.0F);
               ScholarFx.ring(add, m, ring, R * Mth.cos(lat), 0.14F, ScholarFx.argb(ScholarFx.BLUE, 0.13F * alpha), turn, (float) (Math.PI * 2), 128);
            }

            int seg = 160;

            for (int i = 0; i < seg; i++) {
               float a0 = (float) (Math.PI * 2) * i / seg;
               float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
               float n0 = 0.4F + 0.6F * StormFx.noise(i * 32.0F / seg + t * 0.02F, t * 0.01F, 32);
               float n1 = 0.4F + 0.6F * StormFx.noise((i + 1) * 32.0F / seg + t * 0.02F, t * 0.01F, 32);
               float x0 = Mth.cos(a0) * R;
               float z0 = Mth.sin(a0) * R;
               float x1 = Mth.cos(a1) * R;
               float z1 = Mth.sin(a1) * R;
               StormFx.quad(
                  blend,
                  m,
                  x0,
                  -1.0F,
                  z0,
                  ScholarFx.argb(ScholarFx.INK, 0.0F),
                  x1,
                  -1.0F,
                  z1,
                  ScholarFx.argb(ScholarFx.INK, 0.0F),
                  x1,
                  0.6F,
                  z1,
                  ScholarFx.argb(ScholarFx.INK, 0.25F * alpha * n1),
                  x0,
                  0.6F,
                  z0,
                  ScholarFx.argb(ScholarFx.INK, 0.25F * alpha * n0)
               );
               StormFx.quad(
                  add,
                  m,
                  x0,
                  0.0F,
                  z0,
                  ScholarFx.argb(ScholarFx.BLUE, 0.35F * alpha * n0),
                  x1,
                  0.0F,
                  z1,
                  ScholarFx.argb(ScholarFx.BLUE, 0.35F * alpha * n1),
                  x1,
                  5.0F,
                  z1,
                  ScholarFx.argb(ScholarFx.BLUE, 0.0F),
                  x0,
                  5.0F,
                  z0,
                  ScholarFx.argb(ScholarFx.BLUE, 0.0F)
               );
            }

            if (rise >= 1.0F) {
               ScholarFx.glow(add, m, 0.0F, R, 0.0F, cam, 6.0F, ScholarFx.CORE, 0.35F * alpha);
               ScholarFx.Frame top = ScholarFx.Frame.ground(0.0F, R, 0.0F);
               ScholarFx.diagram(null, add, m, top, 5.0F, 8, t * 0.004F, seed + 9, ScholarFx.CORE, 0.6F * alpha, ScholarFx.smooth(50.0F, 70.0F, t));
            }
         }
      );
   }
}
