package de.jakob.lotm.beyonders.acting.method.trouble;

import de.jakob.lotm.beyonders.acting.method.ActingCtx;
import de.jakob.lotm.beyonders.acting.method.ActingEngine;
import de.jakob.lotm.beyonders.acting.method.Relations;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.LotmText;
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
      LotmText.reg("lotmcraft.text.trouble_question.why_do_the_stars_move", "Why do the stars move?"),
      LotmText.reg("lotmcraft.text.trouble_question.is_the_old_well_cursed", "Is the old well cursed?"),
      LotmText.reg("lotmcraft.text.trouble_question.what_is_a_beyonder_really", "What is a Beyonder, really?"),
      LotmText.reg("lotmcraft.text.trouble_question.will_the_harvest_be_good_this", "Will the harvest be good this year?"),
      LotmText.reg("lotmcraft.text.trouble_question.where_do_the_dead_go", "Where do the dead go?"),
      LotmText.reg("lotmcraft.text.trouble_question.why_does_the_church_ring_its", "Why does the church ring its bell at midnight?"),
      LotmText.reg("lotmcraft.text.trouble_question.how_do_i_know_if_a", "How do I know if a contract is fair?"),
      LotmText.reg("lotmcraft.text.trouble_question.can_a_person_change_their_fate", "Can a person change their fate?")
   };

   private TroubleDialogue() {
   }

   public static void open(ServerPlayer p, LivingEntity target) {
      ServerLevel level = p.serverLevel();
      LivingEntity s = TroubleManager.disputeOwner(level, target);
      Trouble t = TroubleManager.of(s);
      Map<String, Component> options = new LinkedHashMap<>();
      options.put("ask", Component.translatableWithFallback("lotmcraft.text.trouble_option.ask", "What's wrong?"));
      options.put("answer", Component.translatableWithFallback("lotmcraft.text.trouble_option.answer", "Answer their question"));
      options.put("question", Component.translatableWithFallback("lotmcraft.text.trouble_option.question", "Question them"));
      if (t != null) {
         if (t.answers.containsKey(p.getUUID())) {
            options.put("advise", Component.translatableWithFallback("lotmcraft.text.trouble_option.advise", "Advise them"));
            options.put("withhold", Component.translatableWithFallback("lotmcraft.text.trouble_option.withhold", "Say nothing"));
         }

         if (t.type == Trouble.Type.THREATENED) {
            options.put("warn", Component.translatableWithFallback("lotmcraft.text.trouble_option.warn", "Warn them"));
         }

         if (t.type == Trouble.Type.SICK) {
            options.put("let_choose", Component.translatableWithFallback("lotmcraft.text.trouble_option.let_choose", "Let them choose"));
            options.put("refuse_plea", Component.translatableWithFallback("lotmcraft.text.trouble_option.refuse_plea", "Refuse their plea"));
         }

         if (t.type == Trouble.Type.DISPUTE) {
            options.put("rule_subject", Component.translatableWithFallback("lotmcraft.text.trouble_option.rule_subject", "Side with %s", s.getName()));
            options.put("rule_partner", Component.translatableWithFallback("lotmcraft.text.trouble_option.rule_partner", "Side with the other"));
            options.put("rule_loophole", Component.translatableWithFallback("lotmcraft.text.trouble_option.rule_loophole", "Rule on the exact wording"));
            options.put("rule_split", Component.translatableWithFallback("lotmcraft.text.trouble_option.rule_split", "Split it"));
            s.getPersistentData().putString("lotm_dispute_client_" + p.getStringUUID(), target == s ? "subject" : "partner");
         }
      }

      if (p.getMainHandItem().is(Items.EMERALD) || p.getOffhandItem().is(Items.EMERALD)) {
         options.put("wager", Component.translatableWithFallback("lotmcraft.text.trouble_option.wager", "Make a wager"));
         options.put("wager_throw", Component.translatableWithFallback("lotmcraft.text.trouble_option.wager_throw", "Make a wager (and lose it)"));
      }

      options.put("leave", Component.translatableWithFallback("ability.lotmcraft.digital_avatar.leave", "Leave"));
      MutableComponent msg = Component.literal(s.getName().getString() + ": ").withStyle(ChatFormatting.GOLD);
      msg.append((t == null ? Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.yes", "Yes?") : greeting(t)).withStyle(ChatFormatting.WHITE));
      p.sendSystemMessage(msg);
      MutableComponent line = Component.literal("");

      for (Entry<String, Component> e : options.entrySet()) {
         line.append(
            Component.literal("[").append(e.getValue()).append("] ")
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

   private static MutableComponent greeting(Trouble t) {
      return switch (t.type) {
         case LOST -> Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.greet_lost", "I've lost something... I can't find it anywhere.");
         case THREATENED -> Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.greet_threatened", "Something is out there. I can feel it.");
         case SICK -> Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.greet_sick", "I don't feel well. Not well at all.");
         case WANTING -> Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.greet_wanting", "If only I had %s...", t.item.getHoverName());
         case STRANDED -> Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.greet_stranded", "I don't know where I am. Which way is home?");
         case DISPUTE -> Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.greet_dispute", "He's cheating me, and everyone knows it!");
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
               say(p, name, t == null ? Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.nothing_really_thank_you_for_asking", "Nothing, really. Thank you for asking.") : greeting(t));
               break;
            case "answer":
               String q = QUESTIONS[level.random.nextInt(QUESTIONS.length)];
               say(p, name, LotmText.trc(q));
               p.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.you_answer_as_best_you_can", "You answer as best you can.").withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}));
               break;
            case "question":
               if (s instanceof BeyonderNPCEntity npc && BeyonderData.isBeyonder(npc)) {
                  say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.i_walk_the_path", "...Fine. I walk the %s path.", Component.translatableWithFallback("lotm.pathway." + npc.getPathway(), npc.getPathway().replace('_', ' '))));
                  fire(p, s, t, "exposed", target);
               } else if (!s.hasEffect(MobEffects.INVISIBILITY) && !s.getPersistentData().getBoolean("lotm_disguised")) {
                  say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.i_ve_told_you_all_i", "I've told you all I know."));
               } else {
                  say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.you_saw_through_me", "...You saw through me."));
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
               say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.really_i_ll_try_that", "Really? I'll try that."));
               break;
            case "withhold":
               if (t == null) {
                  return;
               }

               t.info.putUUID("withheld_by", p.getUUID());
               say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.i_suppose_i_ll_figure_it", "...I suppose I'll figure it out myself."));
               break;
            case "warn":
               if (t == null || t.type != Trouble.Type.THREATENED) {
                  return;
               }

               t.touch(p.getUUID(), "warn", now);
               t.info.putBoolean("warned", true);
               t.selfResolve = true;
               say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.then_i_ll_stay_inside_tonight", "Then I'll stay inside tonight. Thank you."));
               break;
            case "let_choose":
               say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.then_i_choose_to_rest_and", "Then I choose... to rest, and see."));
               break;
            case "refuse_plea":
               if (t != null) {
                  t.info.putUUID("refused_by", p.getUUID());
               }

               say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.you_could_help_me_you_just", "You could help me. You just won't."));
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
               say(p, name, Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.so_be_it", "So be it."));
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
            say(p, s.getName().getString(), Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.you_win_again", "You win! Again?"));
         } else {
            em.shrink(stake);
            say(p, s.getName().getString(), throwIt ? Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.ha_not_your_day", "Ha! Not your day.") : Component.translatableWithFallback("lotmcraft.msg.trouble_dialogue.better_luck_next_time", "Better luck next time."));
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

   private static void say(ServerPlayer p, String name, MutableComponent text) {
      p.sendSystemMessage(Component.literal(name + ": ").withStyle(ChatFormatting.GOLD).append(text.withStyle(ChatFormatting.WHITE)));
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
