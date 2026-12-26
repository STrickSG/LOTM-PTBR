package de.jakob.lotm.gui.custom.imitation;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ImitationHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.ImitationTogglePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.AbilityWheelClientData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class ImitationScreen extends Screen {
   private static final int PANEL_W = 270;
   private static final int PANEL_H = 210;
   private static final int LIST_TOP = 34;
   private static final int ROW_H = 24;
   private static final int ICON = 16;
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_BODY = -2568004;
   private static final int TEXT_DIM = -7567758;
   private static final int RULE = 1725540687;
   private static final int ROW_HOVER = 579644927;
   private static final int ON = -7544577;
   private static final int LOCKED = -10857402;
   private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");
   private final Map<String, List<ImitationScreen.Entry>> pages = new LinkedHashMap<>();
   private final List<String> order = new ArrayList<>();
   private int page;
   private int scroll;

   public ImitationScreen() {
      super(Component.translatable("gui.lotmcraft.imitation.title"));
   }

   private int left() {
      return (this.width - 270) / 2;
   }

   private int top() {
      return (this.height - 210) / 2;
   }

   private int visibleRows() {
      return 7;
   }

   protected void init() {
      this.collect();
      this.addRenderableWidget(Button.builder(Component.literal("<"), b -> this.turn(-1)).bounds(this.left() + 6, this.top() + 6, 16, 16).build());
      this.addRenderableWidget(Button.builder(Component.literal(">"), b -> this.turn(1)).bounds(this.left() + 270 - 22, this.top() + 6, 16, 16).build());
   }

   private void turn(int delta) {
      if (!this.order.isEmpty()) {
         this.page = Math.floorMod(this.page + delta, this.order.size());
         this.scroll = 0;
      }
   }

   private void collect() {
      this.pages.clear();
      this.order.clear();
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         KnowledgeComponent codex = (KnowledgeComponent)player.getData(ModAttachments.KNOWLEDGE);
         Map<String, List<ImitationScreen.Entry>> found = new LinkedHashMap<>();

         for (Ability ability : LOTMCraft.abilityHandler.getAbilities()) {
            if (ImitationHandler.imitable(ability) && !(codex.getAnalysis(ability.getId()) <= 0.0F)) {
               String pathway = ImitationHandler.pathwayOf(ability);
               found.computeIfAbsent(pathway, p -> new ArrayList<>())
                  .add(new ImitationScreen.Entry(ability.getId(), false, ability.getRequirements().get(pathway), ability.getTextureLocation()));
            }
         }

         for (PassiveAbility passive : PassiveAbilityHandler.passiveAbilities) {
            if (ImitationHandler.canImitate(player, passive)) {
               String pathway = ImitationHandler.pathwayOf(passive);
               found.computeIfAbsent(pathway, p -> new ArrayList<>())
                  .add(new ImitationScreen.Entry(passive.getId(), true, passive.getRequirements().get(pathway), passive.getTexture()));
            }
         }

         for (String pathway : BeyonderData.implementedPathways) {
            List<ImitationScreen.Entry> entries = found.get(pathway);
            if (entries != null) {
               entries.sort(
                  Comparator.comparing(ImitationScreen.Entry::passive)
                     .thenComparing(Comparator.comparingInt(ImitationScreen.Entry::required).reversed())
                     .thenComparing(ImitationScreen.Entry::id)
               );
               this.pages.put(pathway, entries);
               this.order.add(pathway);
            }
         }

         this.page = Math.min(this.page, Math.max(0, this.order.size() - 1));
      }
   }

   private boolean learned(String id) {
      List<String> ids = AbilityWheelClientData.getCopiedAbilityIds();
      List<String> types = AbilityWheelClientData.getCopiedAbilityCopyTypes();

      for (int i = 0; i < ids.size() && i < types.size(); i++) {
         if (ids.get(i).split(":")[0].equals(id) && "imitation".equals(types.get(i))) {
            return true;
         }
      }

      return false;
   }

   private static String percent(float value) {
      return String.format(Locale.ROOT, "%.0f%%", value);
   }

   public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g, mouseX, mouseY, partialTick);
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         KnowledgeComponent codex = (KnowledgeComponent)player.getData(ModAttachments.KNOWLEDGE);
         int left = this.left();
         int top = this.top();
         RenderSystem.enableBlend();
         g.blitSprite(SPR_DRAWER, left, top, 270, 210);
         this.renderables.forEach(widget -> widget.render(g, mouseX, mouseY, partialTick));
         if (this.order.isEmpty()) {
            g.drawCenteredString(this.font, this.title.copy().withStyle(ChatFormatting.BOLD), left + 135, top + 10, -731766);
            g.drawCenteredString(this.font, Component.translatable("gui.lotmcraft.imitation.empty"), left + 135, top + 105, -7567758);
         } else {
            String pathway = this.order.get(this.page);
            Component heading = WhiteTowerUtil.pathwayName(pathway).copy().withStyle(ChatFormatting.BOLD);
            g.drawCenteredString(this.font, heading, left + 135, top + 7, -731766);
            g.drawCenteredString(this.font, Component.literal(this.page + 1 + "/" + this.order.size()), left + 135, top + 18, -7567758);
            g.fill(left + 6, top + 34 - 4, left + 270 - 6, top + 34 - 3, 1725540687);
            List<ImitationScreen.Entry> entries = this.pages.get(pathway);
            this.scroll = Math.max(0, Math.min(this.scroll, entries.size() - this.visibleRows()));
            int color = WhiteTowerUtil.pathwayColor(pathway) | 0xFF000000;
            Component tooltip = null;

            for (int i = 0; i < this.visibleRows() && i + this.scroll < entries.size(); i++) {
               ImitationScreen.Entry entry = entries.get(i + this.scroll);
               int y = top + 34 + i * 24;
               int x = left + 8;
               boolean hovered = mouseX >= x && mouseX < left + 270 - 8 && mouseY >= y && mouseY < y + 24 - 2;
               if (hovered) {
                  g.fill(x - 2, y - 1, left + 270 - 6, y + 24 - 3, 579644927);
               }

               g.blit(entry.icon(), x, y + 2, 0.0F, 0.0F, 16, 16, 16, 16);
               Component name = entry.passive() ? Component.translatable("ability.lotmcraft." + entry.id()) : Component.translatable("lotmcraft." + entry.id());
               g.drawString(this.font, name.copy().withColor(color), x + 16 + 5, y + 1, -2568004, false);
               Component detail;
               Component state;
               int stateColor;
               if (entry.passive()) {
                  PassiveAbility passive = PassiveAbilityHandler.getById(entry.id());
                  boolean on = codex.isImitatingPassive(entry.id());
                  detail = Component.translatable(
                     "gui.lotmcraft.imitation.drain", new Object[]{String.format(Locale.ROOT, "%.1f", ImitationHandler.passiveDrain(player, passive))}
                  );
                  state = Component.translatable(on ? "gui.lotmcraft.imitation.on" : "gui.lotmcraft.imitation.off");
                  stateColor = on ? -7544577 : -7567758;
                  if (hovered) {
                     tooltip = Component.translatable("gui.lotmcraft.imitation.passive_hint");
                  }
               } else {
                  Ability ability = LOTMCraft.abilityHandler.getById(entry.id());
                  float analysis = codex.getAnalysis(entry.id());
                  if (analysis < 100.0F) {
                     detail = Component.translatable("gui.lotmcraft.imitation.analysis", new Object[]{percent(analysis)});
                     state = Component.translatable("gui.lotmcraft.imitation.locked");
                     stateColor = -10857402;
                  } else {
                     detail = Component.translatable(
                        "gui.lotmcraft.imitation.stats",
                        new Object[]{
                           percent(ImitationHandler.potency(player, pathway) * 100.0F),
                           ImitationHandler.sequence(player, ability),
                           percent(ImitationHandler.failureChance(player, ability) * 100.0F)
                        }
                     );
                     boolean on = this.learned(entry.id());
                     state = Component.translatable(on ? "gui.lotmcraft.imitation.learned" : "gui.lotmcraft.imitation.learn");
                     stateColor = on ? -7544577 : -2568004;
                  }

                  if (hovered && ability != null && ability.getDescription() != null) {
                     tooltip = ability.getDescription();
                  }
               }

               g.drawString(this.font, detail, x + 16 + 5, y + 11, -7567758, false);
               g.drawString(this.font, state, left + 270 - 10 - this.font.width(state), y + 6, stateColor, false);
            }

            if (entries.size() > this.visibleRows()) {
               int trackTop = top + 34;
               int trackH = this.visibleRows() * 24 - 4;
               int thumbH = Math.max(10, trackH * this.visibleRows() / entries.size());
               int thumbY = trackTop + (trackH - thumbH) * this.scroll / Math.max(1, entries.size() - this.visibleRows());
               g.fill(left + 270 - 5, thumbY, left + 270 - 3, thumbY + thumbH, 1725540687);
            }

            if (tooltip != null) {
               g.renderTooltip(this.font, this.font.split(tooltip, 200), mouseX, mouseY);
            }
         }
      }
   }

   public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderTransparentBackground(g);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && !this.order.isEmpty()) {
         List<ImitationScreen.Entry> entries = this.pages.get(this.order.get(this.page));
         int left = this.left();
         int top = this.top();

         for (int i = 0; i < this.visibleRows() && i + this.scroll < entries.size(); i++) {
            int y = top + 34 + i * 24;
            if (!(mouseX < left + 8) && !(mouseX >= left + 270 - 8) && !(mouseY < y) && !(mouseY >= y + 24 - 2)) {
               ImitationScreen.Entry entry = entries.get(i + this.scroll);
               Player player = Minecraft.getInstance().player;
               if (!entry.passive() && (player == null || ((KnowledgeComponent)player.getData(ModAttachments.KNOWLEDGE)).getAnalysis(entry.id()) < 100.0F)) {
                  return true;
               }

               PacketHandler.sendToServer(new ImitationTogglePacket(entry.id(), entry.passive()));
               Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.3F));
               return true;
            }
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (this.order.isEmpty()) {
         return false;
      } else {
         int max = Math.max(0, this.pages.get(this.order.get(this.page)).size() - this.visibleRows());
         this.scroll = Math.max(0, Math.min(max, this.scroll + (scrollY < 0.0 ? 1 : -1)));
         return true;
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Entry(String id, boolean passive, int required, ResourceLocation icon) {
   }
}
