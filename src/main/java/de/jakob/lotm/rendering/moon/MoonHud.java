package de.jakob.lotm.rendering.moon;

import de.jakob.lotm.util.ClientBeyonderCache;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class MoonHud {
   private static int conditionsEntity = -1;
   private static final List<String> CONDITIONS = new ArrayList<>();
   private static final List<Integer> LEVELS = new ArrayList<>();
   private static long conditionsAt;

   private MoonHud() {
   }

   public static void clearCache() {
      conditionsEntity = -1;
      CONDITIONS.clear();
      LEVELS.clear();
      conditionsAt = 0L;
   }

   public static void setConditions(int entityId, List<String> effects, List<Integer> levels) {
      conditionsEntity = entityId;
      CONDITIONS.clear();
      CONDITIONS.addAll(effects);
      LEVELS.clear();
      LEVELS.addAll(levels);
      Minecraft mc = Minecraft.getInstance();
      conditionsAt = mc.level == null ? 0L : mc.level.getGameTime();
   }

   private static boolean vampire(Player player) {
      return "moon".equals(ClientBeyonderCache.getPathway(player.getUUID())) && ClientBeyonderCache.getSequence(player.getUUID()) <= 7;
   }

   @SubscribeEvent
   public static void onFoodLayer(Pre event) {
      if (!event.getName().equals(VanillaGuiLayers.FOOD_LEVEL)) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || !vampire(mc.player) || mc.options.hideGui || !mc.gameMode.canHurtPlayer()) {
         return;
      }
      if (mc.player.getVehicle() != null) {
         return;
      }
      event.setCanceled(true);
      GuiGraphics g = event.getGuiGraphics();
      int w = g.guiWidth();
      int h = g.guiHeight();
      int right = w / 2 + 91;
      int y = h - mc.gui.rightHeight;
      mc.gui.rightHeight += 10;
      int food = mc.player.getFoodData().getFoodLevel();
      long time = mc.level == null ? 0L : mc.level.getGameTime();

      for (int i = 0; i < 10; i++) {
         int x = right - i * 8 - 9;
         int yy = y;
         if (food <= 4 && (time + i * 3) % 12L < 2L) {
            yy = y + 1;
         }

         int value = food - i * 2;
         drop(g, x, yy, value >= 2 ? 2 : (value == 1 ? 1 : 0));
      }
   }

   public static void drop(GuiGraphics g, int x, int y, int fill) {
      int outline = -15072506;
      int empty = -12973552;
      int full = -5238241;
      int light = -1552294;
      int[][] rows = new int[][]{{3, 3}, {2, 4}, {2, 4}, {1, 5}, {0, 6}, {0, 6}, {0, 6}, {1, 5}, {2, 4}};

      for (int r = 0; r < rows.length; r++) {
         int a = rows[r][0];
         int b = rows[r][1];
         g.fill(x + a, y + r, x + b + 1, y + r + 1, outline);
         if (b - a >= 2) {
            int inner = r >= 2 && r <= 7 ? 1 : 0;
            if (inner == 1 || r == 1) {
               int ia = a + 1;
               int ib = b - 1;

               for (int px = ia; px <= ib; px++) {
                  boolean filled = fill == 2 || fill == 1 && px >= 3;
                  int c = filled ? full : empty;
                  if (filled && px == ia && r >= 3 && r <= 5) {
                     c = light;
                  }

                  g.fill(x + px, y + r, x + px + 1, y + r + 1, c);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRegisterLayers(RegisterGuiLayersEvent event) {
      event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_hud"), (g, delta) -> render(g));
   }

   private static void render(GuiGraphics g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null && !mc.options.hideGui) {
         long now = mc.level.getGameTime();
         int w = g.guiWidth();
         if (conditionsEntity >= 0 && now >= conditionsAt && now - conditionsAt < 20L && !CONDITIONS.isEmpty()) {
            int y = 58;
            StringBuilder line = new StringBuilder();

            for (int i = 0; i < CONDITIONS.size(); i++) {
               if (i > 0) {
                  line.append("  ");
               }

               line.append(Component.translatable(CONDITIONS.get(i)).getString());
               int lvl = LEVELS.get(i);
               if (lvl > 1) {
                  line.append(' ').append(roman(lvl));
               }
            }

            String text = line.toString();
            int tw = mc.font.width(text);
            g.fill(w / 2 - tw / 2 - 4, y - 2, w / 2 + tw / 2 + 4, y + 10, -1727396334);
            g.drawCenteredString(mc.font, text, w / 2, y, -1531728);
         }
      }
   }

   private static String roman(int n) {
      return switch (n) {
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         case 6 -> "VI";
         default -> String.valueOf(n);
      };
   }
}
