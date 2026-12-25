package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.PlayerSkin.Model;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class MoonBodyLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
   private static final float[][] BONES = new float[][]{
      {0.09F, 1.3F, 0.13F}, {0.55F, 1.64F, 0.4F}, {1.42F, 2.06F, 0.62F}, {1.78F, 1.32F, 0.7F}, {1.3F, 0.74F, 0.58F}, {0.11F, 0.86F, 0.13F}
   };

   public MoonBodyLayer(RenderLayerParent<T, M> parent) {
      super(parent);
   }

   public void render(
      PoseStack ps, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount, float partial, float age, float yaw, float pitch
   ) {
      if (this.getParentModel() instanceof HumanoidModel<?> model && !entity.isInvisible()) {
         boolean wings = hasWings(entity);
         boolean right = clawOn(entity, HumanoidArm.RIGHT);
         boolean left = clawOn(entity, HumanoidArm.LEFT);
         if (wings || right || left) {
            float time = entity.tickCount + partial;
            boolean slim = entity instanceof AbstractClientPlayer p && p.getSkin().model() == Model.SLIM;

            for (int pass = 0; pass < 2; pass++) {
               boolean glow = pass == 1;
               VertexConsumer c = buffers.getBuffer(glow ? MoonRenderTypes.GLOW : MoonRenderTypes.SOLID);
               if (wings) {
                  ps.pushPose();
                  model.body.translateAndRotate(ps);
                  drawWings(c, ps, entity, time, glow);
                  ps.popPose();
               }

               if (right) {
                  drawClaws(c, ps, model.rightArm, 1, slim, time, glow);
               }

               if (left) {
                  drawClaws(c, ps, model.leftArm, -1, slim, time, glow);
               }
            }
         }
      }
   }

   static boolean hasWings(LivingEntity entity) {
      TransformationComponent t = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      return t.isTransformed() && t.getTransformationIndex() == TransformationComponent.TransformationType.MOON_WINGS.getIndex();
   }

   static boolean clawOn(LivingEntity entity, HumanoidArm arm) {
      return LOTMCraft.abilityHandler.getById("corrosive_claw_ability") instanceof ToggleAbility claw && claw.isActiveForEntity(entity)
         ? (arm == entity.getMainArm() ? entity.getMainHandItem() : entity.getOffhandItem()).isEmpty()
         : false;
   }

   static void drawClaws(VertexConsumer c, PoseStack ps, ModelPart arm, int side, boolean slim, float time, boolean glow) {
      ps.pushPose();
      arm.translateAndRotate(ps);
      Matrix4f m = ps.last().pose();
      float cx = (slim ? -0.5F : -1.0F) / 16.0F * side;
      float pulse = 0.55F + 0.2F * Mth.sin(time * 0.18F);

      for (int t = -1; t <= 1; t++) {
         float len = 0.46F - Math.abs(t) * 0.07F;
         Vector3f base = new Vector3f(cx + t * 0.068F, 0.56F, -0.095F);
         talon(c, m, base, t * 0.05F, len, 0.034F, pulse, glow);
      }

      talon(c, m, new Vector3f(cx + 0.11F * side, 0.5F, -0.06F), 0.06F * side, 0.24F, 0.026F, pulse, glow);
      ps.popPose();
   }

   private static void talon(VertexConsumer c, Matrix4f m, Vector3f base, float spread, float len, float width, float pulse, boolean glow) {
      int seg = 7;
      Vector3f prev = base;

      for (int i = 1; i <= seg; i++) {
         float s0 = (i - 1.0F) / seg;
         float s1 = (float)i / seg;
         Vector3f p = new Vector3f(base).add(spread * s1, len * (0.95F * s1 - 0.28F * s1 * s1), len * (0.04F * s1 + 0.5F * s1 * s1));
         float w0 = width * (1.0F - s0) + 0.002F;
         float w1 = width * (1.0F - s1) + 0.002F;
         if (!glow) {
            spike(c, m, prev, p, w0, w1, s0, s1);
         } else {
            Vector3f d0 = edgeOffset(prev, p, w0);
            Vector3f d1 = edgeOffset(prev, p, w1);
            Vector3f a = new Vector3f(prev).add(d0);
            Vector3f b = new Vector3f(p).add(d1);
            float hw0 = w0 * 0.55F;
            float hw1 = w1 * 0.55F;
            MoonDraw.quad(
               c,
               m,
               new Vector3f(a).add(-hw0, 0.0F, 0.0F),
               new Vector3f(b).add(-hw1, 0.0F, 0.0F),
               new Vector3f(b).add(hw1, 0.0F, 0.0F),
               new Vector3f(a).add(hw0, 0.0F, 0.0F),
               0.95F,
               0.08F,
               0.16F,
               pulse * 0.7F,
               pulse,
               pulse,
               pulse * 0.7F
            );
         }

         prev = p;
      }
   }

   private static Vector3f edgeOffset(Vector3f a, Vector3f b, float w) {
      Vector3f dir = new Vector3f(b).sub(a).normalize();
      return new Vector3f(0.0F, -dir.z, dir.y).normalize().mul(w * 0.95F);
   }

   private static void spike(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, float w0, float w1, float s0, float s1) {
      Vector3f dir = new Vector3f(b).sub(a).normalize();
      Vector3f across = new Vector3f(1.0F, 0.0F, 0.0F);
      Vector3f down = new Vector3f(across).cross(dir).normalize();
      Vector3f[] r0 = ring(a, across, down, w0);
      Vector3f[] r1 = ring(b, across, down, w1);
      float[] shade = new float[]{1.0F, 0.55F, 0.35F, 0.7F};

      for (int k = 0; k < 4; k++) {
         int n = (k + 1) % 4;
         float l = shade[k];
         float r0c = Mth.lerp(s0, 0.09F, 0.42F) * l;
         float g0 = Mth.lerp(s0, 0.025F, 0.03F) * l;
         float b0 = Mth.lerp(s0, 0.035F, 0.07F) * l;
         float r1c = Mth.lerp(s1, 0.09F, 0.42F) * l;
         float g1 = Mth.lerp(s1, 0.025F, 0.03F) * l;
         float b1 = Mth.lerp(s1, 0.035F, 0.07F) * l;
         MoonDraw.vertex(c, m, r0[k].x, r0[k].y, r0[k].z, r0c, g0, b0, 1.0F);
         MoonDraw.vertex(c, m, r1[k].x, r1[k].y, r1[k].z, r1c, g1, b1, 1.0F);
         MoonDraw.vertex(c, m, r1[n].x, r1[n].y, r1[n].z, r1c, g1, b1, 1.0F);
         MoonDraw.vertex(c, m, r0[n].x, r0[n].y, r0[n].z, r0c, g0, b0, 1.0F);
      }
   }

   private static Vector3f[] ring(Vector3f center, Vector3f across, Vector3f down, float w) {
      float t = w * 0.75F;
      return new Vector3f[]{
         new Vector3f(down).mul(-t).add(center),
         new Vector3f(across).mul(w).add(center),
         new Vector3f(down).mul(t).add(center),
         new Vector3f(across).mul(-w).add(center)
      };
   }

   private static void drawWings(VertexConsumer c, PoseStack ps, LivingEntity entity, float time, boolean glow) {
      boolean airborne = !entity.onGround();
      float flap = Mth.sin(time * (airborne ? 0.32F : 0.09F)) * (airborne ? 30.0F : 7.0F);

      for (int side = -1; side <= 1; side += 2) {
         ps.pushPose();
         Vector3f root = toModel(BONES[0], side);
         ps.translate(root.x, root.y, root.z);
         ps.mulPose(Axis.YP.rotationDegrees(-side * (28.0F + flap)));
         ps.translate(-root.x, -root.y, -root.z);
         Matrix4f m = ps.last().pose();
         Vector3f[] p = new Vector3f[BONES.length];

         for (int i = 0; i < BONES.length; i++) {
            p[i] = toModel(BONES[i], side);
         }

         if (!glow) {
            membrane(c, m, p);
         } else {
            float w = 0.03F;
            bone(c, m, p[0], p[1], w * 1.4F, 0.4F);
            bone(c, m, p[1], p[2], w, 0.34F);
            bone(c, m, p[1], p[3], w, 0.28F);
            bone(c, m, p[1], p[4], w, 0.24F);
         }

         ps.popPose();
      }
   }

   private static Vector3f toModel(float[] b, int side) {
      return new Vector3f(b[0] * side, 1.5F - b[1], b[2]);
   }

   private static void membrane(VertexConsumer c, Matrix4f m, Vector3f[] p) {
      tri(c, m, p[0], p[1], p[2], 0.11F, 0.07F, 0.06F);
      panel(c, m, p[1], p[2], p[3]);
      panel(c, m, p[1], p[3], p[4]);
      tri(c, m, p[0], p[1], p[4], 0.12F, 0.08F, 0.09F);
      panel(c, m, p[0], p[4], p[5]);
   }

   private static void panel(VertexConsumer c, Matrix4f m, Vector3f inner, Vector3f a, Vector3f b) {
      Vector3f scallop = new Vector3f(a).add(b).mul(0.5F).lerp(inner, 0.28F);
      tri(c, m, inner, a, scallop, 0.11F, 0.08F, 0.05F);
      tri(c, m, inner, scallop, b, 0.11F, 0.05F, 0.08F);
   }

   private static void tri(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f d, float la, float lb, float ld) {
      vertexDark(c, m, a, la);
      vertexDark(c, m, b, lb);
      vertexDark(c, m, d, ld);
      vertexDark(c, m, d, ld);
   }

   private static void vertexDark(VertexConsumer c, Matrix4f m, Vector3f p, float l) {
      MoonDraw.vertex(c, m, p.x, p.y, p.z, l * 0.9F, l * 0.22F, l * 0.32F, 1.0F);
   }

   private static void bone(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, float w, float alpha) {
      Vector3f dir = new Vector3f(b).sub(a);
      Vector3f s1 = new Vector3f(dir).cross(0.0F, 0.0F, 1.0F).normalize().mul(w);
      Vector3f s2 = new Vector3f(dir).cross(0.0F, 1.0F, 0.0F).normalize().mul(w);

      for (Vector3f s : new Vector3f[]{s1, s2}) {
         if (Float.isFinite(s.x)) {
            MoonDraw.vertex(c, m, a.x - s.x, a.y - s.y, a.z - s.z, 0.8F, 0.06F, 0.14F, alpha);
            MoonDraw.vertex(c, m, a.x + s.x, a.y + s.y, a.z + s.z, 0.8F, 0.06F, 0.14F, alpha);
            MoonDraw.vertex(c, m, b.x + s.x * 0.3F, b.y + s.y * 0.3F, b.z + s.z * 0.3F, 0.8F, 0.06F, 0.14F, alpha * 0.4F);
            MoonDraw.vertex(c, m, b.x - s.x * 0.3F, b.y - s.y * 0.3F, b.z - s.z * 0.3F, 0.8F, 0.06F, 0.14F, alpha * 0.4F);
         }
      }
   }
}
