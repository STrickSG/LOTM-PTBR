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
   private static final SimpleCommandExceptionType UNKNOWN_FACTION = new SimpleCommandExceptionType(Component.translatableWithFallback("lotmcraft.msg.faction_command.unknown_faction", "Unknown faction"));
   private static final SimpleCommandExceptionType UNKNOWN_RANK = new SimpleCommandExceptionType(Component.translatableWithFallback("lotmcraft.msg.faction_command.unknown_rank", "Unknown rank"));
   private static final SimpleCommandExceptionType NOT_MEMBER = new SimpleCommandExceptionType(Component.translatableWithFallback("lotmcraft.msg.faction_command.player_is_not_in_a_faction", "Player is not in a faction"));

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
                                                .sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.faction_command.left_their_faction", "%s left their faction", player.getName()), true);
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
                              ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.faction_command.requirements_not_met", "Requirements not met"));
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
                  ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.faction_command.no_implemented_pathway", "No implemented pathway for that faction"));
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
               Component.translatableWithFallback("lotmcraft.msg.faction_command.list_details", " [%s] pathways %s | enemies %s | allies %s",
                  f.type().getSerializedName(), String.valueOf(f.pathways()), String.valueOf(FactionManager.enemiesOf(f.id())), String.valueOf(FactionManager.alliesOf(f.id())))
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
         src.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.faction_command.is_not_in_a_faction", "%s is not in a faction", player.getName()), false);
      } else {
         src.sendSuccess(
            () -> Component.translatableWithFallback("lotmcraft.msg.faction_command.info", "%s: %s of %s | missions %s | points %s (earned %s)",
               player.getName(), faction.rankTitle(data.getRank()), faction.displayName(),
               data.getMissionsCompleted(), data.getPoints(), data.getTotalPointsEarned()),
            false
         );
         PlayerFactions.PromotionCheck check = PlayerFactions.checkPromotion(player);
         if (check.next() != null) {
            FactionRank next = check.next();
            src.sendSuccess(
               () -> Component.translatableWithFallback("lotmcraft.msg.faction_command.next_rank", "Next: %s | missions %s %s | points %s %s | sequence %s %s | promotion mission %s",
                  faction.rankTitle(next),
                  mark(check.missions()), next.requiredMissions(),
                  mark(check.points()), next.requiredPoints(),
                  mark(check.sequence()), next.maxSequence(),
                  mark(check.promotionMission())),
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
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatableWithFallback("lotmcraft.msg.faction_command.could_not_join", "Could not join: %s", result.name().toLowerCase()));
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
            () -> Double.isInfinite(distance)
               ? Component.translatableWithFallback("lotmcraft.msg.faction_command.nearest_structure_none", "Nearest structure: none within search radius | membership chance %s%%", Math.round(chance * 100.0F))
               : Component.translatableWithFallback("lotmcraft.msg.faction_command.nearest_structure_blocks", "Nearest structure: %s blocks | membership chance %s%%", Math.round(distance), Math.round(chance * 100.0F)),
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
         Component faction = (Component)(f != null ? f.displayName() : (npc.getFactionId().isEmpty() ? Component.translatableWithFallback("lotmcraft.text.faction_command.unrolled", "unrolled") : Component.translatableWithFallback("lotmcraft.text.faction_command.rogue", "rogue")));
         source.sendSuccess(
            () -> Component.translatableWithFallback("lotmcraft.msg.faction_command.npc_line", "%s seq %s at %sm: %s",
               npc.getPathway(), npc.get_sequence(), Math.round(npc.position().distanceTo(source.getPosition())), faction),
            false
         );
      }

      if (npcs.isEmpty()) {
         source.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.faction_command.no_beyonder_npcs_within_64", "No beyonder NPCs within 64 blocks"), false);
      }

      return npcs.size();
   }
}
