package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public abstract class ScholarEffect extends ActiveEffect {
   protected ScholarEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   protected float param(int i, float def) {
      if (this.params != null && i < this.params.length) {
         float v = this.params[i];
         return v == -1.0F ? def : v;
      } else {
         return def;
      }
   }

   protected Entity entity() {
      return ScholarFx.follow(this.location);
   }

   protected float height() {
      Entity e = this.entity();
      return e != null ? e.getBbHeight() : 1.8F;
   }

   protected float width() {
      Entity e = this.entity();
      return e != null ? e.getBbWidth() : 0.6F;
   }

   protected float eyeHeight() {
      Entity e = this.entity();
      return e != null ? e.getEyeHeight() : 1.62F;
   }

   protected float fade(float t, float in, float out) {
      return this.infinite ? ScholarFx.smooth(0.0F, in, t) : ScholarFx.envelope(t, this.maxDuration, in, out);
   }

   protected Vec3 hand(Vec3 origin) {
      Entity e = this.entity();
      if (e == null) {
         return new Vec3(0.0, 1.2, 0.0);
      } else {
         float pt = ScholarFx.partial();
         Vec3 eye = e.getEyePosition(pt);
         Vec3 look = e.getViewVector(pt);
         return eye.add(look.scale(0.75)).subtract(0.0, 0.38, 0.0).subtract(origin);
      }
   }

   protected float yaw() {
      Entity e = this.entity();
      return e == null ? 0.0F : (float)Math.toRadians(-e.getViewYRot(ScholarFx.partial()));
   }

   @Override
   protected final void render(PoseStack poseStack, float tick) {
      if (Minecraft.getInstance().level != null) {
         if (ScholarFx.lostEntity(this.location)) {
            this.cancel();
         } else {
            this.paint(poseStack, ScholarFx.pos(this.location), tick);
         }
      }
   }

   protected abstract void paint(PoseStack var1, Vec3 var2, float var3);
}
