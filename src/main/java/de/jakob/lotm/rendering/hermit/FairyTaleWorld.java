package de.jakob.lotm.rendering.hermit;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class FairyTaleWorld extends RenderType {
   public static final RenderType PAPER = create(
      "lotmcraft_fairy_paper",
      DefaultVertexFormat.POSITION_TEX_COLOR,
      Mode.QUADS,
      32768,
      false,
      false,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
         .setTextureState(new TextureStateShard(ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/entity/hermit/fairy_tales.png"), false, false))
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_DEPTH_WRITE)
         .setCullState(NO_CULL)
         .setOutputState(ITEM_ENTITY_TARGET)
         .createCompositeState(false)
   );
   public static final RenderType SKY = create(
      "lotmcraft_dome_sky",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      32768,
      false,
      false,
      CompositeState.builder()
         .setShaderState(POSITION_COLOR_SHADER)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_DEPTH_WRITE)
         .setCullState(CULL)
         .setOutputState(ITEM_ENTITY_TARGET)
         .createCompositeState(false)
   );
   private static final FairyTaleWorld.Scenery[] SCENERY = new FairyTaleWorld.Scenery[]{
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.CASTLE, 90.0F, 0.9F, 34.0F, 3.0F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.WINDMILL, 128.0F, 0.86F, 15.0F, 2.0F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.COTTAGE, 152.0F, 0.8F, 12.0F, 1.5F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.BEANSTALK, 182.0F, 0.88F, 38.0F, 2.0F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.MUSHROOMS, 199.0F, 0.76F, 7.0F, 0.8F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.WOLF, 226.0F, 0.84F, 14.0F, 1.5F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.RAPUNZEL, 254.0F, 0.88F, 30.0F, 2.0F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.MUSHROOMS, 276.0F, 0.78F, 9.0F, 1.0F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.COTTAGE, 42.0F, 0.82F, 10.0F, 1.5F),
      new FairyTaleWorld.Scenery(FairyTaleWorld.Sprite.MUSHROOMS, 62.0F, 0.74F, 6.0F, 0.8F)
   };
   private static final float SEA_FROM = 290.0F;
   private static final float SEA_TO = 390.0F;
   private static final float[] LINEN = new float[]{0.98F, 0.94F, 0.86F};
   private static final float[][] SKY_COLOURS = new float[][]{
      {0.98F, 0.7F, 0.56F}, {0.8F, 0.44F, 0.6F}, {0.4F, 0.26F, 0.56F}, {0.15F, 0.12F, 0.36F}, {0.06F, 0.05F, 0.2F}
   };
   private static final float[] SKY_HEIGHTS = new float[]{-0.1F, 0.16F, 0.38F, 0.72F, 1.0F};
   private static final float[] SKY_ALPHA = new float[]{0.55F, 0.66F, 0.76F, 0.84F, 0.88F};
   private static final float[][] HUNG = new float[][]{
      {FairyTaleWorld.Sprite.MOON.ordinal(), 235.0F, 0.62F, 0.6F, 13.0F},
      {FairyTaleWorld.Sprite.CLOUD.ordinal(), 268.0F, 0.66F, 0.46F, 8.0F},
      {FairyTaleWorld.Sprite.CLOUD2.ordinal(), 205.0F, 0.6F, 0.42F, 6.0F},
      {FairyTaleWorld.Sprite.CLOUD2.ordinal(), 60.0F, 0.68F, 0.56F, 7.0F},
      {FairyTaleWorld.Sprite.CLOUD.ordinal(), 118.0F, 0.7F, 0.54F, 9.0F},
      {FairyTaleWorld.Sprite.CLOUD.ordinal(), 335.0F, 0.66F, 0.5F, 9.0F},
      {FairyTaleWorld.Sprite.CLOUD2.ordinal(), 20.0F, 0.55F, 0.62F, 5.0F},
      {FairyTaleWorld.Sprite.BALLOON.ordinal(), 150.0F, 0.58F, 0.5F, 12.0F},
      {FairyTaleWorld.Sprite.BALLOON.ordinal(), 8.0F, 0.7F, 0.38F, 9.0F}
   };
   private static final int STARS = 26;
   private static final int LANTERNS = 14;
   private static final float[][] BIRD_COLOURS = new float[][]{{0.98F, 0.96F, 0.93F}, {0.95F, 0.7F, 0.72F}, {0.62F, 0.8F, 0.86F}, {0.98F, 0.85F, 0.56F}};

   private FairyTaleWorld(String name, VertexFormat format, Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
      super(name, format, mode, size, crumbling, sort, setup, clear);
   }

   private static float popped(float age, float life, float order) {
      float t = Mth.clamp(Math.min((age - 8.0F - order * 34.0F) / 22.0F, (life - age - 4.0F - (1.0F - order) * 14.0F) / 16.0F), 0.0F, 1.0F);
      float s = 1.4F;
      float k = t - 1.0F;
      return t <= 0.0F ? 0.0F : 1.0F + (s + 1.0F) * k * k * k + s * k * k;
   }

   public static void draw(MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life, float radius) {
      float fade = HermitDraw.fadeInOut(age, life, 30.0F, 30.0F);
      float open = HermitDraw.easeOut(age / 40.0F);
      sky(buffers.getBuffer(SKY), m, radius * open, fade);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      threads(blend, m, cam, age, life, radius);
      VertexConsumer paper = buffers.getBuffer(PAPER);
      strip(paper, m, FairyTaleWorld.Sprite.HILLS, radius * 0.985F, -4.0F, 17.0F, 6, 0.0F, 360.0F, popped(age, life, 0.0F), 1.0F);
      strip(paper, m, FairyTaleWorld.Sprite.FOREST, radius * 0.945F, -3.0F, 12.5F, 7, 30.0F, 290.0F, popped(age, life, 0.3F), 1.0F);
      sea(paper, m, age, life, radius);

      for (int i = 0; i < SCENERY.length; i++) {
         FairyTaleWorld.Scenery s = SCENERY[i];
         float pop = popped(age, life, 0.35F + 0.65F * i / SCENERY.length);
         standing(paper, m, s.sprite, s.angle, radius * s.distance, -s.sunk * pop, s.height, pop, Mth.sin(age * 0.03F + i * 2) * 0.012F);
      }

      hanging(paper, m, age, life, radius);
      dragon(paper, m, age, life, radius);
      books(paper, m, age, life, radius);
      blend = buffers.getBuffer(StarFx.BLEND);
      birds(blend, m, age, radius, fade);
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      lights(add, m, cam, age, life, radius, fade);
   }

   private static void sky(VertexConsumer c, Matrix4f m, float r, float fade) {
      int seg = 64;

      for (int band = 0; band < SKY_COLOURS.length - 1; band++) {
         int steps = 3;

         for (int k = 0; k < steps; k++) {
            float t0 = (float)k / steps;
            float t1 = (k + 1.0F) / steps;
            float y0 = Mth.lerp(t0, SKY_HEIGHTS[band], SKY_HEIGHTS[band + 1]);
            float y1 = Mth.lerp(t1, SKY_HEIGHTS[band], SKY_HEIGHTS[band + 1]);
            int c0 = sky(band, t0, fade);
            int c1 = sky(band, t1, fade);
            float r0 = Mth.sqrt(Math.max(0.0F, 1.0F - y0 * y0)) * r;
            float r1 = Mth.sqrt(Math.max(0.0F, 1.0F - y1 * y1)) * r;

            for (int s = 0; s < seg; s++) {
               float a0 = (float) (Math.PI * 2) * s / seg;
               float a1 = (float) (Math.PI * 2) * (s + 1) / seg;
               StormFx.quad(
                  c,
                  m,
                  Mth.cos(a0) * r0,
                  y0 * r,
                  Mth.sin(a0) * r0,
                  c0,
                  Mth.cos(a1) * r0,
                  y0 * r,
                  Mth.sin(a1) * r0,
                  c0,
                  Mth.cos(a1) * r1,
                  y1 * r,
                  Mth.sin(a1) * r1,
                  c1,
                  Mth.cos(a0) * r1,
                  y1 * r,
                  Mth.sin(a0) * r1,
                  c1
               );
            }
         }
      }
   }

   private static int sky(int band, float t, float fade) {
      float[] a = SKY_COLOURS[band];
      float[] b = SKY_COLOURS[band + 1];
      return StormFx.argb(Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2]), Mth.lerp(t, SKY_ALPHA[band], SKY_ALPHA[band + 1]) * fade);
   }

   private static void vertex(VertexConsumer c, Matrix4f m, Vector3f p, float u, float v, float shade) {
      c.addVertex(m, p.x, p.y, p.z).setUv(u, v).setColor(shade, shade, shade, 1.0F);
   }

   private static void sprite(VertexConsumer c, Matrix4f m, FairyTaleWorld.Sprite s, Vector3f foot, Vector3f head, Vector3f side, float shade) {
      vertex(c, m, new Vector3f(foot).sub(side), s.u0, s.v1, shade);
      vertex(c, m, new Vector3f(foot).add(side), s.u1, s.v1, shade);
      vertex(c, m, new Vector3f(head).add(side), s.u1, s.v0, shade);
      vertex(c, m, new Vector3f(head).sub(side), s.u0, s.v0, shade);
   }

   private static void standing(
      VertexConsumer c, Matrix4f m, FairyTaleWorld.Sprite s, float degrees, float distance, float y, float height, float pop, float sway
   ) {
      if (!(pop <= 0.01F)) {
         float a = degrees * (float) (Math.PI / 180.0);
         float ca = Mth.cos(a);
         float sa = Mth.sin(a);
         float up = pop * (float) (Math.PI / 2);
         Vector3f foot = new Vector3f(ca * distance, y + 0.1F, sa * distance);
         Vector3f head = new Vector3f(-ca * Mth.cos(up), Mth.sin(up), -sa * Mth.cos(up)).add(-sa * sway, 0.0F, ca * sway).mul(height).add(foot);
         sprite(c, m, s, foot, head, new Vector3f(-sa, 0.0F, ca).mul(height * s.aspect / 2.0F), 0.72F + 0.28F * Math.min(1.0F, pop));
      }
   }

   private static void strip(
      VertexConsumer c, Matrix4f m, FairyTaleWorld.Sprite s, float r, float y, float height, int repeats, float from, float to, float pop, float shade
   ) {
      if (!(pop <= 0.01F)) {
         int seg = (int)((to - from) / 5.0F);
         float up = pop * (float) (Math.PI / 2);
         float in = Mth.cos(up) * height;
         float high = Mth.sin(up) * height;

         for (int i = 0; i < seg; i++) {
            float d0 = Mth.lerp((float)i / seg, from, to);
            float d1 = Mth.lerp((i + 1.0F) / seg, from, to);
            float a0 = d0 * (float) (Math.PI / 180.0);
            float a1 = d1 * (float) (Math.PI / 180.0);
            float t0 = d0 / 360.0F * repeats;
            float t1 = d1 / 360.0F * repeats;
            float whole = Mth.floor(t0 + 1.0E-4F);
            t0 = Mth.clamp(t0 - whole, 0.0F, 1.0F);
            t1 = Mth.clamp(t1 - whole, 0.0F, 1.0F);
            float u0 = Mth.lerp(t0, s.u0, s.u1);
            float u1 = Mth.lerp(t1, s.u0, s.u1);
            float base = y * Math.min(1.0F, pop) + 0.1F;
            vertex(c, m, new Vector3f(Mth.cos(a0) * r, base, Mth.sin(a0) * r), u0, s.v1, shade);
            vertex(c, m, new Vector3f(Mth.cos(a1) * r, base, Mth.sin(a1) * r), u1, s.v1, shade);
            vertex(c, m, new Vector3f(Mth.cos(a1) * (r - in), base + high, Mth.sin(a1) * (r - in)), u1, s.v0, shade);
            vertex(c, m, new Vector3f(Mth.cos(a0) * (r - in), base + high, Mth.sin(a0) * (r - in)), u0, s.v0, shade);
         }
      }
   }

   private static void sea(VertexConsumer c, Matrix4f m, float age, float life, float radius) {
      for (int row = 0; row < 3; row++) {
         float pop = popped(age, life, 0.35F + row * 0.1F);
         float shift = Mth.sin(age * 0.03F + row * 2) * 1.6F;
         strip(
            c,
            m,
            FairyTaleWorld.Sprite.WAVES,
            radius * (0.93F - row * 0.05F),
            -1.6F + 0.3F * Mth.sin(age * 0.05F + row * 1.7F),
            4.6F - row * 0.6F,
            9,
            284.0F + shift,
            396.0F + shift,
            pop,
            1.0F - 0.05F * row
         );
      }

      float pop = popped(age, life, 0.6F);
      float ship = 318.0F + 10.0F * Mth.sin(age * 0.004F);
      float rock = Mth.sin(age * 0.045F) * 0.07F;
      standing(c, m, FairyTaleWorld.Sprite.SHIP, ship, radius * 0.905F, -0.6F + 0.35F * Mth.sin(age * 0.05F), 15.0F, pop, rock);
      standing(
         c,
         m,
         FairyTaleWorld.Sprite.SWAN,
         352.0F - 7.0F * Mth.sin(age * 0.006F),
         radius * 0.855F,
         -0.5F + 0.2F * Mth.sin(age * 0.06F + 1.0F),
         5.0F,
         pop,
         rock * 0.4F
      );
   }

   private static Vector3f hung(float degrees, float distance, float height, float radius, float down, float swing) {
      float a = degrees * (float) (Math.PI / 180.0) + swing;
      return new Vector3f(Mth.cos(a) * distance * radius, Mth.lerp(down, radius * 1.05F, height * radius), Mth.sin(a) * distance * radius);
   }

   private static Vector3f hungAt(int i, float age, float life, float radius) {
      float[] h = HUNG[i];
      float down = popped(age, life, 0.2F + 0.07F * i);
      boolean drifts = h[0] != FairyTaleWorld.Sprite.MOON.ordinal();
      Vector3f p = hung(h[1] + (drifts ? age * 0.012F * (i % 2 == 0 ? 1 : -1) : 0.0F), h[2], h[3], radius, down, 0.012F * Mth.sin(age * 0.02F + i));
      return p.add(0.0F, 0.5F * Mth.sin(age * 0.025F + i * 1.9F), 0.0F);
   }

   private static Vector3f star(int i, float age, float life, float radius) {
      float down = popped(age, life, 0.25F + 0.7F * StormFx.hash(i * 3.3F));
      return hung(i * 137.5F, 0.25F + 0.55F * StormFx.hash(i * 1.7F), 0.42F + 0.32F * StormFx.hash(i * 2.9F), radius, down, 0.01F * Mth.sin(age * 0.03F + i));
   }

   private static Vector3f lantern(int i, float age, float life, float radius) {
      float down = popped(age, life, 0.4F + 0.5F * StormFx.hash(i * 4.1F));
      return hung(
         i * 360.0F / 14.0F + 9.0F,
         0.44F + 0.2F * StormFx.hash(i * 5.3F),
         0.17F + 0.13F * StormFx.hash(i * 2.1F),
         radius,
         down,
         0.015F * Mth.sin(age * 0.035F + i)
      );
   }

   private static void threads(VertexConsumer c, Matrix4f m, Vector3f cam, float age, float life, float radius) {
      for (int i = 0; i < HUNG.length; i++) {
         if (HUNG[i][0] != FairyTaleWorld.Sprite.BALLOON.ordinal()) {
            thread(c, m, cam, hungAt(i, age, life, radius), HUNG[i][4] * 0.42F, radius);
         }
      }

      for (int ix = 0; ix < 26; ix++) {
         thread(c, m, cam, star(ix, age, life, radius), 0.8F, radius);
      }

      for (int ix = 0; ix < 14; ix++) {
         thread(c, m, cam, lantern(ix, age, life, radius), 1.0F, radius);
      }
   }

   private static void thread(VertexConsumer c, Matrix4f m, Vector3f cam, Vector3f p, float above, float radius) {
      float top = Mth.sqrt(Math.max(0.0F, radius * radius - p.x * p.x - p.z * p.z)) * 0.99F;
      if (!(p.y + above >= top)) {
         StarFx.line(
            c, m, new Vector3f(p).add(0.0F, above, 0.0F), new Vector3f(p.x, top, p.z), cam, 0.07F, HermitDraw.argb(LINEN, 0.75F), HermitDraw.argb(LINEN, 0.25F)
         );
      }
   }

   private static void hanging(VertexConsumer c, Matrix4f m, float age, float life, float radius) {
      for (int i = 0; i < HUNG.length; i++) {
         FairyTaleWorld.Sprite s = FairyTaleWorld.Sprite.values()[(int)HUNG[i][0]];
         floating(c, m, s, hungAt(i, age, life, radius), HUNG[i][4], 0.05F * Mth.sin(age * 0.022F + i * 1.3F), 0.16F * Mth.sin(age * 0.013F + i));
      }

      for (int i = 0; i < 26; i++) {
         floating(
            c,
            m,
            FairyTaleWorld.Sprite.STAR,
            star(i, age, life, radius),
            1.5F + 1.3F * StormFx.hash(i * 7.7F),
            0.1F * Mth.sin(age * 0.04F + i),
            0.8F * Mth.sin(age * 0.03F + i * 2.2F)
         );
      }

      for (int i = 0; i < 14; i++) {
         floating(c, m, FairyTaleWorld.Sprite.LANTERN, lantern(i, age, life, radius), 2.4F, 0.08F * Mth.sin(age * 0.05F + i), 0.5F * Mth.sin(age * 0.02F + i));
      }
   }

   private static void floating(VertexConsumer c, Matrix4f m, FairyTaleWorld.Sprite s, Vector3f p, float height, float tilt, float turn) {
      float a = (float)Mth.atan2(p.z, p.x) + turn;
      Vector3f side = new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a));
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f across = new Vector3f(side).mul(Mth.cos(tilt)).add(new Vector3f(up).mul(Mth.sin(tilt)));
      Vector3f high = new Vector3f(up).mul(Mth.cos(tilt)).sub(new Vector3f(side).mul(Mth.sin(tilt))).mul(height / 2.0F);
      sprite(c, m, s, new Vector3f(p).sub(high), new Vector3f(p).add(high), across.mul(height * s.aspect / 2.0F), 1.0F);
   }

   private static void dragon(VertexConsumer c, Matrix4f m, float age, float life, float radius) {
      float in = popped(age, life, 1.0F);
      if (!(in <= 0.05F)) {
         FairyTaleWorld.Sprite s = FairyTaleWorld.Sprite.DRAGON;
         float height = 11.0F * in;
         float length = height * s.aspect;
         float r = radius * 0.66F;
         float lead = -age * 0.005F;
         int seg = 10;

         for (int i = 0; i < seg; i++) {
            Vector3f[] p = new Vector3f[2];
            float[] u = new float[2];

            for (int k = 0; k < 2; k++) {
               float t = (float)(i + k) / seg;
               float a = lead + (t - 0.5F) * length / r;
               float y = radius * 0.36F + 3.5F * Mth.sin(a * 3.0F) + 0.9F * Mth.sin(age * 0.09F + t * 5.0F);
               float rr = r + 0.9F * Mth.sin(age * 0.07F + t * 6.0F);
               p[k] = new Vector3f(Mth.cos(a) * rr, y, Mth.sin(a) * rr);
               u[k] = Mth.lerp(t, s.u1, s.u0);
            }

            vertex(c, m, p[0], u[0], s.v1, 1.0F);
            vertex(c, m, p[1], u[1], s.v1, 1.0F);
            vertex(c, m, new Vector3f(p[1]).add(0.0F, height, 0.0F), u[1], s.v0, 1.0F);
            vertex(c, m, new Vector3f(p[0]).add(0.0F, height, 0.0F), u[0], s.v0, 1.0F);
         }
      }
   }

   private static void books(VertexConsumer c, Matrix4f m, float age, float life, float radius) {
      FairyTaleWorld.Sprite s = FairyTaleWorld.Sprite.PAGE;

      for (int k = 0; k < 14; k++) {
         float size = popped(age, life, 0.3F + 0.05F * k) * (1.3F + 0.8F * StormFx.hash(k * 3.1F));
         if (!(size <= 0.05F)) {
            float way = k % 2 == 0 ? 1.0F : -1.0F;
            float a = k * 2.399F + way * age * (0.005F + 0.003F * StormFx.hash(k * 1.9F));
            float d = radius * (0.16F + 0.46F * StormFx.hash(k * 2.3F));
            float y = 4.5F + 13.0F * StormFx.hash(k * 4.1F) + 1.2F * Mth.sin(age * 0.03F + k * 2);
            Vector3f back = new Vector3f(Mth.cos(a) * d, y, Mth.sin(a) * d);
            Vector3f ahead = new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a)).mul(way);
            Vector3f out = new Vector3f(Mth.cos(a), 0.0F, Mth.sin(a));
            float beat = 0.35F + 0.6F * Mth.sin(age * 0.22F + k * 1.7F);
            Vector3f spine = new Vector3f(ahead).mul(size * 0.67F);
            back.add(0.0F, -0.25F * beat, 0.0F);

            for (int side = -1; side <= 1; side += 2) {
               Vector3f leaf = new Vector3f(out).mul(side * Mth.cos(beat)).add(0.0F, Mth.sin(beat), 0.0F).mul(size);
               Vector3f a0 = new Vector3f(back).sub(spine);
               Vector3f a1 = new Vector3f(back).add(spine);
               Vector3f b0 = new Vector3f(a0).add(leaf);
               Vector3f b1 = new Vector3f(a1).add(leaf);
               boolean mirrored = side * way < 0.0F;
               float u0 = mirrored ? s.u1 : s.u0;
               float u1 = mirrored ? s.u0 : s.u1;
               float shade = 0.86F + 0.14F * Mth.cos(beat);
               vertex(c, m, a0, u0, s.v1, shade);
               vertex(c, m, b0, u1, s.v1, shade);
               vertex(c, m, b1, u1, s.v0, shade);
               vertex(c, m, a1, u0, s.v0, shade);
            }
         }
      }
   }

   private static void birds(VertexConsumer c, Matrix4f m, float age, float radius, float fade) {
      for (int k = 0; k < 24; k++) {
         float flock = k / 8;
         float way = flock == 1.0F ? -1.0F : 1.0F;
         float a = flock * 2.1F + way * age * 0.011F + k % 8 * 0.075F;
         float d = radius * (0.34F + 0.14F * flock) + 2.2F * Mth.sin(k * 2.7F);
         float y = 9.0F + 5.0F * flock + 2.0F * Mth.sin(age * 0.02F + k * 0.7F) + k % 3;
         Vector3f p = new Vector3f(Mth.cos(a) * d, y, Mth.sin(a) * d);
         Vector3f f = new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a)).mul(way);
         Vector3f s = new Vector3f(Mth.cos(a), 0.0F, Mth.sin(a));
         float beat = 0.7F * Mth.sin(age * 0.35F + k * 1.9F);
         float size = 0.85F;
         float[] rgb = BIRD_COLOURS[k % BIRD_COLOURS.length];
         int light = HermitDraw.argb(rgb, fade);
         int dark = StormFx.argb(rgb[0] * 0.78F, rgb[1] * 0.76F, rgb[2] * 0.82F, fade);
         Vector3f nose = at(p, f, s, 0.35F, 0.0F, 0.0F, size);
         Vector3f tail = at(p, f, s, -0.4F, 0.0F, 0.0F, size);
         Vector3f keel = at(p, f, s, -0.02F, 0.0F, -0.28F, size);

         for (int side = -1; side <= 1; side += 2) {
            Vector3f tip = at(p, f, s, -0.12F, side * 0.95F * Mth.cos(beat), 0.95F * Mth.sin(beat) + 0.1F, size);
            tri(c, m, nose, tail, tip, side > 0 ? light : dark);
            tri(c, m, nose, tail, keel, dark);
         }

         Vector3f neck = at(p, f, s, 0.72F, 0.0F, 0.42F, size);
         tri(c, m, nose, at(p, f, s, 0.2F, 0.0F, 0.02F, size), neck, light);
         tri(c, m, neck, at(p, f, s, 0.66F, 0.0F, 0.32F, size), at(p, f, s, 1.0F, 0.0F, 0.26F, size), dark);
         tri(c, m, tail, at(p, f, s, -0.2F, 0.0F, 0.0F, size), at(p, f, s, -0.95F, 0.0F, 0.36F, size), light);
      }
   }

   private static Vector3f at(Vector3f p, Vector3f forward, Vector3f side, float f, float s, float y, float size) {
      return new Vector3f(p.x + (forward.x * f + side.x * s) * size, p.y + y * size, p.z + (forward.z * f + side.z * s) * size);
   }

   private static void tri(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f d, int col) {
      StormFx.quad(c, m, a.x, a.y, a.z, col, b.x, b.y, b.z, col, d.x, d.y, d.z, col, d.x, d.y, d.z, col);
   }

   private static void lights(VertexConsumer add, Matrix4f m, Vector3f cam, float age, float life, float radius, float fade) {
      for (int i = 0; i < 120; i++) {
         float a = i * 2.399F;
         float y = 0.3F + 0.66F * StormFx.hash(i * 1.3F);
         float d = Mth.sqrt(1.0F - y * y) * radius * 0.97F;
         StarFx.star(
            add,
            m,
            Mth.cos(a) * d,
            y * radius * 0.97F,
            Mth.sin(a) * d,
            cam,
            0.35F + 0.5F * StormFx.hash(i * 4.7F),
            i % 5 == 0 ? HermitDraw.GOLD : StarFx.STARLIGHT,
            fade * StarFx.twinkle(age, i) * 0.9F,
            0.4F
         );
      }

      Vector3f moon = hungAt(0, age, life, radius);
      StormFx.glowSprite(add, m, moon.x * 1.01F, moon.y, moon.z * 1.01F, cam, 13.0F, HermitDraw.GOLD, 0.22F * fade);

      for (int i = 0; i < 14; i++) {
         Vector3f p = lantern(i, age, life, radius);
         StormFx.glowSprite(add, m, p.x, p.y, p.z, cam, 2.6F, HermitDraw.SUN, 0.3F * fade * (0.85F + 0.15F * Mth.sin(age * 0.2F + i * 3)));
      }

      for (int i = 0; i < SCENERY.length; i++) {
         FairyTaleWorld.Scenery s = SCENERY[i];
         float pop = popped(age, life, 0.35F + 0.65F * i / SCENERY.length);
         float a = s.angle * (float) (Math.PI / 180.0);
         float d = radius * s.distance - 0.5F;
         if (!(pop < 0.8F) && s.sprite != FairyTaleWorld.Sprite.WOLF && s.sprite != FairyTaleWorld.Sprite.BEANSTALK) {
            StormFx.glowSprite(add, m, Mth.cos(a) * d, s.height * 0.25F, Mth.sin(a) * d, cam, s.height * 0.42F, HermitDraw.SUN, 0.13F * fade);
         }
      }

      for (int ix = 0; ix < 90; ix++) {
         float seed = ix * 9.13F;
         float t = age * 0.004F + StormFx.hash(seed);
         float a = StormFx.hash(seed + 1.0F) * (float) (Math.PI * 2) + Mth.sin(t * 5.0F + seed) * 0.15F;
         float d = Mth.sqrt(StormFx.hash(seed + 2.0F)) * radius * 0.85F;
         float y = 0.4F + 6.0F * StormFx.hash(seed + 3.0F) + Mth.sin(age * 0.03F + seed) * 0.8F;
         float glow = Math.max(0.0F, Mth.sin(age * (0.05F + 0.05F * StormFx.hash(seed + 4.0F)) + seed));
         StormFx.glowSprite(add, m, Mth.cos(a) * d, y, Mth.sin(a) * d, cam, 0.13F, ix % 3 == 0 ? HermitDraw.PINK : HermitDraw.GOLD, 0.95F * fade * glow);
      }

      for (int ix = 0; ix < 90; ix++) {
         float a = ix * 0.052F + age * 0.0035F;
         float along = ix / 90.0F;
         float wave = Mth.sin(a * 2.5F + age * 0.01F);
         float d = radius * (0.5F + 0.07F * wave);
         float alpha = 0.8F * fade * Mth.sin(along * (float) Math.PI) * HermitDraw.easeOut((age - 20.0F - ix * 0.5F) / 14.0F);
         Vector3f r = new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a));
         HermitGlyphs.sign(
            add, m, Mth.cos(a) * d, 11.0F + 3.0F * wave, Mth.sin(a) * d, r, new Vector3f(0.0F, 1.0F, 0.0F), 1.15F, ix * 13 + 5, HermitDraw.GOLD, alpha
         );
      }
   }

   private record Scenery(FairyTaleWorld.Sprite sprite, float angle, float distance, float height, float sunk) {
   }

   private static enum Sprite {
      CASTLE(0, 0, 400, 400),
      RAPUNZEL(400, 0, 144, 400),
      BEANSTALK(544, 0, 160, 400),
      COTTAGE(704, 0, 256, 208),
      WINDMILL(704, 208, 208, 192),
      FOREST(0, 400, 512, 160),
      HILLS(512, 400, 512, 160),
      SHIP(0, 560, 240, 208),
      DRAGON(240, 560, 304, 208),
      MOON(544, 560, 176, 176),
      CLOUD(720, 560, 224, 96),
      CLOUD2(720, 656, 160, 80),
      BALLOON(0, 768, 128, 192),
      WOLF(128, 768, 208, 176),
      PAGE(336, 768, 96, 128),
      LANTERN(432, 768, 48, 80),
      MUSHROOMS(480, 768, 176, 128),
      STAR(656, 768, 64, 64),
      SWAN(720, 768, 144, 112),
      WAVES(0, 960, 512, 64);

      final float u0;
      final float v0;
      final float u1;
      final float v1;
      final float aspect;

      private Sprite(int x, int y, int w, int h) {
         this.u0 = x / 1024.0F;
         this.v0 = y / 1024.0F;
         this.u1 = (x + w) / 1024.0F;
         this.v1 = (y + h) / 1024.0F;
         this.aspect = (float)w / h;
      }
   }
}
