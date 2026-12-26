package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.FactionAffiliation;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.faction.FactionGarrisons;
import de.jakob.lotm.faction.FactionManager;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.faction.PlayerFactions;
import de.jakob.lotm.faction.Standing;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

public class FactionCommand {
   private static final SuggestionProvider<CommandSourceStack> FACTIONS = (ctx, builder) -> SharedSuggestionProvider.suggest(FactionManager.ids(), builder);
   private static final SuggestionProvider<CommandSourceStack> RANKS = (ctx, builder) -> SharedSuggestionProvider.suggest(
      Arrays.stream(FactionRank.values()).map(FactionRank::getSerializedName), builder
   );
   private static final SimpleCommandExceptionType UNKNOWN_FACTION = new SimpleCommandExceptionType(Component.literal("Unknown faction"));
   private static final SimpleCommandExceptionType UNKNOWN_RANK = new SimpleCommandExceptionType(Component.literal("Unknown rank"));
   private static final SimpleCommandExceptionType NOT_MEMBER = new SimpleCommandExceptionType(Component.literal("Player is not in a faction"));

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                         "faction"
                                                      )
                                                      .requires(source -> source.hasPermission(2)))
                                                   .then(Commands.literal("list").executes(FactionCommand::list)))
                                                .then(
                                                   Commands.literal("info")
                                                      .then(Commands.argument("player", EntityArgument.player()).executes(FactionCommand::info))
                                                ))
                                             .then(
                                                Commands.literal("join")
                                                   .then(
                                                      Commands.argument("player", EntityArgument.player())
                                                         .then(
                                                            Commands.argument("faction", StringArgumentType.word())
                                                               .suggests(FACTIONS)
                                                               .executes(FactionCommand::join)
                                                         )
                                                   )
                                             ))
                                          .then(Commands.literal("leave").then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                                             ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                             PlayerFactions.leave(player);
                                             ((CommandSourceStack)ctx.getSource())
                                                .sendSuccess(() -> Component.literal(player.getName().getString() + " left their faction"), true);
                                             return 1;
                                          }))))
                                       .then(
                                          Commands.literal("reputation")
                                             .then(
                                                Commands.argument("player", EntityArgument.player())
                                                   .then(
                                                      ((RequiredArgumentBuilder)Commands.argument("faction", StringArgumentType.word())
                                                            .suggests(FACTIONS)
                                                            .then(
                                                               Commands.literal("set")
                                                                  .then(
                                                                     Commands.argument("amount", IntegerArgumentType.integer())
                                                                        .executes(ctx -> reputation(ctx, true))
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("add")
                                                               .then(
                                                                  Commands.argument("amount", IntegerArgumentType.integer())
                                                                     .executes(ctx -> reputation(ctx, false))
                                                               )
                                                         )
                                                   )
                                             )
                                       ))
                                    .then(
                                       Commands.literal("points")
                                          .then(
                                             Commands.argument("player", EntityArgument.player())
                                                .then(Commands.argument("amount", IntegerArgumentType.integer()).executes(ctx -> {
                                                   ServerPlayer player = member(ctx);
                                                   PlayerFactions.addPoints(player, IntegerArgumentType.getInteger(ctx, "amount"));
                                                   return info(ctx);
                                                }))
                                          )
                                    ))
                                 .then(
                                    Commands.literal("missions")
                                       .then(
                                          Commands.argument("player", EntityArgument.player())
                                             .then(Commands.argument("amount", IntegerArgumentType.integer(0)).executes(ctx -> {
                                                ServerPlayer player = member(ctx);
                                                PlayerFactions.setMissionsCompleted(player, IntegerArgumentType.getInteger(ctx, "amount"));
                                                return info(ctx);
                                             }))
                                       )
                                 ))
                              .then(
                                 Commands.literal("complete_mission")
                                    .then(
                                       Commands.argument("player", EntityArgument.player())
                                          .then(Commands.argument("points", IntegerArgumentType.integer(0)).executes(ctx -> {
                                             ServerPlayer player = member(ctx);
                                             PlayerFactions.completeMission(player, IntegerArgumentType.getInteger(ctx, "points"));
                                             return info(ctx);
                                          }))
                                    )
                              ))
                           .then(
                              Commands.literal("promotion_mission")
                                 .then(
                                    Commands.argument("player", EntityArgument.player())
                                       .then(Commands.argument("done", BoolArgumentType.bool()).executes(ctx -> {
                                          ServerPlayer player = member(ctx);
                                          PlayerFactions.setPromotionMissionDone(player, BoolArgumentType.getBool(ctx, "done"));
                                          return info(ctx);
                                       }))
                                 )
                           ))
                        .then(Commands.literal("promote").then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                           ServerPlayer player = member(ctx);
                           if (!PlayerFactions.tryPromote(player)) {
                              ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Requirements not met"));
                           }

                           return info(ctx);
                        }))))
                     .then(
                        Commands.literal("rank")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .then(
                                    Commands.argument("rank", StringArgumentType.word())
                                       .suggests(RANKS)
                                       .executes(
                                          ctx -> {
                                             ServerPlayer player = member(ctx);
                                             String name = StringArgumentType.getString(ctx, "rank");
                                             FactionRank rank = Arrays.stream(FactionRank.values())
                                                .filter(r -> r.getSerializedName().equals(name))
                                                .findFirst()
                                                .orElseThrow(UNKNOWN_RANK::create);
                                             PlayerFactions.setRank(player, rank);
                                             return info(ctx);
                                          }
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("chance")
                        .then(Commands.argument("faction", StringArgumentType.word()).suggests(FACTIONS).executes(FactionCommand::chance))
                  ))
               .then(Commands.literal("npcs").executes(FactionCommand::npcs)))
            .then(Commands.literal("spawn_npc").then(Commands.argument("faction", StringArgumentType.word()).suggests(FACTIONS).executes(ctx -> {
               Faction faction = faction(ctx);
               ServerLevel level = ((CommandSourceStack)ctx.getSource()).getLevel();
               BlockPos pos = BlockPos.containing(((CommandSourceStack)ctx.getSource()).getPosition());
               FactionGarrisons.Located base = FactionGarrisons.locate(level, pos);
               String garrison = base != null && base.faction() == faction ? base.key() : "";
               if (!FactionGarrisons.spawn(level, faction, pos, garrison)) {
                  ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("No implemented pathway for that faction"));
                  return 0;
               } else {
                  return 1;
               }
            })))
      );
   }

   private static Faction faction(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      Faction faction = FactionManager.get(StringArgumentType.getString(ctx, "faction"));
      if (faction == null) {
         throw UNKNOWN_FACTION.create();
      } else {
         return faction;
      }
   }

   private static ServerPlayer member(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      if (!PlayerFactions.get(player).isMember()) {
         throw NOT_MEMBER.create();
      } else {
         return player;
      }
   }

   private static int list(CommandContext<CommandSourceStack> ctx) {
      for (Faction f : FactionManager.all()) {
         MutableComponent line = Component.literal(f.id() + " ")
            .append(f.displayName())
            .append(
               " ["
                  + f.type().getSerializedName()
                  + "] pathways "
                  + f.pathways()
                  + " | enemies "
                  + FactionManager.enemiesOf(f.id())
                  + " | allies "
                  + FactionManager.alliesOf(f.id())
            );
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> line, false);
      }

      return FactionManager.all().size();
   }

   private static int info(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      FactionData data = PlayerFactions.get(player);
      Faction faction = FactionManager.get(data.getFaction());
      CommandSourceStack src = (CommandSourceStack)ctx.getSource();
      if (faction == null) {
         src.sendSuccess(() -> Component.literal(player.getName().getString() + " is not in a faction"), false);
      } else {
         src.sendSuccess(
            () -> Component.literal(player.getName().getString() + ": ")
               .append(faction.rankTitle(data.getRank()))
               .append(" of ")
               .append(faction.displayName())
               .append(" | missions " + data.getMissionsCompleted() + " | points " + data.getPoints() + " (earned " + data.getTotalPointsEarned() + ")"),
            false
         );
         PlayerFactions.PromotionCheck check = PlayerFactions.checkPromotion(player);
         if (check.next() != null) {
            FactionRank next = check.next();
            src.sendSuccess(
               () -> Component.literal("Next: ")
                  .append(faction.rankTitle(next))
                  .append(
                     " | missions "
                        + mark(check.missions())
                        + " "
                        + next.requiredMissions()
                        + " | points "
                        + mark(check.points())
                        + " "
                        + next.requiredPoints()
                        + " | sequence "
                        + mark(check.sequence())
                        + " "
                        + next.maxSequence()
                        + " | promotion mission "
                        + mark(check.promotionMission())
                  ),
               false
            );
         }
      }

      for (Entry<String, Integer> e : data.getAllReputation().entrySet().stream().sorted(Entry.<String, Integer>comparingByValue().reversed()).toList()) {
         Faction f = FactionManager.get(e.getKey());
         Component name = (Component)(f != null ? f.displayName() : Component.literal(e.getKey()));
         src.sendSuccess(
            () -> Component.literal("  ").append(name).append(": " + e.getValue() + " (").append(Standing.of(e.getValue()).title()).append(")"), false
         );
      }

      return 1;
   }

   private static String mark(boolean ok) {
      return ok ? "✔" : "✘";
   }

   private static int join(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      Faction faction = faction(ctx);
      PlayerFactions.JoinResult result = PlayerFactions.join(player, faction.id());
      if (result != PlayerFactions.JoinResult.JOINED) {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Could not join: " + result.name().toLowerCase()));
         return 0;
      } else {
         return info(ctx);
      }
   }

   private static int reputation(CommandContext<CommandSourceStack> ctx, boolean set) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
      Faction faction = faction(ctx);
      int amount = IntegerArgumentType.getInteger(ctx, "amount");
      if (set) {
         PlayerFactions.setReputation(player, faction.id(), amount);
      } else {
         PlayerFactions.changeReputation(player, faction.id(), amount);
      }

      return info(ctx);
   }

   private static int chance(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      Faction faction = faction(ctx);
      ServerLevel level = ((CommandSourceStack)ctx.getSource()).getLevel();
      BlockPos pos = BlockPos.containing(((CommandSourceStack)ctx.getSource()).getPosition());
      double distance = FactionAffiliation.distanceToNearest(level, pos, faction);
      float chance = FactionAffiliation.membershipChance(level, pos, faction);
      ((CommandSourceStack)ctx.getSource())
         .sendSuccess(
            () -> Component.literal(
               "Nearest structure: "
                  + (Double.isInfinite(distance) ? "none within search radius" : Math.round(distance) + " blocks")
                  + " | membership chance "
                  + Math.round(chance * 100.0F)
                  + "%"
            ),
            false
         );
      return 1;
   }

   private static int npcs(CommandContext<CommandSourceStack> ctx) {
      CommandSourceStack source = (CommandSourceStack)ctx.getSource();
      List<BeyonderNPCEntity> npcs = source.getLevel()
         .getEntitiesOfClass(BeyonderNPCEntity.class, new AABB(BlockPos.containing(source.getPosition())).inflate(64.0));
      npcs.sort(Comparator.comparingDouble(n -> n.position().distanceTo(source.getPosition())));

      for (BeyonderNPCEntity npc : npcs) {
         Faction f = FactionAffiliation.factionOf(npc);
         Component faction = (Component)(f != null ? f.displayName() : Component.literal(npc.getFactionId().isEmpty() ? "unrolled" : "rogue"));
         source.sendSuccess(
            () -> Component.literal(
                  npc.getPathway() + " seq " + npc.get_sequence() + " at " + Math.round(npc.position().distanceTo(source.getPosition())) + "m: "
               )
               .append(faction),
            false
         );
      }

      if (npcs.isEmpty()) {
         source.sendSuccess(() -> Component.literal("No beyonder NPCs within 64 blocks"), false);
      }

      return npcs.size();
   }
}
