package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class SymbolEffect extends ScholarEffect {
   public SymbolEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      float h = this.height();
      float w = this.width();
      float[] path = ScholarFx.rgb((int)this.param(0, 9219583.0F));
      float alpha = this.fade(t, 3.0F, 10.0F);
      float drawIn = ScholarFx.smooth(0.0F, 10.0F, t);
      float peel = ScholarFx.smooth(10.0F, this.maxDuration - 6.0F, t);
      int seed = e != null ? e.getId() * 41 : 12;
      float r = Math.max(0.45F, Math.min(w, h) * 0.5F + 0.15F);
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, h * 0.6F, 0.0F, cam);
            f.o.add(f.normal(new Vector3f()).mul(Math.max(0.35F, w * 0.7F)));
            float spin = t * 0.04F + peel * peel * 6.0F;
            float body = alpha * (1.0F - 0.8F * peel);
            ScholarFx.glow(add, m, f.o.x, f.o.y, f.o.z, cam, r * 1.6F, path, 0.25F * body);
            ScholarFx.diagram(blend, add, m, f, r, 7, spin, seed, path, body, drawIn);

            for (int k = 0; k < 3; k++) {
               float a = spin * 0.5F + k * (float) Math.PI / 3.0F;
               ScholarFx.stroke(
                  add,
                  m,
                  f,
                  Mth.cos(a) * r * 0.3F,
                  Mth.sin(a) * r * 0.3F,
                  -Mth.cos(a) * r * 0.3F,
                  -Mth.sin(a) * r * 0.3F,
                  0.025F,
                  ScholarFx.argb(ScholarFx.CORE, body)
               );
            }

            int count = 16;

            for (int i = 0; i < count; i++) {
               float start = (float)i / count;
               float k = Mth.clamp((peel - start * 0.7F) / 0.3F, 0.0F, 1.0F);
               if (!(k <= 0.0F)) {
                  float a = spin + (float) (Math.PI * 2) * i / count + k * 2.5F;
                  float d = r * (0.9F + k * 1.8F);
                  float x = Mth.cos(a) * d;
                  float y = Mth.sin(a) * d + k * 0.6F;
                  ScholarFx.rune(
                     add,
                     m,
                     f,
                     x,
                     y,
                     0.05F * (1.0F - 0.4F * k),
                     seed + i * 3,
                     0.014F,
                     ScholarFx.argb(ScholarFx.mix(path, ScholarFx.CORE, k), alpha * (1.0F - k))
                  );
               }
            }
         }
      );
   }
}
