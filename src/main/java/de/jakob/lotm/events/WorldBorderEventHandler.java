package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.border.WorldBorder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.Map;

/**
 * Gives the mod's dimensions their own world border.
 * <p>
 * Vanilla slaves every dimension's border to the overworld's: on startup it copies the overworld border onto all
 * levels, and every later {@code /worldborder} change is pushed to them too. Natural mob spawning only runs in chunks
 * inside a level's own border, so a server with a small overworld border stopped Spirit World mobs from spawning
 * anywhere past it. (Setting the size from {@code LevelEvent.Load} never worked either: NeoForge fires that event with
 * the overworld for every derived level.) So the sizes are applied once the server has started, and re-applied right
 * after vanilla propagates an overworld border change.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WorldBorderEventHandler {

    private static final Map<String, Double> SIZES = Map.of(
            "concealment_world", 100000.0,
            "dream_maze", 800000.0,
            "nature", 1200000.0,
            "space", 150000.0,
            "deep_space", 150000.0,
            "spirit_world", 200000.0
    );

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        apply(server);
        // registered after vanilla's delegate listeners, so it runs after them and restores our sizes
        server.overworld().getWorldBorder().addListener(new Reapply(server));
    }

    private static void apply(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (!LOTMCraft.MOD_ID.equals(level.dimension().location().getNamespace())) continue;
            Double size = SIZES.get(level.dimension().location().getPath());
            if (size == null) continue;
            WorldBorder border = level.getWorldBorder();
            if (border.getCenterX() != 0 || border.getCenterZ() != 0) border.setCenter(0, 0);
            if (border.getSize() != size) border.setSize(size);
        }
    }

    private record Reapply(MinecraftServer server) implements BorderChangeListener {
        @Override public void onBorderSizeSet(WorldBorder border, double size) { apply(server); }
        @Override public void onBorderSizeLerping(WorldBorder border, double oldSize, double newSize, long time) { apply(server); }
        @Override public void onBorderCenterSet(WorldBorder border, double x, double z) { apply(server); }
        @Override public void onBorderSetWarningTime(WorldBorder border, int warningTime) {}
        @Override public void onBorderSetWarningBlocks(WorldBorder border, int warningBlocks) {}
        @Override public void onBorderSetDamagePerBlock(WorldBorder border, double damagePerBlock) {}
        @Override public void onBorderSetDamageSafeZOne(WorldBorder border, double damageSafeZone) {}
    }
}
