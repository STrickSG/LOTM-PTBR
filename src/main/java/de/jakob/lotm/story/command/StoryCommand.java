package de.jakob.lotm.story.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryLoader;
import de.jakob.lotm.story.data.StoryQuest;
import de.jakob.lotm.story.engine.QuestState;
import de.jakob.lotm.story.engine.StoryContext;
import de.jakob.lotm.story.engine.StoryManager;
import de.jakob.lotm.story.engine.StoryProgress;
import de.jakob.lotm.story.engine.StorySavedData;
import de.jakob.lotm.story.network.StoryNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;

public final class StoryCommand {

    private StoryCommand() {}

    private static final SuggestionProvider<CommandSourceStack> QUESTS = (ctx, builder) -> {
        StoryDefinition story = StoryManager.activeStory(ctx.getSource().getServer());
        return SharedSuggestionProvider.suggest(story == null ? List.of() : story.quests().keySet(), builder);
    };
    private static final SuggestionProvider<CommandSourceStack> CHAPTERS = (ctx, builder) -> {
        StoryDefinition story = StoryManager.activeStory(ctx.getSource().getServer());
        return SharedSuggestionProvider.suggest(story == null ? List.of() : story.chapters().keySet(), builder);
    };
    private static final SuggestionProvider<CommandSourceStack> LOCATIONS = (ctx, builder) -> {
        StoryDefinition story = StoryManager.activeStory(ctx.getSource().getServer());
        java.util.Set<String> ids = new java.util.TreeSet<>();
        if (story != null) {
            ids.addAll(story.locations().keySet());
            ids.addAll(StorySavedData.get(ctx.getSource().getServer()).locations(story.id().toString()).keySet());
        }
        return SharedSuggestionProvider.suggest(ids.stream().map(s -> s.contains(".") ? "\"" + s + "\"" : s), builder);
    };
    private static final SuggestionProvider<CommandSourceStack> STORIES = (ctx, builder) ->
            SharedSuggestionProvider.suggestResource(StoryLoader.all().stream().map(StoryDefinition::id), builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("story")
                .then(withPlayer(Commands.literal("status"), StoryCommand::status, false))
                .then(Commands.literal("decide").executes(c -> decide(c.getSource().getPlayerOrException())))
                .then(Commands.literal("enable").requires(s -> s.hasPermission(2)).executes(c -> setEnabled(c, true)))
                .then(Commands.literal("disable").requires(s -> s.hasPermission(2)).executes(c -> setEnabled(c, false)))
                .then(Commands.literal("list").requires(s -> s.hasPermission(2)).executes(StoryCommand::list))
                .then(Commands.literal("select").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("story", ResourceLocationArgument.id()).suggests(STORIES)
                                .executes(StoryCommand::select)))
                .then(Commands.literal("validate").requires(s -> s.hasPermission(2)).executes(StoryCommand::validate))
                .then(Commands.literal("location").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("list").executes(StoryCommand::listLocations))
                        .then(Commands.literal("tp").then(Commands.argument("id", StringArgumentType.string()).suggests(LOCATIONS)
                                .executes(StoryCommand::tpLocation)))
                        .then(Commands.literal("resolve").then(Commands.argument("id", StringArgumentType.string()).suggests(LOCATIONS)
                                .executes(c -> resolveLocation(c, false))))
                        .then(Commands.literal("forget").then(Commands.argument("id", StringArgumentType.string()).suggests(LOCATIONS)
                                .executes(c -> resolveLocation(c, true)))))
                .then(Commands.literal("path").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("list").executes(StoryCommand::listPaths))
                        .then(Commands.literal("rebuild").then(Commands.argument("id", StringArgumentType.word())
                                .executes(StoryCommand::rebuildPath))))
                .then(Commands.literal("world").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("apply").executes(StoryCommand::applyWorld)))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .executes(c -> reset(c, c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> reset(c, EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("quest").requires(s -> s.hasPermission(2))
                        .then(questAction("start", (ctx, id) -> { StoryManager.startQuest(ctx, id); return "Started"; }))
                        .then(questAction("complete", (ctx, id) -> { StoryManager.completeQuest(ctx, id); return "Completed"; }))
                        .then(questAction("fail", (ctx, id) -> { StoryManager.failQuest(ctx, id); return "Failed"; }))
                        .then(questAction("abandon", (ctx, id) -> { StoryManager.abandonQuest(ctx, id); return "Abandoned"; }))
                        .then(questAction("skip", (ctx, id) -> {
                            String step = StoryManager.skipObjective(ctx, id);
                            return step == null ? "Nothing to skip in" : "Skipped \"" + step + "\" in";
                        })))
                .then(Commands.literal("chapter").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("chapter", StringArgumentType.word()).suggests(CHAPTERS)
                                .executes(c -> chapter(c, c.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(c -> chapter(c, EntityArgument.getPlayer(c, "player"))))))
                .then(Commands.literal("var").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("set")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .then(Commands.argument("value", IntegerArgumentType.integer())
                                                .executes(c -> setVar(c, c.getSource().getPlayerOrException()))
                                                .then(Commands.argument("player", EntityArgument.player())
                                                        .executes(c -> setVar(c, EntityArgument.getPlayer(c, "player")))))))
                        .then(Commands.literal("get")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .executes(c -> getVar(c, c.getSource().getPlayerOrException()))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(c -> getVar(c, EntityArgument.getPlayer(c, "player")))))))
                .then(Commands.literal("trigger").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .executes(c -> trigger(c, 1))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                .executes(c -> trigger(c, IntegerArgumentType.getInteger(c, "amount")))))))
        );
    }

    private interface PlayerCommand {
        int run(CommandContext<CommandSourceStack> c, ServerPlayer player) throws CommandSyntaxException;
    }

    private static ArgumentBuilder<CommandSourceStack, ?> withPlayer(ArgumentBuilder<CommandSourceStack, ?> base, PlayerCommand cmd, boolean opOnly) {
        if (opOnly) base.requires(s -> s.hasPermission(2));
        return base.executes(c -> cmd.run(c, c.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                        .executes(c -> cmd.run(c, EntityArgument.getPlayer(c, "player"))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> questAction(String name, BiFunction<StoryContext, String, String> action) {
        return Commands.literal(name)
                .then(Commands.argument("quest", StringArgumentType.word()).suggests(QUESTS)
                        .executes(c -> runQuest(c, c.getSource().getPlayerOrException(), action))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> runQuest(c, EntityArgument.getPlayer(c, "player"), action))));
    }

    private static StoryContext requireContext(CommandContext<CommandSourceStack> c, ServerPlayer player) {
        StoryContext ctx = StoryManager.contextFor(player);
        if (ctx == null) {
            c.getSource().sendFailure(Component.translatable("story.lotmcraft.command.disabled"));
        }
        return ctx;
    }

    private static void ok(CommandContext<CommandSourceStack> c, String text) {
        c.getSource().sendSuccess(() -> Component.literal(text), true);
    }

    private static int status(CommandContext<CommandSourceStack> c, ServerPlayer player) {
        StoryContext ctx = requireContext(c, player);
        if (ctx == null) return 0;
        StoryProgress p = ctx.progress();
        StoryDefinition story = ctx.story();
        MutableComponent out = Component.empty()
                .append(Component.literal("== ").withStyle(ChatFormatting.DARK_GRAY))
                .append(story.title().resolve().copy().withStyle(ChatFormatting.GOLD))
                .append(Component.literal(" ==").withStyle(ChatFormatting.DARK_GRAY))
                .append("\nGroup: " + p.groupKey() + " (" + story.scope().name().toLowerCase(Locale.ROOT) + ")")
                .append("\nChapter: " + (p.chapter() == null ? "-" : p.chapter()))
                .append(p.finished() ? "\nFinished (ending: " + p.ending() + ")" : "");
        out.append(Component.literal("\nActive:").withStyle(ChatFormatting.YELLOW));
        if (p.active().isEmpty()) out.append(" none");
        for (var entry : p.active().entrySet()) {
            StoryQuest quest = story.quest(entry.getKey());
            out.append("\n  - " + entry.getKey());
            if (quest == null) continue;
            QuestState state = entry.getValue();
            for (int i = 0; i < quest.objectives().size(); i++) {
                var o = quest.objectives().get(i);
                out.append(Component.literal("\n      ").append(o.describe(ctx, player))
                        .append(" " + Math.min(state.get(i), o.count()) + "/" + o.count()).withStyle(ChatFormatting.GRAY));
            }
        }
        out.append(Component.literal("\nCompleted: ").withStyle(ChatFormatting.GREEN)).append(String.join(", ", p.completed()));
        if (!p.failed().isEmpty()) out.append(Component.literal("\nFailed: ").withStyle(ChatFormatting.RED)).append(String.join(", ", p.failed()));
        if (!p.vars().isEmpty()) out.append(Component.literal("\nVariables: ").withStyle(ChatFormatting.AQUA)).append(p.vars().toString());
        if (!p.texts().isEmpty()) out.append(Component.literal("\nText variables: ").withStyle(ChatFormatting.AQUA)).append(p.texts().toString());
        if (!p.pendingChoices().isEmpty()) out.append(Component.literal("\nPending choices: " + p.pendingChoices().size()).withStyle(ChatFormatting.LIGHT_PURPLE));
        c.getSource().sendSuccess(() -> out, false);
        return 1;
    }

    private static int decide(ServerPlayer player) {
        StoryContext ctx = StoryManager.contextFor(player);
        if (ctx == null) return 0;
        for (StoryProgress.PendingChoice pending : ctx.progress().pendingChoices().values()) {
            if (pending.onlyPlayer() == null || pending.onlyPlayer().equals(player.getUUID())) {
                StoryManager.syncPlayer(player);
                player.connection.send(new StoryNetwork.OpenChoice(pending.token()));
                de.jakob.lotm.story.engine.StoryDialogueGrace.dialogueSent(player);
                return 1;
            }
        }
        player.sendSystemMessage(Component.translatable("story.lotmcraft.command.no_choice"));
        return 0;
    }

    private static int setEnabled(CommandContext<CommandSourceStack> c, boolean enabled) {
        c.getSource().getServer().getGameRules().getRule(ModGameRules.STORY_MODE).set(enabled, c.getSource().getServer());
        ok(c, "Story mode " + (enabled ? "enabled" : "disabled"));
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        StoryDefinition active = StoryManager.activeStory(c.getSource().getServer());
        MutableComponent out = Component.literal("Loaded stories:");
        for (StoryDefinition s : StoryLoader.all()) {
            out.append("\n " + (s == active ? "> " : "  ") + s.id() + " - ").append(s.title().resolve())
                    .append(" (" + s.quests().size() + " quests" + (s.warnings().isEmpty() ? "" : ", " + s.warnings().size() + " warnings") + ")");
        }
        c.getSource().sendSuccess(() -> out, false);
        return StoryLoader.all().size();
    }

    private static int select(CommandContext<CommandSourceStack> c) {
        ResourceLocation id = ResourceLocationArgument.getId(c, "story");
        if (StoryLoader.get(id) == null) {
            c.getSource().sendFailure(Component.literal("Unknown story " + id));
            return 0;
        }
        StorySavedData.get(c.getSource().getServer()).setSelectedStory(id.toString());
        StoryManager.refresh(c.getSource().getServer());
        ok(c, "This world now plays " + id);
        return 1;
    }

    private static int validate(CommandContext<CommandSourceStack> c) {
        int total = 0;
        for (StoryDefinition s : StoryLoader.all()) {
            List<String> warnings = s.warnings();
            total += warnings.size();
            MutableComponent out = Component.literal(s.id() + ": ").withStyle(warnings.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.YELLOW)
                    .append(warnings.isEmpty() ? "OK" : warnings.size() + " problem(s)");
            for (String w : warnings) out.append(Component.literal("\n - " + w).withStyle(ChatFormatting.GRAY));
            c.getSource().sendSuccess(() -> out, false);
        }
        if (StoryLoader.all().isEmpty()) c.getSource().sendFailure(Component.literal("No stories are loaded. Check the log for JSON errors."));
        return total;
    }

    private static int listLocations(CommandContext<CommandSourceStack> c) {
        StoryDefinition story = StoryManager.activeStory(c.getSource().getServer());
        if (story == null) {
            c.getSource().sendFailure(Component.translatable("story.lotmcraft.command.disabled"));
            return 0;
        }
        var resolved = StorySavedData.get(c.getSource().getServer()).locations(story.id().toString());
        MutableComponent out = Component.literal("Locations of " + story.id() + ":");
        for (String id : story.locations().keySet()) {
            var pos = resolved.get(id);
            out.append(Component.literal("\n " + id + ": ").withStyle(ChatFormatting.YELLOW))
                    .append(pos == null ? Component.literal(story.location(id).lazy ? "not placed yet (lazy)" : "not resolved").withStyle(ChatFormatting.GRAY)
                            : Component.literal(pos.pos().toShortString() + " in " + pos.dimension().location()));
            long markers = resolved.keySet().stream().filter(k -> k.startsWith(id + ".")).count();
            if (markers > 0) out.append(Component.literal(" (+" + markers + " sub-locations)").withStyle(ChatFormatting.DARK_GRAY));
        }
        c.getSource().sendSuccess(() -> out, false);
        return 1;
    }

    private static int tpLocation(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        StoryDefinition story = StoryManager.activeStory(c.getSource().getServer());
        if (story == null) return 0;
        String id = StringArgumentType.getString(c, "id");
        var pos = de.jakob.lotm.story.engine.StoryLocations.get(c.getSource().getServer(), story, id);
        if (pos == null) {
            c.getSource().sendFailure(Component.literal("Unknown location " + id));
            return 0;
        }
        var level = c.getSource().getServer().getLevel(pos.dimension());
        if (level == null) return 0;
        player.teleportTo(level, pos.pos().getX() + 0.5, pos.pos().getY(), pos.pos().getZ() + 0.5, player.getYRot(), player.getXRot());
        return 1;
    }

    private static int resolveLocation(CommandContext<CommandSourceStack> c, boolean forget) {
        StoryDefinition story = StoryManager.activeStory(c.getSource().getServer());
        if (story == null) return 0;
        String id = StringArgumentType.getString(c, "id");
        if (forget) {
            StorySavedData.get(c.getSource().getServer()).forgetLocation(story.id().toString(), id);
            ok(c, "Forgot location " + id + " - it will be placed again the next time it is needed");
            return 1;
        }
        var pos = de.jakob.lotm.story.engine.StoryLocations.get(c.getSource().getServer(), story, id);
        ok(c, id + " -> " + (pos == null ? "could not be resolved (see log)" : pos.pos().toShortString()));
        return pos == null ? 0 : 1;
    }

    private static int listPaths(CommandContext<CommandSourceStack> c) {
        StoryDefinition story = StoryManager.activeStory(c.getSource().getServer());
        if (story == null) return 0;
        StorySavedData data = StorySavedData.get(c.getSource().getServer());
        MutableComponent out = Component.literal("Paths of " + story.id() + ":");
        for (var p : story.paths().values()) {
            boolean done = data.isPathDone(story.id().toString(), p.id);
            out.append(Component.literal("\n " + p.id + ": ").withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(p.from + " -> " + p.to + (done ? "  (built)" : "  (waiting)"))
                            .withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        c.getSource().sendSuccess(() -> out, false);
        return 1;
    }

    private static int rebuildPath(CommandContext<CommandSourceStack> c) {
        StoryDefinition story = StoryManager.activeStory(c.getSource().getServer());
        if (story == null) return 0;
        String id = StringArgumentType.getString(c, "id");
        StorySavedData.get(c.getSource().getServer()).setPathDone(story.id().toString(), id, false);
        ok(c, "Path " + id + " will be rebuilt");
        return 1;
    }

    private static int applyWorld(CommandContext<CommandSourceStack> c) {
        StoryDefinition story = StoryManager.activeStory(c.getSource().getServer());
        if (story == null) {
            c.getSource().sendFailure(Component.translatable("story.lotmcraft.command.disabled"));
            return 0;
        }
        StoryManager.applyWorldSetup(c.getSource().getServer(), story, true);
        ok(c, "Applied the world settings of " + story.id());
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> c, ServerPlayer player) {
        StoryContext ctx = requireContext(c, player);
        if (ctx == null) return 0;
        StoryManager.reset(ctx);
        ok(c, "Reset story progress of " + ctx.progress().groupKey());
        return 1;
    }

    private static int runQuest(CommandContext<CommandSourceStack> c, ServerPlayer player, BiFunction<StoryContext, String, String> action) {
        StoryContext ctx = requireContext(c, player);
        if (ctx == null) return 0;
        String quest = StringArgumentType.getString(c, "quest");
        if (ctx.story().quest(quest) == null) {
            c.getSource().sendFailure(Component.literal("Unknown quest '" + quest + "'"));
            return 0;
        }
        String verb = action.apply(ctx, quest);
        ok(c, verb + " quest '" + quest + "' for " + ctx.progress().groupKey());
        return 1;
    }

    private static int chapter(CommandContext<CommandSourceStack> c, ServerPlayer player) {
        StoryContext ctx = requireContext(c, player);
        if (ctx == null) return 0;
        String chapter = StringArgumentType.getString(c, "chapter");
        StoryManager.setChapter(ctx, chapter, true);
        ok(c, "Chapter set to " + chapter);
        return 1;
    }

    private static int setVar(CommandContext<CommandSourceStack> c, ServerPlayer player) {
        StoryContext ctx = requireContext(c, player);
        if (ctx == null) return 0;
        String name = StringArgumentType.getString(c, "name");
        int value = IntegerArgumentType.getInteger(c, "value");
        StoryManager.setVar(ctx, name, value);
        ok(c, name + " = " + value);
        return 1;
    }

    private static int getVar(CommandContext<CommandSourceStack> c, ServerPlayer player) {
        StoryContext ctx = requireContext(c, player);
        if (ctx == null) return 0;
        String name = StringArgumentType.getString(c, "name");
        int value = ctx.progress().getVar(name);
        c.getSource().sendSuccess(() -> Component.literal(name + " = " + value), false);
        return value;
    }

    private static int trigger(CommandContext<CommandSourceStack> c, int amount) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "targets");
        String id = StringArgumentType.getString(c, "id");
        int count = 0;
        for (ServerPlayer player : targets) {
            StoryContext ctx = StoryManager.contextFor(player);
            if (ctx == null) continue;
            StoryManager.trigger(ctx, id, amount);
            count++;
        }
        return count;
    }
}
