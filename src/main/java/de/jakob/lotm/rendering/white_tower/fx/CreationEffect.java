package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class CreationEffect extends ScholarEffect {
   private ItemStack stack;

   public CreationEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   private ItemStack stack() {
      if (this.stack == null) {
         int id = (int)this.param(0, -1.0F);
         this.stack = id >= 0 ? new ItemStack((ItemLike)BuiltInRegistries.ITEM.byId(id)) : ItemStack.EMPTY;
         if (this.stack.is(Items.AIR)) {
            this.stack = ItemStack.EMPTY;
         }
      }

      return this.stack;
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      Entity e = this.entity();
      if (e != null) {
         Minecraft mc = Minecraft.getInstance();
         float alpha = this.fade(t, 2.0F, 8.0F);
         Vec3 h = this.hand(origin).add(0.0, 0.1, 0.0);
         Vec3 c = origin.add(h);
         float condense = ScholarFx.smooth(14.0F, 26.0F, t);
         float taken = ScholarFx.smooth(this.maxDuration - 10.0F, this.maxDuration - 2.0F, t);
         int seed = e.getId() * 71;
         ItemStack item = this.stack();
         if (!item.isEmpty() && condense > 0.01F && mc.level != null) {
            float scale = 0.5F * condense * (1.0F - taken);
            if (scale > 0.01F) {
               pose.pushPose();
               pose.translate(c.x, c.y - 0.08F, c.z);
               pose.mulPose(Axis.YP.rotationDegrees(t * 6.0F));
               pose.scale(scale, scale, scale);
               BufferSource buffers = mc.renderBuffers().bufferSource();
               mc.getItemRenderer().renderStatic(item, ItemDisplayContext.GROUND, 15728880, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
               buffers.endBatch();
               pose.popPose();
            }
         }

         ScholarFx.draw(
            pose,
            origin,
            (blend, add, m, cam) -> {
               Vector3f p = new Vector3f((float)h.x, (float)h.y, (float)h.z);

               for (int i = 0; i < 16; i++) {
                  float s = seed + i * 2.3F;
                  float start = ScholarFx.hash(s) * 10.0F;
                  float k = Mth.clamp((t - start) / 14.0F, 0.0F, 1.0F);
                  if (!(k <= 0.0F) && !(k >= 1.0F)) {
                     float a = ScholarFx.hash(s + 1.0F) * (float) (Math.PI * 2) + k * 4.0F;
                     float d = (1.0F - k) * (0.9F + 0.4F * ScholarFx.hash(s + 2.0F));
                     float y = (ScholarFx.hash(s + 3.0F) - 0.3F) * (1.0F - k) * 0.8F;
                     ScholarFx.Frame f = ScholarFx.Frame.billboard(p.x + Mth.cos(a) * d, p.y + y, p.z + Mth.sin(a) * d, cam);
                     ScholarFx.rune(add, m, f, 0.0F, 0.0F, 0.035F, (int)s, 0.01F, ScholarFx.argb(ScholarFx.CORE, alpha * Mth.sin(k * (float) Math.PI)));
                  }
               }

               float frame = ScholarFx.smooth(8.0F, 18.0F, t) * (1.0F - taken);
               if (frame > 0.0F) {
                  float r = 0.3F;
                  float spin = t * 0.04F;
                  Vector3f[] v = new Vector3f[]{
                     new Vector3f(0.0F, r * 1.3F, 0.0F),
                     new Vector3f(0.0F, -r * 1.3F, 0.0F),
                     new Vector3f(r, 0.0F, 0.0F).rotateY(spin),
                     new Vector3f(0.0F, 0.0F, r).rotateY(spin),
                     new Vector3f(-r, 0.0F, 0.0F).rotateY(spin),
                     new Vector3f(0.0F, 0.0F, -r).rotateY(spin)
                  };

                  for (Vector3f q : v) {
                     q.add(p);
                  }

                  int col = ScholarFx.argb(ScholarFx.BLUE, frame * alpha);

                  for (int ix = 2; ix < 6; ix++) {
                     int j = ix == 5 ? 2 : ix + 1;
                     ScholarFx.line(add, m, v[ix], v[j], cam, 0.012F, col, col);
                     ScholarFx.line(add, m, v[0], v[ix], cam, 0.012F, col, col);
                     ScholarFx.line(add, m, v[1], v[ix], cam, 0.012F, col, col);
                  }
               }

               float flash = ScholarFx.smooth(22.0F, 26.0F, t) * (1.0F - ScholarFx.smooth(26.0F, 34.0F, t)) + taken * (1.0F - taken) * 2.0F;
               ScholarFx.glow(add, m, p.x, p.y, p.z, cam, 0.2F + 0.5F * flash, ScholarFx.CORE, (0.3F + 0.6F * flash) * alpha);
               ScholarFx.glow(add, m, p.x, p.y, p.z, cam, 0.6F, ScholarFx.BLUE, 0.25F * alpha * (1.0F - taken));
               ScholarFx.Frame f = ScholarFx.Frame.billboard(p.x, p.y, p.z, cam);
               ScholarFx.sparkle(add, m, f, 0.0F, 0.0F, 0.5F * flash, ScholarFx.argb(ScholarFx.CORE, alpha), ScholarFx.argb(ScholarFx.BLUE, 0.0F));
            }
         );
      }
   }
}
