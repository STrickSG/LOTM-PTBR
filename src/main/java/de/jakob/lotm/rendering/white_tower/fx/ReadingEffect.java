package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class ReadingEffect extends ScholarEffect {
   private static final float PAGE_W = 0.3F;
   private static final float PAGE_H = 0.38F;

   public ReadingEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      if (e != null) {
         float hold = Math.max(1.0F, this.param(0, 60.0F));
         float progress = Mth.clamp(t / hold, 0.0F, 1.0F);
         float alpha = ScholarFx.smooth(0.0F, 6.0F, t) * (ScholarFx.firstPersonSelf(e) ? 0.6F : 1.0F);
         Vec3 hand = this.hand(origin);
         float yaw = this.yaw();
         float eye = this.eyeHeight();
         Vector3f fwd = new Vector3f(Mth.sin(yaw), 0.0F, Mth.cos(yaw));
         Vector3f right = new Vector3f(fwd).cross(0.0F, 1.0F, 0.0F).normalize();
         Vector3f upPage = new Vector3f(fwd).mul(0.55F).add(0.0F, 0.83F, 0.0F).normalize();
         float open = 0.28F + 0.05F * Mth.sin(t * 0.15F);
         int seed = e.getId() * 31;
         ScholarFx.draw(
            pose,
            origin,
            (blend, add, m, cam) -> {
               for (int side = -1; side <= 1; side += 2) {
                  ScholarFx.Frame page = new ScholarFx.Frame().at((float)hand.x, (float)hand.y, (float)hand.z);
                  page.u.set(right).mul(side).add(0.0F, open, 0.0F).normalize();
                  page.v.set(upPage);
                  ScholarFx.panel(blend, m, page, 0.0F, 0.0F, 0.3F, 0.38F, ScholarFx.argb(ScholarFx.INK, 0.25F * alpha));
                  ScholarFx.panel(
                     add, m, page, 0.0F, 0.0F, 0.3F, 0.38F, ScholarFx.argb(ScholarFx.PARCH, 0.1F * alpha), ScholarFx.argb(ScholarFx.BLUE, 0.04F * alpha)
                  );
                  ScholarFx.stroke(add, m, page, 0.0F, 0.38F, 0.3F, 0.38F, 0.012F, ScholarFx.argb(ScholarFx.CORE, 0.8F * alpha));
                  ScholarFx.stroke(add, m, page, 0.3F, 0.0F, 0.3F, 0.38F, 0.012F, ScholarFx.argb(ScholarFx.BLUE, 0.7F * alpha));
                  ScholarFx.stroke(add, m, page, 0.0F, 0.0F, 0.3F, 0.0F, 0.012F, ScholarFx.argb(ScholarFx.BLUE, 0.5F * alpha));
                  int rows = 7;

                  for (int r = 0; r < rows; r++) {
                     float rowFill = Mth.clamp(progress * rows - r, 0.0F, 1.0F);
                     if (rowFill <= 0.0F) {
                        break;
                     }

                     float y = 0.32999998F - r * 0.045F;
                     int words = 6;

                     for (int w = 0; w < words * rowFill; w++) {
                        float x = 0.04F + w * 0.042F;
                        ScholarFx.rune(add, m, page, x, y, 0.012F, seed + side * 97 + r * 13 + w, 0.006F, ScholarFx.argb(ScholarFx.CORE, 0.85F * alpha));
                     }
                  }
               }

               ScholarFx.glow(add, m, (float)hand.x, (float)hand.y + 0.12F, (float)hand.z, cam, 0.45F, ScholarFx.BLUE, 0.22F * alpha);

               for (int i = 0; i < 12; i++) {
                  float s = seed + i * 7.3F;
                  float life = (t * 0.045F + ScholarFx.hash(s)) % 1.0F;
                  if (!(t * 0.045F + ScholarFx.hash(s) < 1.0F) || !(life > progress + 0.3F)) {
                     float sx = (ScholarFx.hash(s + 1.0F) - 0.5F) * 0.45F;
                     Vector3f start = new Vector3f((float)hand.x, (float)hand.y + 0.15F, (float)hand.z).add(new Vector3f(right).mul(sx));
                     Vector3f end = new Vector3f(0.0F, eye, 0.0F);
                     float ease = life * life * (3.0F - 2.0F * life);
                     float x = Mth.lerp(ease, start.x, end.x);
                     float z = Mth.lerp(ease, start.z, end.z);
                     float y = Mth.lerp(ease, start.y, end.y) + Mth.sin(life * (float) Math.PI) * 0.25F;
                     float a = Mth.sin(life * (float) Math.PI) * alpha * (1.0F - 0.7F * ScholarFx.smooth(0.7F, 1.0F, life));
                     ScholarFx.Frame f = ScholarFx.Frame.billboard(x, y, z, cam);
                     ScholarFx.rune(add, m, f, 0.0F, 0.0F, 0.035F, (int)s, 0.012F, ScholarFx.argb(ScholarFx.CORE, a));
                     ScholarFx.glow(add, m, x, y, z, cam, 0.08F, ScholarFx.BLUE, 0.35F * a);
                  }
               }

               ScholarFx.Frame ground = ScholarFx.Frame.ground(0.0F, 0.04F, 0.0F).spin(t * 0.02F);
               ScholarFx.diagram(blend, add, m, ground, 0.95F, 6, t * 0.01F, seed, ScholarFx.BLUE, 0.45F * alpha, Math.min(1.0F, progress * 2.0F));
            }
         );
      }
   }
}
