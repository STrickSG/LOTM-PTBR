package de.jakob.lotm.rendering.moon;

import de.jakob.lotm.beyonders.abilities.moon.potion.MoonLabMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class MoonLabScreen extends AbstractContainerScreen<MoonLabMenu> {
   private static final ResourceLocation LAB = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/gui/moon_lab_professor.png");
   private static final ResourceLocation CAULDRON = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/gui/moon_lab_apothecary.png");
   private static final int TEXT = -2567980;
   private static final int LABEL = -6647659;
   private static final int BLOOD = 9050666;
   private static final int WATER = 3825576;
   private static final int BUTTON_X = 184;
   private static final int BUTTON_Y = 124;
   private static final int BUTTON_W = 44;
   private static final int BUTTON_H = 12;

   public MoonLabScreen(MoonLabMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 236;
      this.imageHeight = 222;
      this.inventoryLabelX = 38;
      this.inventoryLabelY = 130;
      this.titleLabelX = 8;
      this.titleLabelY = 6;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      super.render(g, mouseX, mouseY, partial);
      this.renderTooltip(g, mouseX, mouseY);
   }

   protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
      g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, -2567980, false);
      g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -6647659, false);
      if (((MoonLabMenu)this.menu).professor) {
         this.small(g, "gui.lotmcraft.moon_lab.distiller", 27, 97);
         this.small(g, "gui.lotmcraft.moon_lab.soxhlet", 118, 11);
         this.small(g, "gui.lotmcraft.moon_lab.alembic", 209, 97);
         this.small(g, "gui.lotmcraft.moon_lab.coil", 171, 51);
      }

      this.small(g, "gui.lotmcraft.moon_lab.bottle", ((MoonLabMenu)this.menu).professor ? 96 : 48, ((MoonLabMenu)this.menu).professor ? 123 : 119);
      boolean hover = mouseX - this.leftPos >= 184 && mouseX - this.leftPos < 228 && mouseY - this.topPos >= 124 && mouseY - this.topPos < 136;
      g.blit(this.texture(), 184, 124, ((MoonLabMenu)this.menu).brewing() ? 88 : (hover ? 44 : 0), 224, 44, 12);
      Component label = Component.translatable(((MoonLabMenu)this.menu).brewing() ? "gui.lotmcraft.moon_lab.brewing" : "gui.lotmcraft.moon_lab.brew");
      g.drawString(this.font, label, 184 + (44 - this.font.width(label)) / 2, 126, ((MoonLabMenu)this.menu).brewing() ? -6647659 : -2567980, false);
   }

   private void small(GuiGraphics g, String key, int cx, int y) {
      Component c = Component.translatable(key);
      g.pose().pushPose();
      g.pose().translate(cx, y, 0.0F);
      g.pose().scale(0.5F, 0.5F, 1.0F);
      g.drawString(this.font, c, -this.font.width(c) / 2, 1, -6647659, false);
      g.pose().popPose();
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      double x = mouseX - this.leftPos;
      double y = mouseY - this.topPos;
      if (button == 0 && x >= 184.0 && x < 228.0 && y >= 124.0 && y < 136.0 && !((MoonLabMenu)this.menu).brewing()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.gameMode != null) {
            mc.gameMode.handleInventoryButtonClick(((MoonLabMenu)this.menu).containerId, 0);
         }

         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
      int x = this.leftPos;
      int y = this.topPos;
      g.blit(this.texture(), x, y, 0, 0, this.imageWidth, this.imageHeight);
      float time = (float)(Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime()) + partial;
      g.pose().pushPose();
      g.pose().translate(x, y, 0.0F);
      if (((MoonLabMenu)this.menu).professor) {
         this.lab(g, time);
      } else {
         this.cauldron(g, time);
      }

      g.pose().popPose();
   }

   private ResourceLocation texture() {
      return ((MoonLabMenu)this.menu).professor ? LAB : CAULDRON;
   }

   private static int argb(int rgb, int alpha) {
      return alpha << 24 | rgb & 16777215;
   }

   private static int mix(int a, int b, float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      int r = (int)Mth.lerp(t, a >> 16 & 0xFF, b >> 16 & 0xFF);
      int gg = (int)Mth.lerp(t, a >> 8 & 0xFF, b >> 8 & 0xFF);
      int bb = (int)Mth.lerp(t, a & 0xFF, b & 0xFF);
      return r << 16 | gg << 8 | bb;
   }

   private static void row(GuiGraphics g, int cx, int half, int y, int surface, int color) {
      g.fill(cx - half, y, cx + half + 1, y + 1, argb(y == surface ? mix(color, 16777215, 0.35F) : color, 255));
   }

   private static void bubbles(GuiGraphics g, int cx, int half, int bottom, int surface, int color, int count, float time) {
      for (int i = 0; i < count; i++) {
         float phase = (time * 0.04F + i * 0.37F) % 1.0F;
         int x = cx - half + (i * 11 + 3) % (2 * half - 1);
         int y = (int)Mth.lerp(phase, bottom, surface + 1);
         g.fill(x, y, x + 2, y + 2, argb(mix(color, 16777215, 0.35F), 255));
      }
   }

   private static void flask(GuiGraphics g, int cx, int cy, int r, float level, int color, float time, boolean boiling) {
      int q = r - 1;
      int surface = (int)(cy + q - level * 2.0F * q);
      if (!(level <= 0.0F)) {
         for (int dy = -q; dy <= q; dy++) {
            if (cy + dy >= surface) {
               row(g, cx, (int)Math.sqrt((q + 0.5) * (q + 0.5) - dy * dy), cy + dy, surface, color);
            }
         }

         if (boiling) {
            bubbles(g, cx, r / 2, cy + q - 3, surface, color, 3, time);
         }
      }
   }

   private static void flames(GuiGraphics g, int cx, int half, int baseY, float time) {
      for (int x = -half; x < half; x += 2) {
         int h = 1 + Math.floorMod((int)(time / 4.0F) * 7 + x * 5, 3);
         g.fill(cx + x, baseY - h, cx + x + 2, baseY, h == 1 ? -1527238 : -2527190);
      }
   }

   private static void flow(GuiGraphics g, int[][] points, float time, int color, int count, float speed) {
      float total = 0.0F;
      float[] lengths = new float[points.length - 1];

      for (int i = 0; i + 1 < points.length; i++) {
         lengths[i] = Math.abs(points[i + 1][0] - points[i][0]) + Math.abs(points[i + 1][1] - points[i][1]);
         total += lengths[i];
      }

      for (int k = 0; k < count; k++) {
         float d = (time * speed + k * total / count) % total;

         for (int i = 0; i < lengths.length; i++) {
            if (!(d > lengths[i])) {
               float t = lengths[i] == 0.0F ? 0.0F : d / lengths[i];
               int px = (int)Mth.lerp(t, points[i][0], points[i + 1][0]);
               int py = (int)Mth.lerp(t, points[i][1], points[i + 1][1]);
               g.fill(px, py, px + 1, py + 1, argb(color, 255));
               break;
            }

            d -= lengths[i];
         }
      }
   }

   private void lab(GuiGraphics g, float time) {
      boolean brewing = ((MoonLabMenu)this.menu).brewing();
      float p = ((MoonLabMenu)this.menu).progress();
      int liquid = ((MoonLabMenu)this.menu).liquidColor();
      int essence = brewing ? hue(((MoonLabMenu)this.menu).essenceColor()) : 9050666;
      if (brewing) {
         int surface = (int)(91.0F - 42.0F * Math.min(1.0F, Math.min(p * 2.5F, (1.0F - p) * 2.5F)));

         for (int y = surface; y < 92; y++) {
            row(g, 119, 18, y, surface, mix(essence, liquid, p));
         }

         if (surface < 80) {
            bubbles(g, 119, 16, 88, surface, mix(essence, liquid, p), 4, time);
         }

         flames(g, 27, 8, 91, time);
         flames(g, 209, 8, 91, time);

         for (int i = 0; i < 4; i++) {
            g.fill(156, 80 + i * 4, 188, 81 + i * 4, -2527190);
         }

         flow(g, new int[][]{{27, 56}, {27, 42}, {101, 42}}, time, mix(essence, 16777215, 0.35F), 6, 0.8F);
         flow(g, new int[][]{{209, 56}, {209, 42}, {138, 42}}, time, mix(liquid, 16777215, 0.35F), 6, 0.8F);
      }

      flask(g, 27, 72, 15, brewing ? 0.6F * (1.0F - p * 0.7F) : 0.2F, essence, time, brewing);
      flask(g, 209, 72, 15, brewing ? 0.6F * (1.0F - p * 0.7F) : 0.2F, brewing ? liquid : 3825576, time, brewing);
      flask(g, 119, 108, 10, brewing ? p : 0.0F, liquid, time, false);
   }

   private static int potHalf(int y) {
      if (y < 60) {
         return 27 + y - 57;
      } else {
         return y < 78 ? 30 : (int)(12.5 + 18.0 * Math.sqrt(1.0 - (y - 78) * (y - 78) / 400.0));
      }
   }

   private void cauldron(GuiGraphics g, float time) {
      boolean brewing = ((MoonLabMenu)this.menu).brewing();
      float p = ((MoonLabMenu)this.menu).progress();
      int liquid = brewing ? mix(3825576, ((MoonLabMenu)this.menu).liquidColor(), p) : 3825576;
      int surface = 63;

      for (int y = surface; y <= 90; y++) {
         row(g, 120, potHalf(y), y, surface, liquid);
      }

      if (brewing) {
         bubbles(g, 120, 24, 86, surface, liquid, 7, time);
         flames(g, 120, 12, 102, time);
         g.blit(this.texture(), 161, 101, 136, 224, (int)(22.0F * p), 15);
      }
   }

   private static int hue(int degrees) {
      float h = degrees % 360 / 60.0F;
      float c = 0.75F;
      float xx = c * (1.0F - Math.abs(h % 2.0F - 1.0F));
      float m = 0.15F;
      float r;
      float gg;
      float b;
      if (h < 1.0F) {
         r = c;
         gg = xx;
         b = 0.0F;
      } else if (h < 2.0F) {
         r = xx;
         gg = c;
         b = 0.0F;
      } else if (h < 3.0F) {
         r = 0.0F;
         gg = c;
         b = xx;
      } else if (h < 4.0F) {
         r = 0.0F;
         gg = xx;
         b = c;
      } else if (h < 5.0F) {
         r = xx;
         gg = 0.0F;
         b = c;
      } else {
         r = c;
         gg = 0.0F;
         b = xx;
      }

      return (int)((r + m) * 255.0F) << 16 | (int)((gg + m) * 255.0F) << 8 | (int)((b + m) * 255.0F);
   }
}
