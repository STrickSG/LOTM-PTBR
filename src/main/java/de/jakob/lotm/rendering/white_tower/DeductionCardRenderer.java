package de.jakob.lotm.rendering.white_tower;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.gui.custom.deduction.DeductionInventoryScreen;
import de.jakob.lotm.network.packets.toClient.DeductionCardPacket;
import de.jakob.lotm.rendering.HudTheme;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.ScreenEvent.MouseButtonPressed.Pre;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class DeductionCardRenderer {
   private static final ResourceLocation DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");
   private static final ResourceLocation DIVIDER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/divider");
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_BODY = -2568004;
   private static final int TEXT_DIM = -7567758;
   private static final int HEALTH = -5031366;
   private static final int HEALTH_BACK = -14019568;
   private static final int BUTTON = -15068146;
   private static final int BUTTON_HOVER = -12964836;
   private static final int BUTTON_EDGE = -7574982;
   private static final int WIDTH = 150;
   private static final int MARGIN = 6;
   private static final int LIFE = 160;
   private static final int FADE = 10;
   private static final int MAX_EFFECTS = 6;
   private static DeductionCardPacket card;
   private static long shownAt;
   private static boolean button;
   private static int buttonX;
   private static int buttonY;
   private static int buttonW;
   private static int buttonH;

   private DeductionCardRenderer() {
   }

   public static void show(DeductionCardPacket packet) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         card = packet;
         shownAt = mc.level.getGameTime();
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      card = null;
   }

   private static boolean overButton(double mouseX, double mouseY) {
      return button && mouseX >= buttonX && mouseX < buttonX + buttonW && mouseY >= buttonY && mouseY < buttonY + buttonH;
   }

   @SubscribeEvent
   public static void onMouseClicked(Pre event) {
      if (card != null && event.getButton() == 0 && event.getScreen() instanceof ChatScreen && overButton(event.getMouseX(), event.getMouseY())) {
         Minecraft mc = Minecraft.getInstance();
         mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
         mc.setScreen(new DeductionInventoryScreen(card.name(), card.equipment(), card.hands(), card.items()));
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
      event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath("lotmcraft", "deduction_card"), DeductionCardRenderer::render);
   }

   private static void render(GuiGraphics g, DeltaTracker dt) {
      Minecraft mc = Minecraft.getInstance();
      button = false;
      if (card != null && mc.player != null && mc.level != null && !mc.options.hideGui) {
         float age = (float)(mc.level.getGameTime() - shownAt) + dt.getGameTimeDeltaPartialTick(false);
         if (age > 170.0F) {
            card = null;
         } else {
            float alpha = HudTheme.clamp01(Math.min(age / 4.0F, age <= 160.0F ? 1.0F : 1.0F - (age - 160.0F) / 10.0F));
            if (!(alpha <= 0.05F)) {
               Font font = mc.font;
               List<Component> effects = card.effects();
               int effectRows = Math.min(6, effects.size()) + (effects.size() > 6 ? 1 : 0);
               List<Component> cooldowns = card.cooldowns();
               int cooldownRows = cooldowns.isEmpty() ? 0 : Math.min(6, cooldowns.size()) + (cooldowns.size() > 6 ? 1 : 0);
               int height = 88 + Math.max(1, effectRows) * 10 + (cooldownRows > 0 ? 12 + cooldownRows * 10 : 0);
               int x = 6;
               int y = (mc.getWindow().getGuiScaledHeight() - height) / 2;
               int color = card.color() | 0xFF000000;
               RenderSystem.enableBlend();
               g.setColor(1.0F, 1.0F, 1.0F, alpha);
               g.blitSprite(DRAWER, x, y, 150, height);
               g.blitSprite(DIVIDER, x + 5, y + 17, 140, 5);
               g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
               FormattedCharSequence title = font.split(card.name().copy().withStyle(ChatFormatting.BOLD), 136)
                  .stream()
                  .findFirst()
                  .orElse(FormattedCharSequence.EMPTY);
               g.drawString(font, title, x + 7, y + 6, HudTheme.withAlpha(-731766, alpha), true);
               int line = y + 25;
               int barW = 136;
               float ratio = card.maxHealth() <= 0.0F ? 0.0F : HudTheme.clamp01(card.health() / card.maxHealth());
               g.fill(x + 7, line, x + 7 + barW, line + 4, HudTheme.withAlpha(-14019568, alpha));
               g.fill(x + 7, line, x + 7 + Math.round(barW * ratio), line + 4, HudTheme.withAlpha(-5031366, alpha));
               line += 7;
               g.drawString(
                  font,
                  Component.translatable(
                     "gui.lotmcraft.deduction.health",
                     new Object[]{String.format(Locale.ROOT, "%.1f", card.health()), String.format(Locale.ROOT, "%.1f", card.maxHealth())}
                  ),
                  x + 7,
                  line,
                  HudTheme.withAlpha(-2568004, alpha),
                  false
               );
               String armor = String.valueOf(card.armor());
               g.drawString(
                  font,
                  Component.translatable("gui.lotmcraft.deduction.armor", new Object[]{armor}),
                  x + 150 - 7 - font.width(Component.translatable("gui.lotmcraft.deduction.armor", new Object[]{armor})),
                  line,
                  HudTheme.withAlpha(-2568004, alpha),
                  false
               );
               line += 11;
               g.drawString(
                  font,
                  Component.translatable("gui.lotmcraft.deduction.pathway").append(" ").append(card.pathway()),
                  x + 7,
                  line,
                  HudTheme.withAlpha(color, alpha),
                  false
               );
               line += 11;
               Component see = Component.translatable("gui.lotmcraft.deduction.inventory");
               buttonX = x + 7;
               buttonY = line + 1;
               buttonW = font.width(see) + 12;
               buttonH = 14;
               button = alpha > 0.3F;
               double mouseX = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
               double mouseY = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
               boolean hover = mc.screen instanceof ChatScreen && overButton(mouseX, mouseY);
               g.fill(buttonX, buttonY, buttonX + buttonW, buttonY + buttonH, HudTheme.withAlpha(-7574982, alpha));
               g.fill(buttonX + 1, buttonY + 1, buttonX + buttonW - 1, buttonY + buttonH - 1, HudTheme.withAlpha(hover ? -12964836 : -15068146, alpha));
               g.drawString(font, see, buttonX + 6, buttonY + 3, HudTheme.withAlpha(hover ? -731766 : -2568004, alpha), false);
               line += 18;
               g.drawString(
                  font,
                  Component.translatable("gui.lotmcraft.deduction.effects").withStyle(ChatFormatting.BOLD),
                  x + 7,
                  line,
                  HudTheme.withAlpha(-731766, alpha),
                  false
               );
               line += 10;
               if (effects.isEmpty()) {
                  g.drawString(font, Component.translatable("gui.lotmcraft.deduction.no_effects"), x + 9, line, HudTheme.withAlpha(-7567758, alpha), false);
                  line += 10;
               } else {
                  line = list(g, font, effects, x, line, alpha);
               }

               if (!cooldowns.isEmpty()) {
                  line += 2;
                  g.drawString(
                     font,
                     Component.translatable("gui.lotmcraft.deduction.cooldowns").withStyle(ChatFormatting.BOLD),
                     x + 7,
                     line,
                     HudTheme.withAlpha(-731766, alpha),
                     false
                  );
                  list(g, font, cooldowns, x, line + 10, alpha);
               }
            }
         }
      }
   }

   private static int list(GuiGraphics g, Font font, List<Component> lines, int x, int line, float alpha) {
      for (int i = 0; i < Math.min(6, lines.size()); i++) {
         FormattedCharSequence text = font.split((FormattedText)lines.get(i), 132).stream().findFirst().orElse(FormattedCharSequence.EMPTY);
         g.drawString(font, text, x + 9, line, HudTheme.withAlpha(-2568004, alpha), false);
         line += 10;
      }

      if (lines.size() > 6) {
         g.drawString(
            font,
            Component.translatable("gui.lotmcraft.deduction.more", new Object[]{lines.size() - 6}),
            x + 9,
            line,
            HudTheme.withAlpha(-7567758, alpha),
            false
         );
         line += 10;
      }

      return line;
   }
}
