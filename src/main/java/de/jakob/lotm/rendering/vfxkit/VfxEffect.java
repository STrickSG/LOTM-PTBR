package de.jakob.lotm.rendering.vfxkit;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.util.data.EntityLocation;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public abstract class VfxEffect extends ActiveEffect {
   private final VfxCanvas canvas = new VfxCanvas();
   private float baseYaw;
   private static final String[] NO_TEXTURES = new String[0];

   protected VfxEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   protected abstract void draw(VfxCanvas var1);

   protected boolean usesXray() {
      return false;
   }

   protected String[] texturePasses() {
      return NO_TEXTURES;
   }

   protected boolean hideInFirstPerson() {
      return false;
   }

   public void setBaseYaw(float yaw) {
      this.baseYaw = yaw;
   }

   protected float param(int i, float def) {
      if (this.params != null && i >= 0 && i < this.params.length) {
         float v = this.params[i];
         return v == -1.0F ? def : v;
      } else {
         return def;
      }
   }

   private Entity followed() {
      if (!(this.location instanceof EntityLocation el)) {
         return null;
      } else {
         Entity e = el.getEntity();
         return e != null && !e.isRemoved() ? e : null;
      }
   }

   @Override
   protected final void render(PoseStack pose, float tick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Entity e = this.followed();
         if (this.location instanceof EntityLocation && e == null) {
            this.cancel();
         } else if (e == null || !this.hideInFirstPerson() || e != mc.getCameraEntity() || !mc.options.getCameraType().isFirstPerson()) {
            float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
            Vec3 origin = e != null ? e.getPosition(partial) : this.location.getPosition();
            Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
            VfxCanvas c = this.canvas;
            c.t = tick;
            c.infinite = this.infinite;
            c.T = Math.max(1, this.maxDuration);
            c.life = this.infinite ? tick % c.T / c.T : Math.min(1.0F, tick / c.T);
            c.seed = this.getId().hashCode() & 1023;
            if (e != null) {
               c.height = e.getBbHeight();
               c.width = e.getBbWidth();
               c.eye = e.getEyeHeight();
               c.yaw = e.getViewYRot(partial);
               Vec3 look = e.getViewVector(partial);
               c.lookX = (float)look.x;
               c.lookY = (float)look.y;
               c.lookZ = (float)look.z;
            } else {
               c.yaw = this.baseYaw;
               float yr = this.baseYaw * (float) (Math.PI / 180.0);
               c.lookX = -((float)Math.sin(yr));
               c.lookY = 0.0F;
               c.lookZ = (float)Math.cos(yr);
            }

            float ex = this.params[3];
            float ey = this.params[4];
            float ez = this.params[5];
            if (ex != -1.0F || ey != -1.0F || ez != -1.0F) {
               c.endX = (float)(ex - origin.x);
               c.endY = (float)(ey - origin.y);
               c.endZ = (float)(ez - origin.z);
            }

            c.camera((float)(cam.x - origin.x), (float)(cam.y - origin.y), (float)(cam.z - origin.z));
            c.worldX = origin.x;
            c.worldY = origin.y;
            c.worldZ = origin.z;
            c.followed = e instanceof LivingEntity le ? le : null;
            c.record(tick, origin.x, origin.y, origin.z);
            pose.pushPose();
            pose.translate(origin.x, origin.y, origin.z);
            Matrix4f m = pose.last().pose();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            c.firstPass = true;
            this.pass(c, buffers, m, VfxRenderTypes.BLEND, false, false);
            c.firstPass = false;

            for (String tp : this.texturePasses()) {
               boolean add = tp.endsWith("+");
               String name = add ? tp.substring(0, tp.length() - 1) : tp;
               RenderType type = VfxRenderTypes.textured(VfxModels.texture(name), add);
               c.texPass(buffers.getBuffer(type), m, name, add);
               this.draw(c);
               buffers.endBatch(type);
            }

            this.pass(c, buffers, m, VfxRenderTypes.ADD, true, false);
            if (this.usesXray()) {
               this.pass(c, buffers, m, VfxRenderTypes.BLEND_XRAY, false, true);
               this.pass(c, buffers, m, VfxRenderTypes.ADD_XRAY, true, true);
            }

            c.clearPass();
            c.prevT = tick;
            pose.popPose();
         }
      }
   }

   private void pass(VfxCanvas c, BufferSource buffers, Matrix4f m, RenderType type, boolean add, boolean xray) {
      c.pass(buffers.getBuffer(type), m, add, xray);
      this.draw(c);
      buffers.endBatch(type);
   }
}
