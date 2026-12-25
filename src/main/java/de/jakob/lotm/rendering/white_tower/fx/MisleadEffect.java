package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class MisleadEffect extends ScholarEffect {
   private static final float[] MIRROR = new float[]{0.7F, 0.62F, 1.0F};

   public MisleadEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      if (this.param(6, 0.0F) > 0.5F) {
         this.redirect(pose, t);
      } else {
         this.head(pose, origin, t);
      }
   }

   private void head(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      if (!ScholarFx.firstPersonSelf(e)) {
         float h = this.height();
         float alpha = this.fade(t, 4.0F, 12.0F);
         int seed = e != null ? e.getId() * 43 : 14;
         ScholarFx.draw(
            pose,
            origin,
            (blend, add, m, cam) -> {
               float y = h + 0.1F;
               ScholarFx.Frame ring = new ScholarFx.Frame().at(0.0F, y - 0.25F, 0.0F);
               ring.u.set(1.0F, 0.0F, 0.0F).rotateY(t * 0.05F);
               ring.v.set(0.0F, 0.0F, 1.0F).rotateY(t * 0.05F).rotateX(0.25F);
               ring.u.negate();
               ScholarFx.runeCircle(add, m, ring, 0.5F, 14, 0.045F, -t * 0.06F, seed, 0.012F, ScholarFx.argb(MIRROR, 0.85F * alpha), 1.0F);
               ScholarFx.ring(add, m, ring, 0.43F, 0.01F, ScholarFx.argb(MIRROR, 0.5F * alpha), 0.0F, (float) (Math.PI * 2), 28);
               float settle = ScholarFx.smooth(8.0F, 26.0F, t);
               float wild = (t * 0.6F + Mth.sin(t * 0.37F) * 3.0F) * (1.0F - settle);
               float wrong = (float) (Math.PI * 3.0 / 4.0) + Mth.sin(t * 0.9F) * 0.12F * (1.0F - settle);
               float a = Mth.lerp(settle, wild, wrong);
               ScholarFx.Frame top = ScholarFx.Frame.ground(0.0F, y + 0.35F, 0.0F);
               float len = 0.32F;
               ScholarFx.ring(add, m, top, len * 1.1F, 0.012F, ScholarFx.argb(ScholarFx.CORE, 0.5F * alpha), 0.0F, (float) (Math.PI * 2), 24);
               ScholarFx.stroke(
                  blend, m, top, -Mth.cos(a) * len, -Mth.sin(a) * len, Mth.cos(a) * len, Mth.sin(a) * len, 0.08F, ScholarFx.argb(ScholarFx.INK, 0.3F * alpha)
               );
               ScholarFx.stroke(add, m, top, -Mth.cos(a) * len, -Mth.sin(a) * len, Mth.cos(a) * len, Mth.sin(a) * len, 0.03F, ScholarFx.argb(MIRROR, alpha));
               float tx = Mth.cos(a) * len;
               float ty = Mth.sin(a) * len;
               ScholarFx.stroke(
                  add, m, top, tx, ty, tx - Mth.cos(a + 0.5F) * 0.12F, ty - Mth.sin(a + 0.5F) * 0.12F, 0.03F, ScholarFx.argb(ScholarFx.CORE, alpha)
               );
               ScholarFx.stroke(
                  add, m, top, tx, ty, tx - Mth.cos(a - 0.5F) * 0.12F, ty - Mth.sin(a - 0.5F) * 0.12F, 0.03F, ScholarFx.argb(ScholarFx.CORE, alpha)
               );
            }
         );
      }
   }

   private void redirect(PoseStack pose, float t) {
      Vec3 from = this.getStartPos();
      Vec3 to = this.getEndPos();
      float k = Mth.clamp(t / 10.0F, 0.0F, 1.0F);
      float alpha = 1.0F - ScholarFx.smooth(this.maxDuration - 10.0F, this.maxDuration, t);
      Vec3 delta = to.subtract(from);
      double len = delta.length();
      if (!(len < 0.1)) {
         Vec3 side = delta.cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(len * 0.35);
         ScholarFx.draw(pose, from, (blend, add, m, cam) -> {
            int n = 24;
            Vector3f prev = new Vector3f();

            for (int i = 1; i <= n; i++) {
               float s = (float)i / n;
               if (s > k) {
                  break;
               }

               float bow = Mth.sin(s * (float) Math.PI);
               Vector3f p = new Vector3f((float)(delta.x * s + side.x * bow), (float)(delta.y * s + bow * len * 0.2), (float)(delta.z * s + side.z * bow));
               if (i % 2 == 0) {
                  ScholarFx.line(add, m, prev, p, cam, 0.05F, ScholarFx.argb(MIRROR, alpha), ScholarFx.argb(ScholarFx.CORE, alpha));
               }

               prev = p;
            }

            if (k >= 1.0F) {
               Vector3f end = new Vector3f((float)delta.x, (float)delta.y, (float)delta.z);
               ScholarFx.glow(add, m, end.x, end.y, end.z, cam, 0.6F, MIRROR, 0.5F * alpha);
               ScholarFx.Frame f = ScholarFx.Frame.billboard(end.x, end.y, end.z, cam);
               ScholarFx.sparkle(add, m, f, 0.0F, 0.0F, 0.45F * alpha, ScholarFx.argb(ScholarFx.CORE, alpha), ScholarFx.argb(MIRROR, 0.0F));
            }
         });
      }
   }
}
