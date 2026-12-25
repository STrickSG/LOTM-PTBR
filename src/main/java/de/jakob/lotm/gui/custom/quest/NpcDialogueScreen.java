package de.jakob.lotm.gui.custom.quest;

import de.jakob.lotm.gui.custom.brass.BrassButton;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenNpcDialoguePacket;
import de.jakob.lotm.network.packets.toServer.NpcDialogueChoicePacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public class NpcDialogueScreen extends Screen {
   private static final int WINDOW_WIDTH = 330;
   private static final int PAD = 14;
   private static final int PORTRAIT_W = 54;
   private static final int PORTRAIT_H = 70;
   private static final int TOP = 14;
   private static final int LINE_H = 10;
   private static final int PARAGRAPH_GAP = 5;
   private static final int BUTTON_H = 18;
   private static final int BUTTON_GAP = 3;
   private static final float CHARS_PER_MS = 0.0625F;
   private OpenNpcDialoguePacket packet;
   private LivingEntity npc;
   private int accent = 14264655;
   private final List<List<FormattedCharSequence>> paragraphs = new ArrayList<>();
   private int totalChars;
   private long revealStart;
   private boolean revealed;
   private boolean waiting;
   private int waitingTicks;
   private int leftPos;
   private int topPos;
   private int windowHeight;
   private int textHeight;

   public NpcDialogueScreen(OpenNpcDialoguePacket packet) {
      super(packet.speaker());
      this.packet = packet;
   }

   public int npcId() {
      return this.packet.npcId();
   }

   public void update(OpenNpcDialoguePacket packet) {
      this.packet = packet;
      this.waiting = false;
      this.rebuildWidgets();
   }

   private int textX() {
      return this.leftPos + 14 + 54 + 10;
   }

   private int textW() {
      return 232;
   }

   protected void init() {
      super.init();
      if (this.minecraft != null && this.minecraft.level != null && this.minecraft.level.getEntity(this.packet.npcId()) instanceof LivingEntity living) {
         this.npc = living;
         if (BeyonderData.isBeyonder(living)) {
            this.accent = BrassUi.pathwayColor(BeyonderData.getPathway(living));
         }
      }

      this.paragraphs.clear();
      this.totalChars = 0;
      this.textHeight = 14;

      for (Component line : this.packet.lines()) {
         List<FormattedCharSequence> wrapped = this.font.split(line, this.textW());
         this.paragraphs.add(wrapped);

         for (FormattedCharSequence seq : wrapped) {
            this.totalChars = this.totalChars + length(seq);
         }

         this.textHeight = this.textHeight + wrapped.size() * 10 + 5;
      }

      this.revealStart = System.currentTimeMillis();
      this.revealed = false;
      int count = this.packet.optionIds().size();
      boolean twoColumns = count > 4;
      int rows = twoColumns ? (count + 1) / 2 : count;
      int optionsHeight = rows * 21;
      int bodyHeight = Math.max(70, this.textHeight);
      int desired = 14 + bodyHeight + 10 + optionsHeight + 14;
      this.windowHeight = Mth.clamp(desired, 120, Math.max(120, this.height - 12));
      this.leftPos = (this.width - 330) / 2;
      this.topPos = Math.max(6, this.height - this.windowHeight - 18);
      int buttonsTop = this.topPos + this.windowHeight - 14 - optionsHeight + 3;
      int innerW = 302;
      int colW = twoColumns ? (innerW - 4) / 2 : innerW;

      for (int i = 0; i < count; i++) {
         int col = twoColumns ? i % 2 : 0;
         int row = twoColumns ? i / 2 : i;
         String id = this.packet.optionIds().get(i);
         int tone = this.packet.optionTones().get(i);
         Component label = Component.literal(i + 1 + ". ").append(this.packet.optionLabels().get(i));
         BrassButton button = new BrassButton(this.leftPos + 14 + col * (colW + 4), buttonsTop + row * 21, colW, 18, label, b -> this.pick(id));
         switch (tone) {
            case 1:
               button.textColor(-11152).glow(16766064);
               break;
            case 2:
               button.textColor(-7350636).glow(7329402);
               break;
            case 3:
               button.textColor(-7567758).glow(12103318);
               break;
            case 4:
               button.textColor(-2065814).glow(14711402);
               break;
            default:
               button.textColor(-1519724).glow(14264655);
         }

         this.addRenderableWidget(button);
      }
   }

   private void pick(String id) {
      if (!this.waiting) {
         if (!this.revealed) {
            this.revealed = true;
         }

         if ("close".equals(id)) {
            this.onClose();
         } else {
            this.waiting = true;
            this.waitingTicks = 0;
            PacketHandler.sendToServer(new NpcDialogueChoicePacket(this.packet.npcId(), id));
         }
      }
   }

   public void tick() {
      super.tick();
      if (this.waiting && ++this.waitingTicks > 40) {
         this.waiting = false;
      }

      if (this.minecraft != null
         && this.minecraft.player != null
         && (this.npc == null || !this.npc.isAlive() || this.npc.isRemoved() || this.npc.distanceToSqr(this.minecraft.player) > 144.0)) {
         this.onClose();
      }
   }

   public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      g.fillGradient(0, this.height / 3, this.width, this.height, 0, -1610612736);
   }

   public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g, mouseX, mouseY, partialTick);
      int x = this.leftPos;
      int y = this.topPos;
      BrassUi.frame(g, x, y, 330, this.windowHeight);
      int px = x + 14;
      int py = y + 14;
      BrassUi.inset(g, px, py, 54, 70);
      g.fillGradient(px + 3, py + 3, px + 54 - 3, py + 70 - 3, 0, 1073741824 | this.accent);
      if (this.npc != null) {
         BrassUi.portrait(g, this.npc, px + 3, py + 3, px + 54 - 3, py + 70 - 3, mouseX, mouseY);
      }

      g.fill(px + 3, py + 70 - 4, px + 54 - 3, py + 70 - 3, 0xFF000000 | this.accent);
      int tx = this.textX();
      Component name = BrassUi.ellipsize(this.font, this.packet.speaker(), this.textW() - 12);
      int plateW = Math.min(this.textW(), this.font.width(name) + 24);
      BrassUi.nameplate(g, tx - 4, y + 14 - 4, plateW, 16);
      g.drawString(this.font, name, tx + 8, y + 14, -11152, true);
      int shown = this.revealed ? Integer.MAX_VALUE : (int)((float)(System.currentTimeMillis() - this.revealStart) * 0.0625F);
      if (shown >= this.totalChars) {
         this.revealed = true;
      }

      int ty = y + 14 + 18;
      int budget = shown;

      label55:
      for (List<FormattedCharSequence> paragraph : this.paragraphs) {
         for (FormattedCharSequence line : paragraph) {
            if (budget <= 0) {
               break label55;
            }

            int len = length(line);
            FormattedCharSequence part = budget >= len ? line : cut(line, budget);
            g.drawString(this.font, part, tx, ty, -2568004, false);
            budget -= len;
            ty += 10;
         }

         ty += 5;
      }

      if (this.revealed && System.currentTimeMillis() / 500L % 2L == 0L) {
         g.drawString(this.font, "▼", x + 330 - 14 - 8, y + 14 + Math.max(70, this.textHeight) - 4, 0xFF000000 | this.accent, false);
      }

      BrassUi.divider(g, x + 14, y + 14 + Math.max(70, this.textHeight) + 3, 302);

      for (Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (super.mouseClicked(mouseX, mouseY, button)) {
         return true;
      } else if (!this.revealed) {
         this.revealed = true;
         return true;
      } else {
         return false;
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode >= 49 && keyCode <= 57) {
         int index = keyCode - 49;
         if (index < this.packet.optionIds().size()) {
            this.pick(this.packet.optionIds().get(index));
            return true;
         }
      }

      if ((keyCode == 32 || keyCode == 257) && !this.revealed) {
         this.revealed = true;
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static int length(FormattedCharSequence seq) {
      int[] n = new int[]{0};
      seq.accept((index, style, codePoint) -> {
         n[0]++;
         return true;
      });
      return n[0];
   }

   private static FormattedCharSequence cut(FormattedCharSequence seq, int chars) {
      List<Style> styles = new ArrayList<>();
      List<Integer> codePoints = new ArrayList<>();
      seq.accept((index, style, codePoint) -> {
         if (codePoints.size() >= chars) {
            return false;
         } else {
            styles.add(style);
            codePoints.add(codePoint);
            return true;
         }
      });
      return sink -> {
         for (int i = 0; i < codePoints.size(); i++) {
            if (!sink.accept(i, styles.get(i), codePoints.get(i))) {
               return false;
            }
         }

         return true;
      };
   }
}
