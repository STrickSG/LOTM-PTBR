package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import de.jakob.lotm.beyonders.characteristic_passing.CharacteristicPassing;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class PassCharacteristicCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("lotm_pass_characteristic")
                .executes(context -> {
                    CommandSourceStack source = context.getSource();
                    if (!(source.getEntity() instanceof ServerPlayer player)) {
                        source.sendFailure(Component.translatable("lotmcraft.mythical_creature.reset_player_only"));
                        return 0;
                    }
                    Component failure = CharacteristicPassing.request(player);
                    if (failure != null) {
                        source.sendFailure(failure);
                        return 0;
                    }
                    return 1;
                }));
    }
}
