package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.action.StoryAction;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class StoryDelays {

    private static final Map<String, List<StoryAction>> ACTIONS = new HashMap<>();
    private static final Map<StoryProgress, Set<Long>> scheduled = Collections.synchronizedMap(new IdentityHashMap<>());

    private StoryDelays() {}

    public static synchronized void register(String key, List<StoryAction> actions) {
        ACTIONS.put(key, actions);
    }

    private static synchronized List<StoryAction> actions(String key) {
        return ACTIONS.get(key);
    }

    public static void schedule(StoryContext ctx, String key, int ticks) {
        StoryProgress progress = ctx.progress();
        long now = ctx.server().overworld().getGameTime();
        StoryProgress.PendingDelay d = progress.addDelay(key, now + ticks,
                ctx.player() == null ? null : ctx.player().getUUID(), ctx.quest(), ctx.personal());
        StoryManager.markDirty(progress);
        run(ctx, d, ticks);
    }

    private static void run(StoryContext ctx, StoryProgress.PendingDelay d, int ticks) {
        StoryProgress progress = ctx.progress();
        scheduled.computeIfAbsent(progress, p -> new HashSet<>()).add(d.id());
        int epoch = progress.epoch();
        ServerScheduler.scheduleDelayed(Math.max(1, ticks), () -> {
            Set<Long> ids = scheduled.get(progress);
            if (ids != null) ids.remove(d.id());
            if (!progress.takeDelay(d.id())) return;
            StoryManager.markDirty(progress);
            if (!StoryManager.isStillCurrent(ctx) || progress.epoch() != epoch) return;
            List<StoryAction> actions = actions(d.key());
            if (actions == null) {
                LOTMCraft.LOGGER.warn("[Story] Dropped a saved delay whose actions changed in the data pack ({})", d.key());
                return;
            }
            StoryAction.runAll(actions, ctx);
            StoryManager.markDirty(progress);
        });
    }

    static void restore(MinecraftServer server, StoryContext group) {
        StoryProgress progress = group.progress();
        Set<Long> ids = scheduled.computeIfAbsent(progress, p -> new HashSet<>());
        long now = server.overworld().getGameTime();
        for (StoryProgress.PendingDelay d : progress.delays()) {
            if (ids.contains(d.id())) continue;
            ServerPlayer player = d.player() == null ? null : server.getPlayerList().getPlayer(d.player());
            StoryContext ctx = new StoryContext(server, group.story(), progress, player, d.quest(), d.personal() && player != null);
            run(ctx, d, (int) Math.max(1, Math.min(Integer.MAX_VALUE, d.due() - now)));
        }
    }

    static void clear() {
        scheduled.clear();
    }
}
