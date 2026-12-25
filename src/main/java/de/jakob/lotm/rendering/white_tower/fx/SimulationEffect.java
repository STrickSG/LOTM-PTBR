package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class SimulationEffect extends ScholarEffect {
   private static final int[][] EDGES = new int[][]{{0, 1}, {1, 3}, {3, 2}, {2, 0}, {4, 5}, {5, 7}, {7, 6}, {6, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
   private static final float[] CORE_RGB = new float[]{0.72F, 0.48F, 1.0F};

   public SimulationEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      if ((int)this.param(1, 0.0F) == 1) {
         this.result(pose, origin, t, this.param(2, 1.0F) > 0.5F);
      } else {
         this.forming(pose, origin, t);
      }
   }

   private static Vector3f corner(int i, float s, float spin, float tilt) {
      Vector3f v = new Vector3f((i & 1) == 0 ? -s : s, (i & 2) == 0 ? -s : s, (i & 4) == 0 ? -s : s);
      v.rotateY(spin).rotateX(tilt);
      return v;
   }

   private void cube(
      VertexConsumer add, Matrix4f m, Vector3f c, Vector3f cam, float s, float spin, float drawn, float alpha, float[] rgb, float burst, int seed
   ) {
      for (int i = 0; i < EDGES.length; i++) {
         float edge = Mth.clamp(drawn * EDGES.length - i, 0.0F, 1.0F);
         if (edge <= 0.0F) {
            break;
         }

         Vector3f a = corner(EDGES[i][0], s, spin, 0.45F);
         Vector3f b = corner(EDGES[i][1], s, spin, 0.45F);
         Vector3f mid = new Vector3f(a).add(b).mul(0.5F);
         if (burst > 0.0F) {
            Vector3f out = new Vector3f(mid).normalize().mul(burst * (0.8F + ScholarFx.hash(seed + i) * 0.9F));
            out.y -= burst * burst * 0.6F;
            float twist = burst * (ScholarFx.hash(seed + i * 3) - 0.5F) * 6.0F;
            a.sub(mid).rotateZ(twist).add(mid).add(out);
            b.sub(mid).rotateZ(twist).add(mid).add(out);
         }

         Vector3f end = new Vector3f(a).lerp(b, edge).add(c);
         a.add(c);
         ScholarFx.line(add, m, a, end, cam, 0.018F, ScholarFx.argb(rgb, alpha), ScholarFx.argb(rgb, alpha));
      }
   }

   private void forming(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      if (e != null) {
         float hold = Math.max(1.0F, this.param(0, 40.0F));
         float p = Mth.clamp(t / hold, 0.0F, 1.0F);
         float alpha = ScholarFx.smooth(0.0F, 5.0F, t);
         Vec3 h = this.hand(origin).add(0.0, 0.12, 0.0);
         Vector3f c = new Vector3f((float)h.x, (float)h.y, (float)h.z);
         int seed = e.getId() * 11;
         ScholarFx.draw(
            pose,
            origin,
            (blend, add, m, cam) -> {
               float s = 0.2F;
               ScholarFx.glow(blend, m, c.x, c.y, c.z, cam, 0.5F, ScholarFx.INK, 0.25F * alpha);
               this.cube(add, m, c, cam, s, t * 0.05F, p, alpha, ScholarFx.CORE, 0.0F, seed);
               ScholarFx.glow(add, m, c.x, c.y, c.z, cam, 0.08F + 0.16F * p, CORE_RGB, 0.8F * alpha);
               ScholarFx.glow(add, m, c.x, c.y, c.z, cam, 0.035F + 0.05F * p, ScholarFx.CORE, alpha);
               float rr = Mth.lerp(p, 0.9F, 0.38F);

               for (int k = 0; k < 2; k++) {
                  ScholarFx.Frame ring = new ScholarFx.Frame().at(c.x, c.y, c.z);
                  ring.u.set(1.0F, 0.0F, 0.0F).rotateY(t * 0.03F * (k == 0 ? 1 : -1));
                  ring.v.set(0.0F, 0.0F, 1.0F).rotateY(t * 0.03F * (k == 0 ? 1 : -1)).rotateX(k == 0 ? 0.6F : -0.6F);
                  ScholarFx.runeCircle(
                     add, m, ring, rr, 12, 0.035F, t * 0.08F * (k == 0 ? 1 : -1), seed + k * 40, 0.01F, ScholarFx.argb(ScholarFx.BLUE, 0.9F * alpha), 1.0F
                  );
                  ScholarFx.ring(add, m, ring, rr - 0.06F, 0.008F, ScholarFx.argb(ScholarFx.BLUE, 0.5F * alpha), 0.0F, (float) (Math.PI * 2), 28);
               }
            }
         );
      }
   }

   private void result(PoseStack pose, Vec3 origin, float t, boolean success) {
      float life = this.maxDuration;
      float k = Mth.clamp(t / life, 0.0F, 1.0F);
      float alpha = 1.0F - ScholarFx.smooth(0.5F, 1.0F, k);
      int seed = (int)(origin.x * 7.0 + origin.z * 3.0);
      Vector3f c = new Vector3f();
      ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
         if (success) {
            float fold = ScholarFx.smooth(0.0F, 0.35F, k);
            this.cube(add, m, c, cam, 0.2F * (1.0F - fold), fold * 3.0F, 1.0F, alpha, ScholarFx.CORE, 0.0F, seed);
            ScholarFx.glow(add, m, 0.0F, 0.0F, 0.0F, cam, 0.25F + 0.4F * (1.0F - k), CORE_RGB, 0.7F * alpha);
            ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, 0.0F, 0.0F, cam);
            float open = 0.2F + 0.7F * ScholarFx.smooth(0.15F, 0.8F, k);
            ScholarFx.ring(add, m, f, open, 0.02F, ScholarFx.argb(ScholarFx.GOLD, alpha), 0.0F, (float) (Math.PI * 2), 28);
            ScholarFx.runeCircle(add, m, f, open + 0.07F, 12, 0.04F, k * 2.0F, seed, 0.012F, ScholarFx.argb(ScholarFx.GOLD, alpha), 1.0F);
            ScholarFx.sparkle(add, m, f, 0.0F, 0.0F, 0.5F * (1.0F - k), ScholarFx.argb(ScholarFx.CORE, alpha), ScholarFx.argb(ScholarFx.GOLD, 0.0F));
         } else {
            ScholarFx.glow(blend, m, 0.0F, -0.1F * k, 0.0F, cam, 0.3F + 0.4F * k, ScholarFx.INK, 0.5F * alpha);
            this.cube(add, m, c, cam, 0.2F, 0.4F, 1.0F, alpha, ScholarFx.mix(ScholarFx.CORE, ScholarFx.EMBER, k), ScholarFx.smooth(0.0F, 0.8F, k), seed);
            ScholarFx.glow(add, m, 0.0F, 0.0F, 0.0F, cam, 0.15F, ScholarFx.EMBER, 0.5F * (1.0F - ScholarFx.smooth(0.0F, 0.2F, k)));
         }
      });
   }
}
