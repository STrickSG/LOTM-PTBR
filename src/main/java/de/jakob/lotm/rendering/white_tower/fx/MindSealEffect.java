package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class MindSealEffect extends ScholarEffect {
   public MindSealEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      if (!ScholarFx.firstPersonSelf(e)) {
         float eye = this.eyeHeight();
         float alpha = this.fade(t, 4.0F, 15.0F);
         float close = ScholarFx.smooth(0.0F, 14.0F, t);
         float flash = ScholarFx.smooth(12.0F, 15.0F, t) * (1.0F - ScholarFx.smooth(15.0F, 30.0F, t));
         int seed = e != null ? e.getId() * 53 : 18;
         float r = Mth.lerp(close, 1.1F, 0.48F) * Math.max(1.0F, (e != null ? e.getBbWidth() : 0.6F) / 0.6F * 0.8F);
         float yaw = this.yaw();
         ScholarFx.draw(
            pose,
            origin,
            (blend, add, m, cam) -> {
               float steady = 0.55F + 0.45F * flash;

               for (int k = 0; k < 2; k++) {
                  ScholarFx.Frame ring = new ScholarFx.Frame().at(0.0F, eye, 0.0F);
                  float spin = t * 0.03F * (k == 0 ? 1 : -1);
                  float az = (k == 0 ? 0.0F : (float) (Math.PI / 2)) + spin + (1.0F - close) * (k == 0 ? -1.4F : 1.4F);
                  ring.u.set(Mth.cos(az), 0.0F, Mth.sin(az));
                  ring.v.set(0.0F, 1.0F, 0.0F);
                  ScholarFx.ring(blend, m, ring, r, 0.08F, ScholarFx.argb(ScholarFx.INK, 0.2F * alpha), 0.0F, (float) (Math.PI * 2), 32);
                  ScholarFx.ring(add, m, ring, r, 0.015F, ScholarFx.argb(ScholarFx.CORE, steady * alpha), 0.0F, (float) (Math.PI * 2), 32);
                  ScholarFx.runeCircle(
                     add, m, ring, r + 0.06F, 16, 0.035F, -spin * 2.0F, seed + k * 70, 0.01F, ScholarFx.argb(ScholarFx.BLUE, 0.85F * alpha), 1.0F
                  );
               }

               ScholarFx.Frame equator = ScholarFx.Frame.ground(0.0F, eye, 0.0F);
               ScholarFx.ring(add, m, equator, r, 0.015F, ScholarFx.argb(ScholarFx.BLUE, 0.6F * alpha * close), 0.0F, (float) (Math.PI * 2), 32);
               Vector3f fwd = new Vector3f(Mth.sin(yaw), 0.0F, Mth.cos(yaw));
               ScholarFx.Frame brow = ScholarFx.Frame.facing(fwd.x * (r + 0.02F), eye + 0.12F, fwd.z * (r + 0.02F), fwd);
               ScholarFx.diagram(null, add, m, brow, 0.14F, 4, t * 0.05F, seed, ScholarFx.GOLD, alpha * close, close);
               ScholarFx.glow(add, m, brow.o.x, brow.o.y, brow.o.z, cam, 0.25F + 0.4F * flash, ScholarFx.GOLD, (0.2F + 0.5F * flash) * alpha);

               for (int i = 0; i < 5; i++) {
                  float s = seed + i * 5.3F;
                  float a = t * (0.03F + 0.04F * ScholarFx.hash(s)) * (i % 2 == 0 ? 1 : -1) + ScholarFx.hash(s + 1.0F) * (float) (Math.PI * 2);
                  float rr = r * (1.25F + 0.25F * Mth.sin(t * 0.07F + i));
                  float y = eye + 0.25F * Mth.sin(t * 0.05F + i * 2.0F);
                  ScholarFx.Frame f = ScholarFx.Frame.billboard(Mth.cos(a) * rr, y, Mth.sin(a) * rr, cam).spin(t * 0.1F + i);
                  ScholarFx.rune(add, m, f, 0.0F, 0.0F, 0.04F, (int)s, 0.01F, ScholarFx.argb(ScholarFx.VIOLET, 0.7F * alpha));
               }
            }
         );
      }
   }
}
