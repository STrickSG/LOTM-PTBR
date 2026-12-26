package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class ConceptZoneEffect extends ScholarEffect {
   private static final float[][] COLOURS = new float[][]{
      {0.35F, 0.7F, 1.0F}, {1.0F, 0.5F, 0.22F}, {1.0F, 0.92F, 0.6F}, {0.55F, 0.35F, 0.85F}, {0.62F, 0.52F, 1.0F}, {1.0F, 0.55F, 0.85F}
   };

   public ConceptZoneEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      float R = this.param(0, 32.0F);
      int concept = Mth.clamp((int)this.param(1, 0.0F), 0, 5);
      boolean amplify = this.param(2, 1.0F) > 0.5F;
      float alpha = this.fade(t, 15.0F, 30.0F);
      float[] tone = amplify ? COLOURS[concept] : ScholarFx.mix(COLOURS[concept], new float[]{0.3F, 0.3F, 0.4F}, 0.55F);
      int seed = concept * 101 + (amplify ? 7 : 0);
      ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
         ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.06F, 0.0F);
         float write = ScholarFx.smooth(0.0F, 40.0F, t);
         if (!amplify) {
            ScholarFx.disc(blend, m, g, R, ScholarFx.argb(ScholarFx.INK, 0.28F * alpha), ScholarFx.argb(ScholarFx.INK, 0.1F * alpha), 96);
         }

         ScholarFx.diagram(blend, add, m, g, R, 6, t * 0.002F, seed, amplify ? tone : ScholarFx.mix(tone, ScholarFx.CORE, 0.2F), 0.75F * alpha, write);
         ScholarFx.Frame c = ScholarFx.Frame.ground(0.0F, 0.08F, 0.0F).spin(t * 0.004F);
         float sr = Math.min(4.0F, R * 0.14F);
         ScholarFx.disc(blend, m, c, sr * 1.3F, ScholarFx.argb(ScholarFx.INK, 0.3F * alpha), ScholarFx.argb(ScholarFx.INK, 0.0F), 32);
         ScholarFx.ring(add, m, c, sr * 1.15F, 0.08F, ScholarFx.argb(ScholarFx.CORE, 0.8F * alpha), 0.0F, (float) (Math.PI * 2) * write, 48);
         sign(add, m, c, concept, sr, t, ScholarFx.argb(amplify ? ScholarFx.CORE : tone, alpha * write), ScholarFx.argb(tone, alpha * write));
         if (!amplify) {
            int strike = ScholarFx.argb(ScholarFx.EMBER, 0.85F * alpha * ScholarFx.smooth(20.0F, 30.0F, t));
            ScholarFx.stroke(add, m, c, -sr, -sr, sr, sr, 0.16F, strike);
            ScholarFx.stroke(add, m, c, -sr, sr, sr, -sr, 0.16F, strike);
         }

         if (amplify) {
            curtain(add, m, R, tone, alpha * 0.5F, t);
            ScholarFx.glow(add, m, 0.0F, 0.8F, 0.0F, cam, sr * 1.6F, tone, 0.3F * alpha);
            ScholarFx.motes(add, m, cam, R * 0.9F, 0.2F, 7.0F, 60, t, seed, tone, alpha, 0.14F);
         } else {
            for (int i = 0; i < 40; i++) {
               float s = seed + i * 2.9F;
               float life = (t * 0.01F + ScholarFx.hash(s)) % 1.0F;
               float a = ScholarFx.hash(s + 1.0F) * (float) (Math.PI * 2);
               float rr = R * 0.9F * Mth.sqrt(ScholarFx.hash(s + 2.0F));
               ScholarFx.glow(add, m, Mth.cos(a) * rr, 5.0F * (1.0F - life), Mth.sin(a) * rr, cam, 0.12F, tone, 0.6F * alpha * Mth.sin(life * (float) Math.PI));
            }
         }
      });
   }

   private static void curtain(VertexConsumer add, Matrix4f m, float R, float[] rgb, float alpha, float t) {
      if (add != null) {
         int seg = 128;

         for (int i = 0; i < seg; i++) {
            float a0 = (float) (Math.PI * 2) * i / seg;
            float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
            float n0 = 0.4F + 0.6F * StormFx.noise(i * 24.0F / seg + t * 0.03F, t * 0.01F, 24);
            float n1 = 0.4F + 0.6F * StormFx.noise((i + 1) * 24.0F / seg + t * 0.03F, t * 0.01F, 24);
            StormFx.quad(
               add,
               m,
               Mth.cos(a0) * R,
               0.05F,
               Mth.sin(a0) * R,
               ScholarFx.argb(rgb, 0.3F * alpha * n0),
               Mth.cos(a1) * R,
               0.05F,
               Mth.sin(a1) * R,
               ScholarFx.argb(rgb, 0.3F * alpha * n1),
               Mth.cos(a1) * R,
               3.5F,
               Mth.sin(a1) * R,
               ScholarFx.argb(rgb, 0.0F),
               Mth.cos(a0) * R,
               3.5F,
               Mth.sin(a0) * R,
               ScholarFx.argb(rgb, 0.0F)
            );
         }
      }
   }

   private static void sign(VertexConsumer add, Matrix4f m, ScholarFx.Frame f, int concept, float r, float t, int core, int tone) {
      if (add != null) {
         float w = r * 0.045F;
         switch (concept) {
            case 0:
               for (int k = -1; k <= 1; k++) {
                  float y0 = k * r * 0.35F;

                  for (int i = 0; i < 16; i++) {
                     float x0 = -r * 0.8F + r * 1.6F * i / 16.0F;
                     float x1 = -r * 0.8F + r * 1.6F * (i + 1) / 16.0F;
                     ScholarFx.stroke(
                        add,
                        m,
                        f,
                        x0,
                        y0 + Mth.sin(x0 * 3.0F / r * 2.0F + t * 0.05F) * r * 0.1F,
                        x1,
                        y0 + Mth.sin(x1 * 3.0F / r * 2.0F + t * 0.05F) * r * 0.1F,
                        w,
                        k == 0 ? core : tone
                     );
                  }
               }
               break;
            case 1:
               float[][] pts = new float[][]{
                  {0.0F, r * 0.85F}, {r * 0.45F, r * 0.1F}, {r * 0.35F, -r * 0.4F}, {0.0F, -r * 0.6F}, {-r * 0.35F, -r * 0.4F}, {-r * 0.45F, r * 0.1F}
               };

               for (int i = 0; i < pts.length; i++) {
                  float[] a = pts[i];
                  float[] b = pts[(i + 1) % pts.length];
                  ScholarFx.stroke(add, m, f, a[0], a[1], b[0], b[1], w, core);
               }

               ScholarFx.stroke(add, m, f, 0.0F, r * 0.35F, r * 0.18F, -r * 0.2F, w, tone);
               ScholarFx.stroke(add, m, f, r * 0.18F, -r * 0.2F, -r * 0.18F, -r * 0.2F, w, tone);
               ScholarFx.stroke(add, m, f, -r * 0.18F, -r * 0.2F, 0.0F, r * 0.35F, w, tone);
               break;
            case 2:
               ScholarFx.ring(add, m, f, r * 0.35F, w, core, 0.0F, (float) (Math.PI * 2), 24);

               for (int i = 0; i < 12; i++) {
                  float a = (float) (Math.PI * 2) * i / 12.0F + t * 0.01F;
                  float l = i % 2 == 0 ? 0.85F : 0.65F;
                  ScholarFx.stroke(add, m, f, Mth.cos(a) * r * 0.45F, Mth.sin(a) * r * 0.45F, Mth.cos(a) * r * l, Mth.sin(a) * r * l, w, tone);
               }
               break;
            case 3:
               ScholarFx.ring(add, m, f, r * 0.6F, w, core, (float) (Math.PI / 2), (float) Math.PI, 24);

               for (int i = 0; i < 16; i++) {
                  float a0 = (float) (Math.PI / 2) + (float) Math.PI * i / 16.0F;
                  float a1 = (float) (Math.PI / 2) + (float) Math.PI * (i + 1) / 16.0F;
                  ScholarFx.stroke(
                     add,
                     m,
                     f,
                     Mth.cos(a0) * r * 0.42F - r * 0.12F,
                     Mth.sin(a0) * r * 0.6F,
                     Mth.cos(a1) * r * 0.42F - r * 0.12F,
                     Mth.sin(a1) * r * 0.6F,
                     w,
                     tone
                  );
               }
               break;
            case 4:
               for (int k = 0; k < 3; k++) {
                  float s = r * (0.75F - k * 0.2F);
                  float rot = t * 0.01F * (k % 2 == 0 ? 1 : -1) + k * 0.4F;

                  for (int i = 0; i < 4; i++) {
                     float a0 = rot + (float) (Math.PI / 2) * i;
                     float a1 = rot + (float) (Math.PI / 2) * (i + 1);
                     ScholarFx.stroke(add, m, f, Mth.cos(a0) * s, Mth.sin(a0) * s, Mth.cos(a1) * s, Mth.sin(a1) * s, w, k == 0 ? core : tone);
                  }
               }
               break;
            default:
               float prevX = 0.0F;
               float prevY = 0.0F;

               for (int i = 1; i <= 48; i++) {
                  float k = i / 48.0F;
                  float a = k * (float) (Math.PI * 2) * 2.5F + t * 0.02F;
                  float x = Mth.cos(a) * r * 0.8F * k;
                  float y = Mth.sin(a) * r * 0.8F * k;
                  ScholarFx.stroke(add, m, f, prevX, prevY, x, y, w, i > 24 ? core : tone);
                  prevX = x;
                  prevY = y;
               }
         }
      }
   }
}
