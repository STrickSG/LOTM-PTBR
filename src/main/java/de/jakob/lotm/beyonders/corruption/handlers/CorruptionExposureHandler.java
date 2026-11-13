package de.jakob.lotm.beyonders.corruption.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.source.RecipeCorruptionSource;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CorruptionExposureHandler {

    public static final int EXPOSURE_SEQUENCE_LIMIT = 4;
    public static final int MIN_SEQUENCE_GAP = 2;

    public static boolean isCorruptingSequence(int sequence) {return sequence >= 0 && sequence <= EXPOSURE_SEQUENCE_LIMIT;}
    public static boolean shouldCorrupt(int sourceSequence, int viewerSequence) {return isCorruptingSequence(sourceSequence) && viewerSequence - sourceSequence >= MIN_SEQUENCE_GAP;}
    private static final int PERIODIC_SYNC_TICKS = 100;

    @SubscribeEvent
    public static void onPlayerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % PERIODIC_SYNC_TICKS == 0) CorruptionManager.sync(player);
        if (player.tickCount % 20 != 0) return;
        CorruptionManager.enforceSurvivableTiers(player);
        RecipeCorruptionSource.applyForHeldRecipes(player);
    }
}