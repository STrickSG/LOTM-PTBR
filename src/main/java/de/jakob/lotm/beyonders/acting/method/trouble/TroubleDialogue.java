package de.jakob.lotm.beyonders.acting.method.trouble;

import de.jakob.lotm.beyonders.acting.method.ActingCtx;
import de.jakob.lotm.beyonders.acting.method.ActingEngine;
import de.jakob.lotm.beyonders.acting.method.Relations;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TroubleDialogue {
   private static final String[] QUESTIONS = new String[]{
      "Why do the stars move?",
      "Is the old well cursed?",
      "What is a Beyonder, really?",
      "Will the harvest be good this year?",
      "Where do the dead go?",
      "Why does the church ring its bell at midnight?",
      "How do I know if a contract is fair?",
      "Can a person change their fate?"
   };

   private TroubleDialogue() {
   }

   public static void open(ServerPlayer p, LivingEntity target) {
      ServerLevel level = p.serverLevel();
      LivingEntity s = TroubleManager.disputeOwner(level, target);
      Trouble t = TroubleManager.of(s);
      Map<String, String> options = new LinkedHashMap<>();
      options.put("ask", "What's wrong?");
      options.put("answer", "Answer their question");
      options.put("question", "Question them");
      if (t != null) {
         if (t.answers.containsKey(p.getUUID())) {
            options.put("advise", "Advise them");
            options.put("withhold", "Say nothing");
         }

         if (t.type == Trouble.Type.THREATENED) {
            options.put("warn", "Warn them");
         }

         if (t.type == Trouble.Type.SICK) {
            options.put("let_choose", "Let them choose");
            options.put("refuse_plea", "Refuse their plea");
         }

         if (t.type == Trouble.Type.DISPUTE) {
            options.put("rule_subject", "Side with " + s.getName().getString());
            options.put("rule_partner", "Side with the other");
            options.put("rule_loophole", "Rule on the exact wording");
            options.put("rule_split", "Split it");
            s.getPersistentData().putString("lotm_dispute_client_" + p.getStringUUID(), target == s ? "subject" : "partner");
         }
      }

      if (p.getMainHandItem().is(Items.EMERALD) || p.getOffhandItem().is(Items.EMERALD)) {
         options.put("wager", "Make a wager");
         options.put("wager_throw", "Make a wager (and lose it)");
      }

      options.put("leave", "Leave");
      MutableComponent msg = Component.literal(s.getName().getString() + ": ").withStyle(ChatFormatting.GOLD);
      msg.append(Component.literal(t == null ? "Yes?" : greeting(t)).withStyle(ChatFormatting.WHITE));
      p.sendSystemMessage(msg);
      MutableComponent line = Component.literal("");

      for (Entry<String, String> e : options.entrySet()) {
         line.append(
            Component.literal("[" + e.getValue() + "] ")
               .withStyle(
                  Style.EMPTY
                     .withColor(ChatFormatting.AQUA)
                     .withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/acting talk " + target.getId() + " " + e.getKey()))
               )
         );
      }

      p.sendSystemMessage(line);
      fire(p, s, t, "open", target);
   }

   private static String greeting(Trouble t) {
      return switch (t.type) {
         case LOST -> "I've lost something... I can't find it anywhere.";
         case THREATENED -> "Something is out there. I can feel it.";
         case SICK -> "I don't feel well. Not well at all.";
         case WANTING -> "If only I had " + t.item.getHoverName().getString() + "...";
         case STRANDED -> "I don't know where I am. Which way is home?";
         case DISPUTE -> "He's cheating me, and everyone knows it!";
      };
   }

   public static void choose(ServerPlayer p, LivingEntity target, String option) {
      ServerLevel level = p.serverLevel();
      if (!(target.distanceTo(p) > 8.0F) && target.isAlive()) {
         LivingEntity s = TroubleManager.disputeOwner(level, target);
         Trouble t = TroubleManager.of(s);
         long now = level.getGameTime();
         String name = s.getName().getString();
         switch (option) {
            case "ask":
               say(p, name, t == null ? "Nothing, really. Thank you for asking." : greeting(t));
               break;
            case "answer":
               String q = QUESTIONS[level.random.nextInt(QUESTIONS.length)];
               say(p, name, q);
               p.sendSystemMessage(Component.literal("You answer as best you can.").withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}));
               break;
            case "question":
               if (s instanceof BeyonderNPCEntity npc && BeyonderData.isBeyonder(npc)) {
                  say(p, name, "...Fine. I walk the " + npc.getPathway().replace('_', ' ') + " path.");
                  fire(p, s, t, "exposed", target);
               } else if (!s.hasEffect(MobEffects.INVISIBILITY) && !s.getPersistentData().getBoolean("lotm_disguised")) {
                  say(p, name, "I've told you all I know.");
               } else {
                  say(p, name, "...You saw through me.");
                  fire(p, s, t, "exposed", target);
               }
               break;
            case "advise":
               if (t == null || !t.answers.containsKey(p.getUUID())) {
                  return;
               }

               t.suggested.add(p.getUUID());
               t.touch(p.getUUID(), "advise", now);
               t.info.putBoolean("self_solve", true);
               say(p, name, "Really? I'll try that.");
               break;
            case "withhold":
               if (t == null) {
                  return;
               }

               t.info.putUUID("withheld_by", p.getUUID());
               say(p, name, "...I suppose I'll figure it out myself.");
               break;
            case "warn":
               if (t == null || t.type != Trouble.Type.THREATENED) {
                  return;
               }

               t.touch(p.getUUID(), "warn", now);
               t.info.putBoolean("warned", true);
               t.selfResolve = true;
               say(p, name, "Then I'll stay inside tonight. Thank you.");
               break;
            case "let_choose":
               say(p, name, "Then I choose... to rest, and see.");
               break;
            case "refuse_plea":
               if (t != null) {
                  t.info.putUUID("refused_by", p.getUUID());
               }

               say(p, name, "You could help me. You just won't.");
               break;
            case "rule_subject":
            case "rule_partner":
            case "rule_loophole":
            case "rule_split":
               if (t == null || t.type != Trouble.Type.DISPUTE) {
                  return;
               }

               String ruling = option.substring(5);
               t.info.putString("ruled_for", ruling);
               t.info.putString("client", s.getPersistentData().getString("lotm_dispute_client_" + p.getStringUUID()));
               t.info.putBoolean("loophole", ruling.equals("loophole"));
               LivingEntity partner = t.partner != null && level.getEntity(t.partner) instanceof LivingEntity le ? le : null;
               if (Relations.isAlly(s, p) || Relations.wasHelpedBy(s, p)) {
                  t.info.putString("ally_side", "subject");
               } else if (partner != null && (Relations.isAlly(partner, p) || Relations.wasHelpedBy(partner, p))) {
                  t.info.putString("ally_side", "partner");
               }

               String winner = ruling.equals("loophole") ? t.info.getString("weak") : ruling;
               t.info.putString("winner", winner);
               t.info.putBoolean("fair", winner.equals(t.info.getString("strong")));
               t.info.putBoolean("for_weak", winner.equals(t.info.getString("weak")));
               t.info.putBoolean("for_client", winner.equals(t.info.getString("client")));
               t.info
                  .putBoolean(
                     "against_ally", !t.info.getString("ally_side").isEmpty() && !winner.equals(t.info.getString("ally_side")) && !winner.equals("split")
                  );
               t.info.putBoolean("client_was_losing", !t.info.getString("client").equals(t.info.getString("strong")));
               t.touch(p.getUUID(), "dialogue", now);
               say(p, name, "So be it.");
               TroubleManager.resolve(level, s, t, true);
               break;
            case "wager":
            case "wager_throw":
               wager(p, s, option.equals("wager_throw"));
               break;
            default:
               return;
         }

         fire(p, s, t, option, target);
      }
   }

   private static void wager(ServerPlayer p, LivingEntity s, boolean throwIt) {
      ItemStack em = p.getMainHandItem().is(Items.EMERALD) ? p.getMainHandItem() : p.getOffhandItem();
      if (em.is(Items.EMERALD)) {
         int stake = Math.min(8, em.getCount());
         float chance = 0.5F + (p.hasEffect(MobEffects.LUCK) ? 0.2F : 0.0F) - (p.hasEffect(MobEffects.UNLUCK) ? 0.2F : 0.0F);
         boolean won = !throwIt && p.getRandom().nextFloat() < chance;
         if (won) {
            p.getInventory().add(new ItemStack(Items.EMERALD, stake));
            say(p, s.getName().getString(), "You win! Again?");
         } else {
            em.shrink(stake);
            say(p, s.getName().getString(), throwIt ? "Ha! Not your day." : "Better luck next time.");
         }

         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = won ? "wager_won" : "wager_lost";
         ctx.target = s;
         ctx.num("stake", stake);
         if (throwIt) {
            ctx.tag("thrown");
         }

         ActingEngine.fire(ctx);
      }
   }

   private static void say(ServerPlayer p, String name, String text) {
      p.sendSystemMessage(Component.literal(name + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
   }

   private static void fire(ServerPlayer p, LivingEntity s, Trouble t, String option, LivingEntity target) {
      ActingCtx ctx = new ActingCtx(p, "dialogue");
      ctx.value("option", option);
      ctx.target = target;
      ctx.subject = s;
      ctx.trouble = t;
      ActingEngine.fire(ctx);
   }

   static List<String> options() {
      return new ArrayList<>();
   }
}
