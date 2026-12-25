package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class ReconstructionFxEffect extends ScholarEffect {
   public ReconstructionFxEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      if ((int)this.param(1, 0.0F) == 1) {
         this.wave(pose, origin, t);
      } else {
         this.dial(pose, origin, t);
      }
   }

   private void dial(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      float hold = Math.max(1.0F, this.param(0, 40.0F));
      float p = Mth.clamp(t / hold, 0.0F, 1.0F);
      float alpha = ScholarFx.smooth(0.0F, 6.0F, t);
      int seed = e != null ? e.getId() * 7 : 1;
      float hand = -(t * 0.08F + p * p * 6.0F);
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            float r = 1.4F + 0.6F * p;
            ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.05F, 0.0F);
            ScholarFx.diagram(blend, add, m, g, r, 12, -t * 0.03F - p * 2.0F, seed, ScholarFx.BLUE, 0.7F * alpha, Math.min(1.0F, t / 15.0F));

            for (int i = 0; i < 12; i++) {
               float a = (float) (Math.PI * 2) * i / 12.0F;
               float len = i % 3 == 0 ? 0.22F : 0.12F;
               ScholarFx.stroke(
                  add,
                  m,
                  g,
                  Mth.cos(a) * r * 0.62F,
                  Mth.sin(a) * r * 0.62F,
                  Mth.cos(a) * (r * 0.62F - len),
                  Mth.sin(a) * (r * 0.62F - len),
                  0.03F,
                  ScholarFx.argb(ScholarFx.CORE, 0.8F * alpha)
               );
            }

            int core = ScholarFx.argb(ScholarFx.CORE, alpha);
            ScholarFx.stroke(add, m, g, 0.0F, 0.0F, Mth.cos(hand) * r * 0.58F, Mth.sin(hand) * r * 0.58F, 0.045F, core);
            ScholarFx.stroke(
               add, m, g, 0.0F, 0.0F, Mth.cos(hand / 12.0F) * r * 0.35F, Mth.sin(hand / 12.0F) * r * 0.35F, 0.06F, ScholarFx.argb(ScholarFx.GOLD, alpha)
            );
            ScholarFx.ring(add, m, g, r * 0.3F, r * 0.55F, ScholarFx.argb(ScholarFx.BLUE, 0.16F * alpha), ScholarFx.argb(ScholarFx.BLUE, 0.0F), hand, 1.1F, 12);

            for (int i = 0; i < 10; i++) {
               float s = seed + i * 4.1F;
               float life = (t * 0.05F + ScholarFx.hash(s)) % 1.0F;
               float a = ScholarFx.hash(s + 1.0F) * (float) (Math.PI * 2) - t * 0.03F;
               float rr = 1.2F + ScholarFx.hash(s + 2.0F) * 1.2F;
               float x = Mth.cos(a) * rr;
               float z = Mth.sin(a) * rr;
               float y0 = 0.1F + life * 0.3F;
               float y1 = y0 + 1.2F + ScholarFx.hash(s + 3.0F) * 0.6F;
               float fa = Mth.sin(life * (float) Math.PI) * 0.3F * alpha * p;
               ScholarFx.line(
                  add, m, new Vector3f(x, y0, z), new Vector3f(x, y1, z), cam, 0.05F, ScholarFx.argb(ScholarFx.BLUE, 0.0F), ScholarFx.argb(ScholarFx.CORE, fa)
               );
            }
         }
      );
   }

   private void wave(PoseStack pose, Vec3 origin, float t) {
      float R = this.param(0, 24.0F);
      float k = Mth.clamp(t / 26.0F, 0.0F, 1.0F);
      float front = R * (1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k));
      float alpha = 1.0F - ScholarFx.smooth(this.maxDuration - 18.0F, this.maxDuration, t);
      int seed = (int)(origin.x * 3.0 + origin.z * 5.0);
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.06F, 0.0F);
            int seg = 160;
            ScholarFx.ring(
               blend,
               m,
               g,
               front - 0.4F,
               1.6F,
               ScholarFx.argb(ScholarFx.INK, 0.22F * alpha),
               ScholarFx.argb(ScholarFx.INK, 0.0F),
               0.0F,
               (float) (Math.PI * 2),
               seg
            );
            ScholarFx.ring(add, m, g, front, 0.09F, ScholarFx.argb(ScholarFx.CORE, alpha), 0.0F, (float) (Math.PI * 2), seg);
            ScholarFx.ring(
               add,
               m,
               g,
               front - 0.8F,
               1.6F,
               ScholarFx.argb(ScholarFx.BLUE, 0.0F),
               ScholarFx.argb(ScholarFx.BLUE, 0.25F * alpha),
               0.0F,
               (float) (Math.PI * 2),
               seg
            );
            ScholarFx.runeCircle(
               add,
               m,
               g,
               Math.max(0.5F, front - 0.6F),
               (int)Math.max(8.0F, front * 3.0F),
               0.22F,
               t * -0.01F,
               seed,
               0.05F,
               ScholarFx.argb(ScholarFx.BLUE, 0.8F * alpha),
               1.0F
            );
            float curtain = 1.4F * (1.0F - k * 0.7F);

            for (int i = 0; i < seg; i++) {
               float a0 = (float) (Math.PI * 2) * i / seg;
               float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
               int b = ScholarFx.argb(ScholarFx.BLUE, 0.3F * alpha * (1.0F - k * 0.5F));
               int top = ScholarFx.argb(ScholarFx.BLUE, 0.0F);
               StormFx.quad(
                  add,
                  m,
                  Mth.cos(a0) * front,
                  0.05F,
                  Mth.sin(a0) * front,
                  b,
                  Mth.cos(a1) * front,
                  0.05F,
                  Mth.sin(a1) * front,
                  b,
                  Mth.cos(a1) * front,
                  curtain,
                  Mth.sin(a1) * front,
                  top,
                  Mth.cos(a0) * front,
                  curtain,
                  Mth.sin(a0) * front,
                  top
               );
            }

            int spokes = 24;

            for (int i = 0; i < spokes; i++) {
               float a = (float) (Math.PI * 2) * i / spokes;
               ScholarFx.stroke(
                  add, m, g, Mth.cos(a) * 1.5F, Mth.sin(a) * 1.5F, Mth.cos(a) * front, Mth.sin(a) * front, 0.03F, ScholarFx.argb(ScholarFx.BLUE, 0.14F * alpha)
               );
            }

            for (float rr = 4.0F; rr < front; rr += 4.0F) {
               ScholarFx.ring(add, m, g, rr, 0.03F, ScholarFx.argb(ScholarFx.BLUE, 0.12F * alpha), 0.0F, (float) (Math.PI * 2), 96);
            }
         }
      );
   }
}
