package de.jakob.lotm.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.jakob.lotm.addons.beyonderLawOfConvergence.CharacteristicTracker;
import de.jakob.lotm.addons.beyonderLawOfConvergence.ConvergenceHunt;
import de.jakob.lotm.addons.beyonderLawOfConvergence.OfflinePenalty;
import de.jakob.lotm.addons.beyonderLawOfConvergence.SlotHolders;
import de.jakob.lotm.attachments.BeyonderComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.List;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ConvergenceCommand {
   private static final int MAX_LINES = 50;

   private ConvergenceCommand() {
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                             "convergence"
                                          )
                                          .requires(source -> source.hasPermission(2)))
                                       .then(
                                          Commands.literal("status")
                                             .then(Commands.argument("player", EntityArgument.player()).executes(ConvergenceCommand::status))
                                       ))
                                    .then(
                                       Commands.literal("start").then(Commands.argument("player", EntityArgument.player()).executes(ConvergenceCommand::start))
                                    ))
                                 .then(Commands.literal("stop").then(Commands.argument("player", EntityArgument.player()).executes(ConvergenceCommand::stop))))
                              .then(
                                 Commands.literal("time")
                                    .then(
                                       Commands.argument("player", EntityArgument.player())
                                          .then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.0)).executes(ctx -> setTime(ctx, false)))
                                    )
                              ))
                           .then(
                              Commands.literal("inrange")
                                 .then(
                                    Commands.argument("player", EntityArgument.player())
                                       .then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.0)).executes(ctx -> setTime(ctx, true)))
                                 )
                           ))
                        .then(
                           Commands.literal("timer")
                              .then(
                                 Commands.argument("player", EntityArgument.player())
                                    .then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.0)).executes(ConvergenceCommand::timer))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("entries").executes(ctx -> entries(ctx, null, -1)))
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("pathway", StringArgumentType.word())
                                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(BeyonderData.pathways, builder))
                                    .executes(ctx -> entries(ctx, StringArgumentType.getString(ctx, "pathway"), -1)))
                                 .then(
                                    Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                                       .executes(
                                          ctx -> entries(ctx, StringArgumentType.getString(ctx, "pathway"), IntegerArgumentType.getInteger(ctx, "sequence"))
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("count")
                        .then(
                           Commands.argument("pathway", StringArgumentType.word())
                              .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(BeyonderData.pathways, builder))
                              .then(Commands.argument("sequence", IntegerArgumentType.integer(0, 9)).executes(ConvergenceCommand::count))
                        )
                  ))
               .then(Commands.literal("placenpcs").executes(ConvergenceCommand::placeNpcs)))
            .then(
               Commands.literal("spawnnpc")
                  .then(
                     Commands.argument("pathway", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(BeyonderData.implementedPathways, builder))
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                                 .executes(ctx -> spawnNpc(ctx, BlockPos.containing(((CommandSourceStack)ctx.getSource()).getPosition()))))
                              .then(
                                 Commands.argument("pos", BlockPosArgument.blockPos())
                                    .executes(ctx -> spawnNpc(ctx, BlockPosArgument.getLoadedBlockPos(ctx, "pos")))
                              )
                        )
                  )
            )
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "offlinepenalty"
                        )
                        .requires(source -> source.hasPermission(2)))
                     .then(
                        Commands.literal("status")
                           .then(Commands.argument("player", GameProfileArgument.gameProfile()).executes(ConvergenceCommand::penaltyStatus))
                     ))
                  .then(
                     Commands.literal("setoffline")
                        .then(
                           Commands.argument("player", GameProfileArgument.gameProfile())
                              .then(Commands.argument("days", DoubleArgumentType.doubleArg(0.0)).executes(ConvergenceCommand::setOffline))
                        )
                  ))
               .then(Commands.literal("clear").then(Commands.argument("player", GameProfileArgument.gameProfile()).executes(ConvergenceCommand::clear))))
            .then(Commands.literal("run").executes(ConvergenceCommand::run))
      );
   }

   private static void send(CommandSourceStack source, List<String> lines) {
      for (String line : lines) {
         source.sendSuccess(() -> de.jakob.lotm.util.LotmText.comp(line), false);
      }
   }

   private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      int timer = ((BeyonderComponent)player.getData(ModAttachments.BEYONDER_COMPONENT)).getConvergenceTimer();
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.convergence_command.convergence_timer", "Convergence timer: %s", de.jakob.lotm.util.LotmText.comp(ConvergenceHunt.time(timer))), false);
      send((CommandSourceStack)ctx.getSource(), ConvergenceHunt.describe(player));
      return 1;
   }

   private static int start(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      if (BeyonderData.isBeyonder(player) && BeyonderData.playerMap != null) {
         int seq = BeyonderData.getSequence(player, false, true);
         String path = BeyonderData.getPathway(player);
         if (seq <= 0) {
            ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.convergence_command.sequence_0_has_no_next", "Sequence 0 has no next sequence."));
            return 0;
         } else {
            ConvergenceHunt.stop(player);
            if (!ConvergenceHunt.start(player, seq)) {
               ((CommandSourceStack)ctx.getSource())
                  .sendFailure(
                     BeyonderData.playerMap.check(path, seq - 1, player.getUUID())
                        ? Component.translatableWithFallback("lotmcraft.msg.convergence_command.limit_for_seq_is_not_reached", "Limit for %s seq %s is not reached, a Convergence NPC spawns instead.", path, seq - 1)
                        : (seq > 1
                           ? Component.translatableWithFallback("lotmcraft.msg.convergence_command.limit_reached_no_findable_source_or", "Limit reached, but no findable %s source of seq %s or %s.", path, seq - 1, seq - 2)
                           : Component.translatableWithFallback("lotmcraft.msg.convergence_command.limit_reached_no_findable_source", "Limit reached, but no findable %s source of seq %s.", path, seq - 1))
                  );
               return 0;
            } else {
               send((CommandSourceStack)ctx.getSource(), ConvergenceHunt.describe(player));
               return 1;
            }
         }
      } else {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.corruption_commands.s_is_not_a_beyonder", "%s is not a Beyonder.", player.getGameProfile().getName()));
         return 0;
      }
   }

   private static int stop(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      if (!ConvergenceHunt.stop(player)) {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.convergence_command.no_active_hunt", "No active hunt."));
         return 0;
      } else {
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.convergence_command.hunt_stopped", "Hunt stopped."), true);
         return 1;
      }
   }

   private static int setTime(CommandContext<CommandSourceStack> ctx, boolean inRange) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      int ticks = (int)(DoubleArgumentType.getDouble(ctx, "minutes") * 20.0 * 60.0);
      if (!ConvergenceHunt.setTime(player, ticks / 20 * 20, inRange)) {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.convergence_command.no_active_hunt", "No active hunt."));
         return 0;
      } else {
         send((CommandSourceStack)ctx.getSource(), ConvergenceHunt.describe(player));
         return 1;
      }
   }

   private static int timer(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      int ticks = (int)(DoubleArgumentType.getDouble(ctx, "minutes") * 20.0 * 60.0);
      ((BeyonderComponent)player.getData(ModAttachments.BEYONDER_COMPONENT)).setConvergenceTimer(ticks);
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.convergence_command.convergence_timer_set_to", "Convergence timer set to %s", de.jakob.lotm.util.LotmText.comp(ConvergenceHunt.time(ticks))), true);
      return 1;
   }

   private static int entries(CommandContext<CommandSourceStack> ctx, String pathway, int sequence) {
      MinecraftServer server = ((CommandSourceStack)ctx.getSource()).getServer();
      CharacteristicTracker tracker = CharacteristicTracker.get(server);
      int shown = 0;
      int total = 0;

      for (Entry<UUID, CharacteristicTracker.Entry> e : tracker.entries().entrySet()) {
         CharacteristicTracker.Entry entry = e.getValue();
         if ((pathway == null || entry.pathway.equals(pathway)) && (sequence < 0 || entry.sequence == sequence)) {
            total++;
            if (shown < 50) {
               shown++;
               Component holder = Component.empty();
               if (entry.holder != null) {
                  ServerPlayer online = server.getPlayerList().getPlayer(entry.holder);
                  holder = Component.translatableWithFallback("lotmcraft.msg.convergence_command.holder", " holder %s", online != null ? online.getGameProfile().getName() : entry.holder.toString());
               }

               String line = entry.kind
                  + " "
                  + entry.pathway
                  + " "
                  + entry.sequence
                  + " "
                  + entry.state
                  + " "
                  + entry.dimension.location()
                  + " "
                  + entry.pos.toShortString();
               Component holderText = holder;
               ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal(line).append(holderText), false);
            }
         }
      }

      int count = total;
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> (count > 50 ? Component.translatableWithFallback("lotmcraft.msg.convergence_command.tracked_sources_first_50", "%s tracked source(s), first 50 shown", count) : Component.translatableWithFallback("lotmcraft.msg.convergence_command.tracked_sources", "%s tracked source(s)", count)), false);
      return total;
   }

   private static int count(CommandContext<CommandSourceStack> ctx) {
      if (BeyonderData.playerMap == null) {
         return 0;
      } else {
         String pathway = StringArgumentType.getString(ctx, "pathway");
         int sequence = IntegerArgumentType.getInteger(ctx, "sequence");
         int total = BeyonderData.playerMap.count(pathway, sequence);
         boolean free = BeyonderData.playerMap.check(pathway, sequence);
         ((CommandSourceStack)ctx.getSource())
            .sendSuccess(() -> (free ? Component.translatableWithFallback("lotmcraft.msg.convergence_command.seq_counted_slot_free", "%s seq %s: %s counted, slot free", pathway, sequence, total) : Component.translatableWithFallback("lotmcraft.msg.convergence_command.seq_counted_slot_full", "%s seq %s: %s counted, slot full", pathway, sequence, total)), false);
         return total;
      }
   }

   private static int placeNpcs(CommandContext<CommandSourceStack> ctx) {
      int placed = SlotHolders.place(((CommandSourceStack)ctx.getSource()).getServer());
      ((CommandSourceStack)ctx.getSource())
         .sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.convergence_command.placed_slot_holders", "Placed %s slot holder(s). They appear when their chunk loads.", placed), true);
      return placed;
   }

   private static int spawnNpc(CommandContext<CommandSourceStack> ctx, BlockPos pos) {
      if (BeyonderData.playerMap == null) {
         return 0;
      } else {
         String pathway = StringArgumentType.getString(ctx, "pathway");
         int sequence = IntegerArgumentType.getInteger(ctx, "sequence");
         if (!BeyonderData.implementedPathways.contains(pathway)) {
            ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.unknown_pathway_s", "Unknown pathway: %s", pathway));
            return 0;
         } else if (!BeyonderData.playerMap.check(pathway, sequence)) {
            ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.convergence_command.seq_slot_full", "%s seq %s: slot full.", pathway, sequence));
            return 0;
         } else {
            BeyonderNPCEntity npc = SlotHolders.spawnAt(((CommandSourceStack)ctx.getSource()).getLevel(), pathway, sequence, pos);
            ((CommandSourceStack)ctx.getSource())
               .sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.convergence_command.spawned_slot_holder", "Spawned slot holder %s seq %s at %s", pathway, sequence, npc.blockPosition().toShortString()), true);
            return 1;
         }
      }
   }

   private static int penaltyStatus(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      for (GameProfile profile : GameProfileArgument.getGameProfiles(ctx, "player")) {
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal(profile.getName() + ":"), false);
         send((CommandSourceStack)ctx.getSource(), OfflinePenalty.describe(((CommandSourceStack)ctx.getSource()).getServer(), profile.getId()));
      }

      return 1;
   }

   private static int setOffline(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      double days = DoubleArgumentType.getDouble(ctx, "days");

      for (GameProfile profile : GameProfileArgument.getGameProfiles(ctx, "player")) {
         OfflinePenalty.setOffline(((CommandSourceStack)ctx.getSource()).getServer(), profile.getId(), days);
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.convergence_command.counts_as_offline_for", "%s counts as offline for %s day(s).", profile.getName(), days), true);
      }

      return 1;
   }

   private static int clear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      for (GameProfile profile : GameProfileArgument.getGameProfiles(ctx, "player")) {
         OfflinePenalty.clear(((CommandSourceStack)ctx.getSource()).getServer(), profile.getId());
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.convergence_command.cleared_offline_penalty_records", "Cleared offline penalty records of %s.", profile.getName()), true);
      }

      return 1;
   }

   private static int run(CommandContext<CommandSourceStack> ctx) {
      OfflinePenalty.evaluate(((CommandSourceStack)ctx.getSource()).getServer());
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.convergence_command.offline_penalty_check_done", "Offline penalty check done."), true);
      return 1;
   }
}
