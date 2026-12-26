package de.jakob.lotm.gui.custom.advancement_unlocks;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.network.packets.toClient.AdvancementUnlocksPacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public class AdvancementUnlocksScreen extends Screen {
   private static final Deque<AdvancementUnlocksPacket> PENDING = new ArrayDeque<>();
   private static final String UI = "gui.lotmcraft.advancement_unlocks.";
   private static final int PANEL_W = 270;
   private static final int HEADER_H = 48;
   private static final int FOOTER_H = 30;
   private static final int PADDING = 10;
   private static final int ENTRY_H = 22;
   private static final int SUB_H = 11;
   private static final int SECTION_H = 18;
   private static final int ICON = 16;
   private static final int GOLD = -3563446;
   private static final int GOLD_DARK = -8758748;
   private static final int GOLD_LIGHT = -797559;
   private static final int INK = -1450816;
   private static final int INK_DIM = -6517904;
   private static final int LEATHER_TOP = -232056286;
   private static final int LEATHER_BOTTOM = -233567470;
   private final AdvancementUnlocksPacket packet;
   private final List<AdvancementUnlocksScreen.Row> rows = new ArrayList<>();
   private final int accent;
   private int contentHeight;
   private int scroll;
   private int left;
   private int top;
   private int panelH;

   public AdvancementUnlocksScreen(AdvancementUnlocksPacket packet) {
      super(Component.translatable("gui.lotmcraft.advancement_unlocks.title"));
      this.packet = packet;
      this.accent = BeyonderData.pathwayInfos.containsKey(packet.pathway()) ? 0xFF000000 | BeyonderData.pathwayInfos.get(packet.pathway()).color() : -797559;
      this.buildRows();
   }

   public static void queue(AdvancementUnlocksPacket packet) {
      PENDING.add(packet);
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         PENDING.clear();
      } else if (mc.screen == null && !PENDING.isEmpty()) {
         mc.setScreen(new AdvancementUnlocksScreen(PENDING.poll()));
         mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F));
      }
   }

   private void buildRows() {
      Map<String, List<String>> subsByAbility = new LinkedHashMap<>();

      for (String entry : this.packet.subAbilities()) {
         int split = entry.indexOf("|");
         if (split >= 0) {
            subsByAbility.computeIfAbsent(entry.substring(0, split), k -> new ArrayList<>()).add(entry.substring(split + 1));
         }
      }

      Set<String> newAbilities = new HashSet<>(this.packet.abilities());
      List<AdvancementUnlocksScreen.Row> subRows = new ArrayList<>();

      for (Map.Entry<String, List<String>> entryx : subsByAbility.entrySet()) {
         if (!newAbilities.contains(entryx.getKey())) {
            Ability ability = LOTMCraft.abilityHandler.getById(entryx.getKey());
            if (ability != null) {
               for (String key : entryx.getValue()) {
                  subRows.add(
                     new AdvancementUnlocksScreen.Entry(
                        ability.getTextureLocation(),
                        Component.translatable(key),
                        Component.translatable("gui.lotmcraft.advancement_unlocks.sub_of", new Object[]{ability.getName()}),
                        null,
                        true
                     )
                  );
               }
            }
         }
      }

      this.addSection(Component.translatable("gui.lotmcraft.advancement_unlocks.new_sub_abilities"), -797559, subRows);
      List<AdvancementUnlocksScreen.Row> abilityRows = new ArrayList<>();

      for (String id : this.packet.abilities()) {
         Ability ability = LOTMCraft.abilityHandler.getById(id);
         if (ability != null) {
            abilityRows.add(new AdvancementUnlocksScreen.Entry(ability.getTextureLocation(), ability.getName(), null, ability.getDescription(), false));

            for (String key : subsByAbility.getOrDefault(id, List.of())) {
               abilityRows.add(new AdvancementUnlocksScreen.Sub(Component.translatable(key)));
            }
         }
      }

      this.addSection(Component.translatable("gui.lotmcraft.advancement_unlocks.new_abilities"), this.accent, abilityRows);
      List<AdvancementUnlocksScreen.Row> passiveRows = new ArrayList<>();

      for (String idx : this.packet.passives()) {
         PassiveAbility passive = PassiveAbilityHandler.getById(idx);
         if (passive != null) {
            String descriptionKey = "ability.lotmcraft." + idx + ".description";
            passiveRows.add(
               new AdvancementUnlocksScreen.Entry(
                  passive.getTexture(), passive.getName(), null, I18n.exists(descriptionKey) ? passive.getDescription() : null, false
               )
            );
         }
      }

      this.addSection(Component.translatable("gui.lotmcraft.advancement_unlocks.new_passives"), this.accent, passiveRows);
      this.contentHeight = this.rows.stream().mapToInt(AdvancementUnlocksScreen.Row::height).sum();
   }

   private void addSection(Component title, int color, List<AdvancementUnlocksScreen.Row> sectionRows) {
      if (!sectionRows.isEmpty()) {
         if (!this.rows.isEmpty()) {
            this.rows.add(new AdvancementUnlocksScreen.Spacer());
         }

         this.rows.add(new AdvancementUnlocksScreen.Section(title, color));
         this.rows.addAll(sectionRows);
      }
   }

   protected void init() {
      this.panelH = Math.min(this.height - 20, 48 + this.contentHeight + 10 + 30);
      this.left = (this.width - 270) / 2;
      this.top = (this.height - this.panelH) / 2;
      this.scroll = Mth.clamp(this.scroll, 0, this.maxScroll());
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.lotmcraft.advancement_unlocks.continue"), b -> this.onClose())
            .bounds(this.left + 135 - 50, this.top + this.panelH - 30 + 4, 100, 20)
            .build()
      );
   }

   private int viewTop() {
      return this.top + 48;
   }

   private int viewBottom() {
      return this.top + this.panelH - 30;
   }

   private int maxScroll() {
      return Math.max(0, this.contentHeight - (this.viewBottom() - this.viewTop()));
   }

   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(g, mouseX, mouseY, partialTick);
      this.drawFrame(g, this.left, this.top, 270, this.panelH);
      g.fillGradient(this.left + 1, this.top + 1, this.left + 270 - 1, this.top + 48 - 6, this.accent & 16777215 | 1073741824, 0);
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      this.renderHeader(g);
      int viewTop = this.viewTop();
      int viewBottom = this.viewBottom();
      AdvancementUnlocksScreen.Entry hovered = null;
      g.enableScissor(this.left + 2, viewTop, this.left + 270 - 2, viewBottom);
      int y = viewTop - this.scroll;

      for (AdvancementUnlocksScreen.Row row : this.rows) {
         if (y + row.height() > viewTop && y < viewBottom) {
            if (row instanceof AdvancementUnlocksScreen.Section section) {
               this.drawSection(g, section, y);
            } else if (row instanceof AdvancementUnlocksScreen.Entry entry) {
               boolean hover = mouseY >= viewTop && mouseY < viewBottom && inside(this.left + 10, y, 250, 22, mouseX, mouseY);
               this.drawEntry(g, entry, y, hover);
               if (hover) {
                  hovered = entry;
               }
            } else if (row instanceof AdvancementUnlocksScreen.Sub sub) {
               this.drawSub(g, sub, y);
            }
         }

         y += row.height();
      }

      g.disableScissor();
      if (this.maxScroll() > 0) {
         this.drawScrollbar(g, viewTop, viewBottom);
      }

      this.drawDivider(g, this.left + 10, viewBottom + 1, 250);
      if (hovered != null && hovered.description() != null) {
         g.renderTooltip(this.font, this.font.split(hovered.description(), 200), mouseX, mouseY);
      }
   }

   private void renderHeader(GuiGraphics g) {
      int cx = this.left + 135;
      Component heading = this.title.copy().withStyle(ChatFormatting.BOLD);
      g.drawString(this.font, heading, cx - this.font.width(heading) / 2, this.top + 9, -797559, true);
      String sequenceName = BeyonderData.getSequenceName(this.packet.pathway(), this.packet.sequence());
      Component sequence = Component.translatable("gui.lotmcraft.advancement_unlocks.sequence", new Object[]{this.packet.sequence(), sequenceName});
      List<FormattedCharSequence> lines = this.font.split(sequence, 250);
      int ly = this.top + 23;

      for (FormattedCharSequence line : lines.subList(0, Math.min(2, lines.size()))) {
         g.drawString(this.font, line, cx - this.font.width(line) / 2, ly, this.accent, true);
         ly += 10;
      }

      this.drawDivider(g, this.left + 10, this.top + 48 - 3, 250);
   }

   private void drawSection(GuiGraphics g, AdvancementUnlocksScreen.Section section, int y) {
      int x = this.left + 10;
      drawDiamond(g, x + 2, y + 7, 2, section.color());
      g.drawString(this.font, section.title().copy().withStyle(ChatFormatting.BOLD), x + 8, y + 3, section.color(), false);
      int lineStart = x + 12 + this.font.width(section.title().copy().withStyle(ChatFormatting.BOLD));
      int lineEnd = this.left + 270 - 10;
      if (lineStart < lineEnd) {
         g.fill(lineStart, y + 7, lineEnd, y + 8, section.color() & 16777215 | 1342177280);
      }
   }

   private void drawEntry(GuiGraphics g, AdvancementUnlocksScreen.Entry entry, int y, boolean hover) {
      int x = this.left + 10;
      int w = 250;
      if (entry.highlight()) {
         g.fillGradient(x, y + 1, x + w, y + 22 - 1, 1089721481, 351523977);
         g.fill(x, y + 1, x + 2, y + 22 - 1, -797559);
      } else if (hover) {
         g.fill(x, y + 1, x + w, y + 22 - 1, 553648127);
      }

      g.fill(x + 4, y + 2, x + 6 + 16, y + 4 + 16, 1610612736);
      g.blit(entry.icon(), x + 5, y + 3, 0.0F, 0.0F, 16, 16, 16, 16);
      int tx = x + 10 + 16;
      int badgeW = 0;
      if (entry.highlight()) {
         Component badge = Component.translatable("gui.lotmcraft.advancement_unlocks.new_badge").withStyle(ChatFormatting.BOLD);
         badgeW = this.font.width(badge) + 6;
         int bx = x + w - badgeW - 3;
         g.fill(bx, y + 6, bx + badgeW, y + 22 - 6, -7590611);
         g.drawString(this.font, badge, bx + 3, y + 7, -2854, false);
         badgeW += 6;
      }

      int maxText = x + w - tx - badgeW - 2;
      Component name = entry.name().copy().withStyle(ChatFormatting.BOLD);
      if (entry.detail() == null) {
         g.drawString(this.font, this.ellipsize(name, maxText), tx, y + 7, entry.highlight() ? -797559 : -1450816, false);
      } else {
         g.drawString(this.font, this.ellipsize(name, maxText), tx, y + 2, entry.highlight() ? -797559 : -1450816, false);
         g.drawString(this.font, this.ellipsize(entry.detail(), maxText), tx, y + 12, -6517904, false);
      }
   }

   private void drawSub(GuiGraphics g, AdvancementUnlocksScreen.Sub sub, int y) {
      int x = this.left + 10 + 26;
      drawDiamond(g, x, y + 4, 2, -3563446);
      g.drawString(this.font, this.ellipsize(sub.name(), this.left + 270 - 10 - x - 8), x + 6, y, -6517904, false);
   }

   private FormattedCharSequence ellipsize(Component text, int maxWidth) {
      if (this.font.width(text) <= maxWidth) {
         return text.getVisualOrderText();
      } else {
         String plain = this.font.plainSubstrByWidth(text.getString(), maxWidth - this.font.width("...")) + "...";
         return Component.literal(plain).withStyle(text.getStyle()).getVisualOrderText();
      }
   }

   private void drawScrollbar(GuiGraphics g, int viewTop, int viewBottom) {
      int trackX = this.left + 270 - 6;
      int trackH = viewBottom - viewTop - 4;
      g.fill(trackX, viewTop + 2, trackX + 3, viewTop + 2 + trackH, 1342177280);
      int thumbH = Math.max(12, trackH * trackH / this.contentHeight);
      int thumbY = viewTop + 2 + (trackH - thumbH) * this.scroll / this.maxScroll();
      g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, -3563446);
   }

   private void drawFrame(GuiGraphics g, int x, int y, int w, int h) {
      g.fill(x - 2, y - 2, x + w + 2, y + h + 2, -16120569);
      g.fill(x - 1, y - 1, x + w + 1, y + h + 1, -3563446);
      g.fill(x, y, x + w, y + h, -8758748);
      g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, -232056286, -233567470);

      for (int[] c : new int[][]{{x, y}, {x + w - 1, y}, {x, y + h - 1}, {x + w - 1, y + h - 1}}) {
         drawDiamond(g, c[0], c[1], 2, -797559);
      }
   }

   private void drawDivider(GuiGraphics g, int x, int y, int w) {
      int mid = x + w / 2;

      for (int i = x; i < mid - 4; i++) {
         float t = (float)(i - x) / Math.max(1, mid - 4 - x);
         g.fill(i, y, i + 1, y + 1, (int)(t * 255.0F) << 24 | 13213770);
      }

      for (int i = mid + 5; i < x + w; i++) {
         float t = 1.0F - (float)(i - mid - 5) / Math.max(1, x + w - mid - 5);
         g.fill(i, y, i + 1, y + 1, (int)(t * 255.0F) << 24 | 13213770);
      }

      drawDiamond(g, mid, y, 2, -797559);
   }

   private static void drawDiamond(GuiGraphics g, int cx, int cy, int r, int color) {
      for (int i = -r; i <= r; i++) {
         int span = r - Math.abs(i);
         g.fill(cx - span, cy + i, cx + span + 1, cy + i + 1, color);
      }
   }

   private static boolean inside(int x, int y, int w, int h, double mx, double my) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll = Mth.clamp(this.scroll - (int)(scrollY * 12.0), 0, this.maxScroll());
      return true;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Entry(ResourceLocation icon, Component name, @Nullable Component detail, @Nullable Component description, boolean highlight)
      implements AdvancementUnlocksScreen.Row {
      @Override
      public int height() {
         return 22;
      }
   }

   private interface Row {
      int height();
   }

   private record Section(Component title, int color) implements AdvancementUnlocksScreen.Row {
      @Override
      public int height() {
         return 18;
      }
   }

   private record Spacer() implements AdvancementUnlocksScreen.Row {
      @Override
      public int height() {
         return 11;
      }
   }

   private record Sub(Component name) implements AdvancementUnlocksScreen.Row {
      @Override
      public int height() {
         return 11;
      }
   }
}
