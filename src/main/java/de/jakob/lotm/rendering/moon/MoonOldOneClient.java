package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.network.packets.toClient.moon.MoonOldOnePacket;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor;
import net.neoforged.neoforge.client.event.ViewportEvent.RenderFog;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class MoonOldOneClient {
   private static final float SIZE = 44.0F;
   private static final int AFTER = 140;
   private static final int BROKEN_FADE = 40;
   private static final int TENTACLES = 9;
   private static boolean active;
   private static Vec3 origin = Vec3.ZERO;
   private static Vector3f dir = new Vector3f(0.0F, 0.0F, 1.0F);
   private static long start;
   private static long arrivedAt = -1L;
   private static long brokenAt = -1L;
   private static int callTicks = 200;
   private static float progressAtBreak;

   private MoonOldOneClient() {
   }

   public static void apply(MoonOldOnePacket p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         long now = mc.level.getGameTime();
         switch (p.phase()) {
            case 0:
               active = true;
               origin = new Vec3(p.x(), p.y(), p.z());
               dir = new Vector3f(p.dirX(), 0.0F, p.dirZ());
               if (dir.lengthSquared() < 1.0E-4F) {
                  dir.set(0.0F, 0.0F, 1.0F);
               }

               dir.normalize();
               start = now;
               callTicks = Math.max(1, p.ticks());
               arrivedAt = -1L;
               brokenAt = -1L;
               break;
            case 1:
               arrivedAt = now;
               break;
            case 2:
               progressAtBreak = progress(now, 0.0F);
               brokenAt = now;
         }
      }
   }

   private static float progress(long now, float partial) {
      return Mth.clamp(((float)(now - start) + partial) / callTicks, 0.0F, 1.0F);
   }

   private static boolean live(Level level) {
      if (active && level != null && level.dimension() == Level.OVERWORLD) {
         long now = level.getGameTime();
         if (arrivedAt >= 0L && now - arrivedAt > 140L) {
            active = false;
         }

         if (brokenAt >= 0L && now - brokenAt > 40L) {
            active = false;
         }

         if (arrivedAt < 0L && brokenAt < 0L && now - start > callTicks + 100) {
            active = false;
         }

         return active;
      } else {
         return false;
      }
   }

   private static float doorT(long now, float partial) {
      if (brokenAt >= 0L) {
         return 0.95F + 0.05F * Mth.clamp(((float)(now - brokenAt) + partial) / 30.0F, 0.0F, 1.0F);
      } else if (arrivedAt >= 0L) {
         return 0.8F + 0.2F * Mth.clamp(((float)(now - arrivedAt) + partial - 60.0F) / 70.0F, 0.0F, 1.0F);
      } else {
         float p = progress(now, partial);
         if (p < 0.1F) {
            return 0.09F * p / 0.1F;
         } else {
            float k = (p - 0.1F) / 0.9F;
            return 0.09F + 0.17F * k * k * (3.0F - 2.0F * k);
         }
      }
   }

   private static float emergence(long now, float partial) {
      if (brokenAt >= 0L) {
         return smooth(0.25F, 1.0F, progressAtBreak) * (1.0F - Mth.clamp(((float)(now - brokenAt) + partial) / 8.0F, 0.0F, 1.0F));
      } else {
         return arrivedAt >= 0L
            ? 1.0F - Mth.clamp(((float)(now - arrivedAt) + partial - 60.0F) / 45.0F, 0.0F, 1.0F)
            : smooth(0.22F, 1.0F, progress(now, partial));
      }
   }

   private static float dread(long now, float partial) {
      if (brokenAt >= 0L) {
         return progressAtBreak * (1.0F - Mth.clamp(((float)(now - brokenAt) + partial) / 40.0F, 0.0F, 1.0F));
      } else {
         return arrivedAt >= 0L ? 1.0F - Mth.clamp(((float)(now - arrivedAt) + partial - 40.0F) / 100.0F, 0.0F, 1.0F) : progress(now, partial);
      }
   }

   private static float eyeOpen(long now, float partial) {
      if (brokenAt >= 0L) {
         return 0.0F;
      } else {
         return arrivedAt >= 0L
            ? 1.0F - Mth.clamp(((float)(now - arrivedAt) + partial - 55.0F) / 25.0F, 0.0F, 1.0F)
            : smooth(0.35F, 0.75F, progress(now, partial));
      }
   }

   @SubscribeEvent
   public static void onRender(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_WEATHER) {
         Minecraft mc = Minecraft.getInstance();
         if (live(mc.level)) {
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            long now = mc.level.getGameTime();
            float time = (float)now + partial;
            Camera camera = event.getCamera();
            Vec3 cam = camera.getPosition();
            PoseStack ps = event.getPoseStack();
            Matrix4f m = ps.last().pose();
            Vector3f left = new Vector3f(camera.getLeftVector());
            Vector3f up = new Vector3f(camera.getUpVector());
            Vector3f base = new Vector3f((float)(origin.x - cam.x), (float)(origin.y - cam.y), (float)(origin.z - cam.z));
            float t = doorT(now, partial);
            float e = emergence(now, partial);
            float eye = eyeOpen(now, partial);
            BufferSource buffers = mc.renderBuffers().bufferSource();
            float fogStart = RenderSystem.getShaderFogStart();
            RenderSystem.setShaderFogStart(Float.MAX_VALUE);
            VertexConsumer solid = buffers.getBuffer(MoonRenderTypes.SOLID);
            MoonDoorDrawer.solid(solid, m, base, dir, 44.0F, t, time);
            if (e > 0.001F) {
               for (int i = 0; i < 9; i++) {
                  tentacle(solid, m, base, t, e, i, time, false);
               }
            }

            buffers.endBatch(MoonRenderTypes.SOLID);
            VertexConsumer shade = buffers.getBuffer(MoonRenderTypes.SHADE);
            MoonDoorDrawer.shade(shade, m, base, dir, 44.0F, t);
            if (eye > 0.001F) {
               eyes(shade, m, base, t, eye, time, false);
            }

            buffers.endBatch(MoonRenderTypes.SHADE);
            VertexConsumer glow = buffers.getBuffer(MoonRenderTypes.GLOW);
            MoonDoorDrawer.glow(glow, m, base, dir, 44.0F, t, time, left, up, false);
            if (eye > 0.001F) {
               eyes(glow, m, base, t, eye, time, true);
            }

            if (e > 0.001F) {
               for (int i = 0; i < 9; i++) {
                  tentacle(glow, m, base, t, e, i, time, true);
               }
            }

            float open = MoonDoorDrawer.openness(t);
            Vector3f spill = MoonDoorDrawer.point(base, dir, 44.0F, t, 0.0F, 0.3F, 13.200001F);
            MoonDraw.groundRing(glow, m, spill.x, base.y + 0.08F, spill.z, 19.8F, 17.6F, 0.7F, 0.03F, 0.1F, 0.3F * open, time * 0.02F);
            buffers.endBatch(MoonRenderTypes.GLOW);
            RenderSystem.setShaderFogStart(fogStart);
         }
      }
   }

   private static void tentacle(VertexConsumer c, Matrix4f m, Vector3f base, float t, float e, int i, float time, boolean glow) {
      float h = hash(i * 7 + 3);
      float h2 = hash(i * 13 + 5);
      float delay = h * 0.45F;
      float reach = Mth.clamp((e - delay) / (1.0F - delay), 0.0F, 1.0F);
      if (!(reach <= 0.001F)) {
         float open = MoonDoorDrawer.openness(t);
         float wi = 10.34F;
         float spring = 26.400002F;
         float across = i / 8.0F * 2.0F - 1.0F;
         float x0 = across * wi * 0.7F * Math.max(0.25F, open);
         float y0 = spring * (0.12F + 0.75F * h2);
         boolean grip = i % 3 == 1;
         float side = across < 0.0F ? -1.0F : 1.0F;
         float[] p0 = new float[]{x0, y0, -5.2799997F};
         float[] p1;
         float[] p2;
         if (grip) {
            p1 = new float[]{x0 * 0.6F + side * wi * 0.4F, y0 + 5.2799997F, 14.08F};
            p2 = new float[]{side * 44.0F * 0.36F, y0 * 0.85F, 5.2799997F};
         } else {
            p1 = new float[]{x0 * 1.4F, y0 + 7.92F, 44.0F * (0.35F + 0.15F * h)};
            p2 = new float[]{x0 * 2.2F + (h - 0.5F) * 44.0F * 0.4F, 0.3F, 44.0F * (0.55F + 0.3F * h2)};
         }

         float r0 = 44.0F * (0.028F + 0.018F * h);
         int seg = 22;
         Vector3f[] pts = new Vector3f[seg + 1];
         float[] rad = new float[seg + 1];

         for (int k = 0; k <= seg; k++) {
            float u = reach * k / seg;
            float a = 1.0F - u;
            float x = a * a * p0[0] + 2.0F * a * u * p1[0] + u * u * p2[0];
            float y = a * a * p0[1] + 2.0F * a * u * p1[1] + u * u * p2[1];
            float z = a * a * p0[2] + 2.0F * a * u * p1[2] + u * u * p2[2];
            float w = 1.54F * u;
            x += Mth.sin(u * 7.0F - time * 0.06F + i * 1.7F) * w;
            y += Mth.cos(u * 5.0F - time * 0.05F + i * 2.3F) * w * 0.8F;
            pts[k] = MoonDoorDrawer.point(base, dir, 44.0F, t, x, y, z);
            float tip = Mth.clamp((reach - u) / 0.14F, 0.0F, 1.0F);
            rad[k] = r0 * (1.0F - 0.75F * u) * (0.2F + 0.8F * tip) + 0.03F;
         }

         Vector3f light = new Vector3f(0.3F, 0.85F, 0.4F).normalize();

         for (int k = 0; k < seg; k++) {
            Vector3f a = pts[k];
            Vector3f b = pts[k + 1];
            Vector3f d = new Vector3f(b).sub(a);
            if (!(d.lengthSquared() < 1.0E-8F)) {
               d.normalize();
               Vector3f n1 = new Vector3f(d).cross(0.0F, 1.0F, 0.0F);
               if (n1.lengthSquared() < 1.0E-4F) {
                  n1.set(1.0F, 0.0F, 0.0F);
               }

               n1.normalize();
               Vector3f n2 = new Vector3f(d).cross(n1).normalize();
               if (!glow) {
                  for (int s = 0; s < 6; s++) {
                     float a0 = (float) (Math.PI * 2) * s / 6.0F;
                     float a1 = (float) (Math.PI * 2) * (s + 1) / 6.0F;
                     Vector3f o0 = ring(n1, n2, a0);
                     Vector3f o1 = ring(n1, n2, a1);
                     Vector3f mid = ring(n1, n2, (a0 + a1) * 0.5F);
                     float l = 0.35F + 0.65F * Math.max(0.0F, mid.dot(light));
                     float r = 0.05F + 0.14F * l * l;
                     float g = 0.012F + 0.02F * l;
                     float bl = 0.05F + 0.06F * l;
                     MoonDraw.vertex(c, m, a.x + o0.x * rad[k], a.y + o0.y * rad[k], a.z + o0.z * rad[k], r, g, bl, 1.0F);
                     MoonDraw.vertex(c, m, b.x + o0.x * rad[k + 1], b.y + o0.y * rad[k + 1], b.z + o0.z * rad[k + 1], r, g, bl, 1.0F);
                     MoonDraw.vertex(c, m, b.x + o1.x * rad[k + 1], b.y + o1.y * rad[k + 1], b.z + o1.z * rad[k + 1], r, g, bl, 1.0F);
                     MoonDraw.vertex(c, m, a.x + o1.x * rad[k], a.y + o1.y * rad[k], a.z + o1.z * rad[k], r, g, bl, 1.0F);
                  }
               } else if (k % 2 == 0 && k > 1) {
                  Vector3f under = new Vector3f(n2).mul(n2.y > 0.0F ? -1.0F : 1.0F);
                  Vector3f p = new Vector3f(under).mul(rad[k] * 1.02F).add(a);
                  float s = rad[k] * 0.35F;
                  float pulse = 0.5F + 0.5F * Mth.sin(time * 0.15F - k * 0.6F + i);
                  MoonDraw.quad(
                     c,
                     m,
                     new Vector3f(n1).mul(-s).add(p),
                     new Vector3f(d).mul(s).add(p),
                     new Vector3f(n1).mul(s).add(p),
                     new Vector3f(d).mul(-s).add(p),
                     0.9F,
                     0.06F,
                     0.14F,
                     0.55F * pulse,
                     0.55F * pulse,
                     0.55F * pulse,
                     0.55F * pulse
                  );
               }
            }
         }
      }
   }

   private static Vector3f ring(Vector3f n1, Vector3f n2, float a) {
      return new Vector3f(n1).mul(Mth.cos(a)).add(new Vector3f(n2).mul(Mth.sin(a)));
   }

   private static void eyes(VertexConsumer c, Matrix4f m, Vector3f base, float t, float open, float time, boolean glow) {
      float wi = 10.34F;
      float spring = 26.400002F;
      eye(c, m, base, t, 0.0F, spring * 0.66F, wi * 0.62F, open, time, glow);
      float late = smooth(0.55F, 1.0F, open);
      if (late > 0.001F) {
         eye(c, m, base, t, -wi * 0.62F, spring * 1.05F, wi * 0.2F, late, time + 40.0F, glow);
         eye(c, m, base, t, wi * 0.58F, spring * 0.92F, wi * 0.16F, late, time + 90.0F, glow);
         eye(c, m, base, t, wi * 0.18F, spring * 0.22F, wi * 0.14F, late, time + 17.0F, glow);
      }
   }

   private static void eye(VertexConsumer c, Matrix4f m, Vector3f base, float t, float x, float y, float w, float open, float time, boolean glow) {
      float z = -0.88F;
      float blink = Mth.clamp(Math.abs(time * 0.004F % 1.0F - 0.5F) * 40.0F - 0.2F, 0.0F, 1.0F);
      float h = w * 0.46F * open * blink;
      if (!(h < 0.02F)) {
         Vector3f ctr = MoonDoorDrawer.point(base, dir, 44.0F, t, x, y, z);
         Vector3f sx = new Vector3f(MoonDoorDrawer.point(base, dir, 44.0F, t, x + 1.0F, y, z)).sub(ctr);
         Vector3f sy = new Vector3f(0.0F, 1.0F, 0.0F);
         Vector3f toCam = new Vector3f(ctr).negate();
         float lookX = Mth.clamp(toCam.dot(sx) / Math.max(1.0F, toCam.length()), -1.0F, 1.0F);
         float lookY = Mth.clamp(toCam.dot(sy) / Math.max(1.0F, toCam.length()), -1.0F, 1.0F);
         float ir = Math.min(w * 0.42F, h * 0.95F);
         float ix = lookX * w * 0.28F;
         float iy = lookY * h * 0.25F;
         int seg = 40;
         if (!glow) {
            for (int i = 0; i < seg; i++) {
               float a0 = (float) (Math.PI * 2) * i / seg;
               float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
               Vector3f p0 = almond(ctr, sx, sy, w, h, a0);
               Vector3f p1 = almond(ctr, sx, sy, w, h, a1);
               MoonDraw.quad(c, m, ctr, ctr, p0, p1, 0.2F, 0.01F, 0.03F, 1.0F, 1.0F, 1.0F, 1.0F);
            }

            Vector3f ic = new Vector3f(ctr).add(new Vector3f(sx).mul(ix)).add(new Vector3f(sy).mul(iy));

            for (int i = 0; i < seg; i++) {
               float a0 = (float) (Math.PI * 2) * i / seg;
               float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
               float str = i % 2 == 0 ? 1.0F : 0.78F;
               Vector3f p0 = circ(ic, sx, sy, ir, Math.min(ir, h * 0.98F), a0);
               Vector3f p1 = circ(ic, sx, sy, ir, Math.min(ir, h * 0.98F), a1);
               MoonDraw.vertex(c, m, ic.x, ic.y, ic.z, 0.35F, 0.01F, 0.04F, 1.0F);
               MoonDraw.vertex(c, m, p0.x, p0.y, p0.z, 0.85F * str, 0.07F * str, 0.12F * str, 1.0F);
               MoonDraw.vertex(c, m, p1.x, p1.y, p1.z, 0.85F * str, 0.07F * str, 0.12F * str, 1.0F);
               MoonDraw.vertex(c, m, p1.x, p1.y, p1.z, 0.85F * str, 0.07F * str, 0.12F * str, 1.0F);
            }

            float pw = ir * 0.16F;
            float ph = Math.min(ir * 0.92F, h * 0.9F);

            for (int i = 0; i < seg; i++) {
               float a0 = (float) (Math.PI * 2) * i / seg;
               float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
               Vector3f p0 = circ(ic, sx, sy, pw, ph, a0);
               Vector3f p1 = circ(ic, sx, sy, pw, ph, a1);
               MoonDraw.quad(c, m, ic, ic, p0, p1, 0.01F, 0.0F, 0.01F, 1.0F, 1.0F, 1.0F, 1.0F);
            }
         } else {
            Vector3f ic = new Vector3f(ctr).add(new Vector3f(sx).mul(ix)).add(new Vector3f(sy).mul(iy));
            Vector3f left = new Vector3f(sx);
            Vector3f upv = new Vector3f(sy);
            MoonDraw.glowDisc(c, m, ic, left, upv, ir * 0.9F, 1.8F, 0.9F, 0.05F, 0.12F, 0.35F * open);
            MoonDraw.glowDisc(
               c,
               m,
               new Vector3f(ic).add(new Vector3f(sx).mul(-ir * 0.4F)).add(0.0F, ir * 0.4F, 0.0F),
               left,
               upv,
               ir * 0.06F,
               3.0F,
               1.0F,
               0.7F,
               0.72F,
               0.7F * open
            );
         }
      }
   }

   private static Vector3f almond(Vector3f c, Vector3f sx, Vector3f sy, float w, float h, float a) {
      float x = Mth.cos(a) * w;
      float y = Mth.sin(a) * h * (1.0F - 0.35F * Mth.cos(a) * Mth.cos(a));
      return new Vector3f(c).add(new Vector3f(sx).mul(x)).add(new Vector3f(sy).mul(y));
   }

   private static Vector3f circ(Vector3f c, Vector3f sx, Vector3f sy, float rx, float ry, float a) {
      return new Vector3f(c).add(new Vector3f(sx).mul(Mth.cos(a) * rx)).add(new Vector3f(sy).mul(Mth.sin(a) * ry));
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onFogColor(ComputeFogColor event) {
      Minecraft mc = Minecraft.getInstance();
      if (live(mc.level)) {
         float d = dread(mc.level.getGameTime(), (float)event.getPartialTick()) * 0.9F;
         event.setRed(Mth.lerp(d, event.getRed(), 0.07F));
         event.setGreen(Mth.lerp(d, event.getGreen(), 0.0F));
         event.setBlue(Mth.lerp(d, event.getBlue(), 0.02F));
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRenderFog(RenderFog event) {
      Minecraft mc = Minecraft.getInstance();
      if (live(mc.level)) {
         float d = dread(mc.level.getGameTime(), (float)event.getPartialTick());
         if (!(d < 0.01F)) {
            event.setNearPlaneDistance(Mth.lerp(d, event.getNearPlaneDistance(), 2.0F));
            event.setFarPlaneDistance(Mth.lerp(d * 0.85F, event.getFarPlaneDistance(), 40.0F));
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onCameraAngles(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      if (live(mc.level) && mc.player != null) {
         long now = mc.level.getGameTime();
         float partial = (float)event.getPartialTick();
         float dist = (float)mc.player.position().distanceTo(origin);
         float near = Mth.clamp(1.0F - dist / 160.0F, 0.0F, 1.0F);
         float d = dread(now, partial);
         float amp = d * d * 0.9F * near;
         if (arrivedAt >= 0L) {
            amp += 3.5F * Math.max(0.0F, 1.0F - ((float)(now - arrivedAt) + partial) / 35.0F) * Math.max(0.3F, near);
         }

         if (!(amp < 0.01F)) {
            float time = (float)now + partial;
            event.setPitch(event.getPitch() + amp * (Mth.sin(time * 1.9F) * 0.6F + Mth.sin(time * 3.7F) * 0.4F));
            event.setYaw(event.getYaw() + amp * (Mth.sin(time * 2.3F + 1.0F) * 0.5F + Mth.sin(time * 4.1F) * 0.3F));
            event.setRoll(event.getRoll() + amp * Mth.sin(time * 1.3F + 2.0F) * 0.6F);
         }
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (live(mc.level)) {
         long now = mc.level.getGameTime();
         float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
         GuiGraphics g = event.getGuiGraphics();
         int w = g.guiWidth();
         int h = g.guiHeight();
         float d = dread(now, partial);
         if (d > 0.01F) {
            float cx = w / 2.0F;
            float cy = h / 2.0F;
            float diag = Mth.sqrt(cx * cx + cy * cy);
            VertexConsumer c = g.bufferSource().getBuffer(RenderType.gui());
            Matrix4f m = g.pose().last().pose();
            float inner = diag * Mth.lerp(d, 0.95F, 0.45F);
            int seg = 64;
            int edge = (int)(235.0F * d) << 24 | 786435;

            for (int i = 0; i < seg; i++) {
               float a0 = (float) (Math.PI * 2) * i / seg;
               float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
               c.addVertex(m, cx + Mth.cos(a0) * diag * 1.05F, cy + Mth.sin(a0) * diag * 1.05F, 0.0F).setColor(edge);
               c.addVertex(m, cx + Mth.cos(a0) * inner, cy + Mth.sin(a0) * inner, 0.0F).setColor(2097160);
               c.addVertex(m, cx + Mth.cos(a1) * inner, cy + Mth.sin(a1) * inner, 0.0F).setColor(2097160);
               c.addVertex(m, cx + Mth.cos(a1) * diag * 1.05F, cy + Mth.sin(a1) * diag * 1.05F, 0.0F).setColor(edge);
            }

            g.flush();
         }

         if (arrivedAt >= 0L) {
            float a = (float)(now - arrivedAt) + partial;
            float flash = Math.max(0.0F, 1.0F - a / 14.0F);
            float black = a < 8.0F ? 0.0F : Math.max(0.0F, 0.7F * (1.0F - (a - 8.0F) / 50.0F));
            if (black > 0.01F) {
               g.fill(0, 0, w, h, (int)(black * 255.0F) << 24);
            }

            if (flash > 0.01F) {
               g.fill(0, 0, w, h, (int)(flash * flash * 230.0F) << 24 | 12587036);
            }
         }
      }
   }

   private static float smooth(float e0, float e1, float x) {
      float t = Mth.clamp((x - e0) / (e1 - e0), 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static float hash(int k) {
      int h = k * 668265261;
      h ^= h >>> 15;
      h *= -2048144789;
      h ^= h >>> 13;
      return (h & 65535) / 65535.0F;
   }
}
