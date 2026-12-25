package de.jakob.lotm.gui.custom.calamities;

import de.jakob.lotm.beyonders.abilities.tyrant.handler.NaturalCalamities;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.ConfigureCalamityPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class CalamitiesScreen extends Screen {
   private static final int ROW = 22;
   private static final int PANEL_WIDTH = 320;
   private final List<Boolean> enabled;
   private final List<Integer> chances;

   public CalamitiesScreen(List<Boolean> enabled, List<Integer> chances) {
      super(Component.translatable("ability.lotmcraft.calamities_authority"));
      this.enabled = enabled;
      this.chances = chances;
   }

   private int panelHeight() {
      return NaturalCalamities.TYPES.size() * 22 + 40;
   }

   private int left() {
      return (this.width - 320) / 2;
   }

   private int top() {
      return (this.height - this.panelHeight()) / 2;
   }

   private void send(int index, int action) {
      PacketHandler.sendToServer(new ConfigureCalamityPacket(index, action));
      if (action == 3) {
         this.onClose();
      }
   }

   protected void init() {
      for (int i = 0; i < NaturalCalamities.TYPES.size() && i < this.enabled.size(); i++) {
         int index = i;
         int y = this.top() + 24 + i * 22;
         int x = this.left() + 112;
         this.addRenderableWidget(
            Button.builder(Component.translatable(this.enabled.get(i) ? "lotmcraft.calamities.on" : "lotmcraft.calamities.off"), button -> this.send(index, 0))
               .bounds(x, y, 44, 18)
               .build()
         );
         this.addRenderableWidget(Button.builder(Component.literal("-"), button -> this.send(index, 1)).bounds(x + 48, y, 18, 18).build());
         this.addRenderableWidget(Button.builder(Component.literal("+"), button -> this.send(index, 2)).bounds(x + 110, y, 18, 18).build());
         this.addRenderableWidget(
            Button.builder(Component.translatable("lotmcraft.calamities.infuse"), button -> this.send(index, 3)).bounds(x + 134, y, 66, 18).build()
         );
      }
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      graphics.drawString(this.font, this.title, this.left() + 8, this.top() + 8, 10466559);

      for (int i = 0; i < NaturalCalamities.TYPES.size() && i < this.chances.size(); i++) {
         int y = this.top() + 24 + i * 22 + 5;
         graphics.drawString(
            this.font,
            Component.translatable("ability.lotmcraft.calamities_authority." + NaturalCalamities.TYPES.get(i)),
            this.left() + 8,
            y,
            this.enabled.get(i) ? 14540253 : 7829367
         );
         graphics.drawCenteredString(
            this.font, Component.translatable("lotmcraft.calamities.chance", new Object[]{this.chances.get(i)}), this.left() + 112 + 88, y, 10475775
         );
      }
   }

   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(graphics, mouseX, mouseY, partialTick);
      graphics.fill(this.left(), this.top(), this.left() + 320, this.top() + this.panelHeight(), -535816152);
      graphics.renderOutline(this.left(), this.top(), 320, this.panelHeight(), -11900200);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
