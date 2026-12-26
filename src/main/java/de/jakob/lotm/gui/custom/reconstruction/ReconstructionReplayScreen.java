package de.jakob.lotm.gui.custom.reconstruction;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.network.packets.toClient.ReconstructionPacket;
import de.jakob.lotm.rendering.white_tower.ReconstructionRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class ReconstructionReplayScreen extends Screen {
   private static final int PANEL_W = 260;
   private static final int PANEL_H = 98;
   private static final int BUTTON_W = 46;
   private static final int GAP = 5;
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_BODY = -2568004;
   private static final int TEXT_DIM = -7567758;
   private static final int BAR_BACK = -15068146;
   private static final int BAR_FILL = -3618606;
   private static final int HANDLE = -731766;
   private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");
   private Button pause;
   private boolean dragging;

   public ReconstructionReplayScreen() {
      super(Component.translatable("lotmcraft.reconstruction_ability"));
   }

   private int left() {
      return (this.width - 260) / 2;
   }

   private int top() {
      return this.height - 98 - 50;
   }

   private int barX() {
      return this.left() + 10;
   }

   private int barY() {
      return this.top() + 22;
   }

   private int barW() {
      return 240;
   }

   private boolean onBar(double mouseX, double mouseY) {
      return mouseX >= this.barX() - 2 && mouseX <= this.barX() + this.barW() + 2 && mouseY >= this.barY() - 4 && mouseY <= this.barY() + 8;
   }

   private float at(double mouseX) {
      return Mth.clamp((float)((mouseX - this.barX()) / this.barW()), 0.0F, 1.0F) * ReconstructionRenderer.duration();
   }

   private static Component pauseLabel() {
      return Component.translatable(ReconstructionRenderer.paused() ? "gui.lotmcraft.reconstruction.play" : "gui.lotmcraft.reconstruction.pause");
   }

   private static void skip(float ticks) {
      ReconstructionRenderer.seek(ReconstructionRenderer.time() + ticks);
   }

   protected void init() {
      int x = this.left() + 5;
      int y = this.top() + 46;
      float minute = 1200.0F;
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.lotmcraft.reconstruction.back_minute"), b -> skip(-minute)).bounds(x, y, 46, 20).build()
      );
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.lotmcraft.reconstruction.back_seconds"), b -> skip(-minute / 6.0F)).bounds(x + 46 + 5, y, 46, 20).build()
      );
      this.pause = (Button)this.addRenderableWidget(Button.builder(pauseLabel(), b -> {
         ReconstructionRenderer.togglePause();
         b.setMessage(pauseLabel());
      }).bounds(x + 102, y, 46, 20).build());
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.lotmcraft.reconstruction.forward_seconds"), b -> skip(minute / 6.0F)).bounds(x + 153, y, 46, 20).build()
      );
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.lotmcraft.reconstruction.forward_minute"), b -> skip(minute)).bounds(x + 204, y, 46, 20).build()
      );
      int row = this.top() + 72;
      this.addRenderableWidget(Button.builder(Component.literal("<"), b -> ReconstructionRenderer.slower()).bounds(x, row, 20, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal(">"), b -> ReconstructionRenderer.faster()).bounds(x + 96, row, 20, 20).build());
      this.addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.reconstruction.stop"), b -> {
         ReconstructionRenderer.stop();
         this.onClose();
      }).bounds(x + 230 + 20 - 70, row, 70, 20).build());
   }

   public void tick() {
      if (!ReconstructionRenderer.active()) {
         this.onClose();
      } else {
         this.pause.setMessage(pauseLabel());
      }
   }

   public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      int duration = ReconstructionRenderer.duration();
      if (duration > 0) {
         int left = this.left();
         int top = this.top();
         RenderSystem.enableBlend();
         g.blitSprite(SPR_DRAWER, left, top, 260, 98);
         g.drawCenteredString(this.font, this.title.copy().withStyle(ChatFormatting.BOLD), left + 130, top + 7, -731766);
         float time = ReconstructionRenderer.time();
         int bx = this.barX();
         int by = this.barY();
         int bw = this.barW();
         int fill = Math.round(bw * time / duration);
         g.fill(bx, by, bx + bw, by + 4, -15068146);
         g.fill(bx, by, bx + fill, by + 4, -3618606);

         for (ReconstructionPacket.Cast cast : ReconstructionRenderer.casts()) {
            int cx = bx + Math.round((float)bw * cast.t() / duration);
            g.fill(cx, by - 2, cx + 1, by + 6, cast.color() | 0xFF000000);
         }

         g.fill(bx + fill - 1, by - 3, bx + fill + 1, by + 7, -731766);
         g.drawString(this.font, ReconstructionRenderer.clock(duration), bx, by + 9, -7567758, false);
         Component now = Component.translatable("gui.lotmcraft.reconstruction.now");
         g.drawString(this.font, now, bx + bw - this.font.width(now), by + 9, -7567758, false);
         g.drawCenteredString(
            this.font,
            Component.translatable("gui.lotmcraft.reconstruction.moment", new Object[]{ReconstructionRenderer.clock(duration - time)}),
            left + 130,
            by + 9,
            -2568004
         );
         int x = left + 5;
         g.drawCenteredString(
            this.font,
            Component.translatable("gui.lotmcraft.reconstruction.speed", new Object[]{ReconstructionRenderer.speedText(ReconstructionRenderer.speed())}),
            x + 58,
            top + 78,
            -2568004
         );
         this.renderables.forEach(widget -> widget.render(g, mouseX, mouseY, partialTick));
         if (this.onBar(mouseX, mouseY)) {
            g.renderTooltip(this.font, Component.literal(ReconstructionRenderer.clock(duration - this.at(mouseX))), mouseX, mouseY);
         }
      }
   }

   public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && this.onBar(mouseX, mouseY)) {
         this.dragging = true;
         ReconstructionRenderer.seek(this.at(mouseX));
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (this.dragging) {
         ReconstructionRenderer.seek(this.at(mouseX));
         return true;
      } else {
         return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (this.dragging) {
         this.dragging = false;
         return true;
      } else {
         return super.mouseReleased(mouseX, mouseY, button);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }
}
