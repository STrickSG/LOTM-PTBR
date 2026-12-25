package de.jakob.lotm.gui.custom.reconstruction;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.ReconstructionStartPacket;
import de.jakob.lotm.rendering.white_tower.ReconstructionRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class ReconstructionScreen extends Screen {
   private static final int PANEL_W = 220;
   private static final int PANEL_H = 120;
   private static final int STEP = 10;
   private static final int DEFAULT_LENGTH = 60;
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_DIM = -7567758;
   private static final int RULE = 1725540687;
   private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");
   private final int max;
   private final int maxSeconds;
   private int seconds;
   private int length;
   private ReconstructionScreen.TimeSlider windowSlider;
   private ReconstructionScreen.TimeSlider lengthSlider;

   public ReconstructionScreen(int max) {
      super(Component.translatable("lotmcraft.reconstruction_ability"));
      this.max = max;
      this.maxSeconds = Math.max(10, max / 20);
      this.seconds = this.maxSeconds;
      this.length = Math.min(60, this.seconds);
   }

   private int left() {
      return (this.width - 220) / 2;
   }

   private int top() {
      return (this.height - 120) / 2;
   }

   private static int steps(int high) {
      return Math.max(1, (high - 1) / 10);
   }

   private static double position(int value, int high) {
      return value >= high ? 1.0 : Mth.clamp((double)(value - 10) / (steps(high) * 10), 0.0, 1.0);
   }

   private static int pick(double position, int high) {
      return Math.min(high, 10 + (int)Math.round(position * steps(high)) * 10);
   }

   private static Component format(int seconds) {
      if (seconds < 60) {
         return Component.translatable("gui.lotmcraft.reconstruction.seconds", new Object[]{seconds});
      } else if (seconds >= 3600) {
         return Component.translatable("gui.lotmcraft.reconstruction.hours", new Object[]{seconds / 3600, seconds % 3600 / 60});
      } else {
         return seconds % 60 == 0
            ? Component.translatable("gui.lotmcraft.reconstruction.minutes", new Object[]{seconds / 60})
            : Component.translatable("gui.lotmcraft.reconstruction.duration", new Object[]{seconds / 60, seconds % 60});
      }
   }

   protected void init() {
      int left = this.left();
      int top = this.top();
      this.windowSlider = (ReconstructionScreen.TimeSlider)this.addRenderableWidget(new ReconstructionScreen.TimeSlider(left + 10, top + 38, 200, false));
      this.lengthSlider = (ReconstructionScreen.TimeSlider)this.addRenderableWidget(new ReconstructionScreen.TimeSlider(left + 10, top + 62, 200, true));
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.lotmcraft.reconstruction.start"), b -> this.start()).bounds(left + 110 - 50, top + 90, 100, 20).build()
      );
   }

   private void start() {
      ReconstructionRenderer.prepare(this.length * 20);
      PacketHandler.sendToServer(new ReconstructionStartPacket(this.seconds >= this.maxSeconds ? this.max : this.seconds * 20));
      this.onClose();
   }

   private void setSeconds(int value) {
      this.seconds = Mth.clamp(value, 10, this.maxSeconds);
      this.length = Math.min(this.length, this.seconds);
      this.windowSlider.sync();
      this.lengthSlider.sync();
   }

   private void setLength(int value) {
      this.length = Mth.clamp(value, 10, this.seconds);
      this.lengthSlider.sync();
   }

   public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g, mouseX, mouseY, partialTick);
      int left = this.left();
      int top = this.top();
      RenderSystem.enableBlend();
      g.blitSprite(SPR_DRAWER, left, top, 220, 120);
      g.drawCenteredString(this.font, this.title.copy().withStyle(ChatFormatting.BOLD), left + 110, top + 7, -731766);
      g.fill(left + 6, top + 19, left + 220 - 6, top + 20, 1725540687);
      g.drawCenteredString(
         this.font, Component.translatable("gui.lotmcraft.reconstruction.max", new Object[]{format(this.maxSeconds)}), left + 110, top + 25, -7567758
      );
      this.renderables.forEach(widget -> widget.render(g, mouseX, mouseY, partialTick));
   }

   public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderTransparentBackground(g);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      int step = (hasShiftDown() ? 60 : 10) * (scrollY > 0.0 ? 1 : -1);
      if (this.lengthSlider.isMouseOver(mouseX, mouseY)) {
         this.setLength(this.length + step);
      } else {
         this.setSeconds(this.seconds + step);
      }

      return true;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private final class TimeSlider extends AbstractSliderButton {
      private final boolean replay;

      TimeSlider(int x, int y, int width, boolean replay) {
         super(x, y, width, 20, Component.empty(), 0.0);
         this.replay = replay;
         this.sync();
      }

      void sync() {
         this.value = this.replay
            ? ReconstructionScreen.position(ReconstructionScreen.this.length, ReconstructionScreen.this.seconds)
            : ReconstructionScreen.position(ReconstructionScreen.this.seconds, ReconstructionScreen.this.maxSeconds);
         this.updateMessage();
      }

      protected void updateMessage() {
         this.setMessage(
            this.replay
               ? Component.translatable(
                  "gui.lotmcraft.reconstruction.length",
                  new Object[]{
                     ReconstructionScreen.format(ReconstructionScreen.this.length),
                     ReconstructionRenderer.speedText((float)ReconstructionScreen.this.seconds / ReconstructionScreen.this.length)
                  }
               )
               : Component.translatable("gui.lotmcraft.reconstruction.window", new Object[]{ReconstructionScreen.format(ReconstructionScreen.this.seconds)})
         );
      }

      protected void applyValue() {
         if (this.replay) {
            ReconstructionScreen.this.length = ReconstructionScreen.pick(this.value, ReconstructionScreen.this.seconds);
         } else {
            ReconstructionScreen.this.seconds = ReconstructionScreen.pick(this.value, ReconstructionScreen.this.maxSeconds);
            ReconstructionScreen.this.length = Math.min(ReconstructionScreen.this.length, ReconstructionScreen.this.seconds);
            ReconstructionScreen.this.lengthSlider.sync();
         }
      }
   }
}
