package de.jakob.lotm.rendering;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public class DodgeIndicatorOverlay {
   private static final int OFFSET = 11;
   private static final int WIDTH = 2;
   private static final int HEIGHT = 14;
   private static final int READY_TICKS = 10;
   private static final int READY_COLOR = -8585365;
   private static long startedAt;
   private static int untargetable;
   private static int cooldown;

   @SubscribeEvent
   public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
      event.registerAbove(VanillaGuiLayers.CROSSHAIR, ResourceLocation.fromNamespaceAndPath("lotmcraft", "dodge_indicator"), DodgeIndicatorOverlay::render);
   }

   public static void start(int untargetableTicks, int cooldownTicks) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         startedAt = mc.level.getGameTime();
         untargetable = untargetableTicks;
         cooldown = cooldownTicks;
      }
   }

   public static void clearCache() {
      cooldown = 0;
   }

   private static void render(GuiGraphics g, DeltaTracker dt) {
      Minecraft mc = Minecraft.getInstance();
      if (cooldown > 0 && mc.player != null && mc.level != null && !mc.options.hideGui && !mc.player.isSpectator()) {
         float elapsed = (float)Math.max(0L, mc.level.getGameTime() - startedAt) + dt.getGameTimeDeltaPartialTick(false);
         if (elapsed > cooldown + 10) {
            cooldown = 0;
         } else {
            float alpha = 1.0F;
            float fill;
            int color;
            if (elapsed < untargetable) {
               fill = 1.0F - elapsed / untargetable;
               color = -26052;
            } else if (elapsed < cooldown) {
               fill = (elapsed - untargetable) / (cooldown - untargetable);
               color = -1516352;
            } else {
               fill = 1.0F;
               color = -8585365;
               alpha = 1.0F - (elapsed - cooldown) / 10.0F;
            }

            int x = g.guiWidth() / 2 + 11;
            int y = (g.guiHeight() - 14) / 2;
            int filled = Math.round(14.0F * HudTheme.clamp01(fill));
            g.fill(x - 1, y - 1, x + 2 + 1, y + 14 + 1, HudTheme.withAlpha(-16777216, 0.6F * alpha));
            g.fill(x, y + 14 - filled, x + 2, y + 14, HudTheme.withAlpha(color, alpha));
         }
      }
   }
}
