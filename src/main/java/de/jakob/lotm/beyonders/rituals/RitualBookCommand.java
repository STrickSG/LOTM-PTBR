package de.jakob.lotm.beyonders.rituals;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;

public class RitualBookCommand {

    private static final DynamicCommandExceptionType UNKNOWN_RITUAL =
            new DynamicCommandExceptionType(id -> Component.translatable("commands.lotmcraft.ritualbook.unknown", id));

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ritualbook")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("ritual", ResourceLocationArgument.id())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(RitualManager.getRituals().keySet(), builder))
                        .executes(context -> give(context, List.of(context.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(context -> give(context, EntityArgument.getPlayers(context, "targets"))))));
    }

    private static int give(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "ritual");
        if (!RitualManager.getRituals().containsKey(id)) {
            throw UNKNOWN_RITUAL.create(id.toString());
        }
        for (ServerPlayer player : targets) {
            ItemStack book = RitualBookItem.create(id);
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
        }
        Component name = RitualMemory.getDisplayName(id);
        context.getSource().sendSuccess(() -> Component.translatable("commands.lotmcraft.ritualbook.success", name, targets.size()), true);
        return targets.size();
    }
}
