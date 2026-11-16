package de.jakob.lotm.story.engine;

import de.jakob.lotm.story.data.StoryDefinition;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;

public final class StoryAreas {

    private StoryAreas() {}

    /** True if a natural spawn at x/z falls inside an area with {@code "no_mob_spawns": true}. Never builds locations. */
    public static boolean blocksSpawn(ServerLevel level, double x, double z) {
        StoryDefinition story = StoryManager.activeStory(level.getServer());
        if (story == null || story.areas().isEmpty()) return false;
        StorySavedData data = StorySavedData.get(level.getServer());
        String storyId = story.id().toString();
        for (StoryDefinition.Area area : story.areas().values()) {
            if (!area.noMobSpawns()) continue;
            GlobalPos pos = data.location(storyId, area.location());
            if (pos == null || !pos.dimension().equals(level.dimension())) continue;
            double dx = x - pos.pos().getX(), dz = z - pos.pos().getZ();
            if (dx * dx + dz * dz <= area.radius() * area.radius()) return true;
        }
        return false;
    }
}
