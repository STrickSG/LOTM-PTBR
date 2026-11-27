package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import de.jakob.lotm.util.BeyonderMobData;
import de.jakob.lotm.util.PlayableMythicalCreatures;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class MythicalCreatureResetCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("lotm_mythical_creature_reset")
                .executes(context -> {
                    CommandSourceStack source = context.getSource();
                    if (!(source.getEntity() instanceof ServerPlayer player)) {
                        source.sendFailure(Component.translatable("lotmcraft.mythical_creature.reset_player_only"));
                        return 0;
                    }
                    if (!BeyonderMobData.playableMythicalCreatures()) {
                        source.sendFailure(Component.translatable("lotmcraft.mythical_creature.reset_disabled"));
                        return 0;
                    }
                    if (!PlayableMythicalCreatures.reset(player)) {
                        source.sendFailure(Component.translatable("lotmcraft.mythical_creature.reset_not_mythical"));
                        return 0;
                    }
                    return 1;
                }));
    }
}
