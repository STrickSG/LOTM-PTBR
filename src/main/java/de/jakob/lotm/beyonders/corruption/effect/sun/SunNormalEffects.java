package de.jakob.lotm.beyonders.corruption.effect.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.HighestSequenceHelper;
import de.jakob.lotm.beyonders.corruption.effect.ServingCorruptionEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.playerMap.HonorificName;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// You are automatically allied to the highest Sun beyonder and made into its anchor
// Spending a Minecraft day without saying that beyonder's honorific name gives you 10% less max sanity until you say it.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SunNormalEffects extends ServingCorruptionEffects {

    private static final long DAY_TICKS = 24000L;
    private static final float SANITY_CAP_PENALTY = 0.10f;
    private static final Map<UUID, Long> LAST_PRAISE = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<Integer>> SAID_LINES = new ConcurrentHashMap<>();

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
        if (masterHonorificLines(player).isEmpty()) return 0f;   // no master, or the master has no honorific name
        return player.level().getGameTime() - last >= DAY_TICKS ? SANITY_CAP_PENALTY : 0f;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        if (!LAST_PRAISE.containsKey(speaker.getUUID())) return;
        List<String> lines = masterHonorificLines(speaker);
        if (lines.isEmpty()) return;

        String said = normalize(event.getMessage().getString());
        Set<Integer> progress = SAID_LINES.computeIfAbsent(speaker.getUUID(), k -> ConcurrentHashMap.newKeySet());
        for (int i = 0; i < lines.size(); i++) {
            if (said.contains(lines.get(i))) progress.add(i);
        }
        if (progress.size() >= lines.size()) {
            LAST_PRAISE.put(speaker.getUUID(), speaker.level().getGameTime());
            SAID_LINES.remove(speaker.getUUID());
        }
    }
    private static List<String> masterHonorificLines(ServerPlayer player) {
        if (HighestSequenceHelper.isHighest(player, "sun")) return List.of();
        int highest = HighestSequenceHelper.highestSequence("sun");
        if (highest == Integer.MAX_VALUE) return List.of();
        for (ServerPlayer candidate : player.server.getPlayerList().getPlayers()) {
            if (!BeyonderData.isBeyonder(candidate)) continue;
            if (!"sun".equals(BeyonderData.getPathway(candidate, true))) continue;
            if (BeyonderData.getSequence(candidate, false, true) != highest) continue;
            LinkedList<String> raw = BeyonderData.getHonorificName(candidate).map(HonorificName::lines).orElseGet(LinkedList::new);
            List<String> lines = new ArrayList<>();
            for (String line : raw) {
                String n = normalize(line);
                if (!n.isBlank()) lines.add(n);
            }
            return lines;
        }
        return List.of();
    }
    private static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
    @Override
    public void reset(ServerPlayer player) {
        LAST_PRAISE.remove(player.getUUID());
        SAID_LINES.remove(player.getUUID());
        super.reset(player);
    }
}