package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class OpenSourceEffect extends ScholarEffect {
   public OpenSourceEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      if (e != null) {
         float alpha = this.fade(t, 3.0F, 8.0F) * (ScholarFx.firstPersonSelf(e) ? 0.7F : 1.0F);
         Vec3 hand = this.hand(origin);
         float yaw = this.yaw();
         Vector3f fwd = new Vector3f(Mth.sin(yaw), 0.0F, Mth.cos(yaw));
         int seed = e.getId() * 61;
         float fold = ScholarFx.smooth(8.0F, 18.0F, t);
         float write = ScholarFx.smooth(10.0F, 26.0F, t);
         float glowUp = ScholarFx.smooth(24.0F, 27.0F, t) * (1.0F - ScholarFx.smooth(27.0F, 34.0F, t));
         ScholarFx.draw(
            pose,
            origin,
            (blend, add, m, cam) -> {
               Vector3f c = new Vector3f((float)hand.x, (float)hand.y + 0.35F * (1.0F - fold), (float)hand.z).add(new Vector3f(fwd).mul(0.15F * (1.0F - fold)));
               ScholarFx.Frame circle = ScholarFx.Frame.facing(c.x, c.y, c.z, new Vector3f(fwd).mul(Mth.cos(fold * 1.2F)).add(0.0F, Mth.sin(fold * 1.2F), 0.0F));
               ScholarFx.diagram(
                  blend,
                  add,
                  m,
                  circle,
                  0.32F * (1.0F - 0.5F * fold),
                  5,
                  t * 0.06F,
                  seed,
                  ScholarFx.BLUE,
                  alpha * (1.0F - write * 0.8F),
                  ScholarFx.smooth(0.0F, 8.0F, t)
               );
               ScholarFx.Frame page = new ScholarFx.Frame().at((float)hand.x, (float)hand.y, (float)hand.z);
               page.u.set(fwd).cross(0.0F, 1.0F, 0.0F).normalize();
               page.v.set(fwd).mul(0.6F).add(0.0F, 0.8F, 0.0F).normalize();
               float pw = 0.16F * ScholarFx.smooth(6.0F, 12.0F, t);
               float ph = 0.22F * ScholarFx.smooth(6.0F, 12.0F, t);
               ScholarFx.panel(blend, m, page, -pw, -ph, pw, ph, ScholarFx.argb(ScholarFx.INK, 0.3F * alpha));
               ScholarFx.panel(add, m, page, -pw, -ph, pw, ph, ScholarFx.argb(ScholarFx.PARCH, 0.22F * alpha), ScholarFx.argb(ScholarFx.PARCH, 0.12F * alpha));
               ScholarFx.brackets(add, m, page, pw, ph, pw * 0.3F, 0.008F, ScholarFx.argb(ScholarFx.GOLD, alpha));
               int rows = 6;

               for (int r = 0; r < rows; r++) {
                  float fill = Mth.clamp(write * rows - r, 0.0F, 1.0F);
                  if (fill <= 0.0F) {
                     break;
                  }

                  float y = ph - 0.04F - r * 0.065F;

                  for (int k = 0; k < 4.0F * fill; k++) {
                     ScholarFx.rune(add, m, page, -pw + 0.04F + k * 0.07F, y, 0.016F, seed + r * 7 + k, 0.006F, ScholarFx.argb(ScholarFx.BLUE, alpha));
                  }
               }

               ScholarFx.glow(add, m, (float)hand.x, (float)hand.y, (float)hand.z, cam, 0.35F, ScholarFx.PARCH, 0.5F * glowUp * alpha);

               for (int i = 0; i < 8; i++) {
                  float s = seed + i * 3.3F;
                  float life = (t * 0.08F + ScholarFx.hash(s)) % 1.0F;
                  float a = fold * (1.0F - write) * Mth.sin(life * (float) Math.PI) * alpha;
                  if (!(a <= 0.01F)) {
                     Vector3f p = new Vector3f(c).lerp(new Vector3f((float)hand.x, (float)hand.y, (float)hand.z), life);
                     ScholarFx.Frame f = ScholarFx.Frame.billboard(p.x, p.y, p.z, cam);
                     ScholarFx.rune(add, m, f, (ScholarFx.hash(s + 1.0F) - 0.5F) * 0.2F, 0.0F, 0.025F, (int)s, 0.008F, ScholarFx.argb(ScholarFx.CORE, a));
                  }
               }
            }
         );
      }
   }
}
