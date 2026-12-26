package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.jakob.lotm.cutscene.CutsceneDefinition;
import de.jakob.lotm.cutscene.CutsceneManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public class CutsceneCommand {
   private static final SuggestionProvider<CommandSourceStack> IDS = (ctx, b) -> SharedSuggestionProvider.suggestResource(CutsceneManager.ids(), b);
   private static final SuggestionProvider<CommandSourceStack> AUDIENCES = (ctx, b) -> SharedSuggestionProvider.suggest(
      Arrays.stream(CutsceneDefinition.Audience.values()).map(CutsceneDefinition.Audience::id), b
   );

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "cutscene"
                        )
                        .requires(source -> source.hasPermission(2)))
                     .then(
                        Commands.literal("play")
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("id", ResourceLocationArgument.id())
                                    .suggests(IDS)
                                    .executes(ctx -> play(ctx, List.of(((CommandSourceStack)ctx.getSource()).getPlayerOrException()), null, -1.0)))
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("players", EntityArgument.players())
                                          .executes(ctx -> play(ctx, EntityArgument.getPlayers(ctx, "players"), null, -1.0)))
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("audience", StringArgumentType.word())
                                                .suggests(AUDIENCES)
                                                .executes(
                                                   ctx -> play(
                                                      ctx, EntityArgument.getPlayers(ctx, "players"), StringArgumentType.getString(ctx, "audience"), -1.0
                                                   )
                                                ))
                                             .then(
                                                Commands.argument("radius", DoubleArgumentType.doubleArg(1.0, 512.0))
                                                   .executes(
                                                      ctx -> play(
                                                         ctx,
                                                         EntityArgument.getPlayers(ctx, "players"),
                                                         StringArgumentType.getString(ctx, "audience"),
                                                         DoubleArgumentType.getDouble(ctx, "radius")
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("at")
                        .then(
                           Commands.argument("id", ResourceLocationArgument.id())
                              .suggests(IDS)
                              .then(
                                 ((RequiredArgumentBuilder)Commands.argument("pos", Vec3Argument.vec3()).executes(ctx -> at(ctx, 0.0F)))
                                    .then(
                                       Commands.argument("yaw", FloatArgumentType.floatArg(-360.0F, 360.0F))
                                          .executes(ctx -> at(ctx, FloatArgumentType.getFloat(ctx, "yaw")))
                                    )
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("stop")
                        .executes(ctx -> stop(ctx, List.of(((CommandSourceStack)ctx.getSource()).getPlayerOrException()))))
                     .then(Commands.argument("players", EntityArgument.players()).executes(ctx -> stop(ctx, EntityArgument.getPlayers(ctx, "players"))))
               ))
            .then(Commands.literal("list").executes(CutsceneCommand::list))
      );
   }

   private static ResourceLocation resolve(CommandContext<CommandSourceStack> ctx) {
      ResourceLocation id = ResourceLocationArgument.getId(ctx, "id");
      if (CutsceneManager.get(id) == null && id.getNamespace().equals("minecraft")) {
         ResourceLocation ours = ResourceLocation.fromNamespaceAndPath("lotmcraft", id.getPath());
         if (CutsceneManager.get(ours) != null) {
            return ours;
         }
      }

      return id;
   }

   private static int play(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> players, String audience, double radius) {
      CommandSourceStack source = (CommandSourceStack)ctx.getSource();
      ResourceLocation id = resolve(ctx);
      CutsceneDefinition def = CutsceneManager.get(id);
      if (def == null) {
         source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.cutscene_command.no_cutscene_is_the_file_in", "No cutscene %s - is the file in data/<namespace>/cutscenes/ and did you /reload?", id.toString()));
         return 0;
      } else {
         CutsceneDefinition.Audience who = audience == null ? def.audience() : CutsceneDefinition.Audience.of(audience);
         double r = radius > 0.0 ? radius : def.radius();
         List<ServerPlayer> shown = new ArrayList<>();

         for (ServerPlayer p : players) {
            shown.addAll(CutsceneManager.play(id, def, p.serverLevel(), p.position(), p.getYRot(), p, who, r));
         }

         int n = (int)shown.stream().distinct().count();
         source.sendSuccess(
            () -> Component.translatableWithFallback("lotmcraft.msg.cutscene_command.playing_ticks_for_players", "Playing %s (%s ticks, %s) for %s player(s)",
               id.toString(), def.duration(), who.id() + (who == CutsceneDefinition.Audience.RADIUS ? " " + r : ""), n
            ),
            false
         );
         return n;
      }
   }

   private static int at(CommandContext<CommandSourceStack> ctx, float yaw) {
      CommandSourceStack source = (CommandSourceStack)ctx.getSource();
      ResourceLocation id = resolve(ctx);
      CutsceneDefinition def = CutsceneManager.get(id);
      if (def == null) {
         source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.cutscene_command.no_cutscene", "No cutscene %s", id.toString()));
         return 0;
      } else {
         Vec3 pos = Vec3Argument.getVec3(ctx, "pos");
         ServerPlayer subject = source.getPlayer();
         List<ServerPlayer> shown = CutsceneManager.play(id, def, source.getLevel(), pos, yaw, subject, def.audience(), def.radius());
         source.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.cutscene_command.playing_at_for_players", "Playing %s at %s for %s player(s)", id.toString(), String.valueOf(pos), shown.size()), false);
         return shown.size();
      }
   }

   private static int stop(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> players) throws CommandSyntaxException {
      players.forEach(CutsceneManager::stop);
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.cutscene_command.stopped_cutscenes_for_players", "Stopped cutscenes for %s player(s)", players.size()), false);
      return players.size();
   }

   private static int list(CommandContext<CommandSourceStack> ctx) {
      List<String> ids = CutsceneManager.ids().stream().<String>map(ResourceLocation::toString).sorted().toList();
      ((CommandSourceStack)ctx.getSource())
         .sendSuccess(() -> (ids.isEmpty() ? Component.translatableWithFallback("lotmcraft.msg.cutscene_command.no_cutscenes_loaded", "No cutscenes loaded") : Component.translatableWithFallback("lotmcraft.msg.cutscene_command.cutscenes_list", "%s cutscene(s): %s", ids.size(), String.join(", ", ids))), false);
      return ids.size();
   }
}
