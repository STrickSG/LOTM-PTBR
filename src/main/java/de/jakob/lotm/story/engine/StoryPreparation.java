package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryText;
import de.jakob.lotm.story.network.StoryNetwork;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * "prepare": the places and walkways that must exist before anybody plays. While they are being built every player
 * sees a loading screen (progress, the current step, tips), stands still and can't be hurt; the builders put these
 * items first and get a bigger time budget per tick. The story itself starts when everything is ready.
 */
public final class StoryPreparation {

    private static boolean active;
    private static long startedAt;
    private static int ticks;
    /** Where a waiting player stands, and whether they were invulnerable before we made them so. */
    private record Held(Vec3 at, boolean wasInvulnerable) {}

    private static final Map<UUID, Held> held = new HashMap<>();

    private StoryPreparation() {}

    public static boolean isActive() {
        return active;
    }

    public static boolean isPrepLocation(StoryDefinition story, String id) {
        for (var item : story.prepare().locations()) if (item.id().equals(id)) return true;
        return false;
    }

    public static boolean isPrepPath(StoryDefinition story, String id) {
        for (var item : story.prepare().paths()) if (item.id().equals(id)) return true;
        return false;
    }

    private static boolean pathDone(MinecraftServer server, StoryDefinition story, String id) {
        if (!story.paths().containsKey(id)) return true; // unknown path (warned at load): don't wait for it
        return StorySavedData.get(server).isPathDone(story.id().toString(), id) || StoryPaths.hasFailed(id);
    }

    private static boolean locationDone(MinecraftServer server, StoryDefinition story, String id) {
        return story.location(id) == null || StoryLocations.isBuilt(server, story, id);
    }

    public static boolean isDone(MinecraftServer server, StoryDefinition story) {
        for (var item : story.prepare().locations()) if (!locationDone(server, story, item.id())) return false;
        for (var item : story.prepare().paths()) if (!pathDone(server, story, item.id())) return false;
        return true;
    }

    public static void tick(MinecraftServer server, StoryDefinition story) {
        if (story.prepare().isEmpty()) {
            if (active) finish(server);
            return;
        }
        boolean done = isDone(server, story);
        if (!active) {
            if (done) return;
            active = true;
            startedAt = System.currentTimeMillis();
            LOTMCraft.LOGGER.info("[Story] Preparing the world: {} location(s), {} path(s)", story.prepare().locations().size(),
                    story.prepare().paths().size());
        }
        if (done) {
            finish(server);
            LOTMCraft.LOGGER.info("[Story] The world is ready after {} ms", System.currentTimeMillis() - startedAt);
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) hold(p);
        if (ticks++ % 5 != 0) return;
        send(server, story);
    }

    /** Keeps a waiting player safe and in place (the loading screen also blocks their input). */
    private static void hold(ServerPlayer p) {
        Held h = held.get(p.getUUID());
        if (h == null) {
            held.put(p.getUUID(), new Held(p.position(), p.isInvulnerable()));
            p.setInvulnerable(true);
            return;
        }
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        if (p.position().distanceToSqr(h.at()) > 4) p.teleportTo(h.at().x, h.at().y, h.at().z);
    }

    private static void finish(MinecraftServer server) {
        active = false;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Held h = held.get(p.getUUID());
            if (h != null) p.setInvulnerable(h.wasInvulnerable());
            p.connection.send(new StoryNetwork.Prepare(false, 1f, Component.empty(), Component.empty(), List.of()));
        }
        held.clear();
    }

    public static void onLogout(ServerPlayer p) {
        Held h = held.remove(p.getUUID());
        if (h != null) p.setInvulnerable(h.wasInvulnerable());
    }

    public static void clear() {
        active = false;
        held.clear();
    }

    /** Progress (weighted by size: the city counts for much more than the inn) and the step being worked on. */
    private static void send(MinecraftServer server, StoryDefinition story) {
        double total = 0, done = 0;
        Component stage = null;
        for (var item : story.prepare().locations()) {
            double w = weight(server, story, item.id());
            total += w;
            double f = locationDone(server, story, item.id()) ? 1 : StoryLocations.progressOf(item.id());
            done += w * f;
            if (f < 1 && (stage == null || StoryLocations.isWorkingOn(item.id()))) stage = text(item, "story.lotmcraft.prepare.location");
        }
        for (var item : story.prepare().paths()) {
            double w = 6;
            total += w;
            double f = pathDone(server, story, item.id()) ? 1 : StoryPaths.progressOf(item.id());
            done += w * f;
            if (f < 1 && (stage == null || StoryPaths.isWorkingOn(item.id()))) stage = text(item, "story.lotmcraft.prepare.path");
        }
        float progress = total <= 0 ? 1f : (float) Math.min(1, done / total);
        Component title = story.prepare().title().isEmpty() ? Component.translatable("story.lotmcraft.prepare.title")
                : story.prepare().title().resolve();
        List<Component> tips = new ArrayList<>();
        for (StoryText t : story.prepare().tips()) tips.add(t.resolve());
        StoryNetwork.Prepare packet = new StoryNetwork.Prepare(true, progress, title, stage == null ? Component.empty() : stage, tips);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.connection.send(packet);
    }

    private static Component text(StoryDefinition.PrepareItem item, String fallbackKey) {
        return item.text().isEmpty() ? Component.translatable(fallbackKey, item.id()) : item.text().resolve();
    }

    private static double weight(MinecraftServer server, StoryDefinition story, String id) {
        GlobalPos min = StoryLocations.peek(server, story, id + ".min"), max = StoryLocations.peek(server, story, id + ".max");
        if (min == null || max == null) return 4;
        double area = (double) (max.pos().getX() - min.pos().getX() + 1) * (max.pos().getZ() - min.pos().getZ() + 1);
        return 2 + area / 256.0; // ~ chunks
    }
}
