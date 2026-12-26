package de.jakob.lotm.gui.custom.grimoire;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtAttribute;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtComponent;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtModifier;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtPrinciple;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtShape;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.MysticArt;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.GrimoireHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.GrimoireActionPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import de.jakob.lotm.util.data.AbilityWheelClientData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class GrimoireScreen extends Screen {
   private static final int MARGIN = 8;
   private static final int GAP = 6;
   private static final int ROW = 13;
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_BODY = -2568004;
   private static final int TEXT_DIM = -7567758;
   private static final int TEXT_BAD = -2072518;
   private static final int TEXT_WARN = -1518742;
   private static final int ACCENT = -7557633;
   private static final int RULE = 1725540687;
   private static final int HOVER = 579644927;
   private static final int SELECTED = 1150070271;
   private static final int BUTTON = 1426063360;
   private static final int BUTTON_HOVER = 1720495615;
   private static final int BUTTON_OFF = 855638016;
   private static final int BAR_BACK = -15068146;
   private static final int[] COLORS = new int[]{9219583, 16738890, 16757575, 16769146, 12120224, 4907184, 7000319, 13143295, 16747720, 15790320, 8022684};
   private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");
   private final List<GrimoireScreen.Hit> hits = new ArrayList<>();
   private int selected = -1;
   private MysticArt draft = new MysticArt();
   private EditBox nameBox;
   private int listScroll;
   private int editorScroll;
   private int infoScroll;
   private int editorHeight;
   private int infoHeight;
   private int specialty;
   private int clipTop;
   private int clipBottom;
   private Component tooltip;

   public GrimoireScreen(int index) {
      super(Component.translatable("gui.lotmcraft.grimoire.title"));
      this.select(index);
   }

   private int listW() {
      return Math.max(100, Math.min(140, this.width * 22 / 100));
   }

   private int infoW() {
      return Math.max(130, Math.min(170, this.width * 28 / 100));
   }

   private int editorX() {
      return 8 + this.listW() + 6;
   }

   private int editorW() {
      return Math.max(110, this.width - 16 - this.listW() - this.infoW() - 12);
   }

   private int infoX() {
      return this.width - 8 - this.infoW();
   }

   private int panelTop() {
      return 8;
   }

   private int panelBottom() {
      return this.height - 8;
   }

   protected void init() {
      this.nameBox = new EditBox(
         this.font, this.editorX() + 6, this.panelTop() + 19, this.editorW() - 12, 14, Component.translatable("gui.lotmcraft.grimoire.name")
      );
      this.nameBox.setMaxLength(64);
      this.nameBox.setFilter(text -> !text.contains("%"));
      this.nameBox.setHint(Component.translatable("gui.lotmcraft.grimoire.name").withStyle(ChatFormatting.DARK_GRAY));
      this.nameBox.setValue(this.draft.getName());
      this.nameBox.setResponder(text -> this.draft.setName(text));
      this.addRenderableWidget(this.nameBox);
   }

   public boolean isPauseScreen() {
      return false;
   }

   private List<MysticArt> arts() {
      Player player = Minecraft.getInstance().player;
      return player == null ? List.of() : ((KnowledgeComponent)player.getData(ModAttachments.KNOWLEDGE)).getArts();
   }

   private MysticArt saved() {
      List<MysticArt> arts = this.arts();
      return this.selected >= 0 && this.selected < arts.size() ? arts.get(this.selected) : null;
   }

   private void select(int index) {
      List<MysticArt> arts = this.arts();
      if (index >= 0 && index < arts.size()) {
         this.selected = index;
         this.draft = arts.get(index).copy();
      } else {
         this.selected = -1;
         this.draft = new MysticArt();
      }

      this.editorScroll = 0;
      if (this.nameBox != null) {
         this.nameBox.setValue(this.draft.getName());
      }
   }

   private void send(int action, int index, String text, CompoundTag tag) {
      PacketHandler.sendToServer(new GrimoireActionPacket(action, index, text, tag));
   }

   private void save() {
      boolean fresh = this.saved() == null;
      this.send(0, fresh ? -1 : this.selected, "", this.draft.save());
      if (fresh) {
         this.selected = this.arts().size();
      }
   }

   private static List<String> imitations() {
      List<String> ids = AbilityWheelClientData.getCopiedAbilityIds();
      List<String> types = AbilityWheelClientData.getCopiedAbilityCopyTypes();
      List<String> found = new ArrayList<>();

      for (int i = 0; i < ids.size() && i < types.size(); i++) {
         String id = ids.get(i).split(":")[0];
         if ("imitation".equals(types.get(i)) && !found.contains(id)) {
            found.add(id);
         }
      }

      return found;
   }

   private static GrimoireHandler.Source source(Player player, ArtPrinciple principle) {
      GrimoireHandler.Source source = GrimoireHandler.source(player, principle);
      if (source != GrimoireHandler.Source.NONE) {
         return source;
      } else {
         for (String id : imitations()) {
            Ability ability = LOTMCraft.abilityHandler.getById(id);
            if (ability != null && ArtPrinciple.of(ability).contains(principle)) {
               return GrimoireHandler.Source.IMITATION;
            }
         }

         return GrimoireHandler.Source.NONE;
      }
   }

   private static List<String> specialties() {
      List<String> found = new ArrayList<>();

      for (String pathway : BeyonderData.implementedPathways) {
         if (!ArtPrinciple.ofPathway(pathway).isEmpty()) {
            found.add(pathway);
         }
      }

      return found;
   }

   private static <E extends Enum<E>> E cycle(E[] values, E current, int steps) {
      return values[Math.floorMod(current.ordinal() + Integer.signum(steps), values.length)];
   }

   private static String percent(float value) {
      return String.format(Locale.ROOT, "%.0f%%", value * 100.0F);
   }

   private static String names(List<ArtPrinciple> principles) {
      return principles.stream().map(principle -> Component.translatable(principle.key()).getString()).collect(Collectors.joining(" / "));
   }

   private static String taggedPathways(ArtPrinciple principle) {
      List<String> found = new ArrayList<>();

      for (String pathway : BeyonderData.implementedPathways) {
         if (ArtPrinciple.tagged(pathway, principle)) {
            found.add(WhiteTowerUtil.pathwayName(pathway).getString());
         }
      }

      return String.join(", ", found);
   }

   private int colorIndex() {
      for (int i = 0; i < COLORS.length; i++) {
         if (COLORS[i] == this.draft.getColor()) {
            return i;
         }
      }

      return 0;
   }

   private void clip(int top, int bottom) {
      this.clipTop = top;
      this.clipBottom = bottom;
   }

   private boolean visible(int y, int h) {
      return y >= this.clipTop && y + h <= this.clipBottom;
   }

   private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
      return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
   }

   private void button(GuiGraphics g, int x, int y, int w, int h, Component label, boolean enabled, int mouseX, int mouseY, Consumer<Boolean> action) {
      boolean shown = this.visible(y, h);
      boolean hover = enabled && shown && inside(mouseX, mouseY, x, y, w, h);
      g.fill(x, y, x + w, y + h, !enabled ? 855638016 : (hover ? 1720495615 : 1426063360));
      g.renderOutline(x, y, w, h, enabled ? 1725540687 : 587202559);
      String text = this.font.plainSubstrByWidth(label.getString(), w - 4);
      g.drawString(this.font, text, x + (w - this.font.width(text)) / 2, y + (h - 8) / 2 + 1, enabled ? -2568004 : -7567758, false);
      if (enabled && shown) {
         this.hits.add(new GrimoireScreen.Hit(x, y, w, h, action));
      }
   }

   private void selector(
      GuiGraphics g, int x, int y, int w, Component label, Component value, int color, int mouseX, int mouseY, IntConsumer step, Component hint
   ) {
      int labelW = Math.min(64, w / 3);
      g.drawString(this.font, this.font.plainSubstrByWidth(label.getString(), labelW - 3), x, y + 2, -7567758, false);
      int left = x + labelW;
      int right = x + w - 11;
      this.button(g, left, y, 11, 11, Component.literal("<"), true, mouseX, mouseY, shift -> step.accept(shift ? -5 : -1));
      this.button(g, right, y, 11, 11, Component.literal(">"), true, mouseX, mouseY, shift -> step.accept(shift ? 5 : 1));
      String text = this.font.plainSubstrByWidth(value.getString(), right - left - 14);
      g.drawString(this.font, text, (left + 11 + right) / 2 - this.font.width(text) / 2, y + 2, color, false);
      if (hint != null
         && this.visible(y, 11)
         && inside(mouseX, mouseY, x, y, w, 11)
         && !inside(mouseX, mouseY, left, y, 11, 11)
         && !inside(mouseX, mouseY, right, y, 11, 11)) {
         this.tooltip = hint;
      }
   }

   private void attribute(GuiGraphics g, int x, int y, int w, MysticArt.Slot slot, MysticArt saved, int mouseX, int mouseY) {
      ArtAttribute attribute = slot.attribute();
      float value = this.draft.value(slot);
      boolean comparable = saved != null && this.draft.sameStructure(saved);
      boolean beyond = comparable && !attribute.within(value, saved.inscribed(slot));
      MutableComponent hint = Component.translatable(
         "gui.lotmcraft.grimoire.range", new Object[]{attribute.format(attribute.min()), attribute.format(attribute.max())}
      );
      if (attribute.max() > slot.base().max() + 0.001F) {
         hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.raised", new Object[]{slot.base().format(slot.base().max())}));
      }

      if (comparable) {
         hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.inscribed_value", new Object[]{attribute.format(saved.inscribed(slot))}));
      }

      this.selector(
         g,
         x,
         y,
         w,
         Component.translatable(attribute.key()),
         Component.literal(attribute.format(value)),
         beyond ? -1518742 : -2568004,
         mouseX,
         mouseY,
         steps -> this.draft.setValue(slot, this.draft.value(slot) + steps * attribute.step()),
         hint
      );
   }

   private List<MysticArt.Slot> slots(String part) {
      return this.draft.slots().stream().filter(slot -> slot.part().equals(part)).toList();
   }

   public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g, mouseX, mouseY, partialTick);
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         this.hits.clear();
         this.tooltip = null;
         KnowledgeComponent codex = (KnowledgeComponent)player.getData(ModAttachments.KNOWLEDGE);
         int sequence = ClientBeyonderCache.getSequence(player.getUUID());
         boolean schooled = !codex.getSchool().isEmpty();
         this.nameBox.visible = schooled;
         if (schooled) {
            this.renderList(g, codex, sequence, mouseX, mouseY);
            this.renderEditor(g, codex, sequence, mouseX, mouseY);
            this.renderInfo(g, player, codex, sequence, mouseX, mouseY);
         } else {
            this.renderSchoolChoice(g, codex, mouseX, mouseY);
         }

         for (Renderable renderable : this.renderables) {
            renderable.render(g, mouseX, mouseY, partialTick);
         }

         if (this.tooltip != null) {
            g.renderTooltip(this.font, this.font.split(this.tooltip, 220), mouseX, mouseY);
         }
      }
   }

   private void renderSchoolChoice(GuiGraphics g, KnowledgeComponent codex, int mouseX, int mouseY) {
      int w = Math.min(this.width - 16, 240);
      int x = (this.width - w) / 2;
      int left = x + 8;
      int inner = w - 16;
      List<FormattedCharSequence> intro = this.font.split(Component.translatable("gui.lotmcraft.grimoire.school.first"), inner);
      List<FormattedCharSequence> confirm = this.font.split(Component.translatable("gui.lotmcraft.grimoire.school.confirm"), inner);
      int h = 22 + intro.size() * 9 + 6 + 43 + confirm.size() * 9 + 6;
      int top = Math.max(8, (this.height - h) / 2);
      g.blitSprite(SPR_DRAWER, x, top, w, h);
      this.clip(top, top + h);
      g.drawString(this.font, this.title.copy().withStyle(ChatFormatting.BOLD), left, top + 6, -731766, true);
      g.fill(x + 4, top + 17, x + w - 4, top + 18, 1725540687);
      int y = top + 22;

      for (FormattedCharSequence line : intro) {
         g.drawString(this.font, line, left, y, -2568004, false);
         y += 9;
      }

      y = this.renderSchool(g, codex, left, y + 6, inner, mouseX, mouseY);

      for (FormattedCharSequence line : confirm) {
         g.drawString(this.font, line, left, y, -7567758, false);
         y += 9;
      }
   }

   private void renderList(GuiGraphics g, KnowledgeComponent codex, int sequence, int mouseX, int mouseY) {
      int x = 8;
      int w = this.listW();
      int top = this.panelTop();
      int bottom = this.panelBottom();
      g.blitSprite(SPR_DRAWER, x, top, w, bottom - top);
      g.drawString(this.font, this.title.copy().withStyle(ChatFormatting.BOLD), x + 6, top + 6, -731766, true);
      int limit = MysticArt.equipLimit(sequence);
      String count = GrimoireHandler.equipped(codex) + "/" + (limit == Integer.MAX_VALUE ? "∞" : String.valueOf(limit));
      int countX = x + w - 6 - this.font.width(count);
      g.drawString(this.font, count, countX, top + 6, -7567758, false);
      if (inside(mouseX, mouseY, countX, top + 6, this.font.width(count), 9)) {
         this.tooltip = Component.translatable("gui.lotmcraft.grimoire.equipped_hint");
      }

      g.fill(x + 4, top + 17, x + w - 4, top + 18, 1725540687);
      this.clip(top, bottom);
      this.button(g, x + 6, top + 21, w - 12, 13, Component.translatable("gui.lotmcraft.grimoire.new"), true, mouseX, mouseY, shift -> this.select(-1));
      List<MysticArt> arts = codex.getArts();
      int listTop = top + 38;
      int listBottom = bottom - 6;
      int visibleRows = Math.max(1, (listBottom - listTop) / 13);
      this.listScroll = Math.max(0, Math.min(this.listScroll, arts.size() - visibleRows));
      this.clip(listTop, listBottom);
      if (arts.isEmpty()) {
         g.drawString(this.font, Component.translatable("gui.lotmcraft.grimoire.empty"), x + 7, listTop + 2, -7567758, false);
      }

      for (int i = this.listScroll; i < arts.size() && i - this.listScroll < visibleRows; i++) {
         MysticArt art = arts.get(i);
         int y = listTop + (i - this.listScroll) * 13;
         boolean hover = inside(mouseX, mouseY, x + 4, y, w - 8, 13);
         if (i == this.selected) {
            g.fill(x + 4, y, x + w - 4, y + 13, 1150070271);
         } else if (hover) {
            g.fill(x + 4, y, x + w - 4, y + 13, 579644927);
         }

         g.fill(x + 7, y + 4, x + 11, y + 8, art.getColor() | 0xFF000000);
         String complexity = String.valueOf(Math.round(GrimoireHandler.complexity(codex, art)));
         String name = this.font.plainSubstrByWidth((art.isEquipped() ? "★ " : "") + art.getName(), w - 26 - this.font.width(complexity));
         g.drawString(this.font, name, x + 14, y + 3, art.isEquipped() ? -731766 : -2568004, false);
         g.drawString(this.font, complexity, x + w - 7 - this.font.width(complexity), y + 3, -7567758, false);
         int index = i;
         this.hits.add(new GrimoireScreen.Hit(x + 4, y, w - 8, 13, shift -> this.select(index)));
      }

      this.clip(top, bottom);
   }

   private void renderEditor(GuiGraphics g, KnowledgeComponent codex, int sequence, int mouseX, int mouseY) {
      int x = this.editorX();
      int w = this.editorW();
      int top = this.panelTop();
      int bottom = this.panelBottom();
      g.blitSprite(SPR_DRAWER, x, top, w, bottom - top);
      MysticArt saved = this.saved();
      g.drawString(
         this.font,
         Component.translatable(saved == null ? "gui.lotmcraft.grimoire.new_art" : "gui.lotmcraft.grimoire.editing").withStyle(ChatFormatting.BOLD),
         x + 6,
         top + 6,
         -731766,
         true
      );
      int areaTop = top + 39;
      int areaBottom = bottom - 5;
      g.fill(x + 4, areaTop - 3, x + w - 4, areaTop - 2, 1725540687);
      this.editorScroll = Math.max(0, Math.min(this.editorScroll, this.editorHeight - (areaBottom - areaTop)));
      this.clip(areaTop, areaBottom);
      g.enableScissor(x + 2, areaTop, x + w - 2, areaBottom);
      int left = x + 6;
      int inner = w - 12;
      int start = areaTop + 2 - this.editorScroll;
      this.selector(
         g,
         left,
         start,
         inner,
         Component.translatable("gui.lotmcraft.grimoire.color"),
         Component.literal("■■■■"),
         this.draft.getColor() | 0xFF000000,
         mouseX,
         mouseY,
         steps -> this.draft.setColor(COLORS[Math.floorMod(this.colorIndex() + Integer.signum(steps), COLORS.length)]),
         Component.translatable("gui.lotmcraft.grimoire.color.desc")
      );
      int y = start + 17;
      this.selector(
         g,
         left,
         y,
         inner,
         Component.translatable("gui.lotmcraft.grimoire.shape"),
         Component.translatable(this.draft.getShape().key()),
         -731766,
         mouseX,
         mouseY,
         steps -> this.draft.setShape(cycle(ArtShape.values(), this.draft.getShape(), steps)),
         Component.translatable(this.draft.getShape().key() + ".desc")
      );
      y += 13;

      for (MysticArt.Slot slot : this.slots("shape")) {
         this.attribute(g, left + 8, y, inner - 8, slot, saved, mouseX, mouseY);
         y += 13;
      }

      y += 4;
      ArtComponent component = this.draft.getComponent();
      boolean fits = component.fits(this.draft.getShape());
      boolean known = GrimoireHandler.known(codex, component) && sequence <= component.unlockSequence() || saved != null && saved.getComponent() == component;
      MutableComponent componentHint = Component.translatable(component.key() + ".desc");
      if (!fits) {
         componentHint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.error.shape").withStyle(ChatFormatting.RED));
      }

      if (!known) {
         componentHint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.error.principle").withStyle(ChatFormatting.RED));
      }

      this.selector(
         g,
         left,
         y,
         inner,
         Component.translatable("gui.lotmcraft.grimoire.component"),
         Component.translatable(component.key()),
         fits && known ? -731766 : -2072518,
         mouseX,
         mouseY,
         steps -> this.draft.setComponent(cycle(ArtComponent.values(), this.draft.getComponent(), steps)),
         componentHint
      );
      y += 13;
      if (!component.principles.isEmpty()) {
         String line = Component.translatable(
               "gui.lotmcraft.grimoire.principle_line", new Object[]{names(component.principles), percent(GrimoireHandler.depth(codex, this.draft))}
            )
            .getString();
         g.drawString(this.font, this.font.plainSubstrByWidth(line, inner - 8), left + 8, y + 2, known ? -7567758 : -2072518, false);
         y += 13;
      }

      if (component == ArtComponent.IMITATE) {
         List<String> imitations = imitations();
         Ability ability = this.draft.getImitate().isEmpty() ? null : LOTMCraft.abilityHandler.getById(this.draft.getImitate());
         Component value = ability == null ? Component.translatable("gui.lotmcraft.grimoire.imitate_none") : ability.getName();
         this.selector(
            g,
            left + 8,
            y,
            inner - 8,
            Component.translatable("gui.lotmcraft.grimoire.imitate"),
            value,
            ability == null ? -2072518 : -2568004,
            mouseX,
            mouseY,
            steps -> {
               if (!imitations.isEmpty()) {
                  this.draft.setImitate(imitations.get(Math.floorMod(imitations.indexOf(this.draft.getImitate()) + Integer.signum(steps), imitations.size())));
               }
            },
            Component.translatable("gui.lotmcraft.grimoire.imitate.desc")
         );
         y += 13;
      }

      for (MysticArt.Slot slot : this.slots("component")) {
         this.attribute(g, left + 8, y, inner - 8, slot, saved, mouseX, mouseY);
         y += 13;
      }

      y += 4;
      int slotCount = MysticArt.modifierSlots(sequence);
      g.drawString(
         this.font,
         Component.translatable("gui.lotmcraft.grimoire.modifiers", new Object[]{this.draft.getModifiers().size(), slotCount}),
         left,
         y + 2,
         -731766,
         false
      );
      y += 13;

      for (ArtModifier modifier : ArtModifier.values()) {
         boolean on = this.draft.has(modifier);
         boolean modifierFits = this.draft.fits(modifier);
         boolean room = this.draft.getModifiers().size() < slotCount;
         boolean enabled = on || modifierFits && room;
         g.drawString(this.font, Component.translatable(modifier.key()), left + 8, y + 2, on ? -7557633 : (enabled ? -2568004 : -7567758), false);
         if (this.visible(y, 11) && inside(mouseX, mouseY, left, y, inner - 40, 11)) {
            MutableComponent hint = Component.translatable(modifier.key() + ".desc");
            if (!modifierFits) {
               hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.error.modifier").withStyle(ChatFormatting.RED));
            } else if (!room && !on) {
               hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.error.slots").withStyle(ChatFormatting.RED));
            }

            this.tooltip = hint;
         }

         this.button(
            g,
            left + inner - 34,
            y,
            34,
            11,
            Component.translatable(on ? "gui.lotmcraft.grimoire.on" : "gui.lotmcraft.grimoire.off"),
            enabled,
            mouseX,
            mouseY,
            shift -> this.draft.toggle(modifier)
         );
         y += 13;
         if (on) {
            for (MysticArt.Slot slot : this.slots(modifier.id())) {
               this.attribute(g, left + 16, y, inner - 16, slot, saved, mouseX, mouseY);
               y += 13;
            }

            if (modifier == ArtModifier.INCANTATION) {
               this.selector(
                  g,
                  left + 16,
                  y,
                  inner - 16,
                  Component.translatable("gui.lotmcraft.grimoire.material"),
                  Component.translatable("gui.lotmcraft.grimoire.material." + this.draft.getMaterial()),
                  -2568004,
                  mouseX,
                  mouseY,
                  steps -> this.draft
                     .setMaterial(
                        MysticArt.MATERIALS
                           .get(Math.floorMod(MysticArt.MATERIALS.indexOf(this.draft.getMaterial()) + Integer.signum(steps), MysticArt.MATERIALS.size()))
                     ),
                  Component.translatable("gui.lotmcraft.grimoire.material." + this.draft.getMaterial() + ".desc")
               );
               y += 13;
            }
         }
      }

      this.editorHeight = y - start + 4;
      g.disableScissor();
      this.clip(top, bottom);
   }

   private String validation(Player player, KnowledgeComponent codex, int sequence, MysticArt saved) {
      String error = GrimoireHandler.validate(player, this.draft, saved);
      if ("gui.lotmcraft.grimoire.error.imitate".equals(error) && imitations().contains(this.draft.getImitate())) {
         error = GrimoireHandler.complexity(codex, this.draft) > MysticArt.complexityCap(sequence) + 0.001F ? "gui.lotmcraft.grimoire.error.complexity" : null;
      }

      return error;
   }

   private void renderInfo(GuiGraphics g, Player player, KnowledgeComponent codex, int sequence, int mouseX, int mouseY) {
      int x = this.infoX();
      int w = this.infoW();
      int top = this.panelTop();
      int bottom = this.panelBottom();
      g.blitSprite(SPR_DRAWER, x, top, w, bottom - top);
      int areaTop = top + 4;
      int areaBottom = bottom - 4;
      this.infoScroll = Math.max(0, Math.min(this.infoScroll, this.infoHeight - (areaBottom - areaTop)));
      this.clip(areaTop, areaBottom);
      g.enableScissor(x + 2, areaTop, x + w - 2, areaBottom);
      int left = x + 6;
      int inner = w - 12;
      int start = areaTop + 3 - this.infoScroll;
      MysticArt saved = this.saved();
      float depth = GrimoireHandler.depth(codex, this.draft);
      float complexity = this.draft.complexity(depth);
      int cap = MysticArt.complexityCap(sequence);
      g.drawString(this.font, Component.translatable("gui.lotmcraft.grimoire.complexity").withStyle(ChatFormatting.BOLD), left, start, -731766, true);
      String amount = String.format(Locale.ROOT, "%.1f / %d", complexity, cap);
      g.drawString(this.font, amount, left + inner - this.font.width(amount), start, complexity > cap ? -2072518 : -2568004, false);
      int y = start + 11;
      g.fill(left, y, left + inner, y + 3, -15068146);
      g.fill(left, y, left + Math.round(inner * (cap <= 0 ? 1.0F : Math.min(1.0F, complexity / cap))), y + 3, complexity > cap ? -2072518 : -7557633);
      y += 7;
      boolean channeled = this.draft.has(ArtModifier.CHANNELED);
      g.drawString(
         this.font,
         Component.translatable(
            channeled ? "gui.lotmcraft.grimoire.cost.channeled" : "gui.lotmcraft.grimoire.cost",
            new Object[]{Math.round(MysticArt.cost(complexity) * (channeled ? 0.5F : 1.0F))}
         ),
         left,
         y,
         -2568004,
         false
      );
      y += 10;
      g.drawString(
         this.font,
         Component.translatable("gui.lotmcraft.grimoire.cooldown", new Object[]{String.format(Locale.ROOT, "%.1f", MysticArt.cooldown(complexity) / 20.0F)}),
         left,
         y,
         -2568004,
         false
      );
      y += 10;
      float power = (1.0F + 0.25F * depth) * (this.draft.has(ArtModifier.INCANTATION) ? 2 : 1);
      g.drawString(
         this.font, Component.translatable("gui.lotmcraft.grimoire.power", new Object[]{String.format(Locale.ROOT, "%.2f", power)}), left, y, -2568004, false
      );
      y += 12;
      String error = this.validation(player, codex, sequence, saved);
      boolean retune = saved != null && this.draft.sameStructure(saved) && this.draft.withinInscription(saved);
      Component status = Component.translatable(
         error != null ? error : (retune ? "gui.lotmcraft.grimoire.mode.retune" : "gui.lotmcraft.grimoire.mode.inscribe")
      );

      for (FormattedCharSequence part : this.font.split(status, inner)) {
         g.drawString(this.font, part, left, y, error != null ? -2072518 : -7567758, false);
         y += 9;
      }

      y += 3;
      int half = (inner - 4) / 2;
      this.button(
         g,
         left,
         y,
         half,
         13,
         Component.translatable(retune ? "gui.lotmcraft.grimoire.retune" : "gui.lotmcraft.grimoire.save"),
         error == null,
         mouseX,
         mouseY,
         shift -> this.save()
      );
      this.button(
         g,
         left + half + 4,
         y,
         inner - half - 4,
         13,
         Component.translatable(saved != null && saved.isEquipped() ? "gui.lotmcraft.grimoire.unequip" : "gui.lotmcraft.grimoire.equip"),
         saved != null,
         mouseX,
         mouseY,
         shift -> this.send(2, this.selected, "", new CompoundTag())
      );
      y += 16;
      this.button(
         g, left, y, half, 13, Component.translatable("gui.lotmcraft.grimoire.revert"), saved != null, mouseX, mouseY, shift -> this.select(this.selected)
      );
      this.button(
         g, left + half + 4, y, inner - half - 4, 13, Component.translatable("gui.lotmcraft.grimoire.delete"), saved != null, mouseX, mouseY, shift -> {
            if (shift) {
               this.send(1, this.selected, "", new CompoundTag());
               this.select(-1);
            }
         }
      );
      if (saved != null && this.visible(y, 13) && inside(mouseX, mouseY, left + half + 4, y, inner - half - 4, 13)) {
         this.tooltip = Component.translatable("gui.lotmcraft.grimoire.delete.hint");
      }

      y += 18;
      g.fill(left - 2, y, left + inner + 2, y + 1, 1725540687);
      y += 5;
      y = this.renderSchool(g, codex, left, y, inner, mouseX, mouseY);
      g.fill(left - 2, y, left + inner + 2, y + 1, 1725540687);
      y += 5;
      g.drawString(this.font, Component.translatable("gui.lotmcraft.grimoire.principles").withStyle(ChatFormatting.BOLD), left, y, -731766, true);
      y += 12;

      for (ArtPrinciple principle : ArtPrinciple.values()) {
         boolean inscribed = codex.hasPrinciple(principle.id());
         boolean locked = sequence > principle.unlockSequence;
         GrimoireHandler.Source source = !inscribed && !locked ? source(player, principle) : GrimoireHandler.Source.NONE;
         int color = inscribed ? -7557633 : (!locked && source != GrimoireHandler.Source.NONE ? -2568004 : -7567758);
         g.drawString(this.font, Component.translatable(principle.key()), left, y + 2, color, false);
         if (inscribed) {
            String value = percent(GrimoireHandler.depth(codex, principle));
            g.drawString(this.font, value, left + inner - this.font.width(value), y + 2, -2568004, false);
         } else if (locked) {
            String value = Component.translatable("gui.lotmcraft.grimoire.locked").getString();
            g.drawString(this.font, value, left + inner - this.font.width(value), y + 2, -7567758, false);
         } else {
            this.button(
               g,
               left + inner - 50,
               y,
               50,
               11,
               Component.translatable("gui.lotmcraft.grimoire.inscribe"),
               source != GrimoireHandler.Source.NONE,
               mouseX,
               mouseY,
               shift -> this.send(3, -1, principle.id(), new CompoundTag())
            );
         }

         if (this.visible(y, 11) && inside(mouseX, mouseY, left, y, inner - 52, 11)) {
            this.tooltip = this.principleHint(codex, principle, inscribed, locked, source);
         }

         y += 13;
      }

      this.infoHeight = y - start + 4;
      g.disableScissor();
      this.clip(top, bottom);
   }

   private Component principleHint(KnowledgeComponent codex, ArtPrinciple principle, boolean inscribed, boolean locked, GrimoireHandler.Source source) {
      MutableComponent hint = Component.translatable(principle.key()).withStyle(ChatFormatting.BOLD);
      if (principle.opposite() != null) {
         hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.opposed", new Object[]{Component.translatable(principle.opposite().key())}));
      }

      if (inscribed) {
         hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.depth", new Object[]{percent(GrimoireHandler.depth(codex, principle))}));
         if (GrimoireHandler.shielded(codex, principle)) {
            hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.shielded"));
         }
      } else if (locked) {
         hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.unlocks", new Object[]{principle.unlockSequence}));
      } else if (source == GrimoireHandler.Source.NONE) {
         hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.extract.none"));
      } else {
         hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.extract." + source.name().toLowerCase(Locale.ROOT)));
         hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.inscribe.cost", new Object[]{Math.round(60.0F)}));
      }

      hint.append("\n").append(Component.translatable("gui.lotmcraft.grimoire.tagged", new Object[]{taggedPathways(principle)}).withStyle(ChatFormatting.GRAY));
      return hint;
   }

   private int renderSchool(GuiGraphics g, KnowledgeComponent codex, int left, int y, int inner, int mouseX, int mouseY) {
      g.drawString(this.font, Component.translatable("gui.lotmcraft.grimoire.school").withStyle(ChatFormatting.BOLD), left, y, -731766, true);
      y += 12;
      if ("generalist".equals(codex.getSchool())) {
         g.drawString(this.font, Component.translatable("gui.lotmcraft.grimoire.school.generalist"), left, y, -2568004, false);
         if (this.visible(y, 9) && inside(mouseX, mouseY, left, y, inner, 9)) {
            this.tooltip = Component.translatable("gui.lotmcraft.grimoire.school.generalist.desc");
         }

         return y + 12;
      } else if ("specialist".equals(codex.getSchool())) {
         String text = Component.translatable("gui.lotmcraft.grimoire.school.specialist_of", new Object[]{WhiteTowerUtil.pathwayName(codex.getSpecialty())})
            .getString();
         g.drawString(this.font, this.font.plainSubstrByWidth(text, inner), left, y, -2568004, false);
         if (this.visible(y, 9) && inside(mouseX, mouseY, left, y, inner, 9)) {
            this.tooltip = Component.translatable("gui.lotmcraft.grimoire.school.principles", new Object[]{names(ArtPrinciple.ofPathway(codex.getSpecialty()))});
         }

         return y + 12;
      } else {
         List<String> pathways = specialties();
         if (pathways.isEmpty()) {
            return y;
         } else {
            this.specialty = Math.floorMod(this.specialty, pathways.size());
            String pathway = pathways.get(this.specialty);
            this.selector(
               g,
               left,
               y,
               inner,
               Component.translatable("gui.lotmcraft.grimoire.school.pathway"),
               WhiteTowerUtil.pathwayName(pathway),
               WhiteTowerUtil.pathwayColor(pathway) | 0xFF000000,
               mouseX,
               mouseY,
               steps -> this.specialty = this.specialty + Integer.signum(steps),
               Component.translatable("gui.lotmcraft.grimoire.school.principles", new Object[]{names(ArtPrinciple.ofPathway(pathway))})
            );
            y += 14;
            int half = (inner - 4) / 2;
            this.button(g, left, y, half, 13, Component.translatable("gui.lotmcraft.grimoire.school.specialist"), true, mouseX, mouseY, shift -> {
               if (shift) {
                  this.send(4, -1, pathway, new CompoundTag());
               }
            });
            this.button(
               g,
               left + half + 4,
               y,
               inner - half - 4,
               13,
               Component.translatable("gui.lotmcraft.grimoire.school.generalist"),
               true,
               mouseX,
               mouseY,
               shift -> {
                  if (shift) {
                     this.send(4, -1, "generalist", new CompoundTag());
                  }
               }
            );
            if (this.visible(y, 13) && inside(mouseX, mouseY, left, y, half, 13)) {
               this.tooltip = Component.translatable("gui.lotmcraft.grimoire.school.specialist.desc");
            }

            if (this.visible(y, 13) && inside(mouseX, mouseY, left + half + 4, y, inner - half - 4, 13)) {
               this.tooltip = Component.translatable("gui.lotmcraft.grimoire.school.generalist.desc");
            }

            return y + 17;
         }
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (super.mouseClicked(mouseX, mouseY, button)) {
         return true;
      } else if (button != 0) {
         return false;
      } else {
         for (int i = this.hits.size() - 1; i >= 0; i--) {
            GrimoireScreen.Hit hit = this.hits.get(i);
            if (hit.contains(mouseX, mouseY)) {
               Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
               hit.action().accept(hasShiftDown());
               return true;
            }
         }

         this.setFocused(null);
         return false;
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      int delta = scrollY > 0.0 ? -1 : 1;
      if (mouseX < this.editorX()) {
         this.listScroll = Math.max(0, this.listScroll + delta);
      } else if (mouseX < this.infoX()) {
         this.editorScroll = Math.max(0, this.editorScroll + delta * 13);
      } else {
         this.infoScroll = Math.max(0, this.infoScroll + delta * 13);
      }

      return true;
   }

   private record Hit(int x, int y, int w, int h, Consumer<Boolean> action) {
      private boolean contains(double mouseX, double mouseY) {
         return mouseX >= this.x && mouseX < this.x + this.w && mouseY >= this.y && mouseY < this.y + this.h;
      }
   }
}
