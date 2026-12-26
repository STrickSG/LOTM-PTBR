package de.jakob.lotm.story.engine;

import de.jakob.lotm.story.data.StoryDefinition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

// player is null when the engine itself triggered this (e.g. a timer).
// personal: while rewards are handed out, actions only affect player so each member is rewarded exactly once.
public record StoryContext(MinecraftServer server, StoryDefinition story, StoryProgress progress,
                           @Nullable ServerPlayer player, @Nullable String quest, boolean personal) {

    public StoryContext(MinecraftServer server, StoryDefinition story, StoryProgress progress,
                        @Nullable ServerPlayer player, @Nullable String quest) {
        this(server, story, progress, player, quest, false);
    }

    public StoryContext withPlayer(@Nullable ServerPlayer player) {
        return new StoryContext(server, story, progress, player, quest, personal);
    }

    public StoryContext withQuest(@Nullable String quest) {
        return new StoryContext(server, story, progress, player, quest, personal);
    }

    public StoryContext personalFor(ServerPlayer player) {
        return new StoryContext(server, story, progress, player, quest, true);
    }

    public List<ServerPlayer> members() {
        return StoryManager.onlineMembers(server, story, progress);
    }

    public List<ServerPlayer> targets(Target target) {
        if (player != null && (personal || target == Target.SELF)) return List.of(player);
        return members();
    }

    public boolean testPlayers(Predicate<ServerPlayer> predicate) {
        if (player != null) return predicate.test(player);
        for (ServerPlayer p : members()) if (predicate.test(p)) return true;
        return false;
    }

    public enum Target {
        ALL,
        SELF;

        public static Target parse(String s, Target fallback) {
            if (s == null) return fallback;
            return switch (s.toLowerCase(Locale.ROOT)) {
                case "self", "player", "triggering" -> SELF;
                case "all", "group", "everyone" -> ALL;
                default -> fallback;
            };
        }
    }
}
