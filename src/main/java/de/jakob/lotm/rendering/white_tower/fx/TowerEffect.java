package de.jakob.lotm.rendering.white_tower.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class TowerEffect extends ScholarEffect {
   private static final int SIDES = 8;
   private static final float RISE = 90.0F;
   private static final float FALL = 50.0F;
   private static final int LEAST_LIGHT = 7;
   private static final float LIGHT_STEP = 6.0F;
   private static final List<TowerMesh.Quad> MESH = TowerMesh.build();
   private static final RenderType[] TYPES = new RenderType[TowerMesh.Material.values().length];

   public TowerEffect(Location location, int duration, boolean infinite) {
      super(location, duration, infinite);
   }

   private float front(float t) {
      float full = 68.0F;
      float up = ScholarFx.smooth(0.0F, 90.0F, t) * full;
      return this.infinite ? up : Math.min(up, (1.0F - ScholarFx.smooth(this.maxDuration - 50.0F, this.maxDuration - 4.0F, t)) * full);
   }

   @Override
   protected void paint(PoseStack pose, Vec3 origin, float t) {
      float R = this.param(0, 48.0F);
      float scale = this.param(1, 58.0F) / 58.0F;
      float alpha = this.fade(t, 20.0F, 50.0F);
      float front = this.front(t);
      float stand = ScholarFx.smooth(80.0F, 110.0F, t);
      int seed = (int)(origin.x * 3.0 + origin.z * 7.0);
      masonry(pose, origin, scale, front, t, seed);
      ScholarFx.draw(pose, origin, (blend, add, m, cam) -> {
         ScholarFx.Frame g = ScholarFx.Frame.ground(0.0F, 0.07F, 0.0F);
         ScholarFx.diagram(blend, add, m, g, R, 8, t * 8.0E-4F, seed, ScholarFx.BLUE, 0.7F * alpha, ScholarFx.smooth(0.0F, 60.0F, t));
         ScholarFx.glow(add, m, 0.0F, 3.0F, 0.0F, cam, 9.0F, ScholarFx.BLUE, 0.12F * alpha);
      });
      pose.pushPose();
      pose.translate(origin.x, origin.y, origin.z);
      pose.scale(scale, scale, scale);
      pose.translate(-origin.x, -origin.y, -origin.z);
      lights(pose, origin, scale, front, alpha, stand, t, seed);
      pose.popPose();
      ScholarFx.draw(
         pose, origin, (blend, add, m, cam) -> ScholarFx.motes(add, m, cam, R * 0.85F, 0.3F, 14.0F, 70, t, seed, ScholarFx.CORE, 0.7F * alpha, 0.13F)
      );
   }

   private static void masonry(PoseStack pose, Vec3 origin, float scale, float front, float t, int seed) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      int[] light = new int[11];

      for (int i = 0; i < light.length; i++) {
         light[i] = LevelRenderer.getLightColor(level, BlockPos.containing(origin.x, origin.y + 1.0 + i * 6.0F * scale, origin.z));
      }

      BufferSource buffers = mc.renderBuffers().bufferSource();
      pose.pushPose();
      pose.translate(origin.x, origin.y, origin.z);
      pose.scale(scale, scale, scale);
      Pose last = pose.last();
      float[] p = new float[12];
      int next = 0;

      for (TowerMesh.Material material : TowerMesh.Material.values()) {
         RenderType type = TYPES[material.ordinal()];

         VertexConsumer consumer;
         for (consumer = buffers.getBuffer(type); next < MESH.size() && MESH.get(next).material() == material; next++) {
            TowerMesh.Quad quad = MESH.get(next);
            float in = Mth.clamp((front - Math.max(0.0F, quad.cy()) - quad.rnd() * 5.0F) / 5.0F, 0.0F, 1.0F);
            if (!(in <= 0.0F)) {
               int colour = -1;
               if (material == TowerMesh.Material.GLASS) {
                  float lit = 0.8F + 0.2F * StormFx.noise(t * 0.04F + quad.rnd() * 40.0F, quad.cy(), 0);
                  colour = StormFx.argb(lit, lit, lit, 1.0F);
               }

               draw(consumer, last, quad, in, colour, light(light, quad.cy(), material), p);
            }
         }

         if (material == TowerMesh.Material.WALL) {
            rubble(consumer, last, front, t, seed, light);
         }

         buffers.endBatch(type);
      }

      pose.popPose();
   }

   private static int light(int[] light, float y, TowerMesh.Material material) {
      int l = light[Mth.clamp((int)(y / 6.0F), 0, light.length - 1)];
      return LightTexture.pack(Math.max(LightTexture.block(l), Math.max(7, material.leastLight)), LightTexture.sky(l));
   }

   private static void draw(VertexConsumer consumer, Pose pose, TowerMesh.Quad quad, float in, int colour, int light, float[] p) {
      float[] d = quad.d();
      float away = (1.0F - in) * (1.0F - in);
      float size = in >= 1.0F ? 1.0F : 0.25F + 0.75F * in;
      float ox = quad.nx() * away * 3.5F;
      float oy = away * (1.5F + 3.0F * quad.rnd());
      float oz = quad.nz() * away * 3.5F;

      for (int i = 0; i < 4; i++) {
         p[i * 3] = quad.cx() + (d[i * 5] - quad.cx()) * size + ox;
         p[i * 3 + 1] = quad.cy() + (d[i * 5 + 1] - quad.cy()) * size + oy;
         p[i * 3 + 2] = quad.cz() + (d[i * 5 + 2] - quad.cz()) * size + oz;
      }

      for (int i = 0; i < 4; i++) {
         consumer.addVertex(pose, p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
            .setColor(colour)
            .setUv(d[i * 5 + 3], d[i * 5 + 4])
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, quad.nx(), quad.ny(), quad.nz());
      }
   }

   private static void rubble(VertexConsumer consumer, Pose pose, float front, float t, int seed, int[] light) {
      for (int i = 0; i < 18; i++) {
         float s = seed + i * 4.7F;
         float y = 14.0F + 40.0F * ScholarFx.hash(s) + Mth.sin(t * 0.02F + i) * 0.7F;
         float in = Mth.clamp((front - y) / 6.0F, 0.0F, 1.0F);
         if (!(in <= 0.0F)) {
            float a = ScholarFx.hash(s + 1.0F) * (float) (Math.PI * 2) + t * (0.002F + 0.003F * ScholarFx.hash(s + 2.0F));
            float r = TowerMesh.radius(y) + 1.6F + 3.4F * ScholarFx.hash(s + 3.0F);
            float half = (0.2F + 0.35F * ScholarFx.hash(s + 4.0F)) * in;
            float turn = t * 0.006F * (i % 2 == 0 ? 1 : -1) + i;
            Vector3f mid = new Vector3f(Mth.cos(a) * r, y, Mth.sin(a) * r);
            Vector3f[] axes = new Vector3f[]{new Vector3f(1.5F, 0.0F, 0.0F), new Vector3f(0.0F, 0.8F, 0.0F), new Vector3f(0.0F, 0.0F, 1.0F)};

            for (Vector3f axis : axes) {
               axis.rotateX(turn * 0.6F).rotateY(turn).mul(half);
            }

            int lit = light(light, y, TowerMesh.Material.WALL);

            for (int f = 0; f < 6; f++) {
               float sign = f < 3 ? 1.0F : -1.0F;
               Vector3f n = new Vector3f(axes[f % 3]).mul(sign);
               Vector3f u = new Vector3f(axes[(f + 1) % 3]).mul(sign);
               Vector3f v = axes[(f + 2) % 3];
               Vector3f normal = new Vector3f(n).normalize();

               for (int k = 0; k < 4; k++) {
                  float cu = k != 1 && k != 2 ? -1.0F : 1.0F;
                  float cv = k >= 2 ? 1.0F : -1.0F;
                  consumer.addVertex(pose, mid.x + n.x + u.x * cu + v.x * cv, mid.y + n.y + u.y * cu + v.y * cv, mid.z + n.z + u.z * cu + v.z * cv)
                     .setColor(-1)
                     .setUv(0.12F + 0.1F * cu, 0.12F + 0.1F * cv)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(lit)
                     .setNormal(pose, normal.x, normal.y, normal.z);
               }
            }
         }
      }
   }

   private static void lights(PoseStack pose, Vec3 origin, float scale, float front, float alpha, float stand, float t, int seed) {
      float H = 58.0F;
      ScholarFx.draw(
         pose,
         origin,
         (blend, add, m, view) -> {
            Vector3f cam = new Vector3f(view).div(scale);
            if (front > 0.5F && front < H) {
               float r = TowerMesh.radius(front) + 0.2F;

               for (int i = 0; i < 8; i++) {
                  Vector3f a = TowerMesh.corner(i, r, front);
                  Vector3f b = TowerMesh.corner(i + 1, r, front);
                  ScholarFx.line(add, m, a, b, cam, 0.3F, ScholarFx.argb(ScholarFx.CORE, alpha), ScholarFx.argb(ScholarFx.CORE, alpha));
                  ScholarFx.line(add, m, a, b, cam, 1.6F, ScholarFx.argb(ScholarFx.BLUE, 0.25F * alpha), ScholarFx.argb(ScholarFx.BLUE, 0.25F * alpha));
               }
            }

            for (int i = 0; i < 8; i++) {
               for (int k = 0; k < 24; k++) {
                  float y0 = 10.8F + k * 1.36F;
                  float y1 = y0 + 1.36F;
                  if (y1 > front - 5.0F) {
                     break;
                  }

                  if (!(y0 > 29.6F) || !(y0 < 31.8F)) {
                     float pulse = Mth.sin(y0 * 0.35F - t * 0.05F + i * 0.8F);
                     float a = alpha * (0.1F + 0.4F * Math.max(0.0F, pulse) * Math.max(0.0F, pulse));
                     Vector3f p = TowerMesh.corner(i, TowerMesh.radius(y0) + 0.5F, y0);
                     Vector3f q = TowerMesh.corner(i, TowerMesh.radius(y1) + 0.5F, y1);
                     ScholarFx.line(add, m, p, q, cam, 0.12F, ScholarFx.argb(ScholarFx.BLUE, a), ScholarFx.argb(ScholarFx.BLUE, a));
                  }
               }
            }

            for (float y : new float[]{15.4F, 25.4F, 37.6F}) {
               float lit = Mth.clamp((front - y - 8.0F) / 4.0F, 0.0F, 1.0F) * alpha;
               if (!(lit <= 0.0F)) {
                  for (int i = 0; i < 8; i++) {
                     float a = (float) (Math.PI * 2) * (i + 1) / 8.0F;
                     float r = TowerMesh.radius(y) + 0.2F;
                     ScholarFx.glow(add, m, Mth.cos(a) * r, y, Mth.sin(a) * r, cam, 3.0F, ScholarFx.GOLD, 0.16F * lit);
                  }
               }
            }

            float lamp = Mth.clamp((front - 50.3F - 4.0F) / 4.0F, 0.0F, 1.0F) * alpha;
            if (lamp > 0.0F) {
               float beat = 0.85F + 0.15F * Mth.sin(t * 0.06F);
               ScholarFx.glow(add, m, 0.0F, 48.1F, 0.0F, cam, 1.3F, ScholarFx.CORE, lamp);
               ScholarFx.glow(add, m, 0.0F, 48.1F, 0.0F, cam, 4.5F * beat, ScholarFx.BLUE, 0.6F * lamp);
               ScholarFx.glow(add, m, 0.0F, 48.1F, 0.0F, cam, 11.0F * beat, ScholarFx.BLUE, 0.22F * lamp);
               ScholarFx.glow(add, m, 0.0F, H + 1.4F, 0.0F, cam, 1.2F, ScholarFx.GOLD, 0.8F * lamp);
            }

            float[] heights = new float[]{14.6F, 27.4F, 40.0F};

            for (int k = 0; k < 3; k++) {
               float yx = heights[k];
               float appear = Mth.clamp((front - yx - 4.0F) / 6.0F, 0.0F, 1.0F);
               if (!(appear <= 0.0F)) {
                  float r = TowerMesh.radius(yx) + 2.4F;
                  float spin = t * 0.006F * (k % 2 == 0 ? 1 : -1);
                  ScholarFx.Frame ring = ScholarFx.Frame.ground(0.0F, yx, 0.0F);
                  ScholarFx.ring(add, m, ring, r - 0.35F, 0.06F, ScholarFx.argb(ScholarFx.BLUE, 0.6F * alpha * appear), 0.0F, (float) (Math.PI * 2), 64);
                  ScholarFx.ring(add, m, ring, r + 0.45F, 0.04F, ScholarFx.argb(ScholarFx.BLUE, 0.4F * alpha * appear), 0.0F, (float) (Math.PI * 2), 64);
                  ScholarFx.runeBand(add, m, r, yx, 32, 0.4F, spin, seed + k * 90, 0.07F, ScholarFx.argb(ScholarFx.CORE, 0.9F * alpha * appear), appear);
               }
            }

            for (int i = 0; i < 22; i++) {
               float s = seed + i * 6.1F;
               float yx = 4.0F + ScholarFx.hash(s) * (H * 0.8F);
               if (!(yx > front - 4.0F)) {
                  float a = ScholarFx.hash(s + 1.0F) * (float) (Math.PI * 2) + t * (0.004F + 0.004F * ScholarFx.hash(s + 2.0F));
                  float r = TowerMesh.radius(yx) + 3.5F + ScholarFx.hash(s + 3.0F) * 4.5F;
                  ScholarFx.Frame page = ScholarFx.Frame.upright(
                     Mth.cos(a) * r, yx + Mth.sin(t * 0.03F + i) * 0.6F, Mth.sin(a) * r, -a + Mth.sin(t * 0.04F + i) * 0.8F
                  );
                  page.spin(Mth.sin(t * 0.05F + i * 2.0F) * 0.4F);
                  ScholarFx.panel(
                     blend,
                     m,
                     page,
                     -0.42F,
                     -0.54F,
                     0.42F,
                     0.54F,
                     ScholarFx.argb(ScholarFx.PARCH, 0.75F * alpha),
                     ScholarFx.argb(ScholarFx.PARCH, 0.6F * alpha)
                  );

                  for (int l = 0; l < 4; l++) {
                     ScholarFx.stroke(
                        blend, m, page, -0.3F, 0.36F - l * 0.2F, 0.24F - l % 2 * 0.12F, 0.36F - l * 0.2F, 0.045F, ScholarFx.argb(ScholarFx.DEEP, 0.9F * alpha)
                     );
                  }

                  ScholarFx.glow(add, m, page.o.x, page.o.y, page.o.z, cam, 1.0F, ScholarFx.PARCH, 0.12F * alpha);
               }
            }

            if (stand > 0.0F) {
               float ey = H + 6.5F;
               ScholarFx.Frame f = ScholarFx.Frame.billboard(0.0F, ey, 0.0F, cam);
               ScholarFx.glow(add, m, 0.0F, ey, 0.0F, cam, 9.0F, ScholarFx.BLUE, 0.3F * alpha * stand);
               ScholarFx.ring(add, m, f, 5.2F, 0.09F, ScholarFx.argb(ScholarFx.CORE, 0.7F * alpha * stand), t * 0.003F, (float) (Math.PI * 2) * stand, 72);
               ScholarFx.runeCircle(add, m, f, 4.6F, 24, 0.24F, -t * 0.004F, seed + 5, 0.05F, ScholarFx.argb(ScholarFx.BLUE, alpha * stand), stand);

               for (int ix = 0; ix < 24; ix++) {
                  float a = (float) (Math.PI * 2) * ix / 24.0F + t * 0.002F;
                  float len = (3.0F + 2.5F * ScholarFx.hash(seed + ix)) * stand;
                  Vector3f a0 = f.p(Mth.cos(a) * 5.5F, Mth.sin(a) * 5.5F, new Vector3f());
                  Vector3f a1 = f.p(Mth.cos(a) * (5.5F + len), Mth.sin(a) * (5.5F + len), new Vector3f());
                  ScholarFx.line(
                     add, m, a0, a1, cam, ix % 2 == 0 ? 0.26F : 0.13F, ScholarFx.argb(ScholarFx.CORE, 0.5F * alpha), ScholarFx.argb(ScholarFx.BLUE, 0.0F)
                  );
               }

               ScholarFx.eye(blend, add, m, f, 4.8F, 2.3F, ScholarFx.smooth(95.0F, 120.0F, t), Mth.sin(t * 0.01F) * 0.6F, ScholarFx.BLUE, alpha * stand);
            }

            ScholarFx.motes(add, m, cam, 4.5F, 0.5F, 9.0F, 20, t * 1.5F, seed + 3, ScholarFx.GOLD, 0.8F * alpha, 0.14F);
            ScholarFx.motes(add, m, cam, 10.0F, 10.0F, H, 46, t, seed + 9, ScholarFx.BLUE, 0.7F * alpha, 0.17F);
         }
      );
   }

   static {
      for (TowerMesh.Material material : TowerMesh.Material.values()) {
         TYPES[material.ordinal()] = RenderType.entityCutout(
            ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/entity/omniscience_tower/" + material.texture + ".png")
         );
      }
   }
}
