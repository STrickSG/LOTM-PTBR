package de.jakob.lotm.gui.custom.rhythm_game;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.RhythmGameResultPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

public class RhythmGameScreen extends Screen {
   private static final int PANEL = -1073081312;
   private static final int BORDER = -12607528;
   private static final int LANE = 1612726368;
   private static final int LINE = -1510145;
   private static final int NOTE = -8399617;
   private static final int TAIL = -1602235137;
   private static final int HELD = -8065;
   private static final int HIT = -9445238;
   private static final int MISS = -2076592;
   private static final int TEXT = -2560769;
   private static final int DIM = -8415830;
   private static final long LEAD_IN = 2500L;
   private static final long TRAVEL = 1050L;
   private static final long WINDOW = 75L;
   private static final long RELEASE_WINDOW = 90L;
   private static final long MIN_GAP = 190L;
   private static final long MAX_GAP = 480L;
   private static final long MIN_HOLD = 350L;
   private static final long MAX_HOLD = 950L;
   private static final float HOLD_CHANCE = 0.35F;
   private static final long RESULT_TIME = 2500L;
   private static final float[] SCALE = new float[]{0.6F, 0.67F, 0.75F, 0.8F, 0.9F, 1.0F, 1.12F, 1.2F, 1.33F, 1.5F};
   private static final int PANEL_WIDTH = 360;
   private static final int PANEL_HEIGHT = 120;
   private final long[] times;
   private final long[] ends;
   private final int[] states;
   private final float[] pitches;
   private final long start;
   private int hits;
   private int wrong;
   private long finishedAt = -1L;
   private boolean sent;
   private boolean down;
   private int held = -1;

   /** Notas de um minijogo que outra tela tirou do caminho antes de terminar; reabre quando não houver tela aberta */
   private static int interruptedNotes;

   public static void reopenIfInterrupted() {
      Minecraft mc = Minecraft.getInstance();
      if (interruptedNotes > 0 && mc.screen == null && mc.player != null && mc.player.isAlive()
            && de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantVoice.clientVoice == 0) {
         int notes = interruptedNotes;
         interruptedNotes = 0;
         mc.setScreen(new RhythmGameScreen(notes));
      }
   }

   @Override
   public void removed() {
      super.removed();
      // outra tela (o aviso de avanço, por exemplo) abriu por cima antes do resultado: o minijogo volta depois
      if (!this.sent) interruptedNotes = this.times.length;
   }

   public RhythmGameScreen(int notes) {
      super(Component.translatable("lotmcraft.rhythm_game.title"));
      RandomSource random = RandomSource.create();
      this.times = new long[notes];
      this.ends = new long[notes];
      this.states = new int[notes];
      this.pitches = new float[notes];
      long time = 3550L;

      for (int i = 0; i < notes; i++) {
         this.times[i] = time;
         this.ends[i] = i > 0 && random.nextFloat() < 0.35F ? time + 350L + random.nextInt(600) : time;
         this.pitches[i] = SCALE[random.nextInt(SCALE.length)];
         float pace = 1.0F - 0.45F * i / Math.max(1, notes - 1);
         long gap = (long)((float)(190L + random.nextInt(290)) * pace);
         time = this.ends[i] + Math.max(95L, gap) + (this.ends[i] > this.times[i] ? 190L : 0L);
      }

      this.start = Util.getMillis();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   private long elapsed() {
      return Util.getMillis() - this.start;
   }

   private void play(SoundEvent sound, float pitch) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
   }

   private boolean hold(int i) {
      return this.ends[i] > this.times[i];
   }

   private void press() {
      if (this.finishedAt < 0L && !this.down) {
         this.down = true;
         long now = this.elapsed();
         int best = -1;
         long bestOffset = 76L;

         for (int i = 0; i < this.times.length; i++) {
            if (this.states[i] == 0) {
               long offset = Math.abs(this.times[i] - now);
               if (offset < bestOffset) {
                  bestOffset = offset;
                  best = i;
               }
            }
         }

         if (best < 0) {
            this.wrong++;
            this.play((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F);
         } else if (this.hold(best)) {
            this.states[best] = 3;
            this.held = best;
            this.play((SoundEvent)SoundEvents.NOTE_BLOCK_FLUTE.value(), this.pitches[best]);
         } else {
            this.states[best] = 1;
            this.hits++;
            this.play((SoundEvent)SoundEvents.NOTE_BLOCK_HARP.value(), this.pitches[best]);
         }
      }
   }

   private void release() {
      if (this.down) {
         this.down = false;
         if (this.held >= 0) {
            int i = this.held;
            this.held = -1;
            if (this.elapsed() >= this.ends[i] - 90L) {
               this.complete(i);
            } else {
               this.states[i] = 2;
               this.play((SoundEvent)SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.6F);
            }
         }
      }
   }

   private void complete(int i) {
      this.states[i] = 1;
      this.hits++;
      if (this.held == i) {
         this.held = -1;
      }

      this.play((SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), this.pitches[i]);
   }

   private void update() {
      long now = this.elapsed();
      boolean done = true;
      if (this.held >= 0 && now >= this.ends[this.held]) {
         this.complete(this.held);
      }

      for (int i = 0; i < this.times.length; i++) {
         if (this.states[i] == 0 && now > this.times[i] + 75L) {
            this.states[i] = 2;
            this.play((SoundEvent)SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.6F);
         }

         if (this.states[i] == 0 || this.states[i] == 3) {
            done = false;
         }
      }

      if (done && this.finishedAt < 0L) {
         this.finishedAt = now;
      }

      if (this.finishedAt >= 0L && now - this.finishedAt > 2500L && !this.sent) {
         this.sent = true;
         PacketHandler.sendToServer(new RhythmGameResultPacket(this.score(), this.times.length));
         this.onClose();
      }
   }

   private int score() {
      return Math.max(0, this.hits - this.wrong);
   }

   public void tick() {
      this.update();
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 32) {
         this.press();
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 32) {
         this.release();
         return true;
      } else {
         return super.keyReleased(keyCode, scanCode, modifiers);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0) {
         this.press();
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (button == 0) {
         this.release();
         return true;
      } else {
         return super.mouseReleased(mouseX, mouseY, button);
      }
   }

   public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      this.update();
      int left = this.width / 2 - 180;
      int top = this.height / 2 - 60;
      graphics.fill(left - 1, top - 1, left + 360 + 1, top + 120 + 1, -12607528);
      graphics.fill(left, top, left + 360, top + 120, -1073081312);
      graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 8, -2560769);
      int laneTop = top + 40;
      int laneBottom = laneTop + 30;
      int laneLeft = left + 16;
      int laneRight = left + 360 - 16;
      int lineX = laneLeft + 40;
      graphics.fill(laneLeft, laneTop, laneRight, laneBottom, 1612726368);
      graphics.fill(lineX - 1, laneTop - 4, lineX + 1, laneBottom + 4, -1510145);
      long now = this.elapsed();
      int span = laneRight - lineX;

      for (int i = 0; i < this.times.length; i++) {
         long until = this.times[i] - now;
         long untilEnd = this.ends[i] - now;
         if (until <= 1050L && untilEnd >= -400L) {
            int x = lineX + (int)(span * (until / 1050.0));
            int color = this.states[i] == 1 ? -9445238 : (this.states[i] == 2 ? -2076592 : (this.states[i] == 3 ? -8065 : -8399617));
            if (this.hold(i)) {
               int head = this.states[i] == 3 ? lineX : Math.max(laneLeft, x);
               int tail = Math.min(laneRight, lineX + (int)(span * (untilEnd / 1050.0)));
               if (tail > head) {
                  graphics.fill(head, laneTop + 11, tail, laneBottom - 11, this.states[i] == 0 ? -1602235137 : color);
               }

               if (this.states[i] == 3) {
                  x = lineX;
               }
            }

            if (x >= laneLeft && x <= laneRight) {
               graphics.drawCenteredString(this.font, "♪", x, laneTop + 11, color);
            }
         }
      }

      if (this.finishedAt >= 0L) {
         int percent = this.times.length == 0 ? 0 : this.score() * 100 / this.times.length;
         graphics.drawCenteredString(
            this.font, Component.translatable("lotmcraft.rhythm_game.result", new Object[]{percent}), this.width / 2, laneBottom + 14, -2560769
         );
      } else if (now < 2500L) {
         graphics.drawCenteredString(this.font, Component.translatable("lotmcraft.rhythm_game.hint"), this.width / 2, laneBottom + 14, -8415830);
      } else {
         graphics.drawCenteredString(
            this.font,
            Component.translatable("lotmcraft.rhythm_game.score", new Object[]{this.score(), this.times.length}),
            this.width / 2,
            laneBottom + 14,
            -8415830
         );
      }
   }
}
