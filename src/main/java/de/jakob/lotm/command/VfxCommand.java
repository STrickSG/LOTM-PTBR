package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class VfxCommand {
   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("vfx")
                        .requires(source -> source.hasPermission(2)))
                     .then(
                        Commands.literal("play")
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("id", IntegerArgumentType.integer(0)).executes(ctx -> play(ctx, null, "")))
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("duration", IntegerArgumentType.integer(1))
                                          .executes(ctx -> play(ctx, IntegerArgumentType.getInteger(ctx, "duration"), "")))
                                       .then(
                                          Commands.argument("params", StringArgumentType.greedyString())
                                             .executes(
                                                ctx -> play(ctx, IntegerArgumentType.getInteger(ctx, "duration"), StringArgumentType.getString(ctx, "params"))
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("at")
                        .then(
                           Commands.argument("id", IntegerArgumentType.integer(0))
                              .then(
                                 ((RequiredArgumentBuilder)Commands.argument("pos", Vec3Argument.vec3()).executes(ctx -> at(ctx, null, "")))
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("duration", IntegerArgumentType.integer(1))
                                             .executes(ctx -> at(ctx, IntegerArgumentType.getInteger(ctx, "duration"), "")))
                                          .then(
                                             Commands.argument("params", StringArgumentType.greedyString())
                                                .executes(
                                                   ctx -> at(ctx, IntegerArgumentType.getInteger(ctx, "duration"), StringArgumentType.getString(ctx, "params"))
                                                )
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("path")
                     .then(
                        Commands.argument("id", IntegerArgumentType.integer(0))
                           .then(
                              Commands.argument("from", Vec3Argument.vec3())
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("to", Vec3Argument.vec3()).executes(ctx -> path(ctx, null, "")))
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("duration", IntegerArgumentType.integer(1))
                                                .executes(ctx -> path(ctx, IntegerArgumentType.getInteger(ctx, "duration"), "")))
                                             .then(
                                                Commands.argument("params", StringArgumentType.greedyString())
                                                   .executes(
                                                      ctx -> path(
                                                         ctx, IntegerArgumentType.getInteger(ctx, "duration"), StringArgumentType.getString(ctx, "params")
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("stop").executes(ctx -> stop(ctx, 64.0F)))
                  .then(Commands.argument("radius", FloatArgumentType.floatArg(1.0F)).executes(ctx -> stop(ctx, FloatArgumentType.getFloat(ctx, "radius"))))
            )
      );
   }

   private static float[] numbers(String text) {
      String trimmed = text.trim();
      if (trimmed.isEmpty()) {
         return new float[0];
      }

      String[] parts = trimmed.split("\\s+");
      float[] out = new float[Math.min(parts.length, 9)];

      for (int i = 0; i < out.length; i++) {
         out[i] = Float.parseFloat(parts[i]);
      }

      return out;
   }

   private static EffectParams params(Integer duration, float[] values) {
      if (values.length == 0) {
         return duration == null ? EffectParams.defaults() : EffectParams.ofDuration(duration);
      } else {
         return duration == null ? EffectParams.ofParams(values) : EffectParams.of(duration, values);
      }
   }

   private static int play(CommandContext<CommandSourceStack> ctx, Integer duration, String text) throws CommandSyntaxException {
      CommandSourceStack source = (CommandSourceStack)ctx.getSource();
      Entity entity = source.getEntityOrException();
      if (!(entity instanceof LivingEntity living)) {
         source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.vfx_command.play_needs_a_living_entity", "/vfx play needs a living entity to follow; use /vfx at"));
         return 0;
      }

      int id = IntegerArgumentType.getInteger(ctx, "id");

      float[] values;
      try {
         values = numbers(text);
      } catch (NumberFormatException e) {
         source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.vfx_command.params_must_be_numbers", "Params must be numbers: %s", String.valueOf(text)));
         return 0;
      }

      EffectManager.playMovableEffect(id, source.getLevel(), living, params(duration, values));
      source.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.vfx_command.playing_effect_on", "Playing effect %s on %s", id, living.getName()), false);
      return 1;
   }

   private static int at(CommandContext<CommandSourceStack> ctx, Integer duration, String text) {
      CommandSourceStack source = (CommandSourceStack)ctx.getSource();
      int id = IntegerArgumentType.getInteger(ctx, "id");
      Vec3 pos = Vec3Argument.getVec3(ctx, "pos");

      float[] values;
      try {
         values = numbers(text);
      } catch (NumberFormatException e) {
         source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.vfx_command.params_must_be_numbers", "Params must be numbers: %s", String.valueOf(text)));
         return 0;
      }

      EffectManager.playEffect(id, pos.x, pos.y, pos.z, source.getLevel(), params(duration, values));
      source.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.vfx_command.playing_effect_at", "Playing effect %s at %s", id, String.valueOf(pos)), false);
      return 1;
   }

   private static int path(CommandContext<CommandSourceStack> ctx, Integer duration, String text) {
      CommandSourceStack source = (CommandSourceStack)ctx.getSource();
      int id = IntegerArgumentType.getInteger(ctx, "id");
      Vec3 from = Vec3Argument.getVec3(ctx, "from");
      Vec3 to = Vec3Argument.getVec3(ctx, "to");

      float[] values;
      try {
         values = numbers(text);
      } catch (NumberFormatException e) {
         source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.vfx_command.params_must_be_numbers", "Params must be numbers: %s", String.valueOf(text)));
         return 0;
      }

      EffectManager.playEffect(
         id, from.x, from.y, from.z, source.getLevel(), EffectParams.directionWithParams(duration, from.x, from.y, from.z, to.x, to.y, to.z, values)
      );
      source.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.vfx_command.playing_effect_from_to", "Playing effect %s from %s to %s", id, String.valueOf(from), String.valueOf(to)), false);
      return 1;
   }

   private static int stop(CommandContext<CommandSourceStack> ctx, float radius) {
      CommandSourceStack source = (CommandSourceStack)ctx.getSource();
      Vec3 pos = source.getPosition();
      EffectManager.cancelEffectsNear(pos.x, pos.y, pos.z, radius, source.getLevel());
      source.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.vfx_command.stopped_effects_within", "Stopped effects within %s blocks", radius), false);
      return 1;
   }
}
