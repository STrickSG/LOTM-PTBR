package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.method.ActingCtx;
import de.jakob.lotm.beyonders.acting.method.ActingEngine;
import de.jakob.lotm.beyonders.acting.method.ActingState;
import de.jakob.lotm.beyonders.acting.method.ActingSync;
import de.jakob.lotm.beyonders.acting.method.FightTracker;
import de.jakob.lotm.beyonders.acting.method.ActingText;
import de.jakob.lotm.beyonders.acting.method.PrincipleRegistry;
import de.jakob.lotm.beyonders.acting.method.Prompts;
import de.jakob.lotm.beyonders.acting.method.Vows;
import de.jakob.lotm.beyonders.acting.method.trouble.Trouble;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleDialogue;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleInteractions;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleManager;
import de.jakob.lotm.faction.ActingLessons;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public class ActingCommand {
   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "acting"
                                 )
                                 .then(
                                    Commands.literal("reading")
                                       .then(
                                          Commands.argument("principle", StringArgumentType.string())
                                             .then(
                                                Commands.argument("reading", IntegerArgumentType.integer(0, 1))
                                                   .executes(
                                                      c -> {
                                                         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                         boolean ok = ActingEngine.chooseReading(
                                                            p, StringArgumentType.getString(c, "principle"), IntegerArgumentType.getInteger(c, "reading")
                                                         );
                                                         p.sendSystemMessage(
                                                            (ok ? Component.translatableWithFallback("lotmcraft.msg.acting_command.your_reading_is_set", "Your reading is set.") : Component.translatableWithFallback("lotmcraft.msg.acting_command.you_cant_change_this_reading_again", "You can't change this reading again."))
                                                               .withStyle(ok ? ChatFormatting.GOLD : ChatFormatting.RED)
                                                         );
                                                         return ok ? 1 : 0;
                                                      }
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("talk")
                                    .then(
                                       Commands.argument("entity", IntegerArgumentType.integer())
                                          .then(Commands.argument("option", StringArgumentType.word()).executes(c -> {
                                             ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                             if (p.level().getEntity(IntegerArgumentType.getInteger(c, "entity")) instanceof LivingEntity le) {
                                                TroubleDialogue.choose(p, le, StringArgumentType.getString(c, "option"));
                                             }

                                             return 1;
                                          }))
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("vow").then(Commands.literal("release").executes(c -> {
                                    Vows.release(((CommandSourceStack)c.getSource()).getPlayerOrException());
                                    return 1;
                                 })))
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("rule", StringArgumentType.word())
                                          .suggests((c, b) -> SharedSuggestionProvider.suggest(Vows.RULES, b))
                                          .executes(c -> swear((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "rule"), 1)))
                                       .then(
                                          Commands.argument("days", IntegerArgumentType.integer(1, 7))
                                             .executes(
                                                c -> swear(
                                                   (CommandSourceStack)c.getSource(),
                                                   StringArgumentType.getString(c, "rule"),
                                                   IntegerArgumentType.getInteger(c, "days")
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(((LiteralArgumentBuilder)Commands.literal("prompt").then(Commands.literal("accept").executes(c -> {
                           Prompts.respond(((CommandSourceStack)c.getSource()).getPlayerOrException(), true);
                           return 1;
                        }))).then(Commands.literal("refuse").executes(c -> {
                           Prompts.respond(((CommandSourceStack)c.getSource()).getPlayerOrException(), false);
                           return 1;
                        }))))
                     .then(
                        Commands.literal("duel")
                           .executes(
                              c -> {
                                 ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                 LivingEntity target = TroubleInteractions.lookedAt(p, 24.0);
                                 if (target == null) {
                                    p.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.acting_command.look_at_the_one_you_challenge", "Look at the one you challenge.").withStyle(ChatFormatting.RED));
                                    return 0;
                                 } else {
                                    p.sendSystemMessage(
                                       Component.translatableWithFallback("lotmcraft.msg.acting_command.you_challenge_to_a_duel", "You challenge %s to a duel: melee only, no abilities, no healing.", target.getName())
                                          .withStyle(ChatFormatting.GOLD)
                                    );
                                    target.getPersistentData().putUUID("lotm_duel_with", p.getUUID());
                                    ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
                                    st.misc.putLong("m_duel", p.level().getGameTime());
                                    ActingCtx ctx = new ActingCtx(p, "event");
                                    ctx.event = "duel_challenge";
                                    ctx.target = target;
                                    ActingEngine.fire(ctx);
                                    return 1;
                                 }
                              }
                           )
                     ))
                  .then(Commands.literal("journal").executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     printJournal(p);
                     return 1;
                  })))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("methods").requires(s -> s.hasPermission(2)))
                     .then(
                        ((RequiredArgumentBuilder)Commands.argument("pathway", StringArgumentType.word())
                              .suggests((c, b) -> SharedSuggestionProvider.suggest(PrincipleRegistry.pathways(), b))
                              .executes(c -> methodsOverview((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "pathway"))))
                           .then(
                              Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                                 .executes(
                                    c -> methods(
                                       (CommandSourceStack)c.getSource(),
                                       StringArgumentType.getString(c, "pathway"),
                                       IntegerArgumentType.getInteger(c, "sequence")
                                    )
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "debug"
                                 )
                                 .requires(s -> s.hasPermission(2)))
                              .then(Commands.literal("immersion").then(Commands.argument("value", FloatArgumentType.floatArg(0.0F, 1.0F)).executes(c -> {
                                 ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                 ((ActingState)p.getData(ModAttachments.ACTING_STATE)).immersion = FloatArgumentType.getFloat(c, "value");
                                 ActingSync.send(p);
                                 return 1;
                              }))))
                           .then(Commands.literal("realize").then(Commands.argument("principle", StringArgumentType.string()).executes(c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              ActingEngine.storyDeedTimes(p, StringArgumentType.getString(c, "principle"), 5);
                              return 1;
                           }))))
                        .then(Commands.literal("reset").executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           p.setData(ModAttachments.ACTING_STATE, new ActingState());
                           ActingSync.send(p);
                           return 1;
                        })))
                     .then(
                        Commands.literal("trouble")
                           .then(
                              Commands.argument("type", StringArgumentType.word())
                                 .suggests(
                                    (c, b) -> SharedSuggestionProvider.suggest(
                                       Arrays.stream(Trouble.Type.values()).map(t -> t.name().toLowerCase(Locale.ROOT)), b
                                    )
                                 )
                                 .executes(
                                    c -> {
                                       ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                       LivingEntity target = TroubleInteractions.lookedAt(p, 24.0);
                                       if (target == null) {
                                          return 0;
                                       } else {
                                          boolean ok = TroubleManager.create(
                                             p.serverLevel(), target, Trouble.Type.valueOf(StringArgumentType.getString(c, "type").toUpperCase(Locale.ROOT))
                                          );
                                          p.sendSystemMessage((ok ? Component.translatableWithFallback("lotmcraft.msg.acting_command.trouble_created", "Trouble created.") : Component.translatableWithFallback("lotmcraft.msg.acting_command.could_not_create_that_trouble_here", "Could not create that Trouble here.")));
                                          return ok ? 1 : 0;
                                       }
                                    }
                                 )
                           )
                     ))
                  .then(Commands.literal("event").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     ActingCtx ctx = new ActingCtx(p, "event");
                     ctx.event = StringArgumentType.getString(c, "id");
                     ctx.fight = FightTracker.currentOrLast(p);
                     ActingEngine.fire(ctx);
                     return 1;
                  })))
            )
      );
   }

   private static int swear(CommandSourceStack source, String rule, int days) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      if (!Vows.swear(p, rule, days)) {
         p.sendSystemMessage(
            (rule.equals("promise") ? Component.translatableWithFallback("lotmcraft.msg.acting_command.look_at_the_one_you_promise", "Look at the one you promise.") : Component.translatableWithFallback("lotmcraft.msg.acting_command.unknown_vow_rules", "Unknown vow. Rules: %s", String.join(", ", Vows.RULES)))
               .withStyle(ChatFormatting.RED)
         );
         return 0;
      } else {
         return 1;
      }
   }

   private static int methodsOverview(CommandSourceStack src, String pathway) {
      PrincipleRegistry.PathwayActing pa = PrincipleRegistry.pathway(pathway);
      if (pa == null) {
         src.sendFailure(Component.translatableWithFallback("lotmcraft.msg.acting_command.no_acting_data_for_pathway", "No acting data for '%s'.", pathway));
         return 0;
      } else {
         src.sendSystemMessage(
            Component.translatableWithFallback("lotmcraft.msg.acting_command.acting_header", "Acting - %s", pathway.replace('_', ' ')).withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
         );
         src.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.acting_command.thread", "Thread: %s", ActingText.thread(pa)).withStyle(ChatFormatting.GRAY));
         src.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.acting_command.bleed_effect", "Bleed effect: %s", pa.bleed().effect()).withStyle(ChatFormatting.GRAY));

         for (PrincipleRegistry.Deed d : pa.anchors()) {
            src.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.acting_command.anchor", "Anchor: ").withStyle(ChatFormatting.GREEN).append(deedLine(d)));
         }

         MutableComponent line = Component.translatableWithFallback("lotmcraft.msg.acting_command.sequences", "Sequences: ").withStyle(ChatFormatting.GRAY);

         for (int s = 9; s >= 0; s--) {
            line.append(
               Component.translatableWithFallback("lotmcraft.msg.acting_command.sequence_entry", "[%s %s] ", s, sequenceName(pathway, s))
                  .withStyle(
                     Style.EMPTY.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/acting methods " + pathway + " " + s))
                  )
            );
         }

         src.sendSystemMessage(line);
         return 1;
      }
   }

   private static int methods(CommandSourceStack src, String pathway, int seq) {
      List<PrincipleRegistry.Principle> list = PrincipleRegistry.principles(pathway, seq);
      if (list.isEmpty()) {
         src.sendFailure(Component.translatableWithFallback("lotmcraft.msg.acting_command.no_acting_data_for_sequence", "No acting data for %s sequence %s.", pathway, seq));
         return 0;
      } else {
         src.sendSystemMessage(
            Component.translatableWithFallback("lotmcraft.msg.acting_command.acting_sequence_header", "Acting - %s %s: %s", pathway.replace('_', ' '), seq, sequenceName(pathway, seq))
               .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
         );

         for (PrincipleRegistry.Principle pr : list) {
            ChatFormatting color = switch (pr.tier()) {
               case SURFACE -> ChatFormatting.AQUA;
               case DEEPER -> ChatFormatting.LIGHT_PURPLE;
               case CORE -> ChatFormatting.YELLOW;
               case HOLD -> ChatFormatting.RED;
            };
            src.sendSystemMessage(
               Component.literal(pr.tier().name() + " ")
                  .withStyle(new ChatFormatting[]{color, ChatFormatting.BOLD})
                  .append(Component.literal(pr.id()).withStyle(ChatFormatting.DARK_GRAY))
            );
            src.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.acting_command.hint", "  Hint: %s", ActingText.hint(pr)).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}));
            if (pr.hasReadings()) {
               for (int ri = 0; ri < pr.readings().size(); ri++) {
                  PrincipleRegistry.Reading r = pr.readings().get(ri);
                  src.sendSystemMessage(Component.literal("  ").append(ActingText.reading(pr, ri)).withStyle(ChatFormatting.WHITE));

                  for (PrincipleRegistry.Deed d : r.deeds()) {
                     src.sendSystemMessage(Component.literal("    ").append(deedLine(d)));
                  }
               }
            } else {
               src.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.acting_command.rule", "  Rule: %s", ActingText.rule(pr)).withStyle(ChatFormatting.WHITE));

               for (PrincipleRegistry.Deed d : pr.allDeeds()) {
                  src.sendSystemMessage(Component.literal("    ").append(deedLine(d)));
               }
            }
         }

         return 1;
      }
   }

   private static Component sequenceName(String pathway, int seq) {
      PathwayInfos infos = BeyonderData.pathwayInfos.get(pathway);
      if (infos == null || seq < 0 || seq >= infos.sequenceNames().length) {
         return Component.literal(BeyonderData.getSequenceName(pathway, seq).replace('_', ' '));
      }
      String id = infos.sequenceNames()[seq];
      return Component.translatableWithFallback("lotm.sequence." + id, id.replace('_', ' '));
   }

   private static Component deedLine(PrincipleRegistry.Deed d) {
      MutableComponent c = Component.literal(d.trigger()).withStyle(ChatFormatting.GOLD);
      if (!d.when().isEmpty()) {
         c.append(Component.literal("  " + String.join(", ", d.when())).withStyle(ChatFormatting.GRAY));
      }

      if (d.base() <= 0.0F) {
         c.append(Component.translatableWithFallback("lotmcraft.msg.acting_command.marker", "  (marker)").withStyle(ChatFormatting.DARK_GRAY));
      } else if (d.base() != 1.0F) {
         c.append(Component.literal("  x" + d.base()).withStyle(ChatFormatting.DARK_GRAY));
      }

      return c;
   }

   private static void printJournal(ServerPlayer p) {
      if (BeyonderData.isBeyonder(p)) {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         String pathway = BeyonderData.getPathway(p);
         int seq = BeyonderData.getSequence(p);
         p.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.acting_command.role_journal", "Role Journal - %s", sequenceName(pathway, seq)).withStyle(ChatFormatting.GOLD));

         for (PrincipleRegistry.Principle pr : PrincipleRegistry.principles(pathway, seq)) {
            boolean r = st.realized.contains(pr.id());
            int ev = Math.min(5, st.evidence.getOrDefault(pr.id(), 0));
            p.sendSystemMessage(
               Component.translatableWithFallback("lotmcraft.msg.acting_command.journal_tier", " %s: ", Component.translatableWithFallback("lotmcraft.text.principle_tier." + pr.tier().name().toLowerCase(Locale.ROOT), pr.tier().name().charAt(0) + pr.tier().name().substring(1).toLowerCase(Locale.ROOT)))
                  .withStyle(ChatFormatting.GRAY)
                  .append((r ? ActingText.name(pr) : Component.literal("???")).withStyle(r ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY))
                  .append(
                     Component.literal("  (" + ev + "/5)  ")
                        .append((r || ev > 0 || ActingLessons.isKnown(st, pr.id())) && !pr.rule().isEmpty() ? ActingText.rule(pr) : ActingText.hint(pr))
                        .withStyle(ChatFormatting.GRAY)
                  )
            );
         }

         p.sendSystemMessage(
            Component.translatableWithFallback("lotmcraft.msg.acting_command.immersion_digestion_cap", " Immersion %s%%  |  digestion cap %s%%", String.format("%.0f", st.immersion * 100.0F), String.format("%.0f", ActingEngine.tierCap(p, st) * 100.0F))
               .withStyle(ChatFormatting.LIGHT_PURPLE)
         );
      }
   }
}
