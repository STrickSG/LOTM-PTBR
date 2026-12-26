package de.jakob.lotm.gui.custom.aquatic_life;

import de.jakob.lotm.beyonders.abilities.tyrant.handler.AquaticLife;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.DesignAquaticLifePacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public class AquaticLifeScreen extends Screen {
   private static final int ROWS = 10;
   private static final int ROW = 12;
   private static final int COLUMN_WIDTH = 150;
   private static final int LISTS_WIDTH = 324;
   private static final int PANEL_HEIGHT = 196;
   private final List<EntityType<?>> all = new ArrayList<>();
   private final List<EntityType<?>> shown = new ArrayList<>();
   private final List<String> designs;
   private EditBox search;
   private Button pathwayButton;
   private int pathway = -1;
   private int scroll;

   public AquaticLifeScreen(List<String> designs) {
      super(Component.translatable("ability.lotmcraft.water_authority.aquatic_life"));
      this.designs = designs;

      for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
         if (type.canSummon() && AquaticLife.aquatic(type)) {
            this.all.add(type);
         }
      }
   }

   private int panelWidth() {
      return Math.max(324, this.font.width(Component.translatable("lotmcraft.aquatic_life.hint")) + 16);
   }

   private int left() {
      return (this.width - this.panelWidth()) / 2;
   }

   private int top() {
      return (this.height - 196) / 2;
   }

   private String pathwayId() {
      return this.pathway < 0 ? "" : BeyonderData.pathways.get(this.pathway);
   }

   private Component pathwayName(String id) {
      return id.isEmpty() ? Component.translatable("lotmcraft.aquatic_life.no_pathway") : Component.translatable("lotm.pathway." + id);
   }

   protected void init() {
      this.search = new EditBox(this.font, this.left() + 8, this.top() + 20, 150, 14, Component.translatable("lotmcraft.matter_creation.search"));
      this.search.setHint(Component.translatable("lotmcraft.matter_creation.search"));
      this.search.setResponder(text -> this.filter());
      this.addRenderableWidget(this.search);
      this.pathwayButton = Button.builder(this.label(), button -> {
         this.pathway = this.pathway + 1 >= BeyonderData.pathways.size() ? -1 : this.pathway + 1;
         button.setMessage(this.label());
      }).bounds(this.left() + 16 + 150, this.top() + 20, 150, 14).build();
      this.addRenderableWidget(this.pathwayButton);
      this.setInitialFocus(this.search);
      this.filter();
   }

   private Component label() {
      return Component.translatable("lotmcraft.aquatic_life.pathway", new Object[]{this.pathwayName(this.pathwayId())});
   }

   private void filter() {
      String query = this.search == null ? "" : this.search.getValue().toLowerCase(Locale.ROOT);
      this.shown.clear();

      for (EntityType<?> type : this.all) {
         if (query.isEmpty()
            || type.getDescription().getString().toLowerCase(Locale.ROOT).contains(query)
            || BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().contains(query)) {
            this.shown.add(type);
         }
      }

      this.scroll = 0;
   }

   private int listTop() {
      return this.top() + 40;
   }

   private int mobAt(double mouseX, double mouseY) {
      int x = (int)mouseX - this.left() - 8;
      int y = (int)mouseY - this.listTop();
      if (x >= 0 && y >= 0 && x < 150 && y < 120) {
         int index = this.scroll + y / 12;
         return index < this.shown.size() ? index : -1;
      } else {
         return -1;
      }
   }

   private int designAt(double mouseX, double mouseY) {
      int x = (int)mouseX - this.left() - 16 - 150;
      int y = (int)mouseY - this.listTop();
      return x >= 0 && y >= 0 && x < 150 && y < this.designs.size() * 12 ? y / 12 : -1;
   }

   private Component describe(String design) {
      String[] parts = design.split("\\|", -1);
      EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(parts[0])).orElse(null);
      Component mob = (Component)(type == null ? Component.literal(parts[0]) : type.getDescription());
      return Component.empty().append(mob).append(" - ").append(this.pathwayName(parts.length > 1 ? parts[1] : ""));
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      int left = this.left();
      int top = this.listTop();
      graphics.drawString(this.font, this.title, left + 8, this.top() + 7, 10466559);
      int hoveredMob = this.mobAt(mouseX, mouseY);

      for (int row = 0; row < 10 && this.scroll + row < this.shown.size(); row++) {
         int y = top + row * 12;
         if (this.scroll + row == hoveredMob) {
            graphics.fill(left + 8, y, left + 8 + 150, y + 12, 1429228170);
         }

         graphics.drawString(
            this.font, this.font.plainSubstrByWidth(this.shown.get(this.scroll + row).getDescription().getString(), 146), left + 10, y + 2, 14540253
         );
      }

      int designsLeft = left + 16 + 150;
      int hoveredDesign = this.designAt(mouseX, mouseY);

      for (int i = 0; i < this.designs.size(); i++) {
         int y = top + i * 12;
         if (i == hoveredDesign) {
            graphics.fill(designsLeft, y, designsLeft + 150, y + 12, 1435119664);
         }

         graphics.drawString(this.font, this.font.plainSubstrByWidth(this.describe(this.designs.get(i)).getString(), 146), designsLeft + 2, y + 2, 10475775);
      }

      graphics.drawString(this.font, Component.translatable("lotmcraft.aquatic_life.hint"), left + 8, this.top() + 196 - 14, 11184810);
   }

   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(graphics, mouseX, mouseY, partialTick);
      graphics.fill(this.left(), this.top(), this.left() + this.panelWidth(), this.top() + 196, -535816152);
      graphics.renderOutline(this.left(), this.top(), this.panelWidth(), 196, -11900200);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int mob = this.mobAt(mouseX, mouseY);
      if (mob >= 0) {
         PacketHandler.sendToServer(new DesignAquaticLifePacket(BuiltInRegistries.ENTITY_TYPE.getKey(this.shown.get(mob)), this.pathwayId(), false));
         return true;
      } else {
         int design = this.designAt(mouseX, mouseY);
         if (design >= 0) {
            String[] parts = this.designs.get(design).split("\\|", -1);
            ResourceLocation id = ResourceLocation.tryParse(parts[0]);
            if (id != null) {
               PacketHandler.sendToServer(new DesignAquaticLifePacket(id, parts.length > 1 ? parts[1] : "", true));
            }

            return true;
         } else {
            return super.mouseClicked(mouseX, mouseY, button);
         }
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll = Math.max(0, Math.min(Math.max(0, this.shown.size() - 10), this.scroll - (int)Math.signum(scrollY)));
      return true;
   }

   public boolean isPauseScreen() {
      return false;
   }
}
