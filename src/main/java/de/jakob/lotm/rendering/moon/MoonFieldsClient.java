package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.network.packets.toClient.moon.MoonFieldsPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Pre;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor;
import net.neoforged.neoforge.client.event.ViewportEvent.RenderFog;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class MoonFieldsClient {
   private static final int FULL_MOON = 0;
   private static final int ECLIPSE = 1;
   private static final int BAT_DOME = 2;
   private static final int CONSUMPTION = 3;
   private static final int VITALITY = 4;
   private static final int SILVER_MOON = 5;
   private static final int BLOOD_MOON = 6;
   private static final List<MoonFieldsClient.Wings> WINGS = new ArrayList<>();
   private static final List<MoonFieldsClient.Field> FIELDS = new ArrayList<>();
   private static float lunarDepth;
   private static int lunarType = -1;

   private MoonFieldsClient() {
   }

   public static void apply(List<MoonFieldsPacket.Entry> entries) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         long now = mc.level.getGameTime();
         FIELDS.clear();

         for (MoonFieldsPacket.Entry e : entries) {
            FIELDS.add(new MoonFieldsClient.Field(e.type(), new Vec3(e.x(), e.y(), e.z()), e.radius(), e.follow(), now + e.ticksLeft() + 5L));
            if (e.type() == 2) {
               unfold(mc, e, now);
            }
         }

         foldUnused(now);
      }
   }

   private static void unfold(Minecraft mc, MoonFieldsPacket.Entry e, long now) {
      Vec3 center = new Vec3(e.x(), e.y(), e.z());

      for (MoonFieldsClient.Wings w : WINGS) {
         if (w.closing < 0L && w.center.distanceToSqr(center) < 0.01) {
            return;
         }
      }

      float yaw = mc.level.getEntity(e.owner()) instanceof LivingEntity living ? living.yBodyRot : 0.0F;
      WINGS.add(new MoonFieldsClient.Wings(center, e.radius(), yaw * (float) (Math.PI / 180.0), e.owner(), now));
   }

   private static void foldUnused(long now) {
      for (MoonFieldsClient.Wings w : WINGS) {
         if (w.closing < 0L && FIELDS.stream().noneMatch(f -> f.type == 2 && f.center.distanceToSqr(w.center) < 0.01)) {
            w.closing = now;
         }
      }

      WINGS.removeIf(wx -> wx.closing >= 0L && (float)(now - wx.closing) > 16.0F);
   }

   private static Vec3 shoulder(MoonFieldsClient.Wings w, float partial, int side) {
      Entity owner = Minecraft.getInstance().level.getEntity(w.owner);
      Vec3 feet = owner == null ? w.center : owner.getPosition(partial);
      float height = owner == null ? 1.8F : owner.getBbHeight();
      float width = owner == null ? 0.6F : owner.getBbWidth();
      float yaw = (owner instanceof LivingEntity living ? Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot) : w.yaw * (180.0F / (float)Math.PI))
         * (float) (Math.PI / 180.0);
      float back = -0.28F * width;
      float out = side * 0.22F * width;
      return feet.add(out * Mth.cos(yaw) - back * Mth.sin(yaw), height * 0.72, out * Mth.sin(yaw) + back * Mth.cos(yaw));
   }

   private static void drawWings(Matrix4f m, BufferSource buffers, Vec3 cam, float partial) {
      Minecraft mc = Minecraft.getInstance();
      float now = (float)mc.level.getGameTime() + partial;
      float light = 0.55F + 0.6F * mc.level.getSkyDarken(partial);
      List<MoonWingDrawer> parts = new ArrayList<>();

      for (MoonFieldsClient.Wings w : WINGS) {
         float open = w.open(now);
         if (!(open <= 0.0F)) {
            for (int side = -1; side <= 1; side += 2) {
               parts.add(new MoonWingDrawer(m, rel(w.center, cam), rel(shoulder(w, partial, side), cam), w.radius, w.yaw, now, open, light, side));
            }
         }
      }

      if (!parts.isEmpty()) {
         VertexConsumer bones = buffers.getBuffer(MoonRenderTypes.SOLID);

         for (MoonWingDrawer part : parts) {
            part.bones(bones);
         }

         buffers.endBatch(MoonRenderTypes.SOLID);
         VertexConsumer skin = buffers.getBuffer(MoonRenderTypes.WING);

         for (MoonWingDrawer part : parts) {
            part.membrane(skin, 1.0F);
         }

         buffers.endBatch(MoonRenderTypes.WING);
         VertexConsumer glow = buffers.getBuffer(MoonRenderTypes.GLOW);

         for (MoonWingDrawer part : parts) {
            part.glow(glow, 1.0F);
         }

         buffers.endBatch(MoonRenderTypes.GLOW);
      }
   }

   private static Vec3 center(MoonFieldsClient.Field f, float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (f.follow >= 0 && mc.level != null) {
         Entity e = mc.level.getEntity(f.follow);
         if (e != null) {
            return e.getPosition(partial);
         }
      }

      return f.center;
   }

   public static boolean inside(int type) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return false;
      } else {
         for (MoonFieldsClient.Field f : FIELDS) {
            if (f.type == type && center(f, 1.0F).distanceTo(mc.player.position()) <= f.radius) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean concealed(Entity entity) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && entity != mc.player) {
         for (MoonFieldsClient.Field f : FIELDS) {
            if (f.type == 2) {
               Vec3 c = center(f, 1.0F);
               if (c.distanceTo(entity.position()) <= f.radius && c.distanceTo(mc.player.position()) > f.radius) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRenderLiving(Pre<?, ?> event) {
      if (!FIELDS.isEmpty() && concealed(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         FIELDS.clear();
         WINGS.clear();
         lunarDepth = 0.0F;
      } else {
         long now = mc.level.getGameTime();
         FIELDS.removeIf(fx -> fx.expires < now);
         foldUnused(now);
         float target = 0.0F;
         int type = -1;
         Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();

         for (MoonFieldsClient.Field f : FIELDS) {
            if (f.type == 0 || f.type == 1 || f.type == 6 || f.type == 2) {
               double d = center(f, 1.0F).distanceTo(cam);
               float in = (float)Mth.clamp((f.radius - d) / 6.0, 0.0, 1.0);
               if (in > target) {
                  target = in;
                  type = f.type;
               }
            }
         }

         lunarDepth = Mth.lerp(0.08F, lunarDepth, target);
         if (target > 0.0F) {
            lunarType = type;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onFogColor(ComputeFogColor event) {
      if (!(lunarDepth < 0.01F)) {
         float[] tint = switch (lunarType) {
            case 1 -> new float[]{0.1F, 0.02F, 0.05F};
            case 2 -> new float[]{0.04F, 0.02F, 0.04F};
            case 6 -> new float[]{0.28F, 0.03F, 0.06F};
            default -> new float[]{0.22F, 0.03F, 0.06F};
         };
         float k = lunarDepth * 0.8F;
         event.setRed(Mth.lerp(k, event.getRed(), tint[0]));
         event.setGreen(Mth.lerp(k, event.getGreen(), tint[1]));
         event.setBlue(Mth.lerp(k, event.getBlue(), tint[2]));
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onRenderFog(RenderFog event) {
      if (!(lunarDepth < 0.01F) && !event.isCanceled() && (lunarType == 2 || lunarType == 1)) {
         event.setFarPlaneDistance(Mth.lerp(lunarDepth, event.getFarPlaneDistance(), lunarType == 2 ? 24.0F : 48.0F));
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_WEATHER && (!FIELDS.isEmpty() || !WINGS.isEmpty())) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            float time = (float)mc.level.getGameTime() + partial;
            Camera camera = event.getCamera();
            Vec3 cam = camera.getPosition();
            PoseStack ps = event.getPoseStack();
            Matrix4f m = ps.last().pose();
            Vector3f left = new Vector3f(camera.getLeftVector());
            Vector3f up = new Vector3f(camera.getUpVector());
            BufferSource buffers = mc.renderBuffers().bufferSource();
            float fogStart = RenderSystem.getShaderFogStart();
            RenderSystem.setShaderFogStart(Float.MAX_VALUE);
            drawWings(m, buffers, cam, partial);
            VertexConsumer shade = buffers.getBuffer(MoonRenderTypes.SHADE);

            for (MoonFieldsClient.Field f : FIELDS) {
               Vec3 c = center(f, partial);
               float fade = Mth.clamp(((float)(f.expires - mc.level.getGameTime()) - partial) / 20.0F, 0.0F, 1.0F);
               Vector3f rel = rel(c, cam);
               switch (f.type) {
                  case 1:
                     Vector3f moon = rel(c.add(0.0, Math.min(48.0, f.radius * 1.2), 0.0), cam);
                     MoonDraw.glowDisc(shade, m, moon, left, up, 6.0F, 1.08F, 0.02F, 0.0F, 0.01F, 0.97F * fade);
               }
            }

            buffers.endBatch(MoonRenderTypes.SHADE);
            VertexConsumer glow = buffers.getBuffer(MoonRenderTypes.GLOW);

            for (MoonFieldsClient.Field f : FIELDS) {
               Vec3 c = center(f, partial);
               float fade = Mth.clamp(((float)(f.expires - mc.level.getGameTime()) - partial) / 20.0F, 0.0F, 1.0F);
               Vector3f rel = rel(c, cam);
               float ground = (float)(c.y - cam.y) + 0.08F;
               switch (f.type) {
                  case 0: {
                     Vector3f moon = rel(c.add(0.0, Math.min(48.0, f.radius * 1.2), 0.0), cam);
                     MoonDraw.glowDisc(glow, m, moon, left, up, 5.5F, 1.25F, 0.95F, 0.16F, 0.22F, 0.9F * fade);
                     MoonDraw.glowDisc(glow, m, moon, left, up, 9.0F, 2.6F, 0.7F, 0.04F, 0.1F, 0.2F * fade);
                     MoonDraw.groundRing(glow, m, rel.x, ground, rel.z, f.radius, 1.2F, 0.85F, 0.08F, 0.14F, 0.24F * fade, time * 0.03F);
                     break;
                  }
                  case 1: {
                     Vector3f moon = rel(c.add(0.0, Math.min(48.0, f.radius * 1.2), 0.0), cam);
                     float pulse = 0.85F + 0.15F * Mth.sin(time * 0.05F);
                     MoonDraw.ring(glow, m, moon, left, up, 5.6F, 8.5F, 0.95F, 0.12F, 0.2F, 0.75F * pulse * fade);
                     MoonDraw.ring(glow, m, moon, left, up, 6.0F, 14.0F, 0.5F, 0.04F, 0.1F, 0.25F * fade);
                     MoonDraw.groundRing(glow, m, rel.x, ground, rel.z, f.radius, 1.2F, 0.7F, 0.05F, 0.12F, 0.25F * fade, time * 0.03F);
                  }
                  case 2:
                  default:
                     break;
                  case 3:
                     MoonDraw.groundRing(glow, m, rel.x, ground, rel.z, f.radius, 1.6F, 0.55F, 0.2F, 0.75F, 0.3F * fade, time * 0.05F);
                     break;
                  case 4:
                     MoonDraw.groundRing(glow, m, rel.x, ground, rel.z, f.radius, 2.5F, 0.95F, 0.25F, 0.32F, 0.16F * fade, time * 0.02F);
                     MoonDraw.groundRing(glow, m, rel.x, ground, rel.z, 2.2F, 0.5F, 1.0F, 0.45F, 0.5F, 0.35F * fade, -time * 0.08F);
                     break;
                  case 5:
                  case 6: {
                     boolean silver = f.type == 5;
                     Vec3 at = c.add(0.0, 26.0, 0.0);
                     Vector3f moon = rel(at, cam);
                     float cr = silver ? 0.86F : 0.8F;
                     float cg = silver ? 0.9F : 0.05F;
                     float cb = silver ? 1.0F : 0.1F;
                     MoonDraw.glowDisc(glow, m, moon, left, up, 9.0F, 2.2F, cr * 0.6F, cg * 0.6F, cb * 0.6F, 0.22F * fade);
                     MoonDraw.groundRing(glow, m, rel.x, ground, rel.z, f.radius, 1.5F, cr, cg, cb, 0.18F * fade, time * 0.02F);
                  }
               }
            }

            buffers.endBatch(MoonRenderTypes.GLOW);
            VertexConsumer solid = buffers.getBuffer(MoonRenderTypes.SHADE);

            for (MoonFieldsClient.Field f : FIELDS) {
               if (f.type == 5 || f.type == 6) {
                  boolean silver = f.type == 5;
                  float fade = Mth.clamp(((float)(f.expires - mc.level.getGameTime()) - partial) / 20.0F, 0.0F, 1.0F);
                  Vector3f moon = rel(center(f, partial).add(0.0, 26.0, 0.0), cam);
                  Vector3f light = new Vector3f(-moon.x, -moon.y, -moon.z).normalize();
                  MoonDraw.moonSphere(
                     solid, m, moon.x, moon.y, moon.z, 5.5F, light, silver ? 0.92F : 0.75F, silver ? 0.95F : 0.06F, silver ? 1.0F : 0.1F, fade, time
                  );
               }
            }

            buffers.endBatch(MoonRenderTypes.SHADE);
            RenderSystem.setShaderFogStart(fogStart);
         }
      }
   }

   private static Vector3f rel(Vec3 p, Vec3 cam) {
      return new Vector3f((float)(p.x - cam.x), (float)(p.y - cam.y), (float)(p.z - cam.z));
   }

   private record Field(int type, Vec3 center, float radius, int follow, long expires) {
   }

   private static final class Wings {
      final Vec3 center;
      final float radius;
      final float yaw;
      final int owner;
      final long opened;
      long closing = -1L;

      Wings(Vec3 center, float radius, float yaw, int owner, long opened) {
         this.center = center;
         this.radius = radius;
         this.yaw = yaw;
         this.owner = owner;
         this.opened = opened;
      }

      float open(float now) {
         float open = Mth.clamp((now - (float)this.opened) / 26.0F, 0.0F, 1.0F);
         return this.closing < 0L ? open : Math.min(open, 1.0F - Mth.clamp((now - (float)this.closing) / 16.0F, 0.0F, 1.0F));
      }
   }
}
