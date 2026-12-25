package de.jakob.lotm.beyonders.quest.dialogue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class DialogueView {
   private final Component speaker;
   private final List<Component> lines = new ArrayList<>();
   private final List<DialogueOption> options = new ArrayList<>();

   public DialogueView(Component speaker) {
      this.speaker = speaker;
   }

   public Component speaker() {
      return this.speaker;
   }

   public List<Component> lines() {
      return this.lines;
   }

   public List<DialogueOption> options() {
      return this.options;
   }

   public DialogueView say(Component line) {
      this.lines.add(line);
      return this;
   }

   public DialogueView say(String key, Object... args) {
      return this.say(Component.translatable(key, args));
   }

   public DialogueView narrate(String key, Object... args) {
      return this.say(Component.translatable(key, args).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}));
   }

   public DialogueView option(DialogueOption option) {
      this.options.add(option);
      return this;
   }

   public DialogueView option(String id, String labelKey, int tone, Object... args) {
      return this.option(DialogueOption.of(id, labelKey, tone, args));
   }
}
