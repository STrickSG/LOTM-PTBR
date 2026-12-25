package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TeamComponent;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.story.action.ChoiceAction;
import de.jakob.lotm.story.action.StoryAction;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryLoader;
import de.jakob.lotm.story.data.StoryQuest;
import de.jakob.lotm.story.data.StoryText;
import de.jakob.lotm.story.network.StoryNetwork;
import de.jakob.lotm.story.network.StoryView;
import de.jakob.lotm.story.objective.StoryEvent;
import de.jakob.lotm.story.objective.StoryObjective;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.PlayerTeam;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class StoryManager {

    public static final ResourceLocation DEFAULT_STORY = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "main");
    private static final int MAX_DEPTH = 48;
    public static final int JOIN_GRACE_TICKS = 60;

    private static final Set<StoryProgress> dirty = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<UUID, String> lastGroup = new HashMap<>();
    private static int depth;

    private StoryManager() {}

    public static boolean isEnabled(MinecraftServer server) {
        return ModGameRules.STORY_MODE != null && server.getGameRules().getBoolean(ModGameRules.STORY_MODE);
    }

    public static @Nullable StoryDefinition activeStory(MinecraftServer server) {
        if (!isEnabled(server)) return null;
        String selected = StorySavedData.get(server).selectedStory();
        StoryDefinition story = selected == null ? null : StoryLoader.get(ResourceLocation.tryParse(selected));
        if (story == null) story = StoryLoader.get(DEFAULT_STORY);
        if (story == null) story = StoryLoader.all().stream().findFirst().orElse(null);
        return story;
    }

    public static String groupKey(StoryDefinition story, ServerPlayer player) {
        return switch (story.scope()) {
            case PLAYER -> "player:" + player.getUUID();
            case WORLD -> "world";
            case TEAM -> {
                TeamComponent team = player.getData(ModAttachments.TEAM_COMPONENT);
                String leader = team.leaderUUID();
                if (leader != null && !leader.isEmpty()) yield "team:" + leader;
                if (!team.memberUUIDs().isEmpty()) yield "team:" + player.getUUID();
                PlayerTeam scoreboardTeam = player.getTeam();
                if (scoreboardTeam != null) yield "vteam:" + scoreboardTeam.getName();
                yield "team:" + player.getUUID();
            }
        };
    }

    public static List<ServerPlayer> onlineMembers(MinecraftServer server, StoryDefinition story, StoryProgress progress) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (story.scope() == StoryDefinition.Scope.WORLD) return players;
        List<ServerPlayer> out = new ArrayList<>(2);
        for (ServerPlayer p : players) if (groupKey(story, p).equals(progress.groupKey())) out.add(p);
        return out;
    }

    public static @Nullable StoryContext contextFor(ServerPlayer player) {
        MinecraftServer server = player.server;
        StoryDefinition story = activeStory(server);
        if (story == null) return null;
        StoryProgress progress = StorySavedData.get(server).getOrCreate(story.id().toString(), groupKey(story, player));
        if (progress.members().add(player.getUUID())) markDirty(progress);
        StoryContext ctx = new StoryContext(server, story, progress, player, null);
        ensureStarted(ctx);
        return ctx;
    }

    private static void ensureStarted(StoryContext ctx) {
        StoryProgress p = ctx.progress();
        if (p.started()) return;
        if (StoryPreparation.isActive()) return; // whatever asked (an advancement, an event...), the story waits for the world
        p.setStarted(true);
        ctx.story().initialVars().forEach((k, v) -> { if (!p.vars().containsKey(k)) p.setVar(k, v); });
        markDirty(p);
        StoryAction.runAll(ctx.story().onStart(), ctx);
        for (String quest : ctx.story().start()) startQuest(ctx, quest);
    }

    public static void startQuest(StoryContext ctx, String id) {
        StoryQuest quest = ctx.story().quest(id);
        StoryProgress p = ctx.progress();
        if (quest == null) {
            LOTMCraft.LOGGER.warn("[Story] Tried to start unknown quest '{}'", id);
            return;
        }
        if (p.isActive(id)) return;
        if ((p.isCompleted(id) || p.isFailed(id)) && !quest.repeatable()) return;
        if (quest.requiresSequence() >= 0 && !meetsSequence(ctx, quest.requiresSequence())) {
            if (p.vars().put(SEQUENCE_WAIT + id, quest.requiresSequence()) == null) markDirty(p);
            String gate = StoryQuest.gateQuest(quest.requiresSequence());
            if (ctx.story().quest(gate) != null && !gate.equals(id)) startQuest(ctx, gate);
            return;
        }
        if (p.vars().remove(SEQUENCE_WAIT + id) != null) markDirty(p);
        if (!enter("start " + id)) return;
        try {
            p.completed().remove(id);
            p.failed().remove(id);
            p.active().put(id, new QuestState(quest.objectives().size(), ctx.server().overworld().getGameTime()));
            markDirty(p);
            if (quest.chapter() != null && !quest.chapter().equals(p.chapter())) setChapter(ctx, quest.chapter(), true);
            StoryContext qctx = ctx.withQuest(id);
            if (!quest.silent()) toast(qctx, StoryNetwork.Toast.QUEST_STARTED, quest.title());
            StoryLog.quest(qctx, StoryProgress.LogEntry.QUEST_STARTED, quest);
            StoryAction.runAll(quest.onStart(), qctx);
            QuestState state = p.active().get(id);
            if (state != null && isDone(quest, state)) completeQuest(qctx, id);
        } finally {
            depth--;
        }
    }

    public static final String SEQUENCE_WAIT = "sequence_wait.";

    private static boolean meetsSequence(StoryContext ctx, int sequence) {
        return ctx.testPlayers(pl -> de.jakob.lotm.util.BeyonderData.isBeyonder(pl)
                && de.jakob.lotm.util.BeyonderData.getSequence(pl) <= sequence);
    }

    private static void releaseSequenceWaits(StoryContext ctx) {
        StoryProgress p = ctx.progress();
        for (String key : new ArrayList<>(p.vars().keySet())) {
            if (!key.startsWith(SEQUENCE_WAIT)) continue;
            String id = key.substring(SEQUENCE_WAIT.length());
            StoryQuest quest = ctx.story().quest(id);
            if (quest == null || p.isActive(id) || quest.requiresSequence() < 0) {
                p.vars().remove(key);
                markDirty(p);
            } else if (meetsSequence(ctx, quest.requiresSequence())) {
                startQuest(ctx, id);
            }
        }
    }

    public static void completeQuest(StoryContext ctx, String id) {
        StoryQuest quest = ctx.story().quest(id);
        StoryProgress p = ctx.progress();
        if (quest == null) return;
        if (!p.isActive(id) && p.isCompleted(id)) return;
        if (!enter("complete " + id)) return;
        try {
            QuestState state = p.active().remove(id);
            p.completed().add(id);
            p.failed().remove(id);
            markDirty(p);
            StoryContext qctx = ctx.withQuest(id);
            if (state != null) for (StoryObjective o : quest.objectives()) o.onQuestComplete(qctx);
            if (!quest.silent()) toast(qctx, StoryNetwork.Toast.QUEST_COMPLETED, quest.title());
            StoryLog.quest(qctx, StoryProgress.LogEntry.QUEST_COMPLETED, quest);
            StoryAction.runAll(quest.onComplete(), qctx);
            grantRewards(qctx, quest);
            for (StoryQuest.Next next : quest.next()) {
                if (next.condition().test(qctx)) {
                    startQuest(ctx, next.quest());
                    if (quest.nextMode() == StoryQuest.NextMode.FIRST) break;
                }
            }
        } finally {
            depth--;
        }
    }

    public static void failQuest(StoryContext ctx, String id) {
        StoryQuest quest = ctx.story().quest(id);
        StoryProgress p = ctx.progress();
        if (quest == null || !p.isActive(id)) return;
        if (!enter("fail " + id)) return;
        try {
            p.active().remove(id);
            p.failed().add(id);
            markDirty(p);
            StoryContext qctx = ctx.withQuest(id);
            if (!quest.silent()) toast(qctx, StoryNetwork.Toast.QUEST_FAILED, quest.title());
            StoryLog.quest(qctx, StoryProgress.LogEntry.QUEST_FAILED, quest);
            StoryAction.runAll(quest.onFail(), qctx);
            for (StoryQuest.Next next : quest.nextOnFail()) {
                if (next.condition().test(qctx)) startQuest(ctx, next.quest());
            }
        } finally {
            depth--;
        }
    }

    public static @Nullable String skipObjective(StoryContext ctx, String id) {
        StoryQuest quest = ctx.story().quest(id);
        QuestState state = ctx.progress().active().get(id);
        if (quest == null || state == null) return null;
        state.ensureSize(quest.objectives().size());
        for (int i = 0; i < quest.objectives().size(); i++) {
            StoryObjective o = quest.objectives().get(i);
            if (state.get(i) >= o.count()) continue;
            state.set(i, o.count());
            objectiveDone(ctx.withQuest(id), quest, state, i);
            markDirty(ctx.progress());
            Component text = o.describe(ctx.withQuest(id), ctx.player());
            if (isDone(quest, state)) completeQuest(ctx.withQuest(id), id);
            return text.getString();
        }
        return null;
    }

    public static void abandonQuest(StoryContext ctx, String id) {
        if (ctx.progress().active().remove(id) != null) markDirty(ctx.progress());
    }

    private static void grantRewards(StoryContext ctx, StoryQuest quest) {
        if (quest.rewards().isEmpty()) return;
        StoryProgress p = ctx.progress();
        List<ServerPlayer> online = ctx.members();
        Set<UUID> onlineIds = new java.util.HashSet<>();
        for (ServerPlayer m : online) {
            onlineIds.add(m.getUUID());
            StoryAction.runAll(quest.rewards(), ctx.personalFor(m));
        }
        for (UUID member : p.members()) {
            if (!onlineIds.contains(member)) p.pendingRewards().computeIfAbsent(member, k -> new ArrayList<>()).add(quest.id());
        }
    }

    private static void objectiveDone(StoryContext ctx, StoryQuest quest, QuestState state, int index) {
        StoryObjective objective = quest.objectives().get(index);
        if (objective.onComplete.isEmpty() || state.get(index) < objective.count() || !state.fire(index)) return;
        StoryAction.runAll(objective.onComplete, ctx);
    }

    private static boolean isEligible(StoryQuest quest, QuestState state, int index) {
        if (quest.mode() != StoryQuest.Mode.SEQUENTIAL) return true;
        for (int j = 0; j < index; j++) {
            if (state.get(j) < quest.objectives().get(j).count()) return false;
        }
        return true;
    }

    private static boolean isDone(StoryQuest quest, QuestState state) {
        List<StoryObjective> objectives = quest.objectives();
        if (objectives.isEmpty()) return false; // empty quests wait for complete_quest / choices
        if (quest.mode() == StoryQuest.Mode.ANY) {
            for (int i = 0; i < objectives.size(); i++) if (state.get(i) >= objectives.get(i).count()) return true;
            return false;
        }
        for (int i = 0; i < objectives.size(); i++) if (state.get(i) < objectives.get(i).count()) return false;
        return true;
    }

    private static boolean enter(String what) {
        if (depth >= MAX_DEPTH) {
            LOTMCraft.LOGGER.error("[Story] Aborted '{}': too many nested quest changes (endless loop in the story?)", what);
            return false;
        }
        depth++;
        return true;
    }

    public static void setChapter(StoryContext ctx, String chapterId, boolean announce) {
        StoryProgress p = ctx.progress();
        if (chapterId.equals(p.chapter())) return;
        p.setChapter(chapterId);
        markDirty(p);
        StoryDefinition.Chapter chapter = ctx.story().chapter(chapterId);
        if (chapter == null) return;
        StoryLog.chapter(ctx, chapter);
        if (announce) {
            for (ServerPlayer m : ctx.members()) {
                m.connection.send(new ClientboundSetTitlesAnimationPacket(20, 80, 30));
                if (!chapter.description().isEmpty()) m.connection.send(new ClientboundSetSubtitleTextPacket(chapter.description().resolve(ctx, m)));
                m.connection.send(new ClientboundSetTitleTextPacket(chapter.title().resolve(ctx, m)));
            }
        }
        StoryAction.runAll(chapter.onEnter(), ctx);
    }

    public static void applyWorldSetup(MinecraftServer server, StoryDefinition story, boolean force) {
        StorySavedData data = StorySavedData.get(server);
        String id = story.id().toString();
        if (!force && data.isWorldSetupDone(id)) return;
        data.setWorldSetupDone(id, true);
        // Find / build every non-lazy location first, so world actions (spawn point...) can use them.
        StoryLocations.resolveEager(server, story);
        StoryLocations.queueBackground(server, story);
        if (story.worldSetup().isEmpty()) return;
        // World settings don't belong to any group: run them with a throw-away progress object.
        StoryContext ctx = new StoryContext(server, story, new StoryProgress(id, "#world"), null, null);
        StoryAction.runAll(story.worldSetup(), ctx);
        LOTMCraft.LOGGER.info("[Story] Applied world settings of '{}'", id);
    }

    public static void endStory(StoryContext ctx, String ending) {
        StoryProgress p = ctx.progress();
        if (p.finished()) return;
        p.finish(ending);
        p.setVar("ending." + ending, 1);
        markDirty(p);
        toast(ctx, StoryNetwork.Toast.STORY_END, ctx.story().title());
        StoryLog.ending(ctx, ending);
        StoryAction.runAll(ctx.story().onEnd(), ctx);
    }

    public static void setVar(StoryContext ctx, String name, int value) {
        ctx.progress().setVar(name, value);
        markDirty(ctx.progress());
    }

    public static void trigger(StoryContext ctx, String id, int amount) {
        processEvent(ctx, new StoryEvent.Trigger(ctx.player(), id, amount));
    }

    public static void reset(StoryContext ctx) {
        ctx.progress().reset();
        markDirty(ctx.progress());
        ensureStarted(ctx);
    }

    public static void fireEvent(StoryEvent event) {
        if (event.player() == null) return;
        StoryContext ctx = contextFor(event.player());
        if (ctx != null) processEvent(ctx, event);
    }

    public static void processEvent(StoryContext ctx, StoryEvent event) {
        StoryProgress p = ctx.progress();
        if (p.active().isEmpty()) return;
        for (String questId : new ArrayList<>(p.active().keySet())) {
            StoryQuest quest = ctx.story().quest(questId);
            QuestState state = p.active().get(questId);
            if (quest == null || state == null) continue;
            state.ensureSize(quest.objectives().size());
            boolean changed = false, used = false, banked = false;
            for (int i = 0; i < quest.objectives().size(); i++) {
                StoryObjective objective = quest.objectives().get(i);
                if (state.get(i) >= objective.count()) continue;
                if (!isEligible(quest, state, i)) {
                    // Anything done for a step that hasn't come up yet (a boss killed before its guards, a clue found
                    // early, someone talked to too soon) is kept and counts when the step comes up - no soft-locks.
                    if (!used && !banked) {
                        int early = objective.onEvent(event, ctx);
                        if (early > 0) {
                            state.setEarly(i, Math.min(objective.count(), state.early(i) + early));
                            changed = true;
                            banked = true;
                        }
                    }
                    continue;
                }
                int add = objective.onEvent(event, ctx);
                if (add > 0) {
                    state.set(i, Math.min(objective.count(), state.get(i) + add));
                    changed = true;
                    used = true;
                    objectiveDone(ctx.withQuest(questId), quest, state, i);
                }
            }
            if (changed) {
                markDirty(p);
                if (isDone(quest, state)) completeQuest(ctx.withQuest(questId), questId);
            }
        }
    }

    public static boolean onInteract(ServerPlayer player, Entity target) {
        StoryContext ctx = contextFor(player);
        if (ctx == null) return false;
        boolean cancel = false;
        StoryProgress p = ctx.progress();
        if (target instanceof de.jakob.lotm.story.npc.StoryNpcEntity npc && npc.isVanishing()) return true;
        // Interactions first: their conditions often check that a "talk to X" quest is still active.
        for (StoryDefinition.Interaction interaction : ctx.story().interactions()) {
            if (interaction.entity() == null || !interaction.entity().test(target, ctx)) continue;
            if (interaction.once() && p.usedInteractions().contains(interaction.id())) continue;
            if (!interaction.condition().test(ctx)) continue;
            if (interaction.once()) p.usedInteractions().add(interaction.id());
            markDirty(p);
            StoryAction.runAll(interaction.actions(), ctx);
            cancel = interaction.cancel();
            break;
        }
        processEvent(ctx, new StoryEvent.Interact(player, target));
        return cancel;
    }

    public static List<net.minecraft.core.BlockPos> clickableNear(ServerPlayer player, double range) {
        List<net.minecraft.core.BlockPos> out = new ArrayList<>();
        StoryContext ctx = contextFor(player);
        if (ctx == null) return out;
        StoryProgress p = ctx.progress();
        for (StoryDefinition.Interaction interaction : ctx.story().interactions()) {
            StoryDefinition.BlockTarget target = interaction.block();
            if (target == null || target.location() == null) continue;
            if (interaction.once() && p.usedInteractions().contains(interaction.id())) continue;
            net.minecraft.core.GlobalPos g = StoryLocations.peek(ctx.server(), ctx.story(), target.location());
            if (g == null || !player.level().dimension().equals(g.dimension()) || g.pos().getCenter().distanceTo(player.position()) > range) continue;
            if (!interaction.condition().test(ctx)) continue;
            out.add(g.pos());
        }
        for (var entry : p.active().entrySet()) {
            StoryQuest quest = ctx.story().quest(entry.getKey());
            if (quest == null) continue;
            QuestState state = entry.getValue();
            for (int i = 0; i < quest.objectives().size(); i++) {
                StoryObjective o = quest.objectives().get(i);
                String loc = o.clickLocation();
                if (loc == null || !isEligible(quest, state, i) || state.get(i) >= o.count()) continue;
                net.minecraft.core.GlobalPos g = StoryLocations.peek(ctx.server(), ctx.story(), loc);
                if (g != null && player.level().dimension().equals(g.dimension()) && g.pos().getCenter().distanceTo(player.position()) <= range) {
                    out.add(g.pos());
                }
            }
        }
        return out;
    }

    public static boolean onInteractBlock(ServerPlayer player, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        StoryContext ctx = contextFor(player);
        if (ctx == null) return false;
        boolean cancel = false;
        StoryProgress p = ctx.progress();
        for (StoryDefinition.Interaction interaction : ctx.story().interactions()) {
            StoryDefinition.BlockTarget target = interaction.block();
            if (target == null) continue;
            if (target.block() != null && !target.block().test(state)) continue;
            if (target.location() != null) {
                // peek: a location that isn't built yet can't be clicked - and must not be built by clicking elsewhere.
                net.minecraft.core.GlobalPos g = StoryLocations.peek(ctx.server(), ctx.story(), target.location());
                if (g == null || !player.level().dimension().equals(g.dimension())
                        || g.pos().getCenter().distanceTo(pos.getCenter()) > target.radius()) continue;
            }
            if (interaction.once() && p.usedInteractions().contains(interaction.id())) continue;
            if (!interaction.condition().test(ctx)) continue;
            if (interaction.once()) p.usedInteractions().add(interaction.id());
            markDirty(p);
            StoryAction.runAll(interaction.actions(), ctx);
            cancel = interaction.cancel();
            break;
        }
        processEvent(ctx, new StoryEvent.InspectBlock(player, pos, state));
        return cancel;
    }

    public static void presentChoice(StoryContext ctx, ChoiceAction choice) {
        UUID only = choice.onlyTriggeringPlayer() && ctx.player() != null ? ctx.player().getUUID() : null;
        StoryProgress.PendingChoice pending = ctx.progress().addPendingChoice(choice.id(), only, ctx.quest());
        markDirty(ctx.progress());
        // Sync first so the client has the choice's text before the screen opens.
        flush(ctx.server());
        for (ServerPlayer m : ctx.members()) {
            if (only == null || only.equals(m.getUUID())) {
                m.connection.send(new StoryNetwork.OpenChoice(pending.token()));
                StoryDialogueGrace.dialogueSent(m);
            }
        }
    }

    public static void answerChoice(ServerPlayer player, int token, int optionIndex) {
        StoryContext ctx = contextFor(player);
        if (ctx == null) return;
        StoryProgress p = ctx.progress();
        StoryProgress.PendingChoice pending = p.pendingChoices().get(token);
        if (pending == null || (pending.onlyPlayer() != null && !pending.onlyPlayer().equals(player.getUUID()))) {
            syncPlayer(player); // stale screen: somebody else already answered
            return;
        }
        ChoiceAction choice = ctx.story().choice(pending.choiceId());
        if (choice == null) {
            p.pendingChoices().remove(token);
            markDirty(p);
            return;
        }
        if (optionIndex < 0 || optionIndex >= choice.options().size()) return;
        ChoiceAction.Option option = choice.options().get(optionIndex);
        StoryContext octx = ctx.withQuest(pending.quest());
        if (!option.visible().test(octx) || !option.condition().test(octx)) {
            syncPlayer(player);
            return;
        }
        p.pendingChoices().remove(token);
        p.setChoiceResult(choice.id(), option.id());
        p.setVar("choice." + choice.id(), optionIndex);
        markDirty(p);
        List<ServerPlayer> members = ctx.members();
        if (members.size() > 1) {
            Component msg = Component.translatable("story.lotmcraft.choice_made", player.getDisplayName(), option.text().resolve(octx, player));
            for (ServerPlayer m : members) if (m != player) AbilityUtil.sendActionBar(m, msg);
        }
        StoryLog.choice(octx, choice, option, player);
        StoryAction.runAll(option.actions(), octx);
    }

    public static void sendDialogue(StoryContext ctx, List<ServerPlayer> players, StoryText speaker, List<StoryText> lines) {
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer p = players.get(i);
            List<Component> resolved = new ArrayList<>(lines.size());
            for (StoryText line : lines) resolved.add(line.resolve(ctx, p));
            Component who = speaker.resolve(ctx, p);
            p.connection.send(new StoryNetwork.Dialogue(who, resolved));
            StoryDialogueGrace.dialogueSent(p);
            if (i == 0) StoryLog.dialogue(ctx, who, resolved); // the log keeps what the first listener saw
        }
    }

    private static void toast(StoryContext ctx, int kind, StoryText title) {
        for (ServerPlayer m : ctx.members()) {
            m.connection.send(new StoryNetwork.Toast(kind, title.resolve(ctx, m), Component.empty()));
        }
    }

    public static void tick(MinecraftServer server) {
        StoryDefinition active = activeStory(server);
        if (active != null) {
            StoryLocations.tickBuilder(server, active);
            StoryPaths.tick(server, active);
            StoryPreparation.tick(server, active);
        }
        if (server.getTickCount() % 4 == 0) {
            if (active != null && !active.barriers().isEmpty()) StoryBarriers.tick(server, active);
        }
        if (server.getTickCount() % 20 == 0) {
            StoryDefinition story = activeStory(server);
            if (story != null) {
                applyWorldSetup(server, story, false);
                tickStory(server, story);
            }
        }
        flush(server);
    }

    private static void tickStory(MinecraftServer server, StoryDefinition story) {
        if (StoryPreparation.isActive()) return; // the story starts once the world is ready
        StorySavedData data = StorySavedData.get(server);
        Map<String, List<ServerPlayer>> groups = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.tickCount < JOIN_GRACE_TICKS) continue;
            String key = groupKey(story, player);
            String previous = lastGroup.put(player.getUUID(), key);
            if (!key.equals(previous)) {
                if (previous != null) {
                    StoryProgress old = data.find(story.id().toString(), previous);
                    if (old != null && old.members().remove(player.getUUID())) markDirty(old);
                }
                contextFor(player);
                syncPlayer(player);
            }
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(player);
        }
        for (var entry : groups.entrySet()) {
            StoryProgress p = data.find(story.id().toString(), entry.getKey());
            if (p == null) continue;
            StoryContext ctx = new StoryContext(server, story, p, null, null);
            StoryDelays.restore(server, ctx);
            deliverPendingRewards(ctx, entry.getValue());
            pollGroup(ctx, entry.getValue());
        }
    }

    private static boolean skipPotionPrep(StoryContext qctx, StoryQuest quest, QuestState state, List<ServerPlayer> members) {
        List<StoryObjective> objectives = quest.objectives();
        for (int i = 0; i < objectives.size(); i++) {
            StoryObjective goal = objectives.get(i);
            if (!goal.isSequenceGoal()) continue;
            ServerPlayer strong = null;
            for (ServerPlayer m : members) {
                if (goal.poll(m, qctx.withPlayer(m), state) > 0) { strong = m; break; }
            }
            if (strong == null) continue;
            boolean changed = false;
            for (int j = 0; j < i; j++) {
                StoryObjective prep = objectives.get(j);
                if (!prep.isPotionPrep() || state.get(j) >= prep.count()) continue;
                state.set(j, prep.count());
                objectiveDone(qctx.withPlayer(strong), quest, state, j);
                changed = true;
            }
            return changed;
        }
        return false;
    }

    private static void pollGroup(StoryContext ctx, List<ServerPlayer> members) {
        StoryProgress p = ctx.progress();
        long now = ctx.server().overworld().getGameTime();
        for (String questId : new ArrayList<>(p.active().keySet())) {
            StoryQuest quest = ctx.story().quest(questId);
            QuestState state = p.active().get(questId);
            if (state == null) continue;
            if (quest == null) { // removed from the data pack
                p.active().remove(questId);
                markDirty(p);
                continue;
            }
            state.ensureSize(quest.objectives().size());
            if (quest.requiresSequence() >= 0 && !meetsSequence(ctx, quest.requiresSequence())) {
                String gate = StoryQuest.gateQuest(quest.requiresSequence());
                if (!gate.equals(questId) && ctx.story().quest(gate) != null && !p.isActive(gate)) startQuest(ctx, gate);
                continue;
            }
            StoryContext qctx = ctx.withQuest(questId);
            if (quest.everySeconds() > 0) {
                long second = (now - state.startTick()) / 20L;
                if (second > 0 && second % quest.everySeconds() == 0 && state.lastEvery != second) {
                    state.lastEvery = second;
                    StoryAction.runAll(quest.everyActions(), qctx);
                    markDirty(p);
                    if (!p.isActive(questId)) continue;
                }
            }
            ServerPlayer contributor = null;
            boolean changed = skipPotionPrep(qctx, quest, state, members);
            for (int i = 0; i < quest.objectives().size(); i++) {
                StoryObjective objective = quest.objectives().get(i);
                if (!objective.isPolled() || !isEligible(quest, state, i)) continue;
                int best = 0;
                ServerPlayer bestPlayer = null;
                for (ServerPlayer m : members) {
                    int v = objective.poll(m, qctx.withPlayer(m), state);
                    if (v > best || bestPlayer == null) { best = v; bestPlayer = m; }
                }
                int current = state.get(i);
                int capped = Math.min(best, objective.count());
                int updated = objective.isMonotonic() ? Math.max(current, capped) : capped;
                if (updated != current) {
                    state.set(i, updated);
                    changed = true;
                    contributor = bestPlayer;
                    objectiveDone(qctx.withPlayer(bestPlayer), quest, state, i);
                }
            }
            for (int i = 0; i < quest.objectives().size(); i++) {
                int early = state.early(i);
                if (early <= 0 || !isEligible(quest, state, i)) continue;
                StoryObjective objective = quest.objectives().get(i);
                state.setEarly(i, 0);
                if (state.get(i) < objective.count()) {
                    state.set(i, Math.min(objective.count(), state.get(i) + early));
                    changed = true;
                    if (contributor == null && !members.isEmpty()) contributor = members.get(0);
                    objectiveDone(qctx.withPlayer(contributor), quest, state, i);
                }
            }
            if (changed) markDirty(p);
            if (quest.timeLimitSeconds() > 0 && now - state.startTick() >= quest.timeLimitSeconds() * 20L) {
                failQuest(qctx, questId);
            } else if (quest.failWhen() != null && quest.failWhen().test(qctx)) {
                failQuest(qctx, questId);
            } else if (isDone(quest, state)) {
                completeQuest(qctx.withPlayer(contributor), questId);
            }
        }
        for (StoryQuest quest : ctx.story().quests().values()) {
            if (quest.startWhen() == null) continue;
            String id = quest.id();
            if (p.isActive(id) || p.isCompleted(id) || p.isFailed(id)) continue;
            if (quest.startWhen().test(ctx)) startQuest(ctx, id);
        }
        releaseSequenceWaits(ctx);
    }

    private static void deliverPendingRewards(StoryContext ctx, List<ServerPlayer> members) {
        StoryProgress p = ctx.progress();
        if (p.pendingRewards().isEmpty()) return;
        for (ServerPlayer m : members) {
            List<String> quests = p.pendingRewards().remove(m.getUUID());
            if (quests == null) continue;
            markDirty(p);
            for (String id : quests) {
                StoryQuest quest = ctx.story().quest(id);
                if (quest != null) StoryAction.runAll(quest.rewards(), ctx.withQuest(id).personalFor(m));
            }
        }
    }

    public static void markDirty(StoryProgress progress) {
        dirty.add(progress);
    }

    public static void flush(MinecraftServer server) {
        if (dirty.isEmpty()) return;
        StorySavedData.get(server).setDirty();
        List<StoryProgress> changed = new ArrayList<>(dirty);
        dirty.clear();
        StoryDefinition story = activeStory(server);
        if (story == null) return;
        for (StoryProgress p : changed) {
            if (!p.storyId().equals(story.id().toString())) continue;
            List<ServerPlayer> members = onlineMembers(server, story, p);
            for (ServerPlayer m : members) syncPlayer(m);
            StoryJournal.announceKnowledge(server, story, p, members);
        }
    }

    public static void syncPlayer(ServerPlayer player) {
        player.connection.send(new StoryNetwork.Sync(buildView(player)));
    }

    public static void syncAll(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) syncPlayer(p);
    }

    public static StoryView buildView(ServerPlayer player) {
        StoryContext ctx = contextFor(player);
        if (ctx == null) return StoryView.DISABLED;
        StoryDefinition story = ctx.story();
        StoryProgress p = ctx.progress();
        long now = ctx.server().overworld().getGameTime();

        List<StoryView.QuestView> active = new ArrayList<>();
        for (var entry : p.active().entrySet()) {
            StoryQuest quest = story.quest(entry.getKey());
            if (quest == null || quest.hidden()) continue;
            QuestState state = entry.getValue();
            StoryContext qctx = ctx.withQuest(quest.id());
            List<StoryView.ObjectiveView> objectives = new ArrayList<>();
            for (int i = 0; i < quest.objectives().size(); i++) {
                StoryObjective o = quest.objectives().get(i);
                if (o.hidden()) continue;
                objectives.add(new StoryView.ObjectiveView(o.describe(qctx, player), state.get(i), o.count(), !isEligible(quest, state, i)));
            }
            int secondsLeft = quest.timeLimitSeconds() > 0
                    ? (int) Math.max(0, quest.timeLimitSeconds() - (now - state.startTick()) / 20L) : -1;
            active.add(new StoryView.QuestView(quest.id(), quest.title().resolve(qctx, player), quest.description().resolve(qctx, player),
                    chapterTitle(story, quest.chapter(), qctx, player), StoryView.ACTIVE, secondsLeft, objectives));
        }

        List<StoryView.QuestView> history = new ArrayList<>();
        addHistory(history, story, p.completed(), StoryView.COMPLETED, ctx, player);
        addHistory(history, story, p.failed(), StoryView.FAILED, ctx, player);

        List<StoryView.ChoiceView> choices = new ArrayList<>();
        for (StoryProgress.PendingChoice pending : p.pendingChoices().values()) {
            if (pending.onlyPlayer() != null && !pending.onlyPlayer().equals(player.getUUID())) continue;
            ChoiceAction choice = story.choice(pending.choiceId());
            if (choice == null) continue;
            StoryContext cctx = ctx.withQuest(pending.quest());
            List<Component> lines = new ArrayList<>();
            for (StoryText line : choice.lines()) lines.add(line.resolve(cctx, player));
            List<StoryView.OptionView> options = new ArrayList<>();
            for (int i = 0; i < choice.options().size(); i++) {
                ChoiceAction.Option o = choice.options().get(i);
                if (!o.visible().test(cctx.withPlayer(player))) continue;
                options.add(new StoryView.OptionView(i, o.text().resolve(cctx, player), o.condition().test(cctx.withPlayer(player))));
            }
            choices.add(new StoryView.ChoiceView(pending.token(), choice.speaker().resolve(cctx, player), lines, options));
        }

        List<StoryView.AreaView> areas = new ArrayList<>();
        for (StoryDefinition.Area area : story.atmosphere()) {
            if (!area.activeWhen().test(ctx)) continue;
            List<StoryView.ParticleView> particles = new ArrayList<>();
            for (StoryDefinition.Particles pt : area.particles()) {
                particles.add(new StoryView.ParticleView(pt.type().toString(), pt.density(), (float) pt.spread(), (float) pt.fall()));
            }
            areas.add(new StoryView.AreaView("*", 0, 0, 0, -1, particles, area.fogStart(), area.fogEnd(), area.fogColor(),
                    area.sound() == null ? "" : area.sound().toString(), area.soundInterval(), area.soundVolume(), area.soundPitch(),
                    List.of(), area.darkness(), area.tint(), area.tintStrength(), area.vignette(), area.fogColorStrength()));
        }
        for (StoryDefinition.Area area : story.areas().values()) {
            if (!area.activeWhen().test(ctx)) continue;
            // peek: an area must not force a lazy location (a far-away structure) to be built.
            net.minecraft.core.GlobalPos center = StoryLocations.peek(ctx.server(), story, area.location());
            if (center == null) continue;
            List<StoryView.ParticleView> particles = new ArrayList<>();
            for (StoryDefinition.Particles pt : area.particles()) {
                particles.add(new StoryView.ParticleView(pt.type().toString(), pt.density(), (float) pt.spread(), (float) pt.fall()));
            }
            List<StoryView.ExcludeView> exclude = new ArrayList<>();
            for (StoryDefinition.Exclude ex : area.exclude()) {
                net.minecraft.core.GlobalPos ep = StoryLocations.peek(ctx.server(), story, ex.location());
                if (ep != null) exclude.add(new StoryView.ExcludeView(ep.pos().getX() + 0.5, ep.pos().getZ() + 0.5, (float) ex.radius()));
            }
            areas.add(new StoryView.AreaView(center.dimension().location().toString(), center.pos().getX() + 0.5, center.pos().getY(),
                    center.pos().getZ() + 0.5, (float) area.radius(), particles, area.fogStart(), area.fogEnd(), area.fogColor(),
                    area.sound() == null ? "" : area.sound().toString(), area.soundInterval(), area.soundVolume(), area.soundPitch(), exclude,
                    area.darkness(), area.tint(), area.tintStrength(), area.vignette(), area.fogColorStrength()));
        }

        List<StoryView.WaypointView> waypoints = new ArrayList<>();
        Set<String> placed = new java.util.HashSet<>();
        for (var entry : p.active().entrySet()) {
            StoryQuest quest = story.quest(entry.getKey());
            if (quest == null || quest.hidden()) continue;
            QuestState state = entry.getValue();
            StoryContext qctx = ctx.withQuest(quest.id());
            Component questTitle = quest.title().resolve(qctx, player);
            for (int i = 0; i < quest.objectives().size(); i++) {
                StoryObjective o = quest.objectives().get(i);
                if (o.waypoint == null || o.hidden() || !isEligible(quest, state, i) || state.get(i) >= o.count()) continue;
                net.minecraft.core.GlobalPos g = waypointPos(ctx, o.waypoint, true);
                if (g == null || !placed.add(o.waypoint)) continue;
                waypoints.add(waypoint(o.waypoint, quest.id(), o.describe(qctx, player), questTitle, g, StoryView.WAYPOINT_OBJECTIVE));
            }
            for (StoryQuest.Waypoint w : quest.waypoints()) {
                net.minecraft.core.GlobalPos g = waypointPos(ctx, w.location(), true);
                if (g == null || !placed.add(w.location())) continue;
                Component name = w.name() != null ? w.name().resolve(qctx, player) : questTitle;
                waypoints.add(waypoint(w.location(), quest.id(), name, questTitle, g, StoryView.WAYPOINT_QUEST));
            }
        }
        for (var entry : p.waypoints().entrySet()) {
            String location = entry.getValue()[0];
            net.minecraft.core.GlobalPos g = waypointPos(ctx, location, false);
            if (g == null || !placed.add(location)) continue;
            String nameJson = entry.getValue()[1];
            Component name = nameJson.isEmpty() ? Component.literal(prettyName(location))
                    : StoryText.parse(com.google.gson.JsonParser.parseString(nameJson)).resolve(ctx, player);
            waypoints.add(waypoint(entry.getKey(), "", name, Component.empty(), g, StoryView.WAYPOINT_PLACE));
        }
        List<StoryView.RoadView> roads = new ArrayList<>();
        StorySavedData saved = StorySavedData.get(ctx.server());
        for (var path : story.paths().values()) {
            int[] line = saved.pathLine(story.id().toString(), path.id);
            if (line == null || line.length < 4) continue;
            net.minecraft.core.GlobalPos from = StoryLocations.peek(ctx.server(), story, path.from);
            roads.add(new StoryView.RoadView(from == null ? "minecraft:overworld" : from.dimension().location().toString(), line));
        }

        StoryDefinition.Chapter chapter = story.chapter(p.chapter());
        return new StoryView(true, story.title().resolve(ctx, player),
                chapter == null ? Component.empty() : chapter.title().resolve(ctx, player),
                chapter == null ? Component.empty() : chapter.description().resolve(ctx, player),
                p.finished(), active, history, choices, areas, waypoints, roads);
    }

    private static @Nullable net.minecraft.core.GlobalPos waypointPos(StoryContext ctx, String location, boolean resolve) {
        StoryDefinition story = ctx.story();
        location = StoryLocations.vars(ctx, location);
        net.minecraft.core.GlobalPos g = location.indexOf('.') < 0 ? StoryLocations.peek(ctx.server(), story, location + ".center") : null;
        if (g == null) g = StoryLocations.peek(ctx.server(), story, location);
        if (g == null && resolve) {
            StoryLocations.get(ctx, location);
            g = StoryLocations.peek(ctx.server(), story, location);
        }
        return g;
    }

    private static StoryView.WaypointView waypoint(String id, String questId, Component name, Component quest, net.minecraft.core.GlobalPos g, int kind) {
        return new StoryView.WaypointView(id, questId, name, quest, g.dimension().location().toString(),
                g.pos().getX() + 0.5, g.pos().getY(), g.pos().getZ() + 0.5, kind);
    }

    private static String prettyName(String location) {
        String s = location.substring(location.lastIndexOf('.') + 1).replace('_', ' ');
        return s.isEmpty() ? location : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static void addHistory(List<StoryView.QuestView> out, StoryDefinition story, Set<String> ids, int status,
                                   StoryContext ctx, ServerPlayer player) {
        List<String> ordered = new ArrayList<>(ids);
        Collections.reverse(ordered);
        for (String id : ordered) {
            StoryQuest quest = story.quest(id);
            if (quest == null || quest.hidden()) continue;
            StoryContext qctx = ctx.withQuest(id);
            out.add(new StoryView.QuestView(id, quest.title().resolve(qctx, player), quest.description().resolve(qctx, player),
                    chapterTitle(story, quest.chapter(), qctx, player), status, -1, List.of()));
        }
    }

    private static Component chapterTitle(StoryDefinition story, @Nullable String chapterId, StoryContext ctx, ServerPlayer player) {
        StoryDefinition.Chapter chapter = story.chapter(chapterId);
        return chapter == null ? Component.empty() : chapter.title().resolve(ctx, player);
    }

    // The story starts in tick() after JOIN_GRACE_TICKS, once the client has finished loading terrain
    public static void onLogin(ServerPlayer player) {
        lastGroup.remove(player.getUUID());
        player.connection.send(new StoryNetwork.Sync(StoryView.DISABLED));
    }

    public static void onLogout(ServerPlayer player) {
        lastGroup.remove(player.getUUID());
        StoryPreparation.onLogout(player);
    }

    public static void refresh(MinecraftServer server) {
        lastGroup.clear();
        StoryDefinition story = activeStory(server);
        if (story != null) applyWorldSetup(server, story, false);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            StoryContext ctx = contextFor(player);
            if (ctx != null) lastGroup.put(player.getUUID(), ctx.progress().groupKey());
        }
        syncAll(server);
    }

    public static void onServerStarted(MinecraftServer server) {
        StoryDelays.clear();
        StoryDefinition story = activeStory(server);
        if (story == null) return;
        boolean firstTime = !StorySavedData.get(server).isWorldSetupDone(story.id().toString());
        applyWorldSetup(server, story, false);
        if (!firstTime) StoryLocations.queueBackground(server, story);
    }

    // Shutdown waits until no chunk tickets are left, so holding one past this point hangs the game on a black screen
    public static void onServerStopping(MinecraftServer server) {
        // Let the chunks the builders asked for finish generating first: a chunk whose request is dropped half-way
        // through generation can leave the server's shutdown spinning forever in its unload loop.
        List<java.util.Map.Entry<net.minecraft.server.level.ServerLevel, net.minecraft.world.level.ChunkPos>> requested = new ArrayList<>();
        StoryLocations.collectRequestedChunks(requested);
        StoryPaths.collectRequestedChunks(requested);
        long start = System.currentTimeMillis();
        long deadline = start + 15_000L;
        while (System.currentTimeMillis() < deadline) {
            boolean pending = false;
            for (var e : requested) {
                if (e.getKey().getChunkSource().getChunkNow(e.getValue().x, e.getValue().z) == null) {
                    pending = true;
                    break;
                }
            }
            if (!pending) break;
            boolean worked = false;
            for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) worked |= level.getChunkSource().pollTask();
            if (!worked) java.util.concurrent.locks.LockSupport.parkNanos(1_000_000L);
        }
        LOTMCraft.LOGGER.info("[Story] Server stopping: let {} requested chunk(s) finish in {} ms, releasing the builders' chunk tickets",
                requested.size(), System.currentTimeMillis() - start);
        StoryLocations.clearBuilder();
        StoryPaths.clear();
    }

    public static void onServerStopped() {
        StoryPreparation.clear();
        StoryBarriers.clear();
        StoryLocations.clearBuilder();
        StoryPaths.clear();
        dirty.clear();
        lastGroup.clear();
        depth = 0;
    }

    public static boolean isStillCurrent(StoryContext ctx) {
        if (!isEnabled(ctx.server())) return false;
        return StorySavedData.get(ctx.server()).find(ctx.progress().storyId(), ctx.progress().groupKey()) == ctx.progress();
    }
}
