package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class LeverageEffect extends ScholarEffect {
   private final Vector3f[] path = new Vector3f[13];

   public LeverageEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      float R = this.param(0, 12.0F);
      float alpha = this.fade(t, 2.0F, 16.0F);
      int seed = (int)(origin.x * 7.0 + origin.z * 13.0 + origin.y);
      float snap = ScholarFx.smooth(6.0F, 9.0F, t);
      float race = ScholarFx.smooth(7.0F, 22.0F, t);
      ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
         ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.04F, 0.0F);
         float fa = alpha * (1.0F - 0.6F * race);
         int gold = ScholarFx.argb(ScholarFx.GOLD, fa);
         float s = 0.7F;
         ScholarFx.disc(blend, m, g, 1.4F, ScholarFx.argb(ScholarFx.INK, 0.3F * fa), ScholarFx.argb(ScholarFx.INK, 0.0F), 20);

         for (int i = 0; i < 3; i++) {
            float a0 = (float) (-Math.PI / 2) + (float) (Math.PI * 2) * i / 3.0F;
            float a1 = (float) (-Math.PI / 2) + (float) (Math.PI * 2) * (i + 1) / 3.0F;
            ScholarFx.stroke(add, m, g, Mth.cos(a0) * s, Mth.sin(a0) * s, Mth.cos(a1) * s, Mth.sin(a1) * s, 0.06F, gold);
         }

         ScholarFx.ring(add, m, g, s * 1.3F, 0.025F, ScholarFx.argb(ScholarFx.BLUE, fa), t * 0.05F, (float) (Math.PI * 2), 28);
         float lift = snap * 0.6F;
         Vector3f l0 = new Vector3f(-2.2F, 0.3F + lift * 0.4F, 0.4F);
         Vector3f l1 = new Vector3f(-0.05F, 0.25F, 0.0F);
         Vector3f r0 = new Vector3f(0.05F, 0.25F, 0.0F);
         Vector3f r1 = new Vector3f(2.2F, 0.2F + lift, -0.4F);
         int lever = ScholarFx.argb(ScholarFx.CORE, fa);
         ScholarFx.line(add, m, l0, snap > 0.0F ? l1 : r1, cam, 0.07F, lever, lever);
         if (snap > 0.0F) {
            ScholarFx.line(add, m, r0, r1, cam, 0.07F, lever, lever);
         }

         ScholarFx.glow(add, m, 0.0F, 0.3F, 0.0F, cam, 0.6F + 1.2F * snap, ScholarFx.GOLD, 0.6F * snap * (1.0F - race) * alpha);
         if (!(race <= 0.0F)) {
            int spokes = 14;

            for (int i = 0; i < spokes; i++) {
               float a = (float) (Math.PI * 2) * i / spokes + ScholarFx.hash(seed + i) * 0.4F;
               float len = R * (0.45F + 0.5F * ScholarFx.hash(seed + i * 3)) * race;
               Vector3f a0 = new Vector3f(Mth.cos(a) * 0.6F, 0.05F, Mth.sin(a) * 0.6F);
               Vector3f a1 = new Vector3f(Mth.cos(a) * len, 0.05F, Mth.sin(a) * len);
               StormFx.jag(a0, a1, 12, 0.25F, seed + i * 17.0F, this.path);

               for (Vector3f p : this.path) {
                  p.y = 0.05F;
               }

               StormFx.bolt(add, m, this.path, 13, cam, 0.035F, alpha * (1.0F - 0.5F * race), ScholarFx.BLUE, ScholarFx.CORE);
            }

            for (int i = 0; i < 6; i++) {
               float a = (float) (Math.PI * 2) * i / 6.0F + 0.3F;
               float rr = 1.0F + ScholarFx.hash(seed + i * 5) * R * 0.35F;
               Vector3f a0 = new Vector3f(Mth.cos(a) * rr, 0.5F, Mth.sin(a) * rr);
               Vector3f a1 = new Vector3f(a0.x * 0.6F, 0.5F + R * 0.6F * race, a0.z * 0.6F);
               StormFx.jag(a0, a1, 12, 0.3F, seed + i * 31.0F, this.path);
               StormFx.bolt(add, m, this.path, 13, cam, 0.03F, 0.7F * alpha * (1.0F - race * 0.6F), ScholarFx.GOLD, ScholarFx.CORE);
            }
         }
      });
   }
}
