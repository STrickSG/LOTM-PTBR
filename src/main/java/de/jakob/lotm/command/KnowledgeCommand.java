package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class KnowledgeCommand {
   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "knowledge"
                        )
                        .requires(source -> source.hasPermission(2)))
                     .then(Commands.literal("get").then(Commands.argument("target", EntityArgument.player()).executes(KnowledgeCommand::get))))
                  .then(change("set", KnowledgeCommand.Op.SET)))
               .then(change("add", KnowledgeCommand.Op.ADD)))
            .then(change("remove", KnowledgeCommand.Op.REMOVE))
      );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> change(String name, KnowledgeCommand.Op op) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(name)
         .then(
            Commands.argument("targets", EntityArgument.players())
               .then(Commands.argument("amount", IntegerArgumentType.integer(0)).executes(ctx -> change(ctx, op)))
         );
   }

   private static int get(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(ctx, "target");
      int knowledge = HermitUtil.data(player).knowledge();
      ((CommandSourceStack)ctx.getSource())
         .sendSuccess(() -> Component.translatable("commands.lotmcraft.knowledge.get", new Object[]{player.getDisplayName(), knowledge}), false);
      return knowledge;
   }

   private static int change(CommandContext<CommandSourceStack> ctx, KnowledgeCommand.Op op) throws CommandSyntaxException {
      Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
      int amount = IntegerArgumentType.getInteger(ctx, "amount");

      for (ServerPlayer player : targets) {
         HermitComponent data = HermitUtil.data(player);
         int before = data.knowledge();

         int after = switch (op) {
            case SET -> amount;
            case ADD -> (int)Math.min(2147483647L, (long)before + amount);
            case REMOVE -> before - amount;
         };
         data.setKnowledge(after);
         HermitUtil.sync(player);
      }

      if (targets.size() == 1) {
         ServerPlayer player = targets.iterator().next();
         int now = HermitUtil.data(player).knowledge();
         ((CommandSourceStack)ctx.getSource())
            .sendSuccess(() -> Component.translatable("commands.lotmcraft.knowledge.set", new Object[]{player.getDisplayName(), now}), true);
      } else {
         ((CommandSourceStack)ctx.getSource())
            .sendSuccess(() -> Component.translatable("commands.lotmcraft.knowledge.set_many", new Object[]{targets.size()}), true);
      }

      return targets.size();
   }

   private static enum Op {
      SET,
      ADD,
      REMOVE;
   }
}
