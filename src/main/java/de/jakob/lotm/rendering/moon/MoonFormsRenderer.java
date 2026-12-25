package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class MoonFormsRenderer {
   private static final float[][] BONES = new float[][]{
      {0.12F, 1.38F, 0.16F}, {0.62F, 1.62F, 0.3F}, {1.62F, 1.98F, 0.46F}, {1.86F, 1.22F, 0.52F}, {1.34F, 0.62F, 0.44F}, {0.18F, 0.8F, 0.2F}
   };

   private MoonFormsRenderer() {
   }

   public static void render(int index, PoseStack ps, MultiBufferSource buffers, int light, LivingEntity entity, float partial) {
      switch (index) {
         case 12:
            if (!humanoid(entity)) {
               wings(ps, buffers, entity, partial);
            }
            break;
         case 13:
            moonlight(ps, buffers, entity, partial);
            break;
         case 14:
            bats(ps, buffers, entity, partial);
      }
   }

   private static boolean humanoid(LivingEntity entity) {
      return Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity) instanceof LivingEntityRenderer<?, ?> r
         && r.getModel() instanceof HumanoidModel;
   }

   private static void wings(PoseStack ps, MultiBufferSource buffers, LivingEntity entity, float partial) {
      float time = entity.tickCount + partial;
      boolean airborne = !entity.onGround();
      float speed = airborne ? 0.32F : 0.09F;
      float flap = Mth.sin(time * speed) * (airborne ? 32.0F : 9.0F);
      float yaw = Mth.lerp(partial, entity.yBodyRotO, entity.yBodyRot);
      float scale = entity.getBbHeight() / 1.8F;
      ps.pushPose();
      ps.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
      ps.scale(scale, scale, scale);
      VertexConsumer shade = buffers.getBuffer(MoonRenderTypes.SOLID);

      for (int side = -1; side <= 1; side += 2) {
         wing(ps, shade, side, flap, false);
      }

      VertexConsumer glow = buffers.getBuffer(MoonRenderTypes.GLOW);

      for (int side = -1; side <= 1; side += 2) {
         wing(ps, glow, side, flap, true);
      }

      ps.popPose();
   }

   private static void wing(PoseStack ps, VertexConsumer c, int side, float flap, boolean rim) {
      ps.pushPose();
      float[] s = BONES[0];
      ps.translate(s[0] * side, s[1], s[2]);
      ps.mulPose(Axis.YP.rotationDegrees(side * (-28.0F - flap)));
      ps.mulPose(Axis.ZP.rotationDegrees(side * 6));
      ps.translate(-s[0] * side, -s[1], -s[2]);
      Matrix4f m = ps.last().pose();
      Vector3f[] p = new Vector3f[BONES.length];

      for (int i = 0; i < BONES.length; i++) {
         p[i] = new Vector3f(BONES[i][0] * side, BONES[i][1], BONES[i][2]);
      }

      if (!rim) {
         float r = 0.05F;
         float g = 0.015F;
         float b = 0.03F;
         tri(c, m, p[0], p[1], p[2], r, g, b, 0.93F, 0.9F, 0.82F);
         panel(c, m, p[1], p[2], p[3], r, g, b);
         panel(c, m, p[1], p[3], p[4], r, g, b);
         panel(c, m, p[0], p[4], p[5], r, g, b);
         tri(c, m, p[0], p[1], p[4], r, g, b, 0.93F, 0.9F, 0.85F);
      } else {
         float w = 0.035F;
         float r = 0.75F;
         float g = 0.06F;
         float b = 0.14F;
         bone(c, m, p[0], p[1], w * 1.4F, r, g, b, 0.45F);
         bone(c, m, p[1], p[2], w, r, g, b, 0.4F);
         bone(c, m, p[1], p[3], w, r, g, b, 0.32F);
         bone(c, m, p[1], p[4], w, r, g, b, 0.28F);
      }

      ps.popPose();
   }

   private static void panel(VertexConsumer c, Matrix4f m, Vector3f elbow, Vector3f a, Vector3f b, float r, float g, float bl) {
      Vector3f mid = new Vector3f(a).add(b).mul(0.5F);
      Vector3f scallop = new Vector3f(mid).lerp(elbow, 0.28F);
      tri(c, m, elbow, a, scallop, r, g, bl, 0.9F, 0.85F, 0.7F);
      tri(c, m, elbow, scallop, b, r, g, bl, 0.9F, 0.7F, 0.85F);
   }

   private static void tri(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f d, float r, float g, float bl, float aa, float ab, float ad) {
      MoonDraw.vertex(c, m, a.x, a.y, a.z, r, g, bl, aa);
      MoonDraw.vertex(c, m, b.x, b.y, b.z, r, g, bl, ab);
      MoonDraw.vertex(c, m, d.x, d.y, d.z, r, g, bl, ad);
      MoonDraw.vertex(c, m, d.x, d.y, d.z, r, g, bl, ad);
   }

   private static void bone(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, float w, float r, float g, float bl, float alpha) {
      Vector3f dir = new Vector3f(b).sub(a);
      Vector3f s1 = new Vector3f(dir).cross(0.0F, 0.0F, 1.0F).normalize().mul(w);
      Vector3f s2 = new Vector3f(dir).cross(0.0F, 1.0F, 0.0F).normalize().mul(w);

      for (Vector3f s : new Vector3f[]{s1, s2}) {
         if (Float.isFinite(s.x)) {
            MoonDraw.vertex(c, m, a.x - s.x, a.y - s.y, a.z - s.z, r, g, bl, alpha);
            MoonDraw.vertex(c, m, a.x + s.x, a.y + s.y, a.z + s.z, r, g, bl, alpha);
            MoonDraw.vertex(c, m, b.x + s.x * 0.3F, b.y + s.y * 0.3F, b.z + s.z * 0.3F, r, g, bl, alpha * 0.4F);
            MoonDraw.vertex(c, m, b.x - s.x * 0.3F, b.y - s.y * 0.3F, b.z - s.z * 0.3F, r, g, bl, alpha * 0.4F);
         }
      }
   }

   private static void moonlight(PoseStack ps, MultiBufferSource buffers, LivingEntity entity, float partial) {
      Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      Vector3f left = new Vector3f(camera.getLeftVector());
      Vector3f up = new Vector3f(camera.getUpVector());
      float time = entity.tickCount + partial;
      float h = entity.getBbHeight();
      Matrix4f m = ps.last().pose();
      VertexConsumer glow = buffers.getBuffer(MoonRenderTypes.GLOW);
      float pulse = 0.8F + 0.2F * Mth.sin(time * 0.15F);

      for (int i = 0; i < 5; i++) {
         float y = h * (0.15F + 0.175F * i);
         float wob = 0.06F * Mth.sin(time * 0.2F + i * 1.7F);
         Vector3f at = new Vector3f(wob, y, -wob);
         MoonDraw.glowDisc(glow, m, at, left, up, 0.3F, 2.4F, 0.6F, 0.03F, 0.08F, 0.12F * pulse);
         MoonDraw.glowDisc(glow, m, at, left, up, 0.12F, 2.6F, 0.95F, 0.14F, 0.2F, 0.26F * pulse);
      }

      for (int i = 0; i < 9; i++) {
         float seed = i * 2.399F;
         float cycle = (time * 0.02F + seed) % 1.0F;
         float a = seed * 3.0F + time * 0.03F;
         Vector3f p = new Vector3f(Mth.cos(a) * 0.45F, cycle * h * 1.2F, Mth.sin(a) * 0.45F);
         float fade = Mth.sin(cycle * (float) Math.PI);
         MoonDraw.glowDisc(glow, m, p, left, up, 0.03F, 3.0F, 1.0F, 0.32F, 0.38F, 0.85F * fade);
      }
   }

   private static void bats(PoseStack ps, MultiBufferSource buffers, LivingEntity entity, float partial) {
      float time = entity.tickCount + partial;
      float h = entity.getBbHeight();
      Matrix4f m = ps.last().pose();
      int count = 30;

      for (int pass = 0; pass < 2; pass++) {
         VertexConsumer c = buffers.getBuffer(pass == 0 ? MoonRenderTypes.SHADE : MoonRenderTypes.GLOW);

         for (int i = 0; i < count; i++) {
            float seed = i * 1.6180339F;
            float speed = 0.09F + seed % 0.07F;
            float angle = time * speed * (i % 3 == 0 ? -1 : 1) + seed * 4.0F;
            float radius = 0.45F + seed * 7.3F % 0.65F;
            float y = h * (0.1F + seed * 3.1F % 0.9F) + 0.25F * Mth.sin(time * 0.13F + seed * 5.0F);
            Vector3f pos = new Vector3f(Mth.cos(angle) * radius, y, Mth.sin(angle) * radius);
            Vector3f fwd = new Vector3f(-Mth.sin(angle), 0.15F * Mth.cos(time * 0.2F + seed), Mth.cos(angle));
            if (i % 3 == 0) {
               fwd.negate();
            }

            fwd.normalize();
            float size = 0.13F + seed * 11.0F % 0.06F;
            if (pass == 0) {
               Vector3f side = new Vector3f(fwd).cross(0.0F, 1.0F, 0.0F).normalize();
               float beat = Mth.sin(time * 1.4F + seed * 9.0F);
               bat(c, m, pos, fwd, side, size, beat);
            } else {
               Vector3f eye = new Vector3f(fwd).mul(size * 0.55F).add(pos).add(0.0F, size * 0.12F, 0.0F);
               MoonDraw.vertex(c, m, eye.x - 0.012F, eye.y, eye.z, 1.0F, 0.12F, 0.15F, 0.9F);
               MoonDraw.vertex(c, m, eye.x, eye.y + 0.012F, eye.z, 1.0F, 0.12F, 0.15F, 0.9F);
               MoonDraw.vertex(c, m, eye.x + 0.012F, eye.y, eye.z, 1.0F, 0.12F, 0.15F, 0.9F);
               MoonDraw.vertex(c, m, eye.x, eye.y - 0.012F, eye.z, 1.0F, 0.12F, 0.15F, 0.9F);
            }
         }
      }
   }

   private static void bat(VertexConsumer c, Matrix4f m, Vector3f pos, Vector3f fwd, Vector3f side, float size, float beat) {
      float r = 0.04F;
      float g = 0.01F;
      float b = 0.03F;
      float a = 0.92F;
      Vector3f nose = new Vector3f(fwd).mul(size * 0.6F).add(pos);
      Vector3f tail = new Vector3f(fwd).mul(-size * 0.5F).add(pos);

      for (int s = -1; s <= 1; s += 2) {
         Vector3f tip = new Vector3f(side).mul(size * 1.6F * s).add(pos).add(0.0F, beat * size * 0.9F, 0.0F);
         Vector3f back = new Vector3f(side).mul(size * 0.8F * s).add(tail).add(0.0F, beat * size * 0.4F, 0.0F);
         MoonDraw.vertex(c, m, nose.x, nose.y, nose.z, r, g, b, a);
         MoonDraw.vertex(c, m, tip.x, tip.y, tip.z, r, g, b, a);
         MoonDraw.vertex(c, m, back.x, back.y, back.z, r, g, b, a);
         MoonDraw.vertex(c, m, tail.x, tail.y, tail.z, r, g, b, a);
      }
   }
}
