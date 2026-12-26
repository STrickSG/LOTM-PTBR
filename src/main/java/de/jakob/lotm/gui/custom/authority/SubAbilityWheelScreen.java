package de.jakob.lotm.gui.custom.authority;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.SubAbilityWheelChoicePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class SubAbilityWheelScreen extends Screen {
   private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/gui/abilities/ability_wheel_background.png");
   private static final int SIZE = 210;
   private static final int RADIUS = 105;
   private static final int SLOT = 26;
   private final String abilityId;
   private final String[] options;
   private final int picked;
   private int hovered = -1;

   public SubAbilityWheelScreen(String abilityId, String[] options, int picked) {
      super(Component.translatable("gui.lotmcraft.sub_ability_wheel.title"));
      this.abilityId = abilityId;
      this.options = (String[])options.clone();
      this.picked = picked;
   }

   private int[] slotPosition(int index, int cx, int cy) {
      double angle = Math.toRadians(index * (360.0 / this.options.length) - 90.0);
      int r = 71;
      return new int[]{cx + (int)(Math.cos(angle) * r), cy + (int)(Math.sin(angle) * r)};
   }

   private int slotAt(double mouseX, double mouseY) {
      if (this.options.length == 0) {
         return -1;
      } else {
         int cx = this.width / 2;
         int cy = this.height / 2;
         double dx = mouseX - cx;
         double dy = mouseY - cy;
         double distance = Math.sqrt(dx * dx + dy * dy);
         if (!(distance < 22.0) && !(distance > 105.0)) {
            double angle = Math.toDegrees(Math.atan2(dy, dx)) + 90.0;
            if (angle < 0.0) {
               angle += 360.0;
            }

            double per = 360.0 / this.options.length;
            return (int)((angle + per / 2.0) % 360.0 / per);
         } else {
            return -1;
         }
      }
   }

   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      graphics.fill(0, 0, this.width, this.height, 1342177280);
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      int cx = this.width / 2;
      int cy = this.height / 2;
      this.hovered = this.slotAt(mouseX, mouseY);
      RenderSystem.enableBlend();
      graphics.blit(BACKGROUND, cx - 105, cy - 105, 0.0F, 0.0F, 210, 210, 210, 210);

      for (int i = 0; i < this.options.length; i++) {
         int[] pos = this.slotPosition(i, cx, cy);
         boolean isHovered = i == this.hovered;
         int size = isHovered ? 30 : 26;
         int x = pos[0] - size / 2;
         int y = pos[1] - size / 2;
         int border = i == this.picked ? -2051841 : -9807210;
         if (isHovered) {
            graphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, 1619677142);
         }

         graphics.fill(x, y, x + size, y + size, -804123106);
         graphics.fill(x, y, x + size, y + 1, border);
         graphics.fill(x, y + size - 1, x + size, y + size, border);
         graphics.fill(x, y, x + 1, y + size, border);
         graphics.fill(x + size - 1, y, x + size, y + size, border);
         String number = String.valueOf(i + 1);
         graphics.drawString(this.font, number, pos[0] - this.font.width(number) / 2, pos[1] - this.font.lineHeight / 2, -3557633, false);
      }

      RenderSystem.disableBlend();
      graphics.drawCenteredString(this.font, Component.translatable("gui.lotmcraft.sub_ability_wheel.title"), cx, cy - 4, -3557633);
      Component bottom = this.hovered >= 0
         ? Component.translatable(this.options[this.hovered])
         : Component.translatable(
            "gui.lotmcraft.sub_ability_wheel.current", new Object[]{Component.translatable(this.options[Math.min(this.picked, this.options.length - 1)])}
         );
      graphics.drawCenteredString(this.font, bottom, cx, cy + 105 + 8, -1);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0) {
         int slot = this.slotAt(mouseX, mouseY);
         if (slot >= 0) {
            if (this.minecraft != null
               && this.minecraft.player != null
               && LOTMCraft.abilityHandler.getById(this.abilityId) instanceof SelectableAbility selectable) {
               selectable.setPickedSubAbility(this.minecraft.player, slot);
               selectable.setSelectedSlot(this.minecraft.player, 1);
            }

            PacketHandler.sendToServer(new SubAbilityWheelChoicePacket(this.abilityId, slot));
            this.onClose();
            return true;
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
