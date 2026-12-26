package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class AnalysisAuraEffect extends ScholarEffect {
   public AnalysisAuraEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      if (e != null) {
         float alpha = ScholarFx.smooth(0.0F, 12.0F, t);
         boolean self = ScholarFx.firstPersonSelf(e);
         float eye = this.eyeHeight();
         float yaw = this.yaw();
         int seed = e.getId() * 13;
         ScholarFx.draw(
            pose,
            origin,
            (blend, add, m, cam) -> {
               ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.04F, 0.0F);
               ScholarFx.diagram(blend, add, m, g, 0.85F, 5, t * 0.015F, seed, ScholarFx.BLUE, 0.4F * alpha, 1.0F);
               if (!self) {
                  float head = eye + 0.08F;

                  for (int k = 0; k < 2; k++) {
                     ScholarFx.Frame ring = new ScholarFx.Frame().at(0.0F, head, 0.0F);
                     float tilt = k == 0 ? 0.35F : -0.5F;
                     ring.u.set(Mth.cos(t * 0.04F + k * 2.0F), 0.0F, Mth.sin(t * 0.04F + k * 2.0F));
                     Vector3f side = new Vector3f(ring.u).cross(0.0F, 1.0F, 0.0F).normalize();
                     ring.v.set(side).mul(Mth.cos(tilt)).add(0.0F, Mth.sin(tilt), 0.0F).normalize();
                     float r = 0.42F + 0.06F * k;
                     ScholarFx.ring(add, m, ring, r, 0.012F, ScholarFx.argb(ScholarFx.BLUE, 0.55F * alpha), 0.0F, (float) (Math.PI * 2), 32);
                     ScholarFx.runeCircle(
                        add,
                        m,
                        ring,
                        r + 0.04F,
                        16,
                        0.022F,
                        (k == 0 ? 1 : -1) * t * 0.05F,
                        seed + k * 50,
                        0.008F,
                        ScholarFx.argb(ScholarFx.CORE, 0.6F * alpha),
                        1.0F
                     );
                  }

                  Vector3f fwd = new Vector3f(Mth.sin(yaw), 0.0F, Mth.cos(yaw));
                  Vector3f right = new Vector3f(fwd).cross(0.0F, 1.0F, 0.0F).normalize();
                  ScholarFx.Frame lens = ScholarFx.Frame.facing(fwd.x * 0.32F + right.x * 0.1F, eye, fwd.z * 0.32F + right.z * 0.1F, fwd);
                  ScholarFx.ring(add, m, lens, 0.07F, 0.01F, ScholarFx.argb(ScholarFx.GOLD, 0.8F * alpha), 0.0F, (float) (Math.PI * 2), 16);
                  ScholarFx.disc(add, m, lens, 0.065F, ScholarFx.argb(ScholarFx.BLUE, 0.15F * alpha), ScholarFx.argb(ScholarFx.BLUE, 0.05F * alpha), 12);
               }
            }
         );
      }
   }
}
