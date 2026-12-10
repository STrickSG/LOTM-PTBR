package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Locale;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CorruptionCommands {
    private static final List<String> RANK_NAMES = List.of("minor", "normal", "major", "complete");
    private CorruptionCommands() {}
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("addcorruption").requires(source -> source.hasPermission(2)).then(Commands.argument("target", EntityArgument.players()).then(Commands.argument("pathway", StringArgumentType.word()).suggests((ctx, builder) -> SharedSuggestionProvider.suggest(BeyonderData.pathways, builder)).then(Commands.argument("rank", StringArgumentType.word()).suggests((ctx, builder) -> SharedSuggestionProvider.suggest(RANK_NAMES, builder)).executes(CorruptionCommands::addCorruption)))));
        dispatcher.register(Commands.literal("clearcorruption").requires(source -> source.hasPermission(2)).then(Commands.argument("target", EntityArgument.players()).executes(CorruptionCommands::clearCorruption)));
    }

    private static int addCorruption(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String pathway = StringArgumentType.getString(ctx, "pathway").toLowerCase(Locale.ROOT);
        String rankInput = StringArgumentType.getString(ctx, "rank").toLowerCase(Locale.ROOT);

        if (!BeyonderData.pathways.contains(pathway)) {
            ctx.getSource().sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.unknown_pathway_s", "Unknown pathway: %s", String.valueOf(pathway)));
            return 0;
        }
        CorruptionTier tier = parseRank(rankInput);
        if (tier == CorruptionTier.NONE) {
            ctx.getSource().sendFailure(Component.translatableWithFallback("lotmcraft.msg.corruption_commands.unknown_rank_s_use_minor_normal", "Unknown rank '%s'. Use minor, normal, major, complete (or 1-4). Use /clearcorruption to remove corruption.", String.valueOf(rankInput)));
            return 0;
        }
        int affected = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(ctx, "target")) {
            if (!BeyonderData.isBeyonder(player)) {
                ctx.getSource().sendFailure(Component.translatableWithFallback("lotmcraft.msg.corruption_commands.s_is_not_a_beyonder", "%s is not a Beyonder.", player.getName().getString()));
                continue;
            }
            CorruptionManager.setPermanentTier(player, pathway, tier);
            affected++;
        }

        if (affected > 0) {
            final int count = affected;
            ctx.getSource().sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.corruption_commands.set_s_s_corruption_on_s", "Set %s %s corruption on %s player(s).", String.valueOf(tier.name().toLowerCase(Locale.ROOT)), String.valueOf(pathway), String.valueOf(count)), true);
        }
        return affected;
    }

    private static int clearCorruption(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        int affected = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(ctx, "target")) {
            CorruptionManager.clearAll(player);
            affected++;
        }
        final int count = affected;
        ctx.getSource().sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.corruption_commands.cleared_all_corruption_and_the_corruption", "Cleared all corruption and the corruption meter on %s player(s).", String.valueOf(count)), true);
        return affected;
    }

    private static CorruptionTier parseRank(String input) {
        return switch (input) {
            case "minor", "1" -> CorruptionTier.MINOR;
            case "normal", "2" -> CorruptionTier.NORMAL;
            case "major", "3" -> CorruptionTier.MAJOR;
            case "complete", "4" -> CorruptionTier.COMPLETE;
            default -> CorruptionTier.NONE;
        };
    }
}
