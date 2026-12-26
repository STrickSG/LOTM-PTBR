package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class CalamityEffect extends ScholarEffect {
   private final Vector3f[] path = new Vector3f[9];

   public CalamityEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      if ((int)this.param(1, 0.0F) == 1) {
         this.victim(pose, origin, t);
      } else {
         this.wave(pose, origin, t);
      }
   }

   private void wave(PoseStack pose, Vec3 origin, float t) {
      float R = this.param(0, 24.0F);
      float k = Mth.clamp(t / 16.0F, 0.0F, 1.0F);
      float front = R * (1.0F - (1.0F - k) * (1.0F - k));
      float alpha = 1.0F - ScholarFx.smooth(this.maxDuration * 0.45F, this.maxDuration, t);
      float flash = 1.0F - ScholarFx.smooth(0.0F, 8.0F, t);
      int seed = (int)(origin.x * 5.0 + origin.z * 9.0);
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, cam) -> {
            ScholarFx.glow(add, m, 0.0F, 1.2F, 0.0F, cam, 3.0F + 4.0F * (1.0F - flash), ScholarFx.CORE, 0.8F * flash);
            ScholarFx.glow(blend, m, 0.0F, 1.2F, 0.0F, cam, front * 0.9F, ScholarFx.INK, 0.25F * alpha * (1.0F - k * 0.5F));

            for (int r = 0; r < 3; r++) {
               ScholarFx.Frame ring = new ScholarFx.Frame().at(0.0F, 1.2F, 0.0F);
               if (r > 0) {
                  float tilt = r == 1 ? 1.0F : -1.0F;
                  float az = r * 1.3F;
                  ring.u.set(Mth.cos(az), 0.0F, Mth.sin(az));
                  ring.v.set(-Mth.sin(az) * Mth.cos(tilt), Mth.sin(tilt), Mth.cos(az) * Mth.cos(tilt));
               }

               ScholarFx.ring(add, m, ring, front, 0.08F, ScholarFx.argb(ScholarFx.CORE, 0.8F * alpha), 0.0F, (float) (Math.PI * 2), 96);
               ScholarFx.ring(
                  add,
                  m,
                  ring,
                  front - 0.6F,
                  1.2F,
                  ScholarFx.argb(ScholarFx.CRIMSON, 0.0F),
                  ScholarFx.argb(ScholarFx.CRIMSON, 0.35F * alpha),
                  0.0F,
                  (float) (Math.PI * 2),
                  96
               );
               ScholarFx.runeCircle(
                  add,
                  m,
                  ring,
                  Math.max(0.5F, front - 1.0F),
                  (int)Math.max(10.0F, front * 2.2F),
                  0.4F,
                  t * 0.01F * (r % 2 == 0 ? 1 : -1),
                  seed + r * 80,
                  0.08F,
                  ScholarFx.argb(ScholarFx.EMBER, alpha),
                  1.0F
               );
            }

            ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.06F, 0.0F);
            ScholarFx.ring(add, m, g, front, 0.15F, ScholarFx.argb(ScholarFx.EMBER, alpha), 0.0F, (float) (Math.PI * 2), 128);

            for (int i = 0; i < 18; i++) {
               float a = (float) (Math.PI * 2) * i / 18.0F + ScholarFx.hash(seed + i) * 0.3F;
               Vector3f a0 = new Vector3f(Mth.cos(a) * 1.2F, 0.06F, Mth.sin(a) * 1.2F);
               Vector3f a1 = new Vector3f(
                  Mth.cos(a) * front * (0.5F + 0.4F * ScholarFx.hash(seed + i * 7)), 0.06F, Mth.sin(a) * front * (0.5F + 0.4F * ScholarFx.hash(seed + i * 7))
               );
               StormFx.jag(a0, a1, 8, 0.6F, seed + i * 13.0F, this.path);

               for (Vector3f p : this.path) {
                  p.y = 0.06F;
               }

               StormFx.bolt(add, m, this.path, 9, cam, 0.06F, 0.6F * alpha, ScholarFx.CRIMSON, ScholarFx.EMBER);
            }
         }
      );
   }

   private void victim(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      if (!ScholarFx.firstPersonSelf(e)) {
         float eye = this.eyeHeight();
         float alpha = this.fade(t, 2.0F, 14.0F);
         int seed = e != null ? e.getId() * 67 : 22;
         ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
            ScholarFx.glow(add, m, 0.0F, eye, 0.0F, cam, 0.8F, ScholarFx.CRIMSON, 0.35F * alpha);

            for (int i = 0; i < 14; i++) {
               float s = seed + i * 4.7F;
               float life = (t * 0.06F + ScholarFx.hash(s)) % 1.0F;
               float a = ScholarFx.hash(s + 1.0F) * (float) (Math.PI * 2);
               float d = life * (0.6F + 0.8F * ScholarFx.hash(s + 2.0F));
               float x = Mth.cos(a) * d;
               float z = Mth.sin(a) * d;
               float y = eye + 0.1F + life * 0.9F;
               ScholarFx.Frame f = ScholarFx.Frame.billboard(x, y, z, cam).spin(life * 3.0F);
               float fa = alpha * Mth.sin(life * (float) Math.PI);
               ScholarFx.rune(add, m, f, 0.0F, 0.0F, 0.06F, (int)s, 0.016F, ScholarFx.argb(i % 3 == 0 ? ScholarFx.CORE : ScholarFx.EMBER, fa));
            }

            ScholarFx.Frame halo = ScholarFx.Frame.ground(0.0F, eye + 0.55F, 0.0F);
            float jerk = Mth.floor(t / 3.0F) * 1.7F;
            halo.spin(jerk);

            for (int k = 0; k < 4; k++) {
               float start = k * (float) (Math.PI / 2) + ScholarFx.hash(seed + k + jerk) * 0.4F;
               float y = (ScholarFx.hash(seed + k * 3 + jerk) - 0.5F) * 0.12F;
               ScholarFx.Frame piece = ScholarFx.Frame.ground(0.0F, eye + 0.55F + y, 0.0F).spin(jerk);
               ScholarFx.ring(add, m, piece, 0.34F, 0.03F, ScholarFx.argb(ScholarFx.EMBER, alpha), start, 1.0995574F, 8);
            }
         });
      }
   }
}
