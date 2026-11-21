package de.jakob.lotm.beyonders.permanentWounds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class WoundCommand {
    private static final SuggestionProvider<CommandSourceStack> LOCATIONS = (context, builder) -> {
        List<String> names = new ArrayList<>();
        for (WoundData.BodyPart part : WoundData.BodyPart.values()) names.add(part.name().toLowerCase(Locale.ROOT));
        for (WoundData.Organ organ : WoundData.Organ.values()) names.add(organ.name().toLowerCase(Locale.ROOT));
        return SharedSuggestionProvider.suggest(names, builder);
    };
    private static final SuggestionProvider<CommandSourceStack> PARTS = (context, builder) ->
            SharedSuggestionProvider.suggest(Arrays.stream(WoundData.BodyPart.values()).map(part -> part.name().toLowerCase(Locale.ROOT)), builder);
    private static final SuggestionProvider<CommandSourceStack> DISEASE_TYPES = (context, builder) ->
            SharedSuggestionProvider.suggest(Arrays.stream(DiseaseType.values()).map(DiseaseType::id), builder);
    private static final SuggestionProvider<CommandSourceStack> MENTAL_TYPES = (context, builder) ->
            SharedSuggestionProvider.suggest(Arrays.stream(MentalInjuryType.values()).map(MentalInjuryType::id), builder);
    private static final SuggestionProvider<CommandSourceStack> SEVERITIES = (context, builder) ->
            SharedSuggestionProvider.suggest(Arrays.stream(WoundData.Severity.values()).map(severity -> severity.name().toLowerCase(Locale.ROOT)), builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("wounds")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("injury").then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("location", StringArgumentType.word()).suggests(LOCATIONS)
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .then(Commands.argument("severity", StringArgumentType.word()).suggests(SEVERITIES)
                                                .executes(WoundCommand::injury))))))
                .then(Commands.literal("disease").then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("type", StringArgumentType.word()).suggests(DISEASE_TYPES)
                                .then(Commands.argument("severity", StringArgumentType.word()).suggests(SEVERITIES)
                                        .executes(context -> disease(context, 0))
                                        .then(Commands.argument("incubation", IntegerArgumentType.integer(0))
                                                .executes(context -> disease(context, IntegerArgumentType.getInteger(context, "incubation"))))))))
                .then(Commands.literal("mental").then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("value", FloatArgumentType.floatArg(0, 1))
                                .executes(WoundCommand::mental))))
                .then(Commands.literal("mental_injury").then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("type", StringArgumentType.word()).suggests(MENTAL_TYPES)
                                .then(Commands.argument("severity", StringArgumentType.word()).suggests(SEVERITIES)
                                        .executes(WoundCommand::mentalInjury)))))
                .then(Commands.literal("health").then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("part", StringArgumentType.word()).suggests(PARTS)
                                .then(Commands.argument("value", FloatArgumentType.floatArg(0, 1))
                                        .executes(WoundCommand::health)))))
                .then(Commands.literal("clear").then(Commands.argument("target", EntityArgument.player())
                        .executes(context -> {
                            ServerPlayer target = EntityArgument.getPlayer(context, "target");
                            Wounds.update(target, data -> {
                                data.injuries().clear();
                                data.diseases().clear();
                                data.mentalInjuries().clear();
                                data.setMentalHealth(WoundData.MAX_MENTAL_HEALTH);
                                for (WoundData.BodyPart part : WoundData.BodyPart.values()) data.setHealth(part, 1f);
                            });
                            context.getSource().sendSuccess(() -> Component.literal("Cleared wounds of " + target.getGameProfile().getName()), true);
                            return 1;
                        }))));
    }

    private static int injury(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        String location = StringArgumentType.getString(context, "location").toUpperCase(Locale.ROOT);
        String type = StringArgumentType.getString(context, "type").toLowerCase(Locale.ROOT);
        WoundData.Severity severity = WoundData.Severity.parse(StringArgumentType.getString(context, "severity"));
        WoundData.Organ organ = Arrays.stream(WoundData.Organ.values()).filter(value -> value.name().equals(location)).findFirst().orElse(null);
        WoundData.BodyPart part = Arrays.stream(WoundData.BodyPart.values()).filter(value -> value.name().equals(location)).findFirst().orElse(null);
        if (organ == null && part == null) {
            context.getSource().sendFailure(Component.literal("Unknown body part or organ: " + location.toLowerCase(Locale.ROOT)));
            return 0;
        }
        WoundData.Injury injury = WoundData.Injury.create(type, part, organ, severity);
        Wounds.update(target, data -> {
            data.injuries().add(injury);
            data.clampHealth();
        });
        context.getSource().sendSuccess(() -> Component.literal("Added " + type + " to " + location.toLowerCase(Locale.ROOT)), true);
        return 1;
    }

    private static int disease(CommandContext<CommandSourceStack> context, int incubation) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        String type = StringArgumentType.getString(context, "type").toLowerCase(Locale.ROOT);
        WoundData.Severity severity = WoundData.Severity.parse(StringArgumentType.getString(context, "severity"));
        Wounds.update(target, data -> data.diseases().add(new WoundData.Disease(type, incubation, severity)));
        context.getSource().sendSuccess(() -> Component.literal("Added disease " + type), true);
        return 1;
    }

    private static int mental(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        float value = FloatArgumentType.getFloat(context, "value");
        Wounds.update(target, data -> data.setMentalHealth(value));
        context.getSource().sendSuccess(() -> Component.literal("Mental health set to " + value), true);
        return 1;
    }

    private static int mentalInjury(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        String type = StringArgumentType.getString(context, "type").toLowerCase(Locale.ROOT);
        WoundData.Severity severity = WoundData.Severity.parse(StringArgumentType.getString(context, "severity"));
        Wounds.update(target, data -> data.mentalInjuries().add(new WoundData.MentalInjury(type, severity)));
        context.getSource().sendSuccess(() -> Component.literal("Added mental injury " + type), true);
        return 1;
    }

    private static int health(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        String name = StringArgumentType.getString(context, "part").toUpperCase(Locale.ROOT);
        WoundData.BodyPart part = Arrays.stream(WoundData.BodyPart.values()).filter(value -> value.name().equals(name)).findFirst().orElse(null);
        if (part == null) {
            context.getSource().sendFailure(Component.literal("Unknown body part: " + name.toLowerCase(Locale.ROOT)));
            return 0;
        }
        float value = FloatArgumentType.getFloat(context, "value");
        Wounds.update(target, data -> data.setHealth(part, value));
        context.getSource().sendSuccess(() -> Component.literal("Set " + name.toLowerCase(Locale.ROOT) + " health to " + value), true);
        return 1;
    }
}
