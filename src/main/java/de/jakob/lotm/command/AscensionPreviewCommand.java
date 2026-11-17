package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import de.jakob.lotm.network.packets.toClient.AscensionVisualPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AdvancementUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class AscensionPreviewCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ascensionpreview")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("pathway", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                BeyonderData.pathwayInfos.keySet().stream().filter(p -> !p.equals("none") && !p.equals("placeholder")), b))
                        .then(Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                                .executes(ctx -> run(ctx, true))
                                .then(Commands.literal("success").executes(ctx -> run(ctx, true)))
                                .then(Commands.literal("failure").executes(ctx -> run(ctx, false))))));
    }

    private static int run(CommandContext<CommandSourceStack> ctx, boolean success) {
        CommandSourceStack src = ctx.getSource();
        String pathway = StringArgumentType.getString(ctx, "pathway");
        int sequence = IntegerArgumentType.getInteger(ctx, "sequence");
        if (!BeyonderData.pathwayInfos.containsKey(pathway)) {
            src.sendFailure(Component.literal("Unknown pathway: " + pathway));
            return 0;
        }
        if (!(src.getEntity() instanceof LivingEntity entity)) {
            src.sendFailure(Component.literal("Must be run by a living entity"));
            return 0;
        }
        int duration = AdvancementUtil.calculateAdvancementDuration(sequence);
        AdvancementUtil.sendAscension(entity, pathway, sequence, duration, AscensionVisualPacket.START);
        int end = success ? duration : (int) (duration * 0.6);
        ServerScheduler.scheduleDelayed(end, () -> AdvancementUtil.sendAscension(entity, pathway, sequence, duration,
                success ? AscensionVisualPacket.SUCCESS : AscensionVisualPacket.FAILURE));
        src.sendSuccess(() -> Component.literal("Previewing " + pathway + " sequence " + sequence + (success ? "" : " (failure)")), false);
        return 1;
    }
}
