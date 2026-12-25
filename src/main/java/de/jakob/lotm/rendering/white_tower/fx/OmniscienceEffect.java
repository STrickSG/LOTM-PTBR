package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.util.data.Location;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class OmniscienceEffect extends ScholarEffect {
   public OmniscienceEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      float h = this.height();
      float alpha = this.fade(t, 6.0F, 14.0F);
      float open = ScholarFx.smooth(4.0F, 18.0F, t) * (1.0F - ScholarFx.smooth(this.maxDuration - 16.0F, this.maxDuration - 6.0F, t));
      int seed = e != null ? e.getId() * 59 : 20;
      float y = h + 3.2F;
      ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
         ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, y, 0.0F, cam);
         ScholarFx.glow(add, m, 0.0F, y, 0.0F, cam, 3.2F, ScholarFx.BLUE, 0.25F * alpha * open);
         int rays = 16;

         for (int i = 0; i < rays; i++) {
            float a = (float) (Math.PI * 2) * i / rays + t * 0.004F;
            float len = (1.9F + 0.6F * ScholarFx.hash(seed + i) + 0.3F * Mth.sin(t * 0.08F + i)) * open;
            Vector3f a0 = f.p(Mth.cos(a) * 1.55F, Mth.sin(a) * 1.55F, new Vector3f());
            Vector3f a1 = f.p(Mth.cos(a) * (1.55F + len), Mth.sin(a) * (1.55F + len), new Vector3f());
            ScholarFx.line(add, m, a0, a1, cam, i % 2 == 0 ? 0.07F : 0.04F, ScholarFx.argb(ScholarFx.CORE, 0.6F * alpha), ScholarFx.argb(ScholarFx.BLUE, 0.0F));
         }

         ScholarFx.diagram(blend, add, m, f, 1.45F * (0.6F + 0.4F * open), 8, t * 0.01F, seed, ScholarFx.BLUE, alpha, ScholarFx.smooth(0.0F, 20.0F, t));
         float look = Mth.sin(t * 0.05F) * 0.7F;
         ScholarFx.eye(blend, add, m, f, 1.1F, 0.5F, open, look, ScholarFx.BLUE, alpha);
         ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.05F, 0.0F);
         ScholarFx.diagram(blend, add, m, g, 2.4F, 8, -t * 0.01F, seed + 5, ScholarFx.BLUE, 0.7F * alpha, ScholarFx.smooth(0.0F, 25.0F, t));
         ScholarFx.motes(add, m, cam, 2.2F, 0.1F, y, 16, t, seed, ScholarFx.CORE, 0.6F * alpha, 0.06F);
      });
   }
}
