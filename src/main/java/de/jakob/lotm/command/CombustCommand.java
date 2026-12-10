package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import de.jakob.lotm.beyonders.permanentWounds.WoundLimbs;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class CombustCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("combust")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(context -> combust(context.getSource(), EntityArgument.getPlayers(context, "targets")))));
    }

    private static int combust(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (!Wounds.enabled(source.getLevel())) {
            source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.combust_command.permanent_wounds_are_disabled_gamerule_permanentwounds", "Permanent wounds are disabled (gamerule permanentWounds)."));
            return 0;
        }
        int count = 0;
        for (ServerPlayer target : targets) {
            if (!target.isAlive() || target.isCreative() || target.isSpectator()) continue;
            WoundLimbs.combust(target);
            count++;
        }
        int combusted = count;
        source.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.combust_command.combusted_s_player_s", "Combusted %s player(s).", String.valueOf(combusted)), true);
        return combusted;
    }
}
