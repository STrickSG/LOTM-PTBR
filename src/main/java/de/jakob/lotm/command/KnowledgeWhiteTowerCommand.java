package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public class KnowledgeWhiteTowerCommand {
   public static final String ALL = "all";

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("knowledge_white_tower")
                  .requires(source -> source.hasPermission(2)))
               .then(Commands.literal("add").then(arguments(false))))
            .then(Commands.literal("set").then(arguments(true)))
      );
   }

   private static RequiredArgumentBuilder<CommandSourceStack, ?> arguments(boolean set) {
      return (RequiredArgumentBuilder<CommandSourceStack, ?>)Commands.argument("targets", EntityArgument.players())
         .then(Commands.argument("pathway", StringArgumentType.word()).suggests((context, builder) -> {
            List<String> options = new ArrayList<>(BeyonderData.implementedPathways);
            options.add("all");
            return SharedSuggestionProvider.suggest(options, builder);
         }).then(Commands.argument("amount", FloatArgumentType.floatArg(-100.0F, 100.0F)).executes(context -> execute(context, set))));
   }

   private static int execute(CommandContext<CommandSourceStack> context, boolean set) throws CommandSyntaxException {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
      String pathway = StringArgumentType.getString(context, "pathway").toLowerCase(Locale.ROOT);
      float amount = FloatArgumentType.getFloat(context, "amount");
      List<String> pathways = "all".equals(pathway) ? BeyonderData.implementedPathways : List.of(pathway);
      if (!"all".equals(pathway) && !BeyonderData.implementedPathways.contains(pathway)) {
         source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.unknown_pathway_s", "Unknown pathway: %s", pathway));
         return 0;
      } else {
         for (ServerPlayer player : targets) {
            KnowledgeComponent codex = WhiteTowerUtil.codex(player);

            for (String id : pathways) {
               float value = set ? amount : codex.getKnowledge(id) + amount;
               codex.setKnowledge(id, Mth.clamp(value, 0.0F, 100.0F));
            }

            player.syncData(ModAttachments.KNOWLEDGE);
         }

         String amountText = String.format(Locale.ROOT, "%.1f", amount);
         source.sendSuccess(
            () -> set
               ? Component.translatableWithFallback("lotmcraft.msg.knowledge_white_tower_command.set_knowledge", "Set %s Knowledge of %s for %s player(s)", amountText, pathway, targets.size())
               : Component.translatableWithFallback("lotmcraft.msg.knowledge_white_tower_command.added_knowledge", "Added %s Knowledge of %s for %s player(s)", amountText, pathway, targets.size()),
            true
         );
         return targets.size();
      }
   }
}
