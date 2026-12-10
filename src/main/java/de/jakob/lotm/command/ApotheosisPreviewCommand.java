package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import de.jakob.lotm.attachments.ApotheosisComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public class ApotheosisPreviewCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("apotheosispreview")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> start(ctx.getSource(), null, ApotheosisComponent.DEFAULT_DURATION / 20))
                .then(Commands.literal("stop").executes(ctx -> stop(ctx.getSource())))
                .then(Commands.argument("pathway", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                BeyonderData.pathwayInfos.keySet().stream().filter(p -> !p.equals("none") && !p.equals("placeholder")), b))
                        .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "pathway"), ApotheosisComponent.DEFAULT_DURATION / 20))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(30, 600))
                                .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "pathway"),
                                        IntegerArgumentType.getInteger(ctx, "seconds"))))));
    }

    private static int start(CommandSourceStack src, String pathway, int seconds) {
        if (!(src.getEntity() instanceof ServerPlayer player)) {
            src.sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.must_be_run_by_a_player", "Must be run by a player"));
            return 0;
        }
        if (pathway == null) {
            pathway = BeyonderData.isBeyonder(player) ? BeyonderData.getPathway(player) : "fool";
        }
        if (!BeyonderData.pathwayInfos.containsKey(pathway)) {
            src.sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.unknown_pathway_s", "Unknown pathway: %s", String.valueOf(pathway)));
            return 0;
        }
        if (player.level().dimension() != Level.OVERWORLD) {
            src.sendFailure(Component.translatable("lotm.uniqueness.overworld"));
            return 0;
        }
        ApotheosisComponent component = player.getData(ModAttachments.APOTHEOSIS_COMPONENT);
        if (component.isActive()) {
            src.sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.an_apotheosis_is_already_running_use", "An apotheosis is already running; use /apotheosispreview stop"));
            return 0;
        }
        component.start(player, pathway, seconds * 20, true);
        String p = pathway;
        src.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.previewing_the_s_apotheosis_for_ss", "Previewing the %s apotheosis for %ss (no promotion)", String.valueOf(p), String.valueOf(seconds)), false);
        return 1;
    }

    private static int stop(CommandSourceStack src) {
        if (!(src.getEntity() instanceof ServerPlayer player)) {
            src.sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.must_be_run_by_a_player", "Must be run by a player"));
            return 0;
        }
        ApotheosisComponent component = player.getData(ModAttachments.APOTHEOSIS_COMPONENT);
        if (!component.isActive()) {
            src.sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.no_apotheosis_is_running", "No apotheosis is running"));
            return 0;
        }
        component.interrupt(player.serverLevel(), player);
        src.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.apotheosis_stopped", "Apotheosis stopped"), false);
        return 1;
    }
}
