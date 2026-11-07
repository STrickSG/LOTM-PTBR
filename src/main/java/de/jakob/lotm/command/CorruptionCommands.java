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
            ctx.getSource().sendFailure(Component.literal("Unknown pathway: " + pathway));
            return 0;
        }
        CorruptionTier tier = parseRank(rankInput);
        if (tier == CorruptionTier.NONE) {
            ctx.getSource().sendFailure(Component.literal("Unknown rank '" + rankInput + "'. Use minor, normal, major, complete (or 1-4). Use /clearcorruption to remove corruption."));
            return 0;
        }
        int affected = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(ctx, "target")) {
            if (!BeyonderData.isBeyonder(player)) {
                ctx.getSource().sendFailure(Component.literal(player.getName().getString() + " is not a Beyonder."));
                continue;
            }
            CorruptionManager.setPermanentTier(player, pathway, tier);
            affected++;
        }

        if (affected > 0) {
            final int count = affected;
            ctx.getSource().sendSuccess(() -> Component.literal("Set " + tier.name().toLowerCase(Locale.ROOT) + " " + pathway + " corruption on " + count + " player(s)."), true);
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
        ctx.getSource().sendSuccess(() -> Component.literal("Cleared all corruption and the corruption meter on "
                + count + " player(s)."), true);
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
