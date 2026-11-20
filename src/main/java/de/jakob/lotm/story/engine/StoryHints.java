package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryHints {

    private static final double RANGE = 8;

    private StoryHints() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 12 != 3) return;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.isSpectator()) continue;
            if (event.getServer().getTickCount() % 48 == 3) {
                var story = StoryManager.activeStory(event.getServer());
                if (story != null) StoryLocations.repairMarkersNear(player, story, 48);
            }
            for (BlockPos pos : StoryManager.clickableNear(player, RANGE)) {
                player.serverLevel().sendParticles(player, ParticleTypes.GLOW, false,
                        pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 2, 0.35, 0.25, 0.35, 0.0);
            }
        }
    }
}
