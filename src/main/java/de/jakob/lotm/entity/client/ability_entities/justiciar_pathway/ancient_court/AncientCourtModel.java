package de.jakob.lotm.entity.client.ability_entities.justiciar_pathway.ancient_court;

import java.util.ArrayList;
import java.util.List;

final class AncientCourtModel {
   static final float RADIUS = 25.0F;
   private static final float MITRE = (float)Math.tan(Math.PI / 8);
   private static final float APOTHEM = 25.0F * (float)Math.cos(Math.PI / 8);
   private static final float HALF_SIDE = APOTHEM * MITRE;
   private static final float FOOTING = -8.0F;
   private static final float COLUMN = 23.0F;
   private static final float TOP = 27.2F;
   private static final float CROWN = 44.0F;
   private static final float FLOOR = 0.05F;
   private static final float CROWN_RADIUS = 4.5F;
   private static final int STEPS = 5;

   private AncientCourtModel() {
   }

   static List<AncientCourtModel.Part> build() {
      List<AncientCourtModel.Part> parts = new ArrayList<>();
      parts.add(floor());

      for (int i = 0; i < 8; i++) {
         float a = (float)((Math.PI / 4) * i);
         float x = (float)Math.sin(a) * APOTHEM;
         float z = (float)Math.cos(a) * APOTHEM;
         parts.add(side(i, x, z, a));
         float c = a + (float) (Math.PI / 8);
         parts.add(column((float)Math.sin(c) * 25.0F, (float)Math.cos(c) * 25.0F, c, 4 + 2 * Math.abs(4 - i)));
         parts.add(brazier((float)Math.sin(c) * 13.0F, (float)Math.cos(c) * 13.0F));
      }

      parts.add(throne());
      parts.add(stand(-1));
      parts.add(stand(1));
      parts.add(vault());
      parts.add(sword());
      return parts;
   }

   private static AncientCourtModel.Part floor() {
      AncientCourtModel.Part p = new AncientCourtModel.Part(0.0F, 0.0F, 0.0F);
      float k = 4.0F;

      for (int i = 0; i < 8; i++) {
         double a = (Math.PI / 4) * i - (Math.PI / 8);
         double b = a + (Math.PI / 4);
         float ax = (float)Math.sin(a) * 25.0F;
         float az = (float)Math.cos(a) * 25.0F;
         float bx = (float)Math.sin(b) * 25.0F;
         float bz = (float)Math.cos(b) * 25.0F;
         p.quad(
            AncientCourtModel.Material.FLOOR,
            new float[][]{{0.0F, 0.05F, 0.0F}, {ax, 0.05F, az}, {bx, 0.05F, bz}, {bx, 0.05F, bz}},
            new float[][]{{0.0F, 0.0F}, {ax / k, az / k}, {bx / k, bz / k}, {bx / k, bz / k}},
            0.0F,
            1.0F,
            0.0F
         );
      }

      carpet(p, 0.08F, 23.6F, 0.08F, stepFront(0));
      return p;
   }

   private static void carpet(AncientCourtModel.Part p, float y0, float z0, float y1, float z1) {
      float l0 = (y0 - z0) / 4.0F;
      float l1 = (y1 - z1) / 4.0F;
      p.quad(
         AncientCourtModel.Material.CARPET,
         new float[][]{{-2.0F, y0, z0}, {2.0F, y0, z0}, {2.0F, y1, z1}, {-2.0F, y1, z1}},
         new float[][]{{0.0F, l0}, {1.0F, l0}, {1.0F, l1}, {0.0F, l1}},
         0.0F,
         y0 == y1 ? 1.0F : 0.0F,
         y0 == y1 ? 0.0F : 1.0F
      );
   }

   private static AncientCourtModel.Part column(float x, float z, float yaw, float delay) {
      AncientCourtModel.Part p = new AncientCourtModel.Part(x * 0.9F, z * 0.9F, delay).at(x, z, yaw);
      p.box(AncientCourtModel.Material.STONE, -2.2F, -8.0F, -2.2F, 2.2F, 1.2F, 2.2F);
      p.box(AncientCourtModel.Material.DARK, -2.0F, 1.2F, -2.0F, 2.0F, 1.5F, 2.0F);
      p.drum(AncientCourtModel.Material.MARBLE, 1.95F, 1.7F, 1.5F, 2.1F, 20, true);
      p.drum(AncientCourtModel.Material.GOLD, 1.62F, 1.62F, 2.1F, 2.4F, 20, true);
      p.drum(AncientCourtModel.Material.MARBLE, 1.45F, 1.2F, 2.4F, 20.6F, 20, false);
      p.drum(AncientCourtModel.Material.GOLD, 1.36F, 1.36F, 20.3F, 20.65F, 20, true);
      p.drum(AncientCourtModel.Material.MARBLE, 1.25F, 1.5F, 20.65F, 21.4F, 20, false);
      p.drum(AncientCourtModel.Material.GOLD, 1.5F, 2.1F, 21.4F, 22.3F, 20, true);
      p.box(AncientCourtModel.Material.STONE, -2.2F, 22.3F, -2.2F, 2.2F, 23.0F, 2.2F);
      p.box(AncientCourtModel.Material.STONE, -1.5F, 27.2F, -1.5F, 1.5F, 29.400002F, 1.5F);
      p.box(AncientCourtModel.Material.GOLD, -1.7F, 29.400002F, -1.7F, 1.7F, 29.7F, 1.7F);
      p.drum(AncientCourtModel.Material.MARBLE, 1.2F, 0.2F, 29.7F, 35.7F, 8, false);
      p.drum(AncientCourtModel.Material.GOLD, 0.2F, 0.5F, 35.5F, 36.0F, 8, false);
      return p.drum(AncientCourtModel.Material.GOLD, 0.5F, 0.02F, 36.0F, 37.4F, 8, false);
   }

   private static AncientCourtModel.Part side(int i, float x, float z, float yaw) {
      AncientCourtModel.Part p = new AncientCourtModel.Part(x * 0.9F, z * 0.9F, 2 * Math.abs(4 - i)).at(x, z, yaw);
      p.mitred(AncientCourtModel.Material.STONE, APOTHEM, 23.0F, 23.8F, -1.6F, 1.6F);
      p.mitred(AncientCourtModel.Material.GOLD, APOTHEM, 23.8F, 24.0F, -1.7F, 1.7F);
      p.mitred(AncientCourtModel.Material.FRIEZE, APOTHEM, 24.0F, 26.0F, -1.5F, 1.5F);
      p.mitred(AncientCourtModel.Material.STONE, APOTHEM, 26.0F, 26.9F, -2.1F, 2.1F);
      p.mitred(AncientCourtModel.Material.GOLD, APOTHEM, 26.9F, 27.2F, -2.3F, 2.3F);
      float in = HALF_SIDE - 1.9F;
      if (i == 0 || i == 4) {
         pediment(p);
      }

      if (i == 0) {
         return p;
      } else if (i == 4) {
         p.box(AncientCourtModel.Material.STONE, -in, -8.0F, -0.6F, in, 23.0F, 0.6F);
         p.box(AncientCourtModel.Material.DARK, -in, 0.0F, -0.9F, in, 1.6F, 0.9F);
         p.box(AncientCourtModel.Material.GOLD, -in, 1.6F, -0.8F, in, 1.8F, 0.8F);

         for (int s = -1; s <= 1; s += 2) {
            p.cloth(s * 5.4F - 1.5F, 3.5F, s * 5.4F + 1.5F, 13.5F, -0.75F, -1);
            p.box(AncientCourtModel.Material.GOLD, s * 5.4F - 1.8F, 13.4F, -0.95F, s * 5.4F + 1.8F, 13.7F, -0.6F);
         }

         return scales(p, 12.4F, 1.12F, -0.6F, -1);
      } else {
         p.box(AncientCourtModel.Material.STONE, -in, -8.0F, -0.8F, in, 0.7F, 0.8F);
         p.box(AncientCourtModel.Material.STONE, -in, 0.7F, -0.45F, in, 3.2F, 0.45F);
         p.box(AncientCourtModel.Material.GOLD, -in, 3.2F, -0.55F, in, 3.4F, 0.55F);
         p.box(AncientCourtModel.Material.STONE, -in, 3.4F, -0.7F, in, 3.9F, 0.7F);

         for (int s = -1; s <= 1; s += 2) {
            p.at(x + s * 3.4F * (float)Math.cos(yaw), z - s * 3.4F * (float)Math.sin(yaw), yaw);
            p.box(AncientCourtModel.Material.STONE, -1.1F, -8.0F, -1.1F, 1.1F, 4.3F, 1.1F);
            p.drum(AncientCourtModel.Material.MARBLE, 1.0F, 0.85F, 4.3F, 4.7F, 14, true);
            p.drum(AncientCourtModel.Material.MARBLE, 0.75F, 0.62F, 4.7F, 21.6F, 14, false);
            p.drum(AncientCourtModel.Material.GOLD, 0.7F, 1.05F, 21.6F, 22.5F, 14, true);
            p.box(AncientCourtModel.Material.STONE, -1.1F, 22.5F, -1.1F, 1.1F, 23.0F, 1.1F);
         }

         p.at(x, z, yaw).cloth(-2.0F, 8.4F, 2.0F, 21.9F, 0.0F, -1);
         return p.box(AncientCourtModel.Material.GOLD, -2.6F, 21.8F, -0.14F, 2.6F, 22.1F, 0.14F);
      }
   }

   private static void pediment(AncientCourtModel.Part p) {
      float w = HALF_SIDE + 0.3F;
      float h = 6.2F;
      float y = 27.2F;

      for (int s = -1; s <= 1; s += 2) {
         float z = s * 1.4F;
         p.quad(
            AncientCourtModel.Material.STONE,
            new float[][]{{-w, y, z}, {w, y, z}, {0.0F, y + h, z}, {0.0F, y + h, z}},
            new float[][]{{-w / 2.0F, -y / 2.0F}, {w / 2.0F, -y / 2.0F}, {0.0F, -(y + h) / 2.0F}, {0.0F, -(y + h) / 2.0F}},
            0.0F,
            0.0F,
            (float)s
         );
         scales(p, y + 0.5F, 0.5F, z, s);
         p.bar(AncientCourtModel.Material.STONE, s * (w + 0.7F), y + 0.1F, 0.0F, y + h + 0.5F, -2.0F, 2.0F, 0.4F);
         p.bar(AncientCourtModel.Material.GOLD, s * (w + 1.1F), y + 0.45F, 0.0F, y + h + 1.1F, -2.2F, 2.2F, 0.14F);
      }

      p.box(AncientCourtModel.Material.STONE, -0.9F, y + h, -0.9F, 0.9F, y + h + 2.0F, 0.9F);
      p.drum(AncientCourtModel.Material.GOLD, 0.7F, 0.05F, y + h + 2.0F, y + h + 5.5F, 8, false);
   }

   private static AncientCourtModel.Part scales(AncientCourtModel.Part p, float y, float k, float z, int out) {
      gild(p, -0.3F, y, 0.3F, y + 7.6F * k, z, out, 0.35F * k);
      gild(p, -1.1F * k, y + 5.4F * k, 1.1F * k, y + 5.9F * k, z, out, 0.45F * k);
      gild(p, -0.5F * k, y + 7.6F * k, 0.5F * k, y + 8.4F * k, z, out, 0.5F * k);

      for (int s = -1; s <= 1; s += 2) {
         float x = s * 4.2F * k;
         float d = 0.3F * k;
         float z0 = Math.min(z, z + out * d);
         float z1 = Math.max(z, z + out * d);
         p.bar(AncientCourtModel.Material.GOLD, 0.0F, y + 6.6F * k, x, y + 6.1F * k, z0, z1, 0.19F * k);

         for (int q = -1; q <= 1; q += 2) {
            p.bar(AncientCourtModel.Material.GOLD, x, y + 6.1F * k, x + q * 1.35F * k, y + 2.6F * k, z0, z1, 0.06F * k);
         }

         gild(p, x - 1.6F * k, y + 2.3F * k, x + 1.6F * k, y + 2.6F * k, z, out, 0.6F * k);
         gild(p, x - 1.0F * k, y + 1.9F * k, x + 1.0F * k, y + 2.3F * k, z, out, 0.45F * k);
      }

      return p;
   }

   private static void gild(AncientCourtModel.Part p, float x0, float y0, float x1, float y1, float z, int out, float depth) {
      p.box(AncientCourtModel.Material.GOLD, x0, y0, Math.min(z, z + out * depth), x1, y1, Math.max(z, z + out * depth));
   }

   private static float stepFront(int i) {
      return -12.9F - i * 0.75F;
   }

   private static AncientCourtModel.Part throne() {
      AncientCourtModel.Part p = new AncientCourtModel.Part(0.0F, -17.0F, 10.0F);
      float y = 2.5F;

      for (int i = 0; i < 5; i++) {
         float w = 9.4F - i * 0.7F;
         float h = 0.5F + i * 0.5F;
         float z = stepFront(i);
         p.box(AncientCourtModel.Material.STONE, -w, i == 0 ? -1.0F : i * 0.5F, -22.0F, w, h - 0.12F, z);
         p.box(AncientCourtModel.Material.GOLD, -w - 0.05F, h - 0.12F, -22.0F, w + 0.05F, h, z + 0.05F);
         carpet(p, h - 0.5F + 0.03F, z + 0.08F, h + 0.03F, z + 0.08F);
         carpet(p, h + 0.03F, z + 0.08F, h + 0.03F, i == 4 ? -16.6F : stepFront(i + 1) + 0.08F);
      }

      p.box(AncientCourtModel.Material.DARK, -5.2F, y, -17.8F, 5.2F, y + 2.3F, -16.6F);
      p.box(AncientCourtModel.Material.GOLD, -5.3F, y + 0.3F, -17.0F, 5.3F, y + 0.5F, -16.53F);

      for (int i = -3; i <= 3; i++) {
         p.box(AncientCourtModel.Material.GOLD, i * 1.65F - 0.1F, y + 0.5F, -17.0F, i * 1.65F + 0.1F, y + 2.3F, -16.53F);
      }

      p.box(AncientCourtModel.Material.DARK, -5.6F, y + 2.3F, -18.1F, 5.6F, y + 2.6F, -16.2F);
      p.box(AncientCourtModel.Material.GOLD, -5.7F, y + 2.6F, -18.2F, 5.7F, y + 2.7F, -16.1F);
      p.box(AncientCourtModel.Material.DARK, -1.6F, y, -20.8F, 1.6F, y + 1.8F, -18.9F);
      p.box(AncientCourtModel.Material.DARK, -2.3F, y, -21.6F, 2.3F, y + 8.4F, -20.8F);
      p.box(AncientCourtModel.Material.DARK, -1.5F, y + 8.4F, -21.6F, 1.5F, y + 9.6F, -20.8F);
      p.box(AncientCourtModel.Material.GOLD, -1.65F, y + 9.6F, -21.7F, 1.65F, y + 9.85F, -20.7F);
      p.cloth(-1.3F, y + 2.0F, 1.3F, y + 8.0F, -20.74F, 1);

      for (int s = -1; s <= 1; s += 2) {
         p.box(AncientCourtModel.Material.DARK, s * 5.7F - 0.6F, y, -19.6F, s * 5.7F + 0.6F, y + 2.7F, -16.6F);
         p.box(AncientCourtModel.Material.DARK, s * 1.95F - 0.35F, y, -20.9F, s * 1.95F + 0.35F, y + 3.0F, -18.6F);
         p.box(AncientCourtModel.Material.GOLD, s * 1.95F - 0.4F, y + 3.0F, -20.9F, s * 1.95F + 0.4F, y + 3.2F, -18.5F);
         p.box(AncientCourtModel.Material.GOLD, s * 2.15F - 0.25F, y, -21.0F, s * 2.15F + 0.25F, y + 8.4F, -20.7F);
         p.box(AncientCourtModel.Material.GOLD, s * 1.95F - 0.45F, y + 8.4F, -21.7F, s * 1.95F + 0.45F, y + 8.7F, -20.7F);
         p.box(AncientCourtModel.Material.GOLD, s * 1.95F - 0.2F, y + 8.7F, -21.4F, s * 1.95F + 0.2F, y + 10.6F, -21.0F);

         for (int q = 0; q < 3; q++) {
            p.bar(AncientCourtModel.Material.GOLD, s * (0.3F + q * 0.5F), y + 9.8F, s * (0.6F + q * 1.1F), y + 12.2F - q * 0.7F, -21.4F, -21.1F, 0.1F);
         }
      }

      return p.box(AncientCourtModel.Material.GOLD, -0.14F, y + 9.8F, -21.4F, 0.14F, y + 12.9F, -21.1F);
   }

   private static AncientCourtModel.Part stand(int s) {
      AncientCourtModel.Part p = new AncientCourtModel.Part(s * 18.5F, 0.0F, 14.0F);

      for (int i = 0; i < 4; i++) {
         float a = s * (15.6F + i * 1.5F);
         float b = s * 21.7F;
         float x0 = Math.min(a, b);
         float x1 = Math.max(a, b);
         p.box(AncientCourtModel.Material.STONE, x0, i == 0 ? -1.0F : i * 0.8F, -7.5F, x1, 0.68F + i * 0.8F, 7.5F);
         p.box(AncientCourtModel.Material.DARK, x0 - 0.06F, 0.68F + i * 0.8F, -7.5F, x1 + 0.06F, 0.8F + i * 0.8F, 7.5F);
      }

      float x0 = Math.min(s * 15.2F, s * 21.8F);
      float x1 = Math.max(s * 15.2F, s * 21.8F);

      for (int e = -1; e <= 1; e += 2) {
         p.box(AncientCourtModel.Material.STONE, x0, -1.0F, e * 7.9F - 0.4F, x1, 3.9F, e * 7.9F + 0.4F);
         p.box(AncientCourtModel.Material.GOLD, x0 - 0.06F, 3.9F, e * 7.9F - 0.46F, x1 + 0.06F, 4.05F, e * 7.9F + 0.46F);
      }

      return p;
   }

   private static AncientCourtModel.Part brazier(float x, float z) {
      AncientCourtModel.Part p = new AncientCourtModel.Part(x, z, 20.0F).at(x, z, 0.0F);
      p.drum(AncientCourtModel.Material.DARK, 0.9F, 0.8F, -1.0F, 0.4F, 8, true);
      p.drum(AncientCourtModel.Material.MARBLE, 0.45F, 0.35F, 0.4F, 2.3F, 8, false);
      p.drum(AncientCourtModel.Material.GOLD, 0.35F, 1.1F, 2.3F, 3.0F, 12, false);
      p.drum(AncientCourtModel.Material.GOLD, 1.1F, 1.2F, 3.0F, 3.2F, 12, false);
      return p.drum(AncientCourtModel.Material.DARK, 0.3F, 1.1F, 2.6F, 3.05F, 12, true);
   }

   private static AncientCourtModel.Part vault() {
      AncientCourtModel.Part p = new AncientCourtModel.Part(0.0F, 0.0F, 40.0F, true);
      int n = 10;
      float[] r = new float[n + 1];
      float[] y = new float[n + 1];

      for (int k = 0; k <= n; k++) {
         double t = (Math.PI / 2) * k / n;
         r[k] = 4.5F + 19.3F * (float)Math.cos(t);
         y[k] = 27.2F + 16.8F * (float)Math.sin(t);
      }

      for (int k = 0; k < n; k++) {
         for (int i = 0; i < 8; i++) {
            float c = (float)((Math.PI / 4) * i + (Math.PI / 8));
            p.at(0.0F, 0.0F, c).rib(AncientCourtModel.Material.STONE, r[k], y[k], r[k + 1], y[k + 1], 1.15F, 1.9F);
            p.rib(AncientCourtModel.Material.GOLD, r[k] - 0.02F, y[k] - 0.12F, r[k + 1] - 0.02F, y[k + 1] - 0.12F, 0.45F, 0.14F);
         }

         if (k == 4) {
            for (int i = 0; i < 8; i++) {
               float a = (float)((Math.PI / 4) * i);
               float d = r[k + 1] * (float)Math.cos(Math.PI / 8);
               p.at((float)Math.sin(a) * d, (float)Math.cos(a) * d, a)
                  .mitred(AncientCourtModel.Material.GOLD, d, y[k + 1] + 0.2F, y[k + 1] + 1.1F, -0.45F, 0.45F);
            }
         }
      }

      float d = 4.5F * (float)Math.cos(Math.PI / 8);

      for (int i = 0; i < 8; i++) {
         float a = (float)((Math.PI / 4) * i);
         p.at((float)Math.sin(a) * d, (float)Math.cos(a) * d, a);
         p.mitred(AncientCourtModel.Material.GOLD, d, 43.7F, 44.3F, -1.1F, 0.9F)
            .mitred(AncientCourtModel.Material.STONE, d, 44.3F, 46.4F, -0.9F, 0.7F)
            .mitred(AncientCourtModel.Material.GOLD, d, 46.4F, 46.8F, -1.1F, 1.0F);
      }

      p.at(0.0F, 0.0F, 0.0F).box(AncientCourtModel.Material.GOLD, -d, 44.3F, -0.3F, d, 44.9F, 0.3F);
      return p.box(AncientCourtModel.Material.GOLD, -0.29F, 44.31F, -d, 0.29F, 44.89F, d);
   }

   private static AncientCourtModel.Part sword() {
      AncientCourtModel.Part p = new AncientCourtModel.Part(0.0F, 0.0F, 78.0F, true);
      float g = 38.5F;
      float point = g - 17.0F;
      p.box(AncientCourtModel.Material.GOLD, -0.12F, g + 4.6F, -0.12F, 0.12F, 44.4F, 0.12F);
      p.drum(AncientCourtModel.Material.GOLD, 0.3F, 0.75F, g + 3.8F, g + 4.3F, 8, false)
         .drum(AncientCourtModel.Material.GOLD, 0.75F, 0.2F, g + 4.3F, g + 4.9F, 8, false);
      p.drum(AncientCourtModel.Material.DARK, 0.36F, 0.36F, g + 0.5F, g + 3.9F, 8, false);
      p.box(AncientCourtModel.Material.GOLD, -3.4F, g - 0.1F, -0.4F, 3.4F, g + 0.6F, 0.4F);

      for (int s = -1; s <= 1; s += 2) {
         p.box(AncientCourtModel.Material.GOLD, s * 3.4F - 0.45F, g - 0.6F, -0.5F, s * 3.4F + 0.45F, g + 0.7F, 0.5F);
      }

      p.box(AncientCourtModel.Material.GOLD, -1.5F, g - 1.0F, -0.42F, 1.5F, g - 0.1F, 0.42F);
      float[][] cut = new float[][]{{g - 1.0F, 1.3F}, {g - 5.0F, 1.2F}, {g - 9.5F, 1.08F}, {g - 14.0F, 0.95F}, {point, 0.0F}};

      for (int k = 0; k < cut.length - 1; k++) {
         float y0 = cut[k][0];
         float y1 = cut[k + 1][0];
         float w0 = cut[k][1];
         float w1 = cut[k + 1][1];

         for (int s = -1; s <= 1; s += 2) {
            for (int f = -1; f <= 1; f += 2) {
               p.quad(
                  AncientCourtModel.Material.STEEL,
                  new float[][]{{0.0F, y0, f * w0 * 0.24F}, {s * w0, y0, 0.0F}, {s * w1, y1, 0.0F}, {0.0F, y1, f * w1 * 0.24F}},
                  new float[][]{{0.0F, -y0}, {0.99F, -y0}, {0.99F, -y1}, {0.0F, -y1}},
                  s * 0.23F,
                  0.0F,
                  f * 0.97F
               );
            }
         }
      }

      return p;
   }

   static enum Material {
      STONE,
      FLOOR,
      GOLD,
      MARBLE,
      DARK,
      FRIEZE,
      BANNER,
      CARPET,
      STEEL;
   }

   static final class Part {
      final float x;
      final float z;
      final float delay;
      final boolean assembled;
      float height;
      final List<AncientCourtModel.Quad> quads = new ArrayList<>();
      private float yaw;
      private float ox;
      private float oz;

      Part(float x, float z, float delay, boolean assembled) {
         this.x = x;
         this.z = z;
         this.delay = delay;
         this.assembled = assembled;
      }

      Part(float x, float z, float delay) {
         this(x, z, delay, false);
      }

      AncientCourtModel.Part at(float ox, float oz, float yaw) {
         this.ox = ox;
         this.oz = oz;
         this.yaw = yaw;
         return this;
      }

      private void quad(AncientCourtModel.Material m, float[][] p, float[][] uv, float nx, float ny, float nz) {
         float c = (float)Math.cos(this.yaw);
         float s = (float)Math.sin(this.yaw);
         float[] d = new float[23];

         for (int i = 0; i < 4; i++) {
            d[i * 5] = this.ox + p[i][0] * c + p[i][2] * s;
            d[i * 5 + 1] = p[i][1];
            this.height = Math.max(this.height, p[i][1] + 0.1F);
            d[i * 5 + 2] = this.oz - p[i][0] * s + p[i][2] * c;
            d[i * 5 + 3] = uv[i][0];
            d[i * 5 + 4] = uv[i][1];
         }

         d[20] = nx * c + nz * s;
         d[21] = ny;
         d[22] = -nx * s + nz * c;
         this.quads.add(new AncientCourtModel.Quad(m, d));
      }

      AncientCourtModel.Part box(AncientCourtModel.Material m, float x0, float y0, float z0, float x1, float y1, float z1) {
         float k = scale(m);
         float[][] side = new float[][]{{x0 / k, -y0 / k}, {x1 / k, -y0 / k}, {x1 / k, -y1 / k}, {x0 / k, -y1 / k}};
         float[][] end = new float[][]{{z0 / k, -y0 / k}, {z1 / k, -y0 / k}, {z1 / k, -y1 / k}, {z0 / k, -y1 / k}};
         float[][] flat = new float[][]{{x0 / k, z0 / k}, {x1 / k, z0 / k}, {x1 / k, z1 / k}, {x0 / k, z1 / k}};
         this.quad(m, new float[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}}, side, 0.0F, 0.0F, 1.0F);
         this.quad(m, new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}}, side, 0.0F, 0.0F, -1.0F);
         this.quad(m, new float[][]{{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}}, end, 1.0F, 0.0F, 0.0F);
         this.quad(m, new float[][]{{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}}, end, -1.0F, 0.0F, 0.0F);
         this.quad(m, new float[][]{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}, flat, 0.0F, 1.0F, 0.0F);
         if (y0 > 0.0F) {
            this.quad(m, new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}}, flat, 0.0F, -1.0F, 0.0F);
         }

         return this;
      }

      AncientCourtModel.Part drum(AncientCourtModel.Material m, float r0, float r1, float y0, float y1, int sides, boolean lid) {
         float k = scale(m);
         float slope = (r0 - r1) / Math.max(0.001F, y1 - y0);
         float len = (float)Math.sqrt(1.0F + slope * slope);
         float around = Math.round((float)((Math.PI * 2) * Math.max(r0, r1)) / k);

         for (int i = 0; i < sides; i++) {
            double a = (Math.PI * 2) * i / sides;
            double b = (Math.PI * 2) * (i + 1) / sides;
            double h = (a + b) / 2.0;
            float ca = (float)Math.cos(a);
            float sa = (float)Math.sin(a);
            float cb = (float)Math.cos(b);
            float sb = (float)Math.sin(b);
            float u0 = around * i / sides;
            float u1 = around * (i + 1) / sides;
            this.quad(
               m,
               new float[][]{{ca * r0, y0, sa * r0}, {cb * r0, y0, sb * r0}, {cb * r1, y1, sb * r1}, {ca * r1, y1, sa * r1}},
               new float[][]{{u0, -y0 / k}, {u1, -y0 / k}, {u1, -y1 / k}, {u0, -y1 / k}},
               (float)Math.cos(h) / len,
               slope / len,
               (float)Math.sin(h) / len
            );
            if (lid) {
               this.quad(
                  m,
                  new float[][]{{0.0F, y1, 0.0F}, {ca * r1, y1, sa * r1}, {cb * r1, y1, sb * r1}, {cb * r1, y1, sb * r1}},
                  new float[][]{{0.0F, 0.0F}, {ca * r1 / k, sa * r1 / k}, {cb * r1 / k, sb * r1 / k}, {cb * r1 / k, sb * r1 / k}},
                  0.0F,
                  1.0F,
                  0.0F
               );
            }
         }

         return this;
      }

      AncientCourtModel.Part bar(AncientCourtModel.Material m, float x0, float y0, float x1, float y1, float z0, float z1, float w) {
         float dx = x1 - x0;
         float dy = y1 - y0;
         float len = (float)Math.sqrt(dx * dx + dy * dy);
         float nx = -dy / len;
         float ny = dx / len;
         float k = scale(m);
         float ax = x0 - nx * w;
         float ay = y0 - ny * w;
         float bx = x1 - nx * w;
         float by = y1 - ny * w;
         float cx = x1 + nx * w;
         float cy = y1 + ny * w;
         float ex = x0 + nx * w;
         float ey = y0 + ny * w;
         float[][] face = new float[][]{{0.0F, 0.0F}, {len / k, 0.0F}, {len / k, 2.0F * w / k}, {0.0F, 2.0F * w / k}};
         float[][] edge = new float[][]{{0.0F, 0.0F}, {len / k, 0.0F}, {len / k, (z1 - z0) / k}, {0.0F, (z1 - z0) / k}};
         this.quad(m, new float[][]{{ax, ay, z1}, {bx, by, z1}, {cx, cy, z1}, {ex, ey, z1}}, face, 0.0F, 0.0F, 1.0F);
         this.quad(m, new float[][]{{ax, ay, z0}, {bx, by, z0}, {cx, cy, z0}, {ex, ey, z0}}, face, 0.0F, 0.0F, -1.0F);
         this.quad(m, new float[][]{{ex, ey, z0}, {cx, cy, z0}, {cx, cy, z1}, {ex, ey, z1}}, edge, nx, ny, 0.0F);
         this.quad(m, new float[][]{{ax, ay, z0}, {bx, by, z0}, {bx, by, z1}, {ax, ay, z1}}, edge, -nx, -ny, 0.0F);
         return this;
      }

      AncientCourtModel.Part mitred(AncientCourtModel.Material m, float apothem, float y0, float y1, float z0, float z1) {
         float k = scale(m);
         float a = (apothem + z0) * AncientCourtModel.MITRE;
         float b = (apothem + z1) * AncientCourtModel.MITRE;
         this.quad(
            m,
            new float[][]{{-b, y0, z1}, {b, y0, z1}, {b, y1, z1}, {-b, y1, z1}},
            new float[][]{{-b / k, -y0 / k}, {b / k, -y0 / k}, {b / k, -y1 / k}, {-b / k, -y1 / k}},
            0.0F,
            0.0F,
            1.0F
         );
         this.quad(
            m,
            new float[][]{{-a, y0, z0}, {a, y0, z0}, {a, y1, z0}, {-a, y1, z0}},
            new float[][]{{-a / k, -y0 / k}, {a / k, -y0 / k}, {a / k, -y1 / k}, {-a / k, -y1 / k}},
            0.0F,
            0.0F,
            -1.0F
         );
         float[][] flat = new float[][]{{-a / k, z0 / k}, {a / k, z0 / k}, {b / k, z1 / k}, {-b / k, z1 / k}};
         this.quad(m, new float[][]{{-a, y1, z0}, {a, y1, z0}, {b, y1, z1}, {-b, y1, z1}}, flat, 0.0F, 1.0F, 0.0F);
         this.quad(m, new float[][]{{-a, y0, z0}, {a, y0, z0}, {b, y0, z1}, {-b, y0, z1}}, flat, 0.0F, -1.0F, 0.0F);
         return this;
      }

      AncientCourtModel.Part rib(AncientCourtModel.Material m, float z0, float y0, float z1, float y1, float w, float h) {
         float dz = z1 - z0;
         float dy = y1 - y0;
         float len = (float)Math.sqrt(dz * dz + dy * dy);
         float nz = dy / len;
         float ny = -dz / len;
         float k = scale(m);
         float az = z0 + nz * h;
         float ay = y0 + ny * h;
         float bz = z1 + nz * h;
         float by = y1 + ny * h;
         float[][] side = new float[][]{{0.0F, 0.0F}, {len / k, 0.0F}, {len / k, h / k}, {0.0F, h / k}};
         float[][] flat = new float[][]{{-w / k, 0.0F}, {w / k, 0.0F}, {w / k, len / k}, {-w / k, len / k}};
         this.quad(m, new float[][]{{-w, y0, z0}, {w, y0, z0}, {w, y1, z1}, {-w, y1, z1}}, flat, 0.0F, -ny, -nz);
         this.quad(m, new float[][]{{-w, ay, az}, {w, ay, az}, {w, by, bz}, {-w, by, bz}}, flat, 0.0F, ny, nz);

         for (int s = -1; s <= 1; s += 2) {
            this.quad(m, new float[][]{{s * w, y0, z0}, {s * w, y1, z1}, {s * w, by, bz}, {s * w, ay, az}}, side, s, 0.0F, 0.0F);
         }

         return this;
      }

      AncientCourtModel.Part cloth(float x0, float y0, float x1, float y1, float z, int facing) {
         this.quad(
            AncientCourtModel.Material.BANNER,
            new float[][]{{x0, y0, z}, {x1, y0, z}, {x1, y1, z}, {x0, y1, z}},
            new float[][]{{0.002F, 0.998F}, {0.998F, 0.998F}, {0.998F, 0.002F}, {0.002F, 0.002F}},
            0.0F,
            0.0F,
            facing
         );
         return this;
      }

      private static float scale(AncientCourtModel.Material m) {
         return switch (m) {
            case FLOOR, CARPET -> 4.0F;
            case GOLD, MARBLE, BANNER, STEEL -> 1.0F;
            default -> 2.0F;
         };
      }
   }

   record Quad(AncientCourtModel.Material material, float[] data) {
   }
}
