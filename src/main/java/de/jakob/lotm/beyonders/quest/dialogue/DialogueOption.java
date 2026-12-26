package de.jakob.lotm.beyonders.quest.dialogue;

import net.minecraft.network.chat.Component;

public record DialogueOption(String id, Component label, int tone) {
   public static final int TONE_NORMAL = 0;
   public static final int TONE_QUEST = 1;
   public static final int TONE_TRADE = 2;
   public static final int TONE_LEAVE = 3;
   public static final int TONE_DANGER = 4;
   public static final String CLOSE = "close";

   public static DialogueOption of(String id, String labelKey, int tone, Object... args) {
      return new DialogueOption(id, Component.translatable(labelKey, args), tone);
   }

   public static DialogueOption leave() {
      return of("close", "lotm.npc.option.bye", 3);
   }
}
