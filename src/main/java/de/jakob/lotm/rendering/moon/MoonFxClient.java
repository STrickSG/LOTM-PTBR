package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.network.packets.toClient.moon.MoonFxPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class MoonFxClient {
   private static final int CLAW = 0;
   private static final int RING = 1;
   private static final int DOOR = 2;
   private static final int EYE = 3;
   private static final int FLASH = 4;
   private static final int STRAND = 5;
   private static final int SPHERE = 6;
   private static final int SIGIL = 7;
   private static final List<MoonFxClient.Fx> FX = new ArrayList<>();

   private MoonFxClient() {
   }

   public static void add(MoonFxPacket p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Vec3 pos = new Vec3(p.x(), p.y(), p.z());
         Vec3 offset = Vec3.ZERO;
         if (p.follow() >= 0) {
            Entity e = mc.level.getEntity(p.follow());
            if (e != null) {
               offset = pos.subtract(e.position());
            }
         }

         if (FX.size() > 256) {
            FX.removeFirst();
         }

         FX.add(new MoonFxClient.Fx(p, pos, offset));
      }
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         FX.clear();
      } else {
         FX.removeIf(f -> ++f.age > f.life);
      }
   }

   @SubscribeEvent
   public static void onRender(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_WEATHER && !FX.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            Camera camera = event.getCamera();
            Vec3 cam = camera.getPosition();
            PoseStack ps = event.getPoseStack();
            Matrix4f m = ps.last().pose();
            Vector3f left = new Vector3f(camera.getLeftVector());
            Vector3f up = new Vector3f(camera.getUpVector());
            BufferSource buffers = mc.renderBuffers().bufferSource();

            for (MoonFxClient.Fx f : FX) {
               if (f.follow >= 0) {
                  Entity e = mc.level.getEntity(f.follow);
                  if (e != null) {
                     f.pos = e.getPosition(partial).add(f.offset);
                  }
               }
            }

            if (FX.stream().anyMatch(fx -> fx.kind == 2)) {
               VertexConsumer solid = buffers.getBuffer(MoonRenderTypes.SOLID);

               for (MoonFxClient.Fx fx : FX) {
                  if (fx.kind == 2) {
                     MoonDoorDrawer.solid(solid, m, rel(fx.pos, cam), fx.dir, fx.size, (fx.age + partial) / fx.life, fx.age + partial);
                  }
               }

               buffers.endBatch(MoonRenderTypes.SOLID);
            }

            VertexConsumer shade = buffers.getBuffer(MoonRenderTypes.SHADE);

            for (MoonFxClient.Fx fxx : FX) {
               float t = (fxx.age + partial) / fxx.life;
               Vector3f c = rel(fxx.pos, cam);
               if (fxx.kind == 2) {
                  MoonDoorDrawer.shade(shade, m, c, fxx.dir, fxx.size, t);
               } else if (fxx.kind == 3) {
                  eye(shade, m, fxx, c, left, up, t, false);
               }
            }

            buffers.endBatch(MoonRenderTypes.SHADE);
            VertexConsumer glow = buffers.getBuffer(MoonRenderTypes.GLOW);

            for (MoonFxClient.Fx fxxx : FX) {
               float t = (fxxx.age + partial) / fxxx.life;
               float time = fxxx.age + partial;
               Vector3f c = rel(fxxx.pos, cam);
               float r = MoonDraw.r(fxxx.color);
               float g = MoonDraw.g(fxxx.color);
               float b = MoonDraw.b(fxxx.color);
               switch (fxxx.kind) {
                  case 0:
                     claw(glow, m, fxxx, c, time, r, g, b);
                     break;
                  case 1:
                     MoonDraw.groundRing(
                        glow, m, c.x, c.y + 0.06F, c.z, fxxx.size * ease(t), Math.max(0.3F, fxxx.size * 0.08F), r, g, b, 0.75F * (1.0F - t), time * 0.2F
                     );
                     break;
                  case 2:
                     MoonDoorDrawer.glow(glow, m, c, fxxx.dir, fxxx.size, t, time, left, up);
                     break;
                  case 3:
                     eye(glow, m, fxxx, c, left, up, t, true);
                     break;
                  case 4:
                     float a = (1.0F - t) * (1.0F - t);
                     MoonDraw.glowDisc(glow, m, c, left, up, fxxx.size * (0.35F + 0.65F * ease(t)), 2.2F, r, g, b, 0.75F * a);
                     break;
                  case 5:
                     strand(glow, m, fxxx, c, cam, time, t, r, g, b);
                     break;
                  case 6:
                     Vector3f camRel = new Vector3f(-c.x, -c.y, -c.z);
                     float rad = fxxx.size * ease(t);
                     MoonDraw.shell(glow, m, c.x, c.y, c.z, rad, camRel, r, g, b, 0.02F * (1.0F - t), 0.6F * (1.0F - t), false);
                     break;
                  case 7:
                     sigil(glow, m, c, fxxx.size, time, fadeInOut(t, 0.15F), r, g, b);
               }
            }

            buffers.endBatch(MoonRenderTypes.GLOW);
         }
      }
   }

   private static void claw(VertexConsumer c, Matrix4f m, MoonFxClient.Fx f, Vector3f center, float time, float r, float g, float b) {
      Vector3f fwd = new Vector3f(f.dir).normalize();
      if (!Float.isFinite(fwd.x)) {
         fwd.set(0.0F, 0.0F, 1.0F);
      }

      Vector3f right = new Vector3f(fwd).cross(0.0F, 1.0F, 0.0F);
      if (right.lengthSquared() < 1.0E-4F) {
         right.set(1.0F, 0.0F, 0.0F);
      }

      right.normalize();
      Vector3f upv = new Vector3f(right).cross(fwd).normalize();
      Vector3f diag = new Vector3f(right).mul(0.55F).add(upv).normalize();
      Vector3f bow = new Vector3f(right).sub(new Vector3f(upv).mul(0.55F)).normalize();
      float reveal = Math.min(1.0F, time / 3.0F);
      float fade = 1.0F - Mth.clamp((time - 3.0F) / (f.life - 3.0F), 0.0F, 1.0F);
      int seg = 14;

      for (int k = -1; k <= 1; k++) {
         Vector3f base = new Vector3f(bow).mul(k * 0.22F * f.size).add(center);
         float tEnd = -1.0F + 2.0F * reveal;

         for (int i = 0; i < seg; i++) {
            float t0 = -1.0F + 2.0F * i / seg;
            float t1 = -1.0F + 2.0F * (i + 1) / seg;
            if (t0 > tEnd) {
               break;
            }

            t1 = Math.min(t1, tEnd);
            Vector3f p0 = arc(base, diag, bow, fwd, t0, f.size);
            Vector3f p1 = arc(base, diag, bow, fwd, t1, f.size);
            float w0 = 0.07F * f.size * (1.0F - t0 * t0);
            float w1 = 0.07F * f.size * (1.0F - t1 * t1);
            Vector3f side0 = new Vector3f(bow).mul(w0);
            Vector3f side1 = new Vector3f(bow).mul(w1);
            MoonDraw.quad(
               c,
               m,
               new Vector3f(p0).sub(side0),
               new Vector3f(p1).sub(side1),
               new Vector3f(p1).add(side1),
               new Vector3f(p0).add(side0),
               r,
               g,
               b,
               0.0F,
               0.0F,
               0.0F,
               0.0F
            );
            MoonDraw.quad(c, m, new Vector3f(p0).sub(side0), new Vector3f(p1).sub(side1), p1, p0, r, g, b, 0.0F, 0.0F, 0.9F * fade, 0.9F * fade);
            MoonDraw.quad(c, m, p0, p1, new Vector3f(p1).add(side1), new Vector3f(p0).add(side0), r, g, b, 0.9F * fade, 0.9F * fade, 0.0F, 0.0F);
            Vector3f core0 = new Vector3f(side0).mul(0.25F);
            Vector3f core1 = new Vector3f(side1).mul(0.25F);
            MoonDraw.quad(
               c,
               m,
               new Vector3f(p0).sub(core0),
               new Vector3f(p1).sub(core1),
               new Vector3f(p1).add(core1),
               new Vector3f(p0).add(core0),
               1.0F,
               0.75F,
               0.78F,
               0.7F * fade,
               0.7F * fade,
               0.7F * fade,
               0.7F * fade
            );
         }
      }
   }

   private static Vector3f arc(Vector3f base, Vector3f diag, Vector3f bow, Vector3f fwd, float t, float size) {
      return new Vector3f(base)
         .add(new Vector3f(diag).mul(t * size * 0.75F))
         .add(new Vector3f(bow).mul(-(1.0F - t * t) * 0.18F * size))
         .add(new Vector3f(fwd).mul(-(1.0F - t * t) * 0.12F * size));
   }

   private static void eye(VertexConsumer c, Matrix4f m, MoonFxClient.Fx f, Vector3f center, Vector3f left, Vector3f up, float t, boolean glowPass) {
      float open = Math.min(1.0F, t * 6.0F) * (t > 0.8F ? (1.0F - t) / 0.2F : 1.0F);
      float w = f.size;
      float h = f.size * 0.42F * open;
      int seg = 32;
      Vector3f[] rim = new Vector3f[seg];

      for (int i = 0; i < seg; i++) {
         float a = (float) (Math.PI * 2) * i / seg;
         float x = Mth.cos(a) * w;
         float y = Mth.sin(a) * h * (1.0F - 0.35F * Mth.cos(a) * Mth.cos(a));
         rim[i] = new Vector3f(left).mul(x).add(new Vector3f(up).mul(y)).add(center);
      }

      if (!glowPass) {
         for (int i = 0; i < seg; i++) {
            Vector3f a = rim[i];
            Vector3f b = rim[(i + 1) % seg];
            MoonDraw.quad(c, m, center, center, a, b, 0.04F, 0.0F, 0.02F, 0.85F * open, 0.85F * open, 0.85F * open, 0.85F * open);
         }

         Vector3f pu = new Vector3f(up).mul(h * 0.9F);
         Vector3f pl = new Vector3f(left).mul(w * 0.06F);
         MoonDraw.quad(
            c,
            m,
            new Vector3f(center).add(pu),
            new Vector3f(center).add(pl),
            new Vector3f(center).sub(pu),
            new Vector3f(center).sub(pl),
            0.0F,
            0.0F,
            0.0F,
            open,
            open,
            open,
            open
         );
      } else {
         float r = MoonDraw.r(f.color);
         float g = MoonDraw.g(f.color);
         float b = MoonDraw.b(f.color);

         for (int i = 0; i < seg; i++) {
            Vector3f a = rim[i];
            Vector3f bb = rim[(i + 1) % seg];
            Vector3f ao = new Vector3f(a).sub(center).mul(1.18F).add(center);
            Vector3f bo = new Vector3f(bb).sub(center).mul(1.18F).add(center);
            MoonDraw.quad(c, m, a, bb, bo, ao, r, g, b, 0.8F * open, 0.8F * open, 0.0F, 0.0F);
         }

         MoonDraw.glowDisc(c, m, center, left, up, Math.max(0.01F, h * 0.7F), 1.6F, r, g, b, 0.6F * open);
      }
   }

   private static void strand(VertexConsumer c, Matrix4f m, MoonFxClient.Fx f, Vector3f from, Vec3 cam, float time, float t, float r, float g, float b) {
      Vector3f to = new Vector3f((float)(f.dir.x - cam.x), (float)(f.dir.y - cam.y), (float)(f.dir.z - cam.z));
      float len = from.distance(to);
      float fade = fadeInOut(t, 0.25F);
      int seg = 16;
      Vector3f prev = null;

      for (int i = 0; i <= seg; i++) {
         float s = (float)i / seg;
         Vector3f p = new Vector3f(from).lerp(to, s).add(0.0F, Mth.sin(s * (float) Math.PI) * len * 0.12F, 0.0F);
         if (prev != null) {
            ribbon(c, m, prev, p, 0.025F, r, g, b, 0.55F * fade);
         }

         prev = p;
      }

      for (int k = 0; k < 5; k++) {
         float s = (time * 0.09F + k / 5.0F) % 1.0F;
         Vector3f p = new Vector3f(from).lerp(to, s).add(0.0F, Mth.sin(s * (float) Math.PI) * len * 0.12F, 0.0F);
         Vector3f view = new Vector3f(p).normalize();
         Vector3f l = new Vector3f(view).cross(0.0F, 1.0F, 0.0F).normalize();
         Vector3f u = new Vector3f(l).cross(view).normalize();
         if (Float.isFinite(l.x)) {
            MoonDraw.glowDisc(c, m, p, l, u, 0.06F, 2.0F, r, g, b, 0.9F * fade);
         }
      }
   }

   private static void sigil(VertexConsumer c, Matrix4f m, Vector3f center, float radius, float time, float a, float r, float g, float b) {
      float y = center.y + 0.05F;
      MoonDraw.groundRing(c, m, center.x, y, center.z, radius, radius * 0.06F, r, g, b, 0.7F * a, time * 0.05F);
      MoonDraw.groundRing(c, m, center.x, y, center.z, radius * 0.72F, radius * 0.04F, r, g, b, 0.55F * a, -time * 0.07F);
      float spin = time * 0.01F;
      int points = 7;

      for (int i = 0; i < points; i++) {
         float a0 = spin + (float) (Math.PI * 2) * i / points;
         float a1 = spin + (float) (Math.PI * 2) * ((i + 3) % points) / points;
         Vector3f p0 = new Vector3f(center.x + Mth.cos(a0) * radius * 0.7F, y, center.z + Mth.sin(a0) * radius * 0.7F);
         Vector3f p1 = new Vector3f(center.x + Mth.cos(a1) * radius * 0.7F, y, center.z + Mth.sin(a1) * radius * 0.7F);
         Vector3f n = new Vector3f(p1).sub(p0).cross(0.0F, 1.0F, 0.0F).normalize().mul(radius * 0.015F);
         MoonDraw.quad(
            c,
            m,
            new Vector3f(p0).sub(n),
            new Vector3f(p1).sub(n),
            new Vector3f(p1).add(n),
            new Vector3f(p0).add(n),
            r,
            g,
            b,
            0.5F * a,
            0.5F * a,
            0.5F * a,
            0.5F * a
         );
      }

      for (int i = 0; i < 28; i++) {
         float ang = -spin * 2.0F + (float) (Math.PI * 2) * i / 28.0F;
         float ri = radius * (i % 4 == 0 ? 0.8F : 0.86F);
         float ro = radius * 0.94F;
         float cs = Mth.cos(ang);
         float sn = Mth.sin(ang);
         float w = 0.012F * radius;
         Vector3f p0 = new Vector3f(center.x + cs * ri, y, center.z + sn * ri);
         Vector3f p1 = new Vector3f(center.x + cs * ro, y, center.z + sn * ro);
         Vector3f n = new Vector3f(-sn * w, 0.0F, cs * w);
         MoonDraw.quad(
            c,
            m,
            new Vector3f(p0).sub(n),
            new Vector3f(p1).sub(n),
            new Vector3f(p1).add(n),
            new Vector3f(p0).add(n),
            r,
            g,
            b,
            0.6F * a,
            0.6F * a,
            0.6F * a,
            0.6F * a
         );
      }
   }

   private static void ribbon(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, float w, float r, float g, float bl, float alpha) {
      Vector3f d = new Vector3f(b).sub(a);
      Vector3f mid = new Vector3f(a).add(b).mul(0.5F);
      Vector3f n = new Vector3f(d).cross(mid).normalize().mul(w);
      if (Float.isFinite(n.x)) {
         MoonDraw.quad(c, m, new Vector3f(a).sub(n), new Vector3f(b).sub(n), b, a, r, g, bl, 0.0F, 0.0F, alpha, alpha);
         MoonDraw.quad(c, m, a, b, new Vector3f(b).add(n), new Vector3f(a).add(n), r, g, bl, alpha, alpha, 0.0F, 0.0F);
      }
   }

   private static float ease(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
   }

   private static float fadeInOut(float t, float edge) {
      return Mth.clamp(Math.min(t / edge, (1.0F - t) / edge), 0.0F, 1.0F);
   }

   private static Vector3f rel(Vec3 p, Vec3 cam) {
      return new Vector3f((float)(p.x - cam.x), (float)(p.y - cam.y), (float)(p.z - cam.z));
   }

   private static final class Fx {
      final int kind;
      final int life;
      final int follow;
      final int color;
      final Vec3 offset;
      final Vector3f dir;
      final float size;
      Vec3 pos;
      int age;

      Fx(MoonFxPacket p, Vec3 pos, Vec3 offset) {
         this.kind = p.kind();
         this.life = Math.max(1, p.life());
         this.follow = p.follow();
         this.color = p.color();
         this.dir = new Vector3f(p.dx(), p.dy(), p.dz());
         this.size = p.size();
         this.pos = pos;
         this.offset = offset;
      }
   }
}
