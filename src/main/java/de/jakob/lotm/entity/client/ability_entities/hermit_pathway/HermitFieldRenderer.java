package de.jakob.lotm.entity.client.ability_entities.hermit_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.rendering.hermit.FairyTaleWorld;
import de.jakob.lotm.rendering.hermit.HermitDraw;
import de.jakob.lotm.rendering.hermit.HermitGlyphs;
import de.jakob.lotm.rendering.hermit.StarFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class HermitFieldRenderer extends EntityRenderer<HermitFieldEntity> {
   private static final int SOLIDS = 9;
   private static final float[][][] SOLID_CORNERS = new float[][][]{
      {{1.0F, 1.0F, 1.0F}, {1.0F, -1.0F, -1.0F}, {-1.0F, 1.0F, -1.0F}, {-1.0F, -1.0F, 1.0F}},
      {
            {-1.0F, -1.0F, -1.0F},
            {1.0F, -1.0F, -1.0F},
            {1.0F, 1.0F, -1.0F},
            {-1.0F, 1.0F, -1.0F},
            {-1.0F, -1.0F, 1.0F},
            {1.0F, -1.0F, 1.0F},
            {1.0F, 1.0F, 1.0F},
            {-1.0F, 1.0F, 1.0F}
      },
      {{0.0F, 1.6F, 0.0F}, {1.6F, 0.0F, 0.0F}, {0.0F, 0.0F, 1.6F}, {-1.6F, 0.0F, 0.0F}, {0.0F, 0.0F, -1.6F}, {0.0F, -1.6F, 0.0F}}
   };
   private static final int[][][] SOLID_FACES = new int[][][]{
      {{0, 1, 2}, {0, 3, 1}, {0, 2, 3}, {1, 3, 2}},
      {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 2, 6, 7}, {1, 2, 6, 5}, {0, 3, 7, 4}},
      {{0, 1, 2}, {0, 2, 3}, {0, 3, 4}, {0, 4, 1}, {5, 2, 1}, {5, 3, 2}, {5, 4, 3}, {5, 1, 4}}
   };

   public HermitFieldRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   @NotNull
   public ResourceLocation getTextureLocation(@NotNull HermitFieldEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }

   public boolean shouldRender(@NotNull HermitFieldEntity entity, @NotNull Frustum frustum, double x, double y, double z) {
      return true;
   }

   public void render(
      @NotNull HermitFieldEntity entity, float yaw, float partialTicks, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffers, int light
   ) {
   }

   private static Entity entity(int id) {
      ClientLevel level = Minecraft.getInstance().level;
      return id >= 0 && level != null ? level.getEntity(id) : null;
   }

   private static boolean localIs(int id) {
      Player p = Minecraft.getInstance().player;
      return p != null && p.getId() == id;
   }

   private static boolean localHermit(int seq) {
      Player p = Minecraft.getInstance().player;
      return p != null && HermitUtil.atLeast(p, seq);
   }

   public static void draw(HermitFieldEntity f, float partial, PoseStack poseStack, MultiBufferSource buffers) {
      float age = f.age(partial);
      float life = f.life();
      Matrix4f m = poseStack.last().pose();
      double fx = Mth.lerp(partial, f.xo, f.getX());
      double fy = Mth.lerp(partial, f.yo, f.getY());
      double fz = Mth.lerp(partial, f.zo, f.getZ());
      Vector3f cam = StormFx.camera(fx, fy, fz);
      Vec3 origin = new Vec3(fx, fy, fz);
      switch (f.kind()) {
         case 0:
            chess(f, buffers, m, cam, age, life);
            break;
         case 1:
            peach(f, buffers, m, cam, age, life);
            break;
         case 2:
            avalon(f, buffers, m, cam, age, life);
            break;
         case 3:
            spear(f, buffers, m, cam, age, life);
            break;
         case 4:
            mirror(f, buffers, m, cam, age, life);
            break;
         case 5:
            thread(f, buffers, m, cam, age, life, origin);
            break;
         case 6:
            match(f, buffers, m, cam, age, life);
            break;
         case 7:
            horn(f, buffers, m, cam, age, life);
            break;
         case 8:
            nineSuns(f, buffers, m, cam, age, life);
            break;
         case 9:
            sunField(f, buffers, m, cam, age, life, origin, partial);
            break;
         case 10:
            gazeFigure(f, buffers, m, cam, age, life);
            break;
         case 11:
            apparition(f, buffers, m, cam, age, life);
            break;
         case 12:
            digitalWorld(f, buffers, m, cam, age, life);
            break;
         case 13:
            hiddenArea(f, buffers, m, cam, age, life);
            break;
         case 14:
            kingdom(f, buffers, m, cam, age, life);
            break;
         case 15:
            orb(f, buffers, m, cam, age, life, origin, partial);
            break;
         case 16:
            eyeTorrent(f, buffers, m, cam, age, life);
            break;
         case 17:
            backup(f, buffers, m, cam, age, life);
            break;
         case 18:
            plantedEye(f, buffers, m, cam, age, life);
            break;
         case 19:
            number(f, buffers, m, cam, age, life);
            break;
         case 20:
            construct(f, buffers, m, cam, age, life);
            break;
         case 21:
            briefLuck(f, buffers, m, cam, age, life);
            break;
         case 22:
            prophecy(f, buffers, m, cam, age, life);
            break;
         case 23:
            zero(f, buffers, m, cam, age, life);
            break;
         case 24:
            pillarLock(f, buffers, m, cam, age, life);
            break;
         case 25:
            beanstalk(f, buffers, m, cam, age, life);
            break;
         case 26:
            duckling(f, buffers, m, cam, age, life);
            break;
         case 27:
            card(f, buffers, m, cam, age, life);
            break;
         case 28:
            sleep(f, buffers, m, cam, age, life);
            break;
         case 29:
            knowledgeStorm(f, buffers, m, cam, age, life);
            break;
         case 30:
            openingEye(f, buffers, m, cam, age, life);
      }
   }

   private static void chess(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 10.0F, 15.0F);
      float r = f.radius() * HermitDraw.easeOut(age / 14.0F);
      float spin = age * 0.003F;
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      int cells = 10;
      float cell = r * 2.0F / cells;
      float cs = Mth.cos(spin);
      float sn = Mth.sin(spin);

      for (int i = 0; i < cells; i++) {
         for (int j = 0; j < cells; j++) {
            float x0 = -r + i * cell;
            float z0 = -r + j * cell;
            float cx = x0 + cell / 2.0F;
            float cz = z0 + cell / 2.0F;
            float d = Mth.sqrt(cx * cx + cz * cz);
            if (!(d > r - cell * 0.3F)) {
               float edge = 1.0F - Mth.clamp((d - r * 0.7F) / (r * 0.3F), 0.0F, 1.0F);
               boolean dark = (i + j) % 2 == 0;
               int col = dark ? HermitDraw.argb(HermitDraw.INK, 0.22F * fade * edge) : HermitDraw.argb(HermitDraw.PALE, 0.1F * fade * edge);
               float[][] p = new float[][]{{x0, z0}, {x0 + cell, z0}, {x0 + cell, z0 + cell}, {x0, z0 + cell}};
               float[] rx = new float[4];
               float[] rz = new float[4];

               for (int k = 0; k < 4; k++) {
                  rx[k] = p[k][0] * cs - p[k][1] * sn;
                  rz[k] = p[k][0] * sn + p[k][1] * cs;
               }

               StormFx.quad(blend, m, rx[0], 0.06F, rz[0], col, rx[1], 0.06F, rz[1], col, rx[2], 0.06F, rz[2], col, rx[3], 0.06F, rz[3], col);
            }
         }
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      HermitDraw.glowRing(add, m, 0.08F, r, 0.06F, HermitDraw.PALE, 0.55F * fade);
      HermitDraw.glowRing(add, m, 0.08F, r * 0.92F, 0.03F, HermitDraw.VIOLET, 0.35F * fade);
      Vector3f up = new Vector3f(0.0F, 0.0F, 1.0F);
      Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F);

      for (int k = 0; k < 12; k++) {
         float a = k * (float) (Math.PI * 2) / 12.0F - spin * 2.0F;
         float x = Mth.cos(a) * r * 0.96F;
         float z = Mth.sin(a) * r * 0.96F;
         float len = k % 3 == 0 ? 0.6F : 0.3F;
         HermitDraw.stroke(
            add, m, x, 0.09F, z, right, up, 0.0F, 0.0F, -Mth.cos(a) * len, -Mth.sin(a) * len, 0.08F, HermitDraw.argb(HermitDraw.GOLD, 0.7F * fade)
         );
      }

      float hand = age * 0.06F;
      HermitDraw.stroke(
         add,
         m,
         0.0F,
         0.1F,
         0.0F,
         right,
         up,
         0.0F,
         0.0F,
         Mth.cos(hand) * r * 0.85F,
         Mth.sin(hand) * r * 0.85F,
         0.07F,
         HermitDraw.argb(HermitDraw.GOLD, 0.6F * fade)
      );
      float hand2 = age * 0.005F;
      HermitDraw.stroke(
         add,
         m,
         0.0F,
         0.1F,
         0.0F,
         right,
         up,
         0.0F,
         0.0F,
         Mth.cos(hand2) * r * 0.55F,
         Mth.sin(hand2) * r * 0.55F,
         0.12F,
         HermitDraw.argb(HermitDraw.PALE, 0.55F * fade)
      );
      StormFx.glowDisc(add, m, 0.0F, 0.1F, 0.0F, 0.6F, HermitDraw.GOLD, 0.5F * fade);

      for (int k = 0; k < 24; k++) {
         Vector3f p = HermitDraw.fibonacci(k, 24, r * 0.8F, spin * 3.0F);
         if (p.y < 0.0F) {
            p.y = -p.y;
         }

         p.y *= 0.4F;
         StormFx.glowSprite(add, m, p.x, p.y + 0.5F, p.z, cam, 0.08F, HermitDraw.GOLD, 0.6F * fade * StarFx.twinkle(age, k));
      }
   }

   private static void peach(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 12.0F, 20.0F);
      float r = f.radius() * HermitDraw.easeOut(age / 16.0F);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      HermitDraw.dome(blend, m, r, HermitDraw.PINK, 0.16F * fade, 0.05F * fade, 10, 40);

      for (int k = 0; k < 70; k++) {
         float seed = k * 13.37F;
         float fall = (age * 0.02F + StormFx.hash(seed)) % 1.0F;
         float a = StormFx.hash(seed + 1.0F) * (float) (Math.PI * 2) + age * 0.01F;
         float d = Mth.sqrt(StormFx.hash(seed + 2.0F)) * r * 0.9F;
         float y = (1.0F - fall) * r * 0.8F;
         float x = Mth.cos(a) * d + Mth.sin(age * 0.05F + seed) * 0.4F;
         float z = Mth.sin(a) * d;
         Vector3f[] b = HermitDraw.facing(x, y, z, cam);
         float s = 0.09F;
         float tw = Mth.sin(age * 0.2F + seed);
         int col = HermitDraw.argb(HermitDraw.PETAL, 0.75F * fade);
         StormFx.quad(
            blend,
            m,
            x - b[0].x * s,
            y - b[0].y * s + tw * 0.03F,
            z - b[0].z * s,
            col,
            x + b[1].x * s * 0.6F,
            y + b[1].y * s * 0.6F,
            z + b[1].z * s * 0.6F,
            col,
            x + b[0].x * s,
            y + b[0].y * s - tw * 0.03F,
            z + b[0].z * s,
            col,
            x - b[1].x * s * 0.6F,
            y - b[1].y * s * 0.6F,
            z - b[1].z * s * 0.6F,
            col
         );
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      HermitDraw.glowRing(add, m, 0.05F, r, 0.08F, HermitDraw.PINK, 0.6F * fade);

      for (int k = 0; k < 5; k++) {
         HermitDraw.glowRing(add, m, r * 0.18F * k, Mth.sqrt(Math.max(0.0F, r * r - r * 0.18F * k * (r * 0.18F * k))), 0.02F, HermitDraw.PETAL, 0.18F * fade);
      }
   }

   private static void avalon(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 20.0F, 20.0F);
      float grow = HermitDraw.easeOut(age / 25.0F);
      float yaw = f.data() * (float) (Math.PI / 180.0);
      Vector3f r = new Vector3f(Mth.cos(yaw), 0.0F, Mth.sin(yaw));
      Vector3f u = new Vector3f(0.0F, 1.0F, 0.0F);
      float w = 1.3F * grow;
      float h = 3.2F * grow;
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      int seg = 18;

      for (int i = 0; i < seg; i++) {
         float t0 = (float)i / seg;
         float t1 = (float)(i + 1) / seg;
         float a0 = (float) Math.PI * t0;
         float a1 = (float) Math.PI * t1;
         float x0 = Mth.cos(a0) * w;
         float y0 = h - w + Mth.sin(a0) * w;
         float x1 = Mth.cos(a1) * w;
         float y1 = h - w + Mth.sin(a1) * w;
         int top = HermitDraw.argb(new float[]{0.95F, 0.88F, 1.0F}, 0.35F * fade);
         int bot = HermitDraw.argb(HermitDraw.GOLD, 0.25F * fade);
         StormFx.quad(blend, m, r.x * x0, 0.0F, r.z * x0, bot, r.x * x1, 0.0F, r.z * x1, bot, r.x * x1, y1, r.z * x1, top, r.x * x0, y0, r.z * x0, top);
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      int col = HermitDraw.argb(HermitDraw.GOLD, 0.85F * fade);
      int halo = HermitDraw.argb(HermitDraw.GOLD, 0.2F * fade);
      HermitDraw.stroke(add, m, 0.0F, 0.0F, 0.0F, r, u, -w, 0.0F, -w, h - w, 0.3F, halo);
      HermitDraw.stroke(add, m, 0.0F, 0.0F, 0.0F, r, u, w, 0.0F, w, h - w, 0.3F, halo);
      HermitDraw.stroke(add, m, 0.0F, 0.0F, 0.0F, r, u, -w, 0.0F, -w, h - w, 0.07F, col);
      HermitDraw.stroke(add, m, 0.0F, 0.0F, 0.0F, r, u, w, 0.0F, w, h - w, 0.07F, col);

      for (int i = 0; i < seg; i++) {
         float a0 = (float) Math.PI * i / seg;
         float a1 = (float) Math.PI * (i + 1) / seg;
         HermitDraw.stroke(add, m, 0.0F, 0.0F, 0.0F, r, u, Mth.cos(a0) * w, h - w + Mth.sin(a0) * w, Mth.cos(a1) * w, h - w + Mth.sin(a1) * w, 0.3F, halo);
         HermitDraw.stroke(add, m, 0.0F, 0.0F, 0.0F, r, u, Mth.cos(a0) * w, h - w + Mth.sin(a0) * w, Mth.cos(a1) * w, h - w + Mth.sin(a1) * w, 0.07F, col);
      }

      for (int k = 0; k < 16; k++) {
         float x = (StormFx.hash(k * 3.3F) - 0.5F) * w * 1.6F;
         float y = StormFx.hash(k * 5.1F) * (h - 0.4F) + 0.2F;
         StarFx.star(add, m, r.x * x, y, r.z * x, cam, 0.12F * StarFx.twinkle(age, k), StarFx.STARLIGHT, 0.8F * fade, age * 0.02F + k);
      }

      StormFx.glowDisc(add, m, 0.0F, 0.05F, 0.0F, w * 1.6F, HermitDraw.GOLD, 0.25F * fade);

      for (int k = 0; k < 14; k++) {
         float a = k * (float) (Math.PI * 2) / 14.0F + age * 0.015F;
         HermitDraw.digit(
            add,
            m,
            Mth.cos(a) * (w + 0.8F),
            h * 0.5F + Mth.sin(a * 2.0F) * 0.4F,
            Mth.sin(a) * (w + 0.8F),
            cam,
            0.25F,
            (k * 7 + (int)(age / 10.0F)) % 10,
            HermitDraw.PALE,
            0.55F * fade
         );
      }
   }

   private static void spear(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 4.0F, 6.0F);
      Vector3f dir = new Vector3f(f.dest());
      if (dir.lengthSquared() < 1.0E-6F) {
         dir.set(0.0F, 0.0F, 1.0F);
      }

      dir.normalize();
      float len = 2.8F;
      Vector3f tip = new Vector3f(dir).mul(len * 0.5F);
      Vector3f tail = new Vector3f(dir).mul(-len * 0.5F);
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      StarFx.line(add, m, tail, tip, cam, 0.42F, HermitDraw.argb(HermitDraw.GOLD, 0.0F), HermitDraw.argb(HermitDraw.GOLD, 0.28F * fade));
      StarFx.line(add, m, tail, tip, cam, 0.12F, HermitDraw.argb(HermitDraw.GOLD, 0.35F * fade), HermitDraw.argb(HermitDraw.SUN_CORE, 0.95F * fade));
      Vector3f head0 = new Vector3f(dir).mul(len * 0.28F);
      Vector3f side = new Vector3f(dir).cross(new Vector3f(cam).sub(tip)).normalize(0.2F);
      int hc = HermitDraw.argb(HermitDraw.SUN_CORE, 0.95F * fade);
      int he = HermitDraw.argb(HermitDraw.GOLD, 0.5F * fade);
      Vector3f mid = new Vector3f(head0).add(new Vector3f(dir).mul(0.25F));
      StormFx.quad(
         add,
         m,
         head0.x,
         head0.y,
         head0.z,
         he,
         mid.x + side.x,
         mid.y + side.y,
         mid.z + side.z,
         he,
         tip.x + dir.x * 0.4F,
         tip.y + dir.y * 0.4F,
         tip.z + dir.z * 0.4F,
         hc,
         mid.x - side.x,
         mid.y - side.y,
         mid.z - side.z,
         he
      );
      StormFx.glowSprite(add, m, tip.x, tip.y, tip.z, cam, 0.7F, HermitDraw.GOLD, 0.45F * fade);
      Vector3f[] trail = new Vector3f[10];

      for (int i = 0; i < trail.length; i++) {
         float t = (float)i / (trail.length - 1);
         trail[i] = new Vector3f(dir).mul(-len * 0.5F - (1.0F - t) * 4.0F).add(Mth.sin(age * 0.5F + i) * 0.05F, Mth.cos(age * 0.4F + i) * 0.05F, 0.0F);
      }

      StarFx.trail(add, m, trail, trail.length, cam, 0.35F, HermitDraw.SUN, 0.5F * fade);

      for (int k = 0; k < 4; k++) {
         float a = age * 0.4F + k * (float) (Math.PI / 2);
         Vector3f p = new Vector3f(dir).mul(-0.4F);
         Vector3f n1 = new Vector3f(dir).cross(0.0F, 1.0F, 0.0F);
         if (n1.lengthSquared() < 1.0E-4F) {
            n1.set(1.0F, 0.0F, 0.0F);
         }

         n1.normalize(0.3F);
         Vector3f n2 = new Vector3f(dir).cross(n1).normalize(0.3F);
         p.add(n1.mul(Mth.cos(a))).add(n2.mul(Mth.sin(a)));
         HermitDraw.rune(add, m, p.x, p.y, p.z, cam, 0.22F, k + 40, HermitDraw.GOLD, 0.7F * fade);
      }
   }

   private static void mirror(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 15.0F, 20.0F);
      float y = 2.6F + Mth.sin(age * 0.05F) * 0.08F;
      float yaw = age * 0.02F;
      Vector3f r = new Vector3f(Mth.cos(yaw), 0.0F, Mth.sin(yaw));
      Vector3f u = new Vector3f(0.0F, 1.0F, 0.0F);
      float w = 0.45F;
      float h = 0.62F;
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      int seg = 20;

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         int c = HermitDraw.argb(new float[]{0.72F, 0.82F, 0.96F}, 0.42F * fade);
         int e = HermitDraw.argb(new float[]{0.9F, 0.95F, 1.0F}, 0.25F * fade);
         StormFx.quad(
            blend,
            m,
            0.0F,
            y,
            0.0F,
            c,
            0.0F,
            y,
            0.0F,
            c,
            r.x * Mth.cos(a1) * w,
            y + Mth.sin(a1) * h,
            r.z * Mth.cos(a1) * w,
            e,
            r.x * Mth.cos(a0) * w,
            y + Mth.sin(a0) * h,
            r.z * Mth.cos(a0) * w,
            e
         );
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      int frame = HermitDraw.argb(HermitDraw.SILVER, 0.85F * fade);
      int halo = HermitDraw.argb(HermitDraw.SILVER, 0.18F * fade);

      for (int i = 0; i < seg; i++) {
         float a0 = (float) (Math.PI * 2) * i / seg;
         float a1 = (float) (Math.PI * 2) * (i + 1) / seg;
         HermitDraw.stroke(add, m, 0.0F, y, 0.0F, r, u, Mth.cos(a0) * w, Mth.sin(a0) * h, Mth.cos(a1) * w, Mth.sin(a1) * h, 0.2F, halo);
         HermitDraw.stroke(add, m, 0.0F, y, 0.0F, r, u, Mth.cos(a0) * w, Mth.sin(a0) * h, Mth.cos(a1) * w, Mth.sin(a1) * h, 0.05F, frame);
      }

      float sheen = age * 0.03F % 2.0F - 0.5F;
      HermitDraw.stroke(
         add, m, 0.0F, y, 0.0F, r, u, (sheen - 0.3F) * w, -h * 0.6F, (sheen + 0.1F) * w, h * 0.6F, 0.06F, HermitDraw.argb(HermitDraw.WHITE, 0.4F * fade)
      );
      StarFx.star(add, m, 0.0F, y + h + 0.12F, 0.0F, cam, 0.16F, HermitDraw.SILVER, 0.9F * fade, age * 0.03F);

      for (int k = 0; k < 6; k++) {
         float a = k * (float) (Math.PI * 2) / 6.0F + age * 0.03F;
         HermitDraw.rune(add, m, Mth.cos(a) * 0.9F, y + Mth.sin(a * 0.5F) * 0.2F, Mth.sin(a) * 0.9F, cam, 0.18F, k + 70, HermitDraw.SILVER, 0.55F * fade);
      }
   }

   private static void thread(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life, Vec3 origin) {
      float fade = HermitDraw.fadeInOut(age, life, 6.0F, 15.0F);
      Vector3f dest = new Vector3f(f.dest()).sub((float)origin.x, (float)origin.y, (float)origin.z);
      float dist = dest.length();
      Vector3f dir = dist < 0.001F ? new Vector3f(0.0F, 0.0F, 1.0F) : new Vector3f(dest).normalize();
      float reach = Math.min(dist, 24.0F) * HermitDraw.easeOut(age / 20.0F);
      int n = 40;
      Vector3f[] pts = new Vector3f[n];
      Vector3f side = new Vector3f(dir).cross(0.0F, 1.0F, 0.0F);
      if (side.lengthSquared() < 1.0E-4F) {
         side.set(1.0F, 0.0F, 0.0F);
      }

      side.normalize();

      for (int i = 0; i < n; i++) {
         float t = (float)i / (n - 1);
         float wave = Mth.sin(t * 9.0F - age * 0.3F) * 0.18F * (1.0F - t * 0.5F);
         pts[i] = new Vector3f(dir).mul(t * reach).add(new Vector3f(side).mul(wave)).add(0.0F, 1.0F + Mth.sin(t * 5.0F + age * 0.1F) * 0.15F, 0.0F);
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      float[] w = new float[n];
      float[] wc = new float[n];
      int[] col = new int[n];
      int[] cc = new int[n];

      for (int i = 0; i < n; i++) {
         float t = (float)i / (n - 1);
         float a = (1.0F - t * 0.8F) * fade;
         w[i] = 0.18F;
         wc[i] = 0.045F;
         col[i] = HermitDraw.argb(HermitDraw.SCARLET, 0.22F * a);
         cc[i] = HermitDraw.argb(new float[]{1.0F, 0.78F, 0.55F}, 0.95F * a);
      }

      StormFx.ribbon(add, m, pts, n, cam, w, col);
      StormFx.ribbon(add, m, pts, n, cam, wc, cc);
      float by = 1.0F;
      StormFx.glowSprite(add, m, 0.0F, by, 0.0F, cam, 0.35F, HermitDraw.SCARLET, 0.45F * fade);

      for (int k = 0; k < 5; k++) {
         float tilt = k * 0.7F + age * 0.05F;
         Vector3f r = new Vector3f(Mth.cos(tilt), Mth.sin(tilt) * 0.5F, Mth.sin(tilt)).normalize();
         Vector3f u = new Vector3f(r).cross(0.0F, 1.0F, 0.0F);
         if (u.lengthSquared() < 1.0E-4F) {
            u.set(0.0F, 0.0F, 1.0F);
         }

         u.normalize();
         HermitDraw.ringIn(add, m, 0.0F, by, 0.0F, r, u, 0.18F, 0.025F, HermitDraw.argb(new float[]{1.0F, 0.7F, 0.5F}, 0.8F * fade), 12);
      }
   }

   private static void match(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 6.0F, 12.0F);
      float y = 1.6F + Mth.sin(age * 0.07F) * 0.05F;
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      Vector3f[] b = HermitDraw.facing(0.0F, y, 0.0F, cam);
      HermitDraw.stroke(blend, m, 0.0F, y, 0.0F, b[0], b[1], 0.0F, -0.35F, 0.0F, 0.05F, 0.05F, HermitDraw.argb(new float[]{0.55F, 0.36F, 0.2F}, 0.95F * fade));
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      float flicker = 0.85F + 0.15F * Mth.sin(age * 1.7F) * Mth.sin(age * 0.9F);
      StormFx.glowSprite(add, m, 0.0F, y + 0.12F, 0.0F, cam, 0.16F * flicker, HermitDraw.SUN_CORE, 0.95F * fade);
      StormFx.glowSprite(add, m, 0.0F, y + 0.15F, 0.0F, cam, 0.35F * flicker, HermitDraw.EMBER, 0.6F * fade);
      StormFx.glowSprite(add, m, 0.0F, y + 0.1F, 0.0F, cam, 1.4F * flicker, HermitDraw.EMBER, 0.12F * fade);

      for (int k = 0; k < 3; k++) {
         float t = (age * 0.02F + k / 3.0F) % 1.0F;
         HermitDraw.glowRing(add, m, y - 1.55F, 0.5F + t * f.radius() * 0.6F, 0.05F, HermitDraw.EMBER, 0.25F * (1.0F - t) * fade);
      }

      for (int k = 0; k < 10; k++) {
         float t = (age * 0.03F + StormFx.hash(k * 3.1F)) % 1.0F;
         StormFx.glowSprite(
            add,
            m,
            Mth.sin(k * 2.3F + age * 0.05F) * 0.15F * t,
            y + 0.2F + t * 1.2F,
            Mth.cos(k * 1.7F) * 0.15F * t,
            cam,
            0.03F,
            HermitDraw.EMBER,
            0.8F * (1.0F - t) * fade
         );
      }
   }

   private static void horn(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 5.0F, 10.0F);
      Vector3f dir = new Vector3f(f.dest());
      if (dir.lengthSquared() < 1.0E-6F) {
         dir.set(0.0F, 0.0F, 1.0F);
      }

      dir.normalize();
      Vector3f s1 = new Vector3f(dir).cross(0.0F, 1.0F, 0.0F);
      if (s1.lengthSquared() < 1.0E-4F) {
         s1.set(1.0F, 0.0F, 0.0F);
      }

      s1.normalize();
      Vector3f s2 = new Vector3f(dir).cross(s1).normalize();
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      int rings = 10;
      int seg = 12;

      for (int i = 0; i < rings; i++) {
         float t0 = (float)i / rings;
         float t1 = (float)(i + 1) / rings;
         float r0 = 0.08F + t0 * t0 * 0.45F;
         float r1 = 0.08F + t1 * t1 * 0.45F;
         float bend0 = (1.0F - t0) * (1.0F - t0) * 0.5F;
         float bend1 = (1.0F - t1) * (1.0F - t1) * 0.5F;
         Vector3f c0 = new Vector3f(dir).mul(t0 * 1.6F - 0.8F).add(new Vector3f(s2).mul(-bend0));
         Vector3f c1 = new Vector3f(dir).mul(t1 * 1.6F - 0.8F).add(new Vector3f(s2).mul(-bend1));
         int col0 = HermitDraw.argb(new float[]{0.16F, 0.12F, 0.1F}, 0.95F * fade);
         int col1 = HermitDraw.argb(new float[]{0.24F, 0.18F, 0.12F}, 0.95F * fade);

         for (int s = 0; s < seg; s++) {
            float a0 = (float) (Math.PI * 2) * s / seg;
            float a1 = (float) (Math.PI * 2) * (s + 1) / seg;
            Vector3f p00 = new Vector3f(c0).add(new Vector3f(s1).mul(Mth.cos(a0) * r0)).add(new Vector3f(s2).mul(Mth.sin(a0) * r0));
            Vector3f p01 = new Vector3f(c0).add(new Vector3f(s1).mul(Mth.cos(a1) * r0)).add(new Vector3f(s2).mul(Mth.sin(a1) * r0));
            Vector3f p11 = new Vector3f(c1).add(new Vector3f(s1).mul(Mth.cos(a1) * r1)).add(new Vector3f(s2).mul(Mth.sin(a1) * r1));
            Vector3f p10 = new Vector3f(c1).add(new Vector3f(s1).mul(Mth.cos(a0) * r1)).add(new Vector3f(s2).mul(Mth.sin(a0) * r1));
            StormFx.quad(
               blend, m, p00.x, p00.y + 1.4F, p00.z, col0, p01.x, p01.y + 1.4F, p01.z, col0, p11.x, p11.y + 1.4F, p11.z, col1, p10.x, p10.y + 1.4F, p10.z, col1
            );
         }
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      Vector3f mouth = new Vector3f(dir).mul(0.8F).add(0.0F, 1.4F, 0.0F);
      StormFx.glowSprite(add, m, mouth.x, mouth.y, mouth.z, cam, 0.6F, HermitDraw.PALE, 0.35F * fade);
      if (f.data() > 0) {
         float since = age - f.data();

         for (int k = 0; k < 5; k++) {
            float t = (since - k * 3) / 18.0F;
            if (!(t < 0.0F) && !(t > 1.0F)) {
               float dist = t * f.radius();
               float rad = 0.6F + t * f.radius() * 0.55F;
               Vector3f c = new Vector3f(dir).mul(dist).add(mouth);
               HermitDraw.ringIn(add, m, c.x, c.y, c.z, s1, s2, rad, 0.08F + 0.1F * (1.0F - t), HermitDraw.argb(HermitDraw.PALE, 0.55F * (1.0F - t) * fade), 32);
            }
         }
      }
   }

   private static void nineSuns(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 15.0F, 20.0F);
      float r = f.radius();
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      StormFx.glowDisc(add, m, 0.0F, 0.08F, 0.0F, r, HermitDraw.SUN, 0.16F * fade);
      HermitDraw.glowRing(add, m, 0.1F, r, 0.1F, HermitDraw.SUN, 0.45F * fade);

      for (int k = 0; k < 9; k++) {
         float a = k * (float) (Math.PI * 2) / 9.0F + age * 0.004F;
         float rise = HermitDraw.easeOut((age - k * 2) / 16.0F);
         float d = k == 0 ? 0.0F : r * 0.55F;
         float x = k == 0 ? 0.0F : Mth.cos(a) * d;
         float z = k == 0 ? 0.0F : Mth.sin(a) * d;
         float y = (k == 0 ? r * 0.75F : r * 0.55F) * rise + 1.0F;
         float pulse = 1.0F + 0.08F * Mth.sin(age * 0.3F + k);
         float size = (k == 0 ? 1.6F : 1.0F) * pulse * rise;
         StormFx.glowSprite(add, m, x, y, z, cam, size * 2.6F, HermitDraw.SUN, 0.22F * fade);
         StormFx.glowSprite(add, m, x, y, z, cam, size, HermitDraw.SUN_CORE, 0.95F * fade);
         StarFx.star(add, m, x, y, z, cam, size * 2.2F, HermitDraw.SUN, 0.55F * fade, age * 0.01F + k);
      }
   }

   private static void sunField(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life, Vec3 origin, float partial) {
      float fade = HermitDraw.fadeInOut(age, life, 4.0F, 15.0F);
      float r = f.radius() * HermitDraw.easeOut(age / 30.0F);
      Entity target = entity(f.targetId());
      if (target != null) {
         VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
         Vec3 tp = target.getPosition(partial).subtract(origin);
         int n = 48;
         Vector3f[] pts = new Vector3f[n];
         float[] w = new float[n];
         int[] col = new int[n];
         float h = target.getBbHeight();

         for (int i = 0; i < n; i++) {
            float t = (float)i / (n - 1);
            float a = t * (float) (Math.PI * 2) * 3.0F + age * 0.15F;
            float rad = target.getBbWidth() * 0.8F + 0.15F * Mth.sin(t * 12.0F + age * 0.2F);
            pts[i] = new Vector3f((float)tp.x + Mth.cos(a) * rad, (float)tp.y + t * h, (float)tp.z + Mth.sin(a) * rad);
            w[i] = 0.16F;
            col[i] = HermitDraw.argb(HermitDraw.SHADOW, 0.85F * fade);
         }

         StormFx.ribbon(blend, m, pts, n, cam, w, col);
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      HermitDraw.sphere(add, m, 1.5F, r, HermitDraw.SUN, 0.1F * fade, 0.04F * fade, 12, 36);
      StormFx.glowSprite(add, m, 0.0F, 1.5F + r * 0.3F, 0.0F, cam, 1.2F + r * 0.12F, HermitDraw.SUN_CORE, 0.85F * fade);
      StormFx.glowSprite(add, m, 0.0F, 1.5F + r * 0.3F, 0.0F, cam, 3.0F + r * 0.3F, HermitDraw.SUN, 0.25F * fade);
      StormFx.glowDisc(add, m, 0.0F, 0.08F, 0.0F, r, HermitDraw.GOLD, 0.2F * fade);
   }

   private static void gazeFigure(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 15.0F, 15.0F);
      float solid = HermitDraw.easeOut(age / 20.0F);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      Vector3f[] b = HermitDraw.facing(0.0F, 1.6F, 0.0F, cam);
      float[][] body = new float[][]{
         {-0.1F, 3.1F},
         {0.1F, 3.1F},
         {0.22F, 2.9F},
         {0.55F, 2.55F},
         {0.62F, 1.2F},
         {0.75F, 0.05F},
         {-0.75F, 0.05F},
         {-0.62F, 1.2F},
         {-0.55F, 2.55F},
         {-0.22F, 2.9F}
      };
      int col = HermitDraw.argb(HermitDraw.SHADOW, 0.82F * fade * solid);
      int core = HermitDraw.argb(new float[]{0.22F, 0.02F, 0.06F}, 0.55F * fade * solid);

      for (int i = 1; i < body.length - 1; i++) {
         StormFx.quad(
            blend,
            m,
            b[0].x * body[0][0],
            body[0][1] * solid,
            b[0].z * body[0][0],
            col,
            b[0].x * body[i][0],
            body[i][1] * solid,
            b[0].z * body[i][0],
            col,
            b[0].x * body[i + 1][0],
            body[i + 1][1] * solid,
            b[0].z * body[i + 1][0],
            col,
            b[0].x * body[i + 1][0],
            body[i + 1][1] * solid,
            b[0].z * body[i + 1][0],
            col
         );
      }

      HermitDraw.disc(blend, m, 0.0F, 3.25F * solid, 0.0F, b[0], b[1], 0.0F, 0.0F, 0.26F, col, col, 12);
      HermitDraw.disc(blend, m, 0.0F, 1.9F * solid, 0.0F, b[0], b[1], 0.0F, 0.0F, 0.5F, core, HermitDraw.argb(HermitDraw.SHADOW, 0.0F), 12);
      int eyes = Math.min(28, (int)(age / 3.0F));

      for (int k = 0; k < eyes; k++) {
         float born = k * 3;
         float t = Mth.clamp((age - born) / 40.0F, 0.0F, 1.0F);
         float a = StormFx.hash(k * 3.7F) * (float) (Math.PI * 2) + age * 0.01F;
         float d = 0.4F + t * (2.5F + StormFx.hash(k * 1.3F) * 3.0F);
         float y = Mth.lerp(t, 1.0F + StormFx.hash(k * 5.9F) * 2.0F, 0.6F + StormFx.hash(k * 2.1F) * 3.5F);
         float ex = Mth.cos(a) * d;
         float ez = Mth.sin(a) * d;
         float open = Mth.clamp(t * 3.0F, 0.0F, 1.0F);
         Vector3f look = new Vector3f(cam).sub(ex, y, ez).normalize();
         HermitDraw.eye(blend, m, ex, y, ez, cam, 0.28F, HermitDraw.BLOOD, 0.95F * fade, look.x * 0.5F, look.y * 0.5F, open);
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      StormFx.glowSprite(add, m, 0.0F, 1.8F, 0.0F, cam, 2.6F, HermitDraw.BLOOD, 0.12F * fade);
   }

   private static void apparition(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 5.0F, 8.0F);
      int shape = Math.floorMod(f.data(), 3);
      int seed = f.getId();
      float[] tint = (f.data() & 256) != 0 ? new float[]{0.75F, 0.75F, 0.78F} : HermitDraw.PALE;
      if (shape == 1) {
         VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
         int n = 18;
         Vector3f[] pts = new Vector3f[n];
         float[] w = new float[n];
         int[] col = new int[n];

         for (int i = 0; i < n; i++) {
            float t = (float)i / (n - 1);
            pts[i] = new Vector3f(Mth.sin(age * 0.4F + t * 6.0F + seed) * 0.35F * t, 0.6F + Mth.cos(age * 0.3F + t * 5.0F) * 0.2F * t, -t * 1.8F);
            w[i] = 0.32F * (1.0F - t * 0.7F);
            col[i] = HermitDraw.argb(HermitDraw.INK, 0.85F * fade);
         }

         StormFx.ribbon(blend, m, pts, n, cam, w, col);
         HermitDraw.eye(blend, m, 0.0F, 0.62F, 0.05F, cam, 0.16F, tint, 0.95F * fade, 0.0F, 0.0F, 1.0F);
         VertexConsumer add = buffers.getBuffer(StarFx.ADD);

         for (int i = 0; i < n; i += 3) {
            HermitDraw.rune(add, m, pts[i].x, pts[i].y + 0.2F, pts[i].z, cam, 0.16F, seed + i, tint, 0.7F * fade);
         }
      } else if (shape == 2) {
         VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
         Vector3f[] b = HermitDraw.facing(0.0F, 1.0F, 0.0F, cam);
         int body = HermitDraw.argb(new float[]{0.86F, 0.84F, 0.92F}, 0.42F * fade);
         HermitDraw.disc(blend, m, 0.0F, 1.55F, 0.0F, b[0], b[1], 0.0F, 0.0F, 0.28F, body, body, 12);
         HermitDraw.disc(blend, m, 0.0F, 0.9F, 0.0F, b[0], b[1], 0.0F, 0.0F, 0.42F, body, HermitDraw.argb(HermitDraw.PALE, 0.0F), 12);
         int hole = HermitDraw.argb(HermitDraw.SHADOW, 0.95F * fade);
         float scream = 0.06F + 0.04F * Mth.sin(age * 0.8F);
         HermitDraw.disc(blend, m, 0.0F, 1.6F, 0.0F, b[0], b[1], -0.1F, 0.03F, 0.05F, hole, hole, 8);
         HermitDraw.disc(blend, m, 0.0F, 1.6F, 0.0F, b[0], b[1], 0.1F, 0.03F, 0.05F, hole, hole, 8);
         HermitDraw.disc(blend, m, 0.0F, 1.6F, 0.0F, b[0], b[1], 0.0F, -0.13F, scream, hole, hole, 8);
         VertexConsumer add = buffers.getBuffer(StarFx.ADD);
         StormFx.glowSprite(add, m, 0.0F, 1.2F, 0.0F, cam, 1.1F, tint, 0.18F * fade);
      } else {
         VertexConsumer add = buffers.getBuffer(StarFx.ADD);

         for (int k = 0; k < 9; k++) {
            Vector3f p = HermitDraw.fibonacci(k, 9, 0.55F, age * 0.12F);
            HermitDraw.rune(add, m, p.x, p.y + 1.0F, p.z, cam, 0.3F, seed * 7 + k + (int)(age / 6.0F), tint, 0.85F * fade);
         }

         StormFx.glowSprite(add, m, 0.0F, 1.0F, 0.0F, cam, 0.9F, tint, 0.2F * fade);
      }
   }

   private static void digitalWorld(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 15.0F, 10.0F);
      boolean collapsing = f.data() == 1;
      float fall = collapsing ? Mth.clamp(1.0F - (life - age) / 20.0F, 0.0F, 1.0F) : 0.0F;
      float r = f.radius() * HermitDraw.easeOut(age / 20.0F) * (1.0F - fall * fall * fall);
      float[] tone = collapsing ? new float[]{0.95F, 0.93F, 1.0F} : HermitDraw.DIGIT;
      HermitDraw.dome(buffers.getBuffer(FairyTaleWorld.SKY), m, r, new float[]{0.05F, 0.03F, 0.13F}, 0.7F * fade, 0.88F * fade, 16, 64);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);

      for (int k = 0; k < 9; k++) {
         solid(blend, null, m, cam, k, age, r, fade, tone);
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      float cell = 4.0F;
      float pulse = age * 0.5F % (r + 12.0F);
      int lines = (int)(r / cell);

      for (int i = -lines; i <= lines; i++) {
         float o = i * cell;
         float half = Mth.sqrt(Math.max(0.0F, r * r - o * o));
         int parts = Math.max(1, (int)(half / 2.0F));

         for (int k = -parts; k < parts; k++) {
            float a = half * k / parts;
            float b = half * (k + 1) / parts;
            float mid = (a + b) / 2.0F;
            float d = Mth.sqrt(o * o + mid * mid);
            float lit = (0.16F + 0.75F * Math.max(0.0F, 1.0F - Math.abs(d - pulse) / 4.0F)) * fade * (1.0F - 0.6F * d / Math.max(1.0F, r));
            float w = i % 5 == 0 ? 0.05F : 0.022F;
            int col = HermitDraw.argb(tone, lit);
            StormFx.quad(add, m, a, 0.07F, o - w, col, b, 0.07F, o - w, col, b, 0.07F, o + w, col, a, 0.07F, o + w, col);
            StormFx.quad(add, m, o - w, 0.07F, a, col, o - w, 0.07F, b, col, o + w, 0.07F, b, col, o + w, 0.07F, a, col);
         }
      }

      for (int k = 0; k < 9; k++) {
         solid(null, add, m, cam, k, age, r, fade, tone);
      }

      int columns = 54;

      for (int c = 0; c < columns; c++) {
         float a = c * (float) (Math.PI * 2) / columns;
         float h = StormFx.hash(c * 3.1F);
         float size = 0.95F + 0.7F * StormFx.hash(c * 8.3F);
         float head = (age * (0.006F + 0.006F * h) + StormFx.hash(c * 1.7F)) % 1.35F;
         Vector3f right = new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a));

         for (int k = 0; k < 13; k++) {
            float t = head - k * size * 1.45F / ((float) (Math.PI / 2) * Math.max(8.0F, r));
            if (!(t < 0.02F) && !(t > 0.99F)) {
               float p = (1.0F - t) * (float) (Math.PI / 2);
               float cp = Mth.cos(p);
               float sp = Mth.sin(p);
               int step = (int)(age / 5.0F + c);
               int d = (int)(StormFx.hash(c * 11.3F + k + step * 0.37F) * 9.99F);
               Vector3f up = new Vector3f(-Mth.cos(a) * sp, cp, -Mth.sin(a) * sp);
               HermitGlyphs.digit(
                  add,
                  m,
                  Mth.cos(a) * cp * r * 0.98F,
                  sp * r * 0.98F,
                  Mth.sin(a) * cp * r * 0.98F,
                  right,
                  up,
                  size,
                  d,
                  k == 0 ? HermitDraw.WHITE : tone,
                  (k == 0 ? 1.0F : 0.75F * (1.0F - k / 13.0F)) * fade * Math.min(1.0F, t * 6.0F)
               );
            }
         }
      }

      for (int kx = 0; kx < 46; kx++) {
         float seed = kx * 5.77F;
         float a = StormFx.hash(seed) * (float) (Math.PI * 2) + age * 0.002F;
         float d = r * (0.12F + 0.75F * StormFx.hash(seed + 1.0F));
         float t = (age * 0.004F + StormFx.hash(seed + 2.0F)) % 1.0F;
         HermitDraw.digit(
            add,
            m,
            Mth.cos(a) * d,
            0.5F + t * 9.0F,
            Mth.sin(a) * d,
            cam,
            0.35F + 0.5F * StormFx.hash(seed + 3.0F),
            (int)(StormFx.hash(seed + 4.0F) * 10.0F + age / 40.0F),
            kx % 6 == 0 ? HermitDraw.GOLD : tone,
            0.7F * fade * Mth.sin(t * (float) Math.PI)
         );
      }

      if (collapsing) {
         StormFx.glowSprite(add, m, 0.0F, 1.2F, 0.0F, cam, 3.0F + 9.0F * fall, HermitDraw.WHITE, 0.5F * fall * fade);
      }
   }

   private static void solid(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, int k, float age, float r, float fade, float[] tone) {
      float seed = k * 7.31F;
      float a = k * 2.399F + age * 0.0025F;
      float d = r * (0.35F + 0.4F * StormFx.hash(seed));
      float size = 0.9F + 1.5F * StormFx.hash(seed + 1.0F);
      float y = 5.0F + r * 0.32F * StormFx.hash(seed + 2.0F) + Mth.sin(age * 0.03F + k) * 0.6F;
      solidAt(
         blend,
         add,
         m,
         cam,
         k % 3,
         new Vector3f(Mth.cos(a) * d, y, Mth.sin(a) * d),
         size,
         age * 0.012F + k,
         age * 0.017F + k * 2,
         fade,
         k % 4 == 1 ? HermitDraw.GOLD : tone
      );
   }

   private static void solidAt(
      VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, int shape, Vector3f at, float size, float pitch, float yaw, float fade, float[] tone
   ) {
      float[][] corners = SOLID_CORNERS[shape];
      Vector3f[] p = new Vector3f[corners.length];

      for (int i = 0; i < p.length; i++) {
         p[i] = new Vector3f(corners[i]).rotateX(pitch).rotateY(yaw).mul(size).add(at);
      }

      for (int[] face : SOLID_FACES[shape]) {
         Vector3f a = p[face[0]];
         Vector3f b = p[face[1]];
         Vector3f c = p[face[2]];
         Vector3f d = p[face[face.length - 1]];
         if (blend != null) {
            int dark = HermitDraw.argb(HermitDraw.INK, 0.55F * fade);
            int light = HermitDraw.argb(tone, 0.22F * fade);
            StormFx.quad(blend, m, a.x, a.y, a.z, dark, b.x, b.y, b.z, light, c.x, c.y, c.z, dark, d.x, d.y, d.z, light);
         }

         if (add != null) {
            for (int i = 0; i < face.length; i++) {
               Vector3f from = p[face[i]];
               Vector3f to = p[face[(i + 1) % face.length]];
               StarFx.line(add, m, from, to, cam, size * 0.2F, HermitDraw.argb(tone, 0.1F * fade), HermitDraw.argb(tone, 0.1F * fade));
               StarFx.line(add, m, from, to, cam, size * 0.045F, HermitDraw.argb(tone, 0.55F * fade), HermitDraw.argb(tone, 0.55F * fade));
            }
         }
      }
   }

   private static void hiddenArea(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 20.0F, 20.0F) * (localIs(f.ownerId()) ? 1.0F : 0.35F);
      float r = f.radius() * HermitDraw.easeOut(age / 20.0F);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      HermitDraw.sphere(blend, m, 0.0F, r, HermitDraw.SHADOW, 0.1F * fade, 0.04F * fade, 16, 40);
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      float ripple = age * 0.01F % 1.0F;
      HermitDraw.glowRing(add, m, 0.06F, r, 0.04F, HermitDraw.PALE, 0.3F * fade);
      HermitDraw.glowRing(
         add,
         m,
         ripple * r * 0.9F,
         Mth.sqrt(Math.max(0.0F, r * r - ripple * r * 0.9F * (ripple * r * 0.9F))),
         0.03F,
         HermitDraw.PALE,
         0.25F * fade * (1.0F - ripple)
      );

      for (int k = 0; k < 10; k++) {
         float a = k * (float) (Math.PI * 2) / 10.0F - age * 0.004F;
         HermitDraw.rune(add, m, Mth.cos(a) * r, 0.6F, Mth.sin(a) * r, cam, 0.5F, k + 300, HermitDraw.PALE, 0.3F * fade);
      }
   }

   private static void kingdom(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      FairyTaleWorld.draw(buffers, m, cam, age, life, f.radius());
   }

   private static void orb(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life, Vec3 origin, float partial) {
      float fade = HermitDraw.fadeInOut(age, life, 8.0F, 10.0F);
      Entity owner = entity(f.ownerId());
      Vector3f c = new Vector3f(0.0F, 1.2F, 0.0F);
      if (owner instanceof LivingEntity living) {
         Vec3 eye = living.getEyePosition(partial);
         Vec3 look = living.getViewVector(partial);
         Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 hand = eye.add(look.scale(0.7)).add(right.scale(0.25)).add(0.0, -0.35, 0.0);
         Vec3 rel = hand.subtract(origin);
         c.set((float)rel.x, (float)rel.y, (float)rel.z);
      }

      float pull = HermitDraw.easeOut(age / 30.0F);
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);

      for (int k = 0; k < 18; k++) {
         float t = (age * 0.03F + StormFx.hash(k * 2.7F)) % 1.0F;
         Vector3f from = HermitDraw.fibonacci(k, 18, f.radius() * 0.5F, age * 0.01F);
         Vector3f p = new Vector3f(from).lerp(c, t * t).add(Mth.sin(t * 8.0F + k) * 0.3F * (1.0F - t), 0.0F, Mth.cos(t * 8.0F + k) * 0.3F * (1.0F - t));
         HermitDraw.rune(
            add,
            m,
            p.x,
            p.y,
            p.z,
            cam,
            0.25F * (1.0F - t * 0.6F),
            k * 13 + (int)(age / 5.0F),
            HermitDraw.PALE,
            0.7F * fade * pull * Mth.sin(t * (float) Math.PI)
         );
      }

      StormFx.glowSprite(add, m, c.x, c.y, c.z, cam, 0.5F, HermitDraw.VIOLET, 0.45F * fade);
      StormFx.glowSprite(add, m, c.x, c.y, c.z, cam, 0.16F, HermitDraw.WHITE, 0.95F * fade);

      for (int k = 0; k < 6; k++) {
         Vector3f p = HermitDraw.fibonacci(k, 6, 0.2F, age * 0.15F).add(c);
         HermitDraw.rune(add, m, p.x, p.y, p.z, cam, 0.08F, k + (int)(age / 3.0F), HermitDraw.WHITE, 0.8F * fade);
      }
   }

   private static Vector3f torrentPoint(int k, int arms, float t, float r, float top) {
      float a = k % arms * (float) (Math.PI * 2) / arms + t * 2.6F + (StormFx.hash(k * 3.7F) - 0.5F) * 0.5F;
      float d = r * (0.03F + 0.97F * (float)Math.pow(t, 0.8));
      float y = Mth.lerp(HermitDraw.easeOut(t * 1.6F), top, 1.1F + 1.8F * StormFx.hash(k * 2.3F))
         + 1.3F * Mth.sin(t * (float) Math.PI) * StormFx.hash(k * 4.9F);
      return new Vector3f(Mth.cos(a) * d, y, Mth.sin(a) * d);
   }

   private static void openingEye(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      Entity target = entity(f.ownerId());
      float s = f.radius();
      float y = (target == null ? 1.8F : target.getBbHeight()) + 0.35F + s * 0.75F;
      float fade = HermitDraw.fadeInOut(age, life, 4.0F, 8.0F);
      boolean closing = f.data() == 2;
      float[] tone = f.data() == 1 ? HermitDraw.SKY : (f.data() == 3 ? HermitDraw.MAGENTA : HermitDraw.VIOLET);
      float open = closing
         ? 1.0F - Mth.clamp((age - 5.0F) / 6.0F, 0.0F, 0.97F)
         : Math.min(HermitDraw.easeOut((age - 3.0F) / 9.0F), 1.0F - Mth.clamp((age - life + 9.0F) / 7.0F, 0.0F, 1.0F));
      if (!closing && age > 13.0F && age < 16.0F) {
         open *= 0.25F + 0.25F * Math.abs(age - 14.5F);
      }

      Vector3f[] b = HermitDraw.facing(0.0F, y, 0.0F, cam);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      HermitDraw.eyeIn(blend, m, 0.0F, y, 0.0F, b[0], b[1], s, tone, fade, 0.7F * Mth.sin(age * 0.16F), 0.0F, Math.max(0.03F, open));
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      HermitDraw.eyeLight(add, m, 0.0F, y, 0.0F, b[0], b[1], s, tone, fade * (closing ? open : 1.0F), open, age);

      for (int k = 0; k < 16; k++) {
         float t = (age * 0.045F + StormFx.hash(k * 2.9F)) % 1.0F;
         float a = k * 2.399F + t * 1.4F;
         float d = s * (2.3F * (1.0F - t) + 0.1F);
         if (closing) {
            d = s * (0.3F + 2.0F * t);
         }

         float px = Mth.cos(a) * d;
         float py = Mth.sin(a) * d * 0.75F;
         HermitDraw.rune(
            add,
            m,
            b[0].x * px + b[1].x * py,
            y + b[0].y * px + b[1].y * py,
            b[0].z * px + b[1].z * py,
            cam,
            s * 0.24F,
            k * 17 + f.getId(),
            f.data() == 1 && k % 2 == 0 ? HermitDraw.WHITE : HermitDraw.PALE,
            0.8F * fade * Mth.sin(t * (float) Math.PI)
         );
      }
   }

   private static void eyeTorrent(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 3.0F, 12.0F);
      float r = f.radius();
      float great = 2.6F * HermitDraw.easeOut(age / 12.0F);
      float gy = 4.2F + 0.15F * Mth.sin(age * 0.2F);
      float open = Mth.clamp((age - 2.0F) / 8.0F, 0.0F, 1.0F) * (1.0F - Mth.clamp((age - 40.0F) / 10.0F, 0.0F, 1.0F));
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      Vector3f[] b = HermitDraw.facing(0.0F, gy, 0.0F, cam);
      HermitDraw.eyeIn(blend, m, 0.0F, gy, 0.0F, b[0], b[1], great, HermitDraw.VIOLET, fade, 0.5F * Mth.sin(age * 0.5F), 0.4F * Mth.cos(age * 0.37F), open);
      int arms = 6;
      int each = 14;
      int n = arms * each;
      Vector3f[] pos = new Vector3f[n];
      float[] morph = new float[n];
      float[] size = new float[n];

      for (int k = 0; k < n; k++) {
         float t = (age - 3.0F - k / arms * 2.4F - StormFx.hash(k * 1.9F) * 2.0F) / 26.0F;
         pos[k] = null;
         if (!(t <= 0.0F) && !(t >= 1.0F)) {
            pos[k] = torrentPoint(k, arms, t, r, gy);
            morph[k] = Mth.clamp((t - 0.62F) / 0.22F, 0.0F, 1.0F);
            size[k] = (0.25F + 0.75F * Math.min(1.0F, t * 4.0F)) * (0.42F + 0.34F * StormFx.hash(k * 5.3F));
            Vector3f way = torrentPoint(k, arms, Math.min(1.0F, t + 0.02F), r, gy).sub(pos[k]).normalize();
            Vector3f[] e = HermitDraw.facing(pos[k].x, pos[k].y, pos[k].z, cam);
            HermitDraw.eye(
               blend,
               m,
               pos[k].x,
               pos[k].y,
               pos[k].z,
               cam,
               size[k],
               k % 5 == 0 ? HermitDraw.MAGENTA : (k % 7 == 0 ? HermitDraw.GOLD : HermitDraw.VIOLET),
               fade * (1.0F - morph[k]),
               way.dot(e[0]),
               way.dot(e[1]),
               Mth.clamp(1.15F - morph[k], 0.0F, 1.0F) * (0.75F + 0.25F * Mth.sin(age * 0.5F + k * 2.1F))
            );
         }
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      HermitDraw.eyeLight(add, m, 0.0F, gy, 0.0F, b[0], b[1], great, HermitDraw.VIOLET, fade * open, open, age);

      for (int kx = 0; kx < n; kx++) {
         if (pos[kx] != null) {
            float t = (age - 3.0F - kx / arms * 2.4F - StormFx.hash(kx * 1.9F) * 2.0F) / 26.0F;
            Vector3f[] trail = new Vector3f[7];

            for (int i = 0; i < trail.length; i++) {
               trail[i] = torrentPoint(kx, arms, Math.max(0.0F, t - (trail.length - 1 - i) * 0.025F), r, gy);
            }

            StarFx.trail(add, m, trail, trail.length, cam, size[kx] * 0.7F, kx % 5 == 0 ? HermitDraw.MAGENTA : HermitDraw.VIOLET, 0.5F * fade * (1.0F - t));
            if (morph[kx] > 0.0F) {
               HermitDraw.rune(
                  add,
                  m,
                  pos[kx].x,
                  pos[kx].y,
                  pos[kx].z,
                  cam,
                  0.9F,
                  kx * 31 + (int)(age / 4.0F),
                  HermitDraw.PALE,
                  0.9F * fade * morph[kx] * (1.0F - Mth.clamp((t - 0.85F) / 0.15F, 0.0F, 1.0F))
               );
            }
         }
      }
   }

   private static void backup(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      if (localIs(f.ownerId())) {
         float fade = Mth.clamp(age / 20.0F, 0.0F, 1.0F) * 0.8F;
         VertexConsumer add = buffers.getBuffer(StarFx.ADD);
         Vector3f r = new Vector3f(1.0F, 0.0F, 0.0F);
         Vector3f u = new Vector3f(0.0F, 0.0F, 1.0F);
         float spin = age * 0.01F;
         Vector3f rr = new Vector3f(Mth.cos(spin), 0.0F, Mth.sin(spin));
         Vector3f uu = new Vector3f(-Mth.sin(spin), 0.0F, Mth.cos(spin));

         for (int k = 0; k < 6; k++) {
            float a0 = k * (float) (Math.PI * 2) / 6.0F;
            float a1 = (k + 2) * (float) (Math.PI * 2) / 6.0F;
            HermitDraw.stroke(
               add,
               m,
               0.0F,
               0.05F,
               0.0F,
               rr,
               uu,
               Mth.cos(a0) * 0.9F,
               Mth.sin(a0) * 0.9F,
               Mth.cos(a1) * 0.9F,
               Mth.sin(a1) * 0.9F,
               0.04F,
               HermitDraw.argb(HermitDraw.PALE, 0.5F * fade)
            );
         }

         HermitDraw.ringIn(add, m, 0.0F, 0.05F, 0.0F, r, u, 1.0F, 0.03F, HermitDraw.argb(HermitDraw.VIOLET, 0.5F * fade), 32);

         for (int k = 0; k < 8; k++) {
            float y = (age * 0.02F + k / 8.0F) % 1.0F * 2.5F;
            HermitDraw.rune(add, m, 0.0F, y + 0.2F, 0.0F, cam, 0.3F, f.data() * 17 + k, HermitDraw.PALE, 0.5F * fade * Mth.sin(y / 2.5F * (float) Math.PI));
         }

         HermitDraw.digit(add, m, 0.0F, 2.9F, 0.0F, cam, 0.35F, f.data() + 1, HermitDraw.PALE, 0.7F * fade);
      }
   }

   private static void plantedEye(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      if (localIs(f.ownerId()) || localHermit(4)) {
         Entity target = entity(f.targetId());
         float h = target == null ? 1.6F : target.getBbHeight() * 0.62F;
         float w = target == null ? 0.3F : target.getBbWidth() * 0.5F + 0.06F;
         float fade = HermitDraw.fadeInOut(age, life, 10.0F, 10.0F) * (localIs(f.ownerId()) ? 0.95F : 0.5F);
         Vector3f out = new Vector3f(cam.x, 0.0F, cam.z);
         if (out.lengthSquared() < 1.0E-4F) {
            out.set(0.0F, 0.0F, 1.0F);
         }

         out.normalize(w);
         float size = Mth.clamp(w * 0.55F, 0.14F, 0.6F);
         float blink = Mth.clamp(Math.abs(Mth.sin(age * 0.021F)) * 14.0F, 0.05F, 1.0F);
         Vector3f[] b = HermitDraw.facing(out.x, h, out.z, cam);
         VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);

         for (int k = 0; k < 9; k++) {
            float a = k * (float) (Math.PI * 2) / 9.0F + 0.3F;
            float px = Mth.cos(a) * size;
            float py = Mth.sin(a) * size * 0.6F;
            float bend = 0.0F;

            for (int i = 0; i < 5; i++) {
               bend += (StormFx.hash(k * 5.1F + i) - 0.5F) * 1.1F;
               float len = size * (0.34F - 0.04F * i) * (1.0F + 0.12F * Mth.sin(age * 0.08F - i));
               float nx = px + Mth.cos(a + bend) * len;
               float ny = py + Mth.sin(a + bend) * len;
               HermitDraw.stroke(
                  blend,
                  m,
                  out.x,
                  h,
                  out.z,
                  b[0],
                  b[1],
                  px,
                  py,
                  nx,
                  ny,
                  size * 0.1F * (1.0F - i * 0.18F),
                  HermitDraw.argb(HermitDraw.INK, 0.8F * fade * (1.0F - i * 0.15F))
               );
               px = nx;
               py = ny;
            }
         }

         HermitDraw.eyeIn(
            blend, m, out.x, h, out.z, b[0], b[1], size, HermitDraw.VIOLET, fade, 0.6F * Mth.sin(age * 0.03F), 0.3F * Mth.sin(age * 0.047F), blink
         );
         VertexConsumer add = buffers.getBuffer(StarFx.ADD);
         StormFx.glowSprite(add, m, out.x, h, out.z, cam, size * 2.4F, HermitDraw.VIOLET, (0.22F + 0.08F * Mth.sin(age * 0.1F)) * fade);
      }
   }

   private static void number(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 5.0F, 14.0F);
      int digit = f.data();
      float s = 0.4F + HermitDraw.easeOut(age / 10.0F) * f.radius() * 1.15F;
      float y = 1.4F + f.radius() * 0.5F;

      float[] tone = switch (digit) {
         case 0 -> new float[]{0.86F, 0.86F, 0.96F};
         case 1 -> HermitDraw.GOLD;
         case 2 -> HermitDraw.PALE;
         default -> HermitDraw.SKY;
      };
      Vector3f[] b = HermitDraw.facing(0.0F, y, 0.0F, cam);
      float sway = 0.55F * Mth.sin(age * 0.09F) + 1.8F * (1.0F - HermitDraw.easeOut(age / 12.0F));
      Vector3f r = new Vector3f(b[0]).mul(Mth.cos(sway)).add(new Vector3f(b[2]).mul(Mth.sin(sway)));
      Vector3f u = b[1];
      Vector3f n = new Vector3f(r).cross(u).normalize();
      if (n.dot(b[2]) < 0.0F) {
         n.negate();
      }

      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      int layers = 9;
      float depth = s * 0.13F;
      float pen = s * 0.09F;
      HermitGlyphs.plainDigit(blend, m, -n.x * depth, y - n.y * depth, -n.z * depth, r, u, s, pen * 1.5F, digit, HermitDraw.argb(HermitDraw.INK, 0.55F * fade));

      for (int k = 0; k < layers; k++) {
         float t = k / (layers - 1.0F);
         float at = (t * 2.0F - 1.0F) * depth;
         float lit = 0.24F + 0.3F * t;
         HermitGlyphs.plainDigit(
            blend, m, n.x * at, y + n.y * at, n.z * at, r, u, s, pen, digit, StormFx.argb(tone[0] * lit, tone[1] * lit * 0.92F, tone[2] * lit, fade)
         );
      }

      float front = depth * 1.05F;
      float sheen = 0.88F + 0.12F * Mth.sin(age * 0.25F);
      HermitGlyphs.plainDigit(
         blend,
         m,
         n.x * front,
         y + n.y * front,
         n.z * front,
         r,
         u,
         s,
         pen * 0.86F,
         digit,
         StormFx.argb(tone[0] * sheen, tone[1] * sheen, tone[2] * sheen, fade)
      );
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      HermitGlyphs.plainDigit(add, m, n.x * front, y + n.y * front, n.z * front, r, u, s, pen * 0.3F, digit, HermitDraw.argb(HermitDraw.WHITE, 0.6F * fade));
      StormFx.glowSprite(add, m, 0.0F, y, 0.0F, cam, s * 1.3F, tone, 0.2F * fade);
      float grow = HermitDraw.easeOut((age - 4.0F) / 14.0F);
      float turn = age * 0.05F;
      switch (digit) {
         case 0:
            for (int k = 0; k < 26; k++) {
               float t = (age * 0.03F + StormFx.hash(k * 3.3F)) % 1.0F;
               float a = k * 2.399F + t * 3.0F;
               float d = s * 1.5F * (1.0F - t);
               HermitDraw.digit(
                  add,
                  m,
                  b[0].x * Mth.cos(a) * d + u.x * Mth.sin(a) * d,
                  y + b[0].y * Mth.cos(a) * d + u.y * Mth.sin(a) * d,
                  b[0].z * Mth.cos(a) * d + u.z * Mth.sin(a) * d,
                  cam,
                  s * 0.13F * (1.0F - 0.6F * t),
                  k + (int)(age / 3.0F),
                  tone,
                  0.8F * fade * Mth.sin(t * (float) Math.PI)
               );
            }
            break;
         case 1:
            Vector3f lo = new Vector3f(0.0F, y - 9.0F * grow, 0.0F);
            Vector3f hi = new Vector3f(0.0F, y + 12.0F * grow, 0.0F);
            Vector3f mid = new Vector3f(0.0F, y, 0.0F);

            for (float w : new float[]{0.9F, 0.3F, 0.07F}) {
               int c = HermitDraw.argb(w < 0.1F ? HermitDraw.WHITE : HermitDraw.GOLD, (w > 0.5F ? 0.1F : (w > 0.1F ? 0.25F : 0.8F)) * fade);
               int none = HermitDraw.argb(HermitDraw.GOLD, 0.0F);
               StarFx.line(add, m, mid, hi, cam, w, c, none);
               StarFx.line(add, m, mid, lo, cam, w, c, none);
            }
            break;
         case 2:
            for (int side = -1; side <= 1; side += 2) {
               Vector3f[] arc = new Vector3f[18];

               for (int i = 0; i < arc.length; i++) {
                  float a = side * (0.5F + 2.1F * i / (arc.length - 1.0F)) + turn * side;
                  float d = s * (0.75F + 0.55F * grow);
                  arc[i] = new Vector3f(Mth.sin(a) * d, y + Mth.sin(turn * 1.3F + i * 0.12F) * s * 0.18F, Mth.cos(a) * d);
               }

               StarFx.trail(add, m, arc, arc.length, cam, s * 0.16F, side > 0 ? HermitDraw.PALE : HermitDraw.VIOLET, 0.85F * fade);
               Vector3f h = arc[arc.length - 1];
               StarFx.star(add, m, h.x, h.y, h.z, cam, s * 0.24F, side > 0 ? HermitDraw.PALE : HermitDraw.VIOLET, fade, age * 0.05F);
            }
            break;
         default:
            solidAt(null, add, m, cam, 0, new Vector3f(0.0F, y, 0.0F), s * 0.62F * (0.4F + 0.6F * grow), 0.6155F, turn, 0.75F * fade, tone);
      }
   }

   private static Vector3f at(Vector3f o, Vector3f u, Vector3f v, float a, float b) {
      return new Vector3f(o.x + u.x * a + v.x * b, o.y + u.y * a + v.y * b, o.z + u.z * a + v.z * b);
   }

   private static Vector3f[] pane(int face, Vector3f d, float top) {
      return switch (face) {
         case 0 -> new Vector3f[]{new Vector3f(-d.x, -d.y, -d.z), new Vector3f(d.x, -d.y, -d.z), new Vector3f(d.x, top, -d.z), new Vector3f(-d.x, top, -d.z)};
         case 1 -> new Vector3f[]{new Vector3f(d.x, -d.y, d.z), new Vector3f(-d.x, -d.y, d.z), new Vector3f(-d.x, top, d.z), new Vector3f(d.x, top, d.z)};
         case 2 -> new Vector3f[]{new Vector3f(-d.x, -d.y, d.z), new Vector3f(-d.x, -d.y, -d.z), new Vector3f(-d.x, top, -d.z), new Vector3f(-d.x, top, d.z)};
         case 3 -> new Vector3f[]{new Vector3f(d.x, -d.y, -d.z), new Vector3f(d.x, -d.y, d.z), new Vector3f(d.x, top, d.z), new Vector3f(d.x, top, -d.z)};
         case 4 -> new Vector3f[]{new Vector3f(-d.x, -d.y, -d.z), new Vector3f(d.x, -d.y, -d.z), new Vector3f(d.x, -d.y, d.z), new Vector3f(-d.x, -d.y, d.z)};
         default -> top < d.y - 0.01F
            ? null
            : new Vector3f[]{new Vector3f(-d.x, d.y, -d.z), new Vector3f(d.x, d.y, -d.z), new Vector3f(d.x, d.y, d.z), new Vector3f(-d.x, d.y, d.z)};
      };
   }

   private static void construct(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 6.0F, 15.0F);
      float build = HermitDraw.easeOut(age / 16.0F);
      Vector3f d = new Vector3f(f.dest()).add(0.01F, 0.01F, 0.01F);
      float top = Mth.lerp(build, -d.y, d.y);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);

      for (int face = 0; face < 6; face++) {
         Vector3f[] p = pane(face, d, top);
         if (p != null) {
            int low = HermitDraw.argb(new float[]{0.16F, 0.24F, 0.55F}, 0.38F * fade);
            int high = HermitDraw.argb(HermitDraw.SKY, 0.22F * fade);
            StormFx.quad(blend, m, p[0].x, p[0].y, p[0].z, low, p[1].x, p[1].y, p[1].z, low, p[2].x, p[2].y, p[2].z, high, p[3].x, p[3].y, p[3].z, high);
         }
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);

      for (int facex = 0; facex < 6; facex++) {
         Vector3f[] p = pane(facex, d, top);
         if (p != null) {
            for (int i = 0; i < 4; i++) {
               StarFx.line(
                  add, m, p[i], p[(i + 1) % 4], cam, 0.34F, HermitDraw.argb(HermitDraw.SKY, 0.12F * fade), HermitDraw.argb(HermitDraw.SKY, 0.12F * fade)
               );
               StarFx.line(
                  add, m, p[i], p[(i + 1) % 4], cam, 0.07F, HermitDraw.argb(HermitDraw.WHITE, 0.75F * fade), HermitDraw.argb(HermitDraw.WHITE, 0.75F * fade)
               );
            }

            Vector3f u = new Vector3f(p[1]).sub(p[0]);
            Vector3f v = new Vector3f(p[3]).sub(p[0]);
            float lu = u.length();
            float lv = v.length();
            if (!(lu < 0.4F) && !(lv < 0.4F)) {
               int nu = Math.max(1, Math.round(lu));
               int nv = Math.max(1, Math.round(lv));

               for (int i = 0; i < nu; i++) {
                  for (int k = 0; k < nv; k++) {
                     Vector3f a = at(p[0], u, v, (float)i / nu, (float)k / nv);
                     Vector3f b = at(p[0], u, v, (i + 1.0F) / nu, (float)k / nv);
                     Vector3f c = at(p[0], u, v, (i + 0.5F) / nu, (k + 1.0F) / nv);
                     float lit = 0.14F + 0.5F * Math.max(0.0F, Mth.sin((i + k * 0.7F + facex) * 0.9F - age * 0.12F));
                     int col = HermitDraw.argb(HermitDraw.SKY, lit * fade);
                     StarFx.line(add, m, a, b, cam, 0.03F, col, col);
                     StarFx.line(add, m, a, c, cam, 0.03F, col, col);
                     StarFx.line(add, m, b, c, cam, 0.03F, col, col);
                     if (StormFx.hash(i * 3.7F + k * 5.1F + facex * 9.3F) > 0.8F) {
                        Vector3f at = at(p[0], u, v, (i + 0.5F) / nu, (k + 0.4F) / nv);
                        HermitDraw.digit(add, m, at.x, at.y, at.z, cam, 0.34F, 3, HermitDraw.WHITE, (0.35F + lit) * fade);
                     }
                  }
               }
            }
         }
      }
   }

   private static void briefLuck(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 6.0F, 10.0F);
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      int n = 40;
      Vector3f[] pts = new Vector3f[n];
      float[] w = new float[n];
      int[] col = new int[n];
      float spin = age * 0.08F;

      for (int i = 0; i < n; i++) {
         float t = (float)i / (n - 1);
         float a = t * (float) (Math.PI * 2) * 0.95F + spin;
         pts[i] = new Vector3f(Mth.cos(a) * 1.1F, 1.0F + Mth.sin(a * 2.0F + spin) * 0.08F, Mth.sin(a) * 1.1F);
         w[i] = 0.05F + 0.12F * t;
         col[i] = HermitDraw.argb(HermitDraw.SILVER, (0.3F + 0.6F * t) * fade);
      }

      StormFx.ribbon(add, m, pts, n, cam, w, col);
      Vector3f head = pts[n - 1];
      StormFx.glowSprite(add, m, head.x, head.y, head.z, cam, 0.15F, HermitDraw.WHITE, 0.95F * fade);

      for (int k = 0; k < 14; k++) {
         float t = (age * 0.04F + StormFx.hash(k * 2.1F)) % 1.0F;
         float a = StormFx.hash(k * 5.3F) * (float) (Math.PI * 2);
         StarFx.star(
            add,
            m,
            Mth.cos(a) * 0.8F,
            0.2F + t * 2.2F,
            Mth.sin(a) * 0.8F,
            cam,
            0.12F,
            HermitDraw.LUCK,
            0.8F * fade * Mth.sin(t * (float) Math.PI),
            age * 0.05F + k
         );
      }
   }

   private static void prophecy(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 8.0F, 12.0F);
      float r = f.radius();
      boolean doom = r > 5.0F;
      float[] tone = doom ? new float[]{0.95F, 0.22F, 0.26F} : HermitDraw.VIOLET;
      float s = r * 0.42F;
      float y = 2.4F + s * 0.95F;
      float open = Math.min(HermitDraw.easeOut((age - 4.0F) / 14.0F), 1.0F - Mth.clamp((age - life + 12.0F) / 9.0F, 0.0F, 1.0F));
      Vector3f[] b = HermitDraw.facing(0.0F, y, 0.0F, cam);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      HermitDraw.eyeIn(
         blend, m, 0.0F, y, 0.0F, b[0], b[1], s, tone, 0.96F * fade, 0.35F * Mth.sin(age * 0.09F), 0.2F * Mth.sin(age * 0.06F), Math.max(0.03F, open)
      );
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      HermitDraw.eyeLight(add, m, 0.0F, y, 0.0F, b[0], b[1], s, tone, fade, open, age);
      int n = 54;
      Vector3f[] star = new Vector3f[n];

      for (int k = 0; k < n; k++) {
         star[k] = HermitDraw.fibonacci(k, n, r * (0.75F + 0.35F * StormFx.hash(k * 1.3F)), age * 0.004F).add(0.0F, 1.4F, 0.0F);
         StarFx.star(
            add,
            m,
            star[k].x,
            star[k].y,
            star[k].z,
            cam,
            0.1F + 0.12F * StormFx.hash(k * 2.2F),
            k % 6 == 0 ? tone : StarFx.STARLIGHT,
            fade * StarFx.twinkle(age, k),
            age * 0.01F + k
         );
      }

      for (int k = 0; k < n; k++) {
         int next = (k + (k % 3 == 0 ? 8 : 13)) % n;
         float drawn = Mth.clamp((age - 6.0F - k * 0.55F) / 8.0F, 0.0F, 1.0F);
         if (!(drawn <= 0.0F) && !(star[k].distance(star[next]) > r * 0.95F)) {
            StarFx.line(
               add,
               m,
               star[k],
               new Vector3f(star[k]).lerp(star[next], drawn),
               cam,
               0.035F,
               HermitDraw.argb(StarFx.PALE_VIOLET, 0.6F * fade),
               HermitDraw.argb(tone, 0.45F * fade)
            );
         }
      }

      int len = 48;

      for (int band = 0; band < 2; band++) {
         Vector3f[] pts = new Vector3f[len];
         float[] w = new float[len];
         int[] col = new int[len];

         for (int i = 0; i < len; i++) {
            float t = i / (len - 1.0F);
            float a = t * (float) (Math.PI * 2) * 1.1F + age * 0.04F + band * (float) Math.PI;
            pts[i] = new Vector3f(Mth.cos(a) * r * 0.8F, 0.4F + t * r * 0.8F, Mth.sin(a) * r * 0.8F);
            w[i] = 0.45F * Mth.sin(t * (float) Math.PI);
            col[i] = HermitDraw.argb(tone, 0.45F * fade * Mth.sin(t * (float) Math.PI));
         }

         StormFx.ribbon(add, m, pts, len, cam, w, col);
      }
   }

   private static void zero(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 6.0F, 15.0F);
      float r = f.radius() * HermitDraw.easeOut(age / 10.0F);
      float hy = 2.6F;
      float core = 1.5F * HermitDraw.easeOut(age / 12.0F) * (1.0F + 0.04F * Mth.sin(age * 0.3F));
      float[] pale = new float[]{0.88F, 0.88F, 1.0F};
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      HermitDraw.sphere(blend, m, 0.5F, r, HermitDraw.SHADOW, 0.34F * fade, 0.12F * fade, 28, 80);
      StormFx.glowDisc(blend, m, 0.0F, 0.07F, 0.0F, r, HermitDraw.SHADOW, 0.8F * fade);
      HermitDraw.sphere(blend, m, hy, core, new float[]{0.01F, 0.01F, 0.02F}, fade, fade, 12, 24);
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      Vector3f[] b = HermitDraw.facing(0.0F, hy, 0.0F, cam);

      for (int k = 0; k < 40; k++) {
         float a = k * (float) (Math.PI * 2) / 40.0F;
         float a1 = a + (float) (Math.PI / 20);
         float w0 = core * (0.1F + 0.1F * Math.max(0.0F, Mth.sin(a * 2.0F + age * 0.12F)));
         float w1 = core * (0.1F + 0.1F * Math.max(0.0F, Mth.sin(a1 * 2.0F + age * 0.12F)));
         int in = HermitDraw.argb(HermitDraw.WHITE, 0.95F * fade);
         int out = HermitDraw.argb(pale, 0.0F);
         HermitDraw.quadIn(
            add,
            m,
            0.0F,
            hy,
            0.0F,
            b[0],
            b[1],
            Mth.cos(a) * core,
            Mth.sin(a) * core,
            Mth.cos(a1) * core,
            Mth.sin(a1) * core,
            Mth.cos(a1) * (core + w1 * 3.0F),
            Mth.sin(a1) * (core + w1 * 3.0F),
            Mth.cos(a) * (core + w0 * 3.0F),
            Mth.sin(a) * (core + w0 * 3.0F),
            in,
            in,
            out,
            out
         );
      }

      for (int k = 0; k < 90; k++) {
         float t = (age * (0.01F + 0.006F * StormFx.hash(k * 7.7F)) + StormFx.hash(k * 3.1F)) % 1.0F;
         float a = k * 2.399F + t * t * 5.0F;
         float d = Mth.lerp(t * t, r * 0.97F, core * 0.9F);
         float y = Mth.lerp(t, 0.3F + 3.4F * StormFx.hash(k * 5.9F), hy);
         HermitDraw.digit(
            add,
            m,
            Mth.cos(a) * d,
            y,
            Mth.sin(a) * d,
            cam,
            0.55F * (1.0F - 0.6F * t * t),
            (int)(9.99F * (1.0F - t)),
            t > 0.85F ? HermitDraw.WHITE : pale,
            0.85F * fade * Math.min(1.0F, t * 6.0F) * Math.min(1.0F, (1.0F - t) * 8.0F)
         );
      }

      for (int k = 0; k < 10; k++) {
         Vector3f[] pts = new Vector3f[16];

         for (int i = 0; i < pts.length; i++) {
            float t = i / (pts.length - 1.0F);
            float a = k * (float) (Math.PI * 2) / 10.0F + age * 0.03F + t * t * 2.4F;
            float d = Mth.lerp(t, r * 0.95F, core);
            pts[i] = new Vector3f(Mth.cos(a) * d, Mth.lerp(t * t, 0.12F, hy), Mth.sin(a) * d);
         }

         StarFx.trail(add, m, pts, pts.length, cam, 0.16F, pale, 0.45F * fade);
      }
   }

   private static void pillarLock(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 4.0F, 10.0F);
      float r = f.radius();
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);

      for (int k = 0; k < 16; k++) {
         float a = k * (float) (Math.PI * 2) / 16.0F + age * 0.01F;
         Vector3f a0 = new Vector3f(Mth.cos(a) * r, 0.0F, Mth.sin(a) * r);
         Vector3f a1 = new Vector3f(Mth.cos(a) * r, 18.0F, Mth.sin(a) * r);
         StarFx.line(add, m, a0, a1, cam, 0.06F, HermitDraw.argb(StarFx.STARLIGHT, 0.5F * fade), HermitDraw.argb(StarFx.STARLIGHT, 0.0F));
      }

      for (int y = 0; y < 4; y++) {
         HermitDraw.glowRing(add, m, y * 3 + age * 0.08F % 3.0F, r, 0.04F, StarFx.STARLIGHT, 0.35F * fade);
      }
   }

   private static void beanstalk(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 10.0F, 20.0F);
      float r = f.radius();
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);

      for (int k = 0; k < 50; k++) {
         float t = (age * 0.01F + StormFx.hash(k * 3.9F)) % 1.0F;
         float a = StormFx.hash(k * 1.7F) * (float) (Math.PI * 2) + t * 2.0F;
         float d = Mth.sqrt(StormFx.hash(k * 2.3F)) * r;
         StormFx.glowSprite(
            add,
            m,
            Mth.cos(a) * d,
            t * 12.0F,
            Mth.sin(a) * d,
            cam,
            0.08F,
            k % 4 == 0 ? HermitDraw.GOLD : HermitDraw.LEAF,
            0.7F * fade * Mth.sin(t * (float) Math.PI)
         );
      }
   }

   private static void duckling(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 6.0F, 10.0F);
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);

      for (int k = 0; k < 20; k++) {
         float t = (age * 0.015F + StormFx.hash(k * 2.9F)) % 1.0F;
         float a = StormFx.hash(k * 4.4F) * (float) (Math.PI * 2) + age * 0.02F;
         float d = 1.0F + StormFx.hash(k) * 2.0F;
         float x = Mth.cos(a) * d;
         float y = 4.0F - t * 4.0F + Mth.sin(age * 0.1F + k) * 0.1F;
         float z = Mth.sin(a) * d;
         Vector3f[] b = HermitDraw.facing(x, y, z, cam);
         float sway = Mth.sin(age * 0.12F + k) * 0.6F;
         Vector3f r = new Vector3f(b[0]).mul(Mth.cos(sway)).add(new Vector3f(b[1]).mul(Mth.sin(sway)));
         Vector3f u = new Vector3f(b[1]).mul(Mth.cos(sway)).sub(new Vector3f(b[0]).mul(Mth.sin(sway)));
         HermitDraw.stroke(
            blend, m, x, y, z, r, u, -0.15F, 0.0F, 0.15F, 0.0F, 0.07F, HermitDraw.argb(HermitDraw.WHITE, 0.85F * fade * Mth.sin(t * (float) Math.PI))
         );
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      HermitDraw.glowRing(add, m, 0.1F, 2.2F, 0.06F, HermitDraw.WHITE, 0.4F * fade);
   }

   private static void card(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 10.0F, 10.0F);
      int rgb = f.data();
      float[] edge = new float[]{(rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F};
      float spin = age * 0.08F;
      Vector3f r = new Vector3f(Mth.cos(spin), 0.0F, Mth.sin(spin));
      Vector3f u = new Vector3f(0.0F, 1.0F, 0.0F);
      float y = 1.6F + HermitDraw.easeOut(age / 30.0F) * 0.6F;
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
      int face = HermitDraw.argb(new float[]{0.95F, 0.92F, 0.85F}, 0.8F * fade);
      quadIn(blend, m, 0.0F, y, 0.0F, r, u, -0.3F, -0.45F, 0.3F, -0.45F, 0.3F, 0.45F, -0.3F, 0.45F, face);
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);
      int ec = HermitDraw.argb(edge, 0.9F * fade);
      HermitDraw.stroke(add, m, 0.0F, y, 0.0F, r, u, -0.3F, -0.45F, 0.3F, -0.45F, 0.04F, ec);
      HermitDraw.stroke(add, m, 0.0F, y, 0.0F, r, u, 0.3F, -0.45F, 0.3F, 0.45F, 0.04F, ec);
      HermitDraw.stroke(add, m, 0.0F, y, 0.0F, r, u, 0.3F, 0.45F, -0.3F, 0.45F, 0.04F, ec);
      HermitDraw.stroke(add, m, 0.0F, y, 0.0F, r, u, -0.3F, 0.45F, -0.3F, -0.45F, 0.04F, ec);
      HermitDraw.runeIn(add, m, 0.0F, y, 0.0F, r, u, 0.35F, f.getId(), edge, 0.85F * fade);
      StormFx.glowSprite(add, m, 0.0F, y, 0.0F, cam, 1.2F, edge, 0.2F * fade);
   }

   private static void sleep(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 8.0F, 10.0F);
      Entity target = entity(f.targetId());
      float h = target == null ? 2.0F : target.getBbHeight() + 0.3F;
      VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);

      for (int k = 0; k < 10; k++) {
         float t = (age * 0.02F + k / 10.0F) % 1.0F;
         float a = k * 2.1F + age * 0.03F;
         float x = Mth.cos(a) * 0.5F;
         float y = h + 0.6F - t * 1.2F;
         float z = Mth.sin(a) * 0.5F;
         Vector3f[] b = HermitDraw.facing(x, y, z, cam);
         HermitDraw.stroke(
            blend,
            m,
            x,
            y,
            z,
            b[0],
            b[1],
            -0.06F,
            0.0F,
            0.06F,
            0.02F,
            0.08F,
            HermitDraw.argb(new float[]{0.85F, 0.15F, 0.3F}, 0.8F * fade * Mth.sin(t * (float) Math.PI))
         );
      }

      VertexConsumer add = buffers.getBuffer(StarFx.ADD);

      for (int k = 0; k < 3; k++) {
         float t = (age * 0.015F + k / 3.0F) % 1.0F;
         HermitDraw.rune(
            add, m, 0.3F * k - 0.3F, h + t * 1.0F, 0.0F, cam, 0.2F + 0.1F * t, 1500 + k, HermitDraw.PINK, 0.7F * fade * Mth.sin(t * (float) Math.PI)
         );
      }
   }

   private static void knowledgeStorm(HermitFieldEntity f, MultiBufferSource buffers, Matrix4f m, Vector3f cam, float age, float life) {
      float fade = HermitDraw.fadeInOut(age, life, 6.0F, 8.0F);
      float r = f.radius();
      VertexConsumer add = buffers.getBuffer(StarFx.ADD);

      for (int k = 0; k < 40; k++) {
         float a = k * 2.399F + age * (0.03F + 0.02F * StormFx.hash(k));
         float d = r * (0.3F + 0.7F * StormFx.hash(k * 2.7F));
         float y = 0.5F + StormFx.hash(k * 6.1F) * 4.0F + Mth.sin(age * 0.05F + k) * 0.3F;
         HermitDraw.rune(add, m, Mth.cos(a) * d, y, Mth.sin(a) * d, cam, 0.35F, k + (int)(age / 8.0F), HermitDraw.PALE, 0.45F * fade);
      }
   }

   private static void quadIn(
      VertexConsumer c,
      Matrix4f m,
      float x,
      float y,
      float z,
      Vector3f r,
      Vector3f u,
      float ax,
      float ay,
      float bx,
      float by,
      float cx,
      float cy,
      float dx,
      float dy,
      int col
   ) {
      StormFx.quad(
         c,
         m,
         x + r.x * ax + u.x * ay,
         y + r.y * ax + u.y * ay,
         z + r.z * ax + u.z * ay,
         col,
         x + r.x * bx + u.x * by,
         y + r.y * bx + u.y * by,
         z + r.z * bx + u.z * by,
         col,
         x + r.x * cx + u.x * cy,
         y + r.y * cx + u.y * cy,
         z + r.z * cx + u.z * cy,
         col,
         x + r.x * dx + u.x * dy,
         y + r.y * dx + u.y * dy,
         z + r.z * dx + u.z * dy,
         col
      );
   }
}
