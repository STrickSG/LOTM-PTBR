package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import java.util.function.IntBinaryOperator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class RageCommand {
   private RageCommand() {
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("rage").requires(source -> source.hasPermission(2)))
            .then(
               ((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument(
                                 "targets", EntityArgument.players()
                              )
                              .executes(RageCommand::query))
                           .then(
                              Commands.literal("add")
                                 .then(
                                    Commands.argument("amount", IntegerArgumentType.integer(-600, 600))
                                       .executes(ctx -> change(ctx, (current, cap) -> current + IntegerArgumentType.getInteger(ctx, "amount")))
                                 )
                           ))
                        .then(
                           Commands.literal("set")
                              .then(
                                 Commands.argument("amount", IntegerArgumentType.integer(0, 600))
                                    .executes(ctx -> change(ctx, (current, cap) -> IntegerArgumentType.getInteger(ctx, "amount")))
                              )
                        ))
                     .then(Commands.literal("max").executes(ctx -> change(ctx, (current, cap) -> cap))))
                  .then(Commands.literal("clear").executes(ctx -> change(ctx, (current, cap) -> 0)))
            )
      );
   }

   private static int change(CommandContext<CommandSourceStack> ctx, IntBinaryOperator value) throws CommandSyntaxException {
      int affected = 0;

      for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
         if (!RageHandler.hasRage(player)) {
            ((CommandSourceStack)ctx.getSource())
               .sendFailure(Component.translatableWithFallback("lotmcraft.msg.rage_command.has_no_rage", "%s has no rage (needs the Tyrant pathway at Sequence 8 or lower).", player.getName()));
         } else {
            int cap = RageHandler.cap(player);
            RageHandler.set(player, value.applyAsInt(RageHandler.get(player), cap));
            RageHandler.touch(player);
            report(ctx, player);
            affected++;
         }
      }

      return affected;
   }

   private static int query(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      int affected = 0;

      for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
         if (!RageHandler.hasRage(player)) {
            ((CommandSourceStack)ctx.getSource())
               .sendFailure(Component.translatableWithFallback("lotmcraft.msg.rage_command.has_no_rage", "%s has no rage (needs the Tyrant pathway at Sequence 8 or lower).", player.getName()));
         } else {
            report(ctx, player);
            affected++;
         }
      }

      return affected;
   }

   private static void report(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
      int rage = RageHandler.get(player);
      int cap = RageHandler.cap(player);
      int thresholds = RageHandler.reachedThresholds(player);
      ((CommandSourceStack)ctx.getSource())
         .sendSuccess(
            () -> thresholds == 1
               ? Component.translatableWithFallback("lotmcraft.msg.rage_command.rage_threshold", "%s: rage %s/%s (%s threshold)", player.getName(), rage, cap, thresholds)
               : Component.translatableWithFallback("lotmcraft.msg.rage_command.rage_thresholds", "%s: rage %s/%s (%s thresholds)", player.getName(), rage, cap, thresholds),
            true
         );
   }
}
