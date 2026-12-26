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
         source.sendSuccess(() -> Component.literal(line), false);
      }
   }

   private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      int timer = ((BeyonderComponent)player.getData(ModAttachments.BEYONDER_COMPONENT)).getConvergenceTimer();
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Convergence timer: " + ConvergenceHunt.time(timer)), false);
      send((CommandSourceStack)ctx.getSource(), ConvergenceHunt.describe(player));
      return 1;
   }

   private static int start(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      if (BeyonderData.isBeyonder(player) && BeyonderData.playerMap != null) {
         int seq = BeyonderData.getSequence(player, false, true);
         String path = BeyonderData.getPathway(player);
         if (seq <= 0) {
            ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Sequence 0 has no next sequence."));
            return 0;
         } else {
            ConvergenceHunt.stop(player);
            if (!ConvergenceHunt.start(player, seq)) {
               ((CommandSourceStack)ctx.getSource())
                  .sendFailure(
                     Component.literal(
                        BeyonderData.playerMap.check(path, seq - 1, player.getUUID())
                           ? "Limit for " + path + " seq " + (seq - 1) + " is not reached, a Convergence NPC spawns instead."
                           : "Limit reached, but no findable " + path + " source of seq " + (seq - 1) + (seq > 1 ? " or " + (seq - 2) : "") + "."
                     )
                  );
               return 0;
            } else {
               send((CommandSourceStack)ctx.getSource(), ConvergenceHunt.describe(player));
               return 1;
            }
         }
      } else {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal(player.getGameProfile().getName() + " is not a Beyonder."));
         return 0;
      }
   }

   private static int stop(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      if (!ConvergenceHunt.stop(player)) {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("No active hunt."));
         return 0;
      } else {
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Hunt stopped."), true);
         return 1;
      }
   }

   private static int setTime(CommandContext<CommandSourceStack> ctx, boolean inRange) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      int ticks = (int)(DoubleArgumentType.getDouble(ctx, "minutes") * 20.0 * 60.0);
      if (!ConvergenceHunt.setTime(player, ticks / 20 * 20, inRange)) {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("No active hunt."));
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
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Convergence timer set to " + ConvergenceHunt.time(ticks)), true);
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
               String holder = "";
               if (entry.holder != null) {
                  ServerPlayer online = server.getPlayerList().getPlayer(entry.holder);
                  holder = " holder " + (online != null ? online.getGameProfile().getName() : entry.holder.toString());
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
                  + entry.pos.toShortString()
                  + holder;
               ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal(line), false);
            }
         }
      }

      int count = total;
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal(count + " tracked source(s)" + (count > 50 ? ", first 50 shown" : "")), false);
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
            .sendSuccess(() -> Component.literal(pathway + " seq " + sequence + ": " + total + " counted, slot " + (free ? "free" : "full")), false);
         return total;
      }
   }

   private static int placeNpcs(CommandContext<CommandSourceStack> ctx) {
      int placed = SlotHolders.place(((CommandSourceStack)ctx.getSource()).getServer());
      ((CommandSourceStack)ctx.getSource())
         .sendSuccess(() -> Component.literal("Placed " + placed + " slot holder(s). They appear when their chunk loads."), true);
      return placed;
   }

   private static int spawnNpc(CommandContext<CommandSourceStack> ctx, BlockPos pos) {
      if (BeyonderData.playerMap == null) {
         return 0;
      } else {
         String pathway = StringArgumentType.getString(ctx, "pathway");
         int sequence = IntegerArgumentType.getInteger(ctx, "sequence");
         if (!BeyonderData.implementedPathways.contains(pathway)) {
            ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Unknown pathway: " + pathway));
            return 0;
         } else if (!BeyonderData.playerMap.check(pathway, sequence)) {
            ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal(pathway + " seq " + sequence + ": slot full."));
            return 0;
         } else {
            BeyonderNPCEntity npc = SlotHolders.spawnAt(((CommandSourceStack)ctx.getSource()).getLevel(), pathway, sequence, pos);
            ((CommandSourceStack)ctx.getSource())
               .sendSuccess(() -> Component.literal("Spawned slot holder " + pathway + " seq " + sequence + " at " + npc.blockPosition().toShortString()), true);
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
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal(profile.getName() + " counts as offline for " + days + " day(s)."), true);
      }

      return 1;
   }

   private static int clear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      for (GameProfile profile : GameProfileArgument.getGameProfiles(ctx, "player")) {
         OfflinePenalty.clear(((CommandSourceStack)ctx.getSource()).getServer(), profile.getId());
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Cleared offline penalty records of " + profile.getName() + "."), true);
      }

      return 1;
   }

   private static int run(CommandContext<CommandSourceStack> ctx) {
      OfflinePenalty.evaluate(((CommandSourceStack)ctx.getSource()).getServer());
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Offline penalty check done."), true);
      return 1;
   }
}
