package de.jakob.lotm.beyonders.corruption.effect.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.HighestSequenceHelper;
import de.jakob.lotm.beyonders.corruption.effect.ServingCorruptionEffects;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Sheet: "Praise the sun". You are automatically allied to the highest Sun beyonder and made into its anchor
// Spending a Minecraft day without saying that beyonder's honorific name (if they have one) gives you 10% less max sanity until you say it.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SunNormalEffects extends ServingCorruptionEffects {
    private static final long DAY_TICKS = 24000L;
    private static final float SANITY_CAP_PENALTY = 0.10f;
    private static final Map<UUID, Long> LAST_PRAISE = new ConcurrentHashMap<>();

    public SunNormalEffects() { super("sun"); }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        super.tick(player, tier);   // alliance + anchor
        LAST_PRAISE.putIfAbsent(player.getUUID(), player.level().getGameTime());
    }

    @Override
    public float sanityCapReduction(ServerPlayer player, CorruptionTier tier) {
        Long last = LAST_PRAISE.get(player.getUUID());
        if (last == null) return 0f;
        String name = masterHonorificName(player);
        if (name == null || name.isBlank()) return 0f;
        return player.level().getGameTime() - last >= DAY_TICKS ? SANITY_CAP_PENALTY : 0f;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        if (!LAST_PRAISE.containsKey(speaker.getUUID())) return;
        String name = masterHonorificName(speaker);
        if (name == null || name.isBlank()) return;
        String said = event.getMessage().getString().toLowerCase(Locale.ROOT);
        if (said.contains(name.toLowerCase(Locale.ROOT))) {
            LAST_PRAISE.put(speaker.getUUID(), speaker.level().getGameTime());
        }
    }
    private static String masterHonorificName(ServerPlayer player) {
        if (HighestSequenceHelper.isHighest(player, "sun")) return null;
        int highest = HighestSequenceHelper.highestSequence("sun");
        if (highest == Integer.MAX_VALUE) return null;
        for (ServerPlayer candidate : player.server.getPlayerList().getPlayers()) {
            if (!BeyonderData.isBeyonder(candidate)) continue;
            if (!"sun".equals(BeyonderData.getPathway(candidate, true))) continue;
            if (BeyonderData.getSequence(candidate, false, true) != highest) continue;
            return honorificNameOf(candidate);
        }
        return null;
    }

    private static String honorificNameOf(ServerPlayer master) {
        return null;
    }

    @Override
    public void reset(ServerPlayer player) {
        LAST_PRAISE.remove(player.getUUID());
        super.reset(player);
    }
}