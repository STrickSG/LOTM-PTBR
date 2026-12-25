package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.acting.ActingHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenArtifactForgingPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactForging {
    private record Session(int startedAt, long seed, float threshold, Consumer<Boolean> result) {
    }

    public static final int CIRCLES = 12;
    public static final int STRIKES = 5;
    public static final int MISSED = Integer.MAX_VALUE;
    private static final float ZONE = 0.14f;
    private static final float MARGIN = 0.07f;

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    private ArtifactForging() {
    }

    public static boolean active(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static boolean start(ServerPlayer player, Consumer<Boolean> result) {
        return start(player, 0.56f, result);
    }

    public static boolean start(ServerPlayer player, float threshold, Consumer<Boolean> result) {
        threshold = Math.clamp(threshold + KnowledgeModifications.failOffset(), 0f, 1f);
        long seed = player.getRandom().nextLong();
        if (SESSIONS.putIfAbsent(player.getUUID(), new Session(player.server.getTickCount(), seed, threshold, result)) != null) return false;
        player.closeContainer();
        PacketHandler.sendToPlayer(player, new OpenArtifactForgingPacket(seed, threshold));
        return true;
    }

    public static void forge(ServerPlayer player, ItemStack artifact, ItemStack refund) {
        start(player, success -> {
            give(player, success ? artifact : refund);
            if (success && !artifact.isEmpty()) ActingHandler.onActingEvent(player, "create_sealed_artifact");
        });
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public static float hitScore(long delta) {
        long abs = Math.abs(delta);
        return abs <= 80 ? 1f : abs <= 160 ? 0.66f : abs <= 250 ? 0.33f : 0f;
    }

    public static float cursor(long elapsed, int strike) {
        if (elapsed < 0) return 0f;
        float travel = elapsed / 1000f * (0.9f + strike * 0.25f);
        float wave = travel % 2f;
        return wave > 1f ? 2f - wave : wave;
    }

    public static float strikeScore(float position, float center) {
        float distance = Math.abs(position - center);
        return distance <= MARGIN ? 1f : distance <= ZONE ? 0.5f : 0f;
    }

    public static float[] zoneCenters(long seed) {
        Random random = new Random(seed);
        for (int i = 0; i < 24; i++) random.nextFloat();
        float[] centers = new float[STRIKES];
        for (int i = 0; i < STRIKES; i++) centers[i] = 0.15f + random.nextFloat() * 0.7f;
        return centers;
    }

    public static void finish(ServerPlayer player, int[] hits, int[] strikes) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session == null) return;
        float rhythm = 0f;
        float heat = 0f;
        if (hits.length == CIRCLES && strikes.length == STRIKES) {
            for (int hit : hits) rhythm += hit == MISSED ? 0f : hitScore(hit);
            rhythm /= CIRCLES;
            float[] centers = zoneCenters(session.seed());
            for (int i = 0; i < STRIKES; i++) heat += strikeScore(cursor(strikes[i], i), centers[i]);
            heat /= STRIKES;
        }
        boolean success = rhythm >= session.threshold() && heat >= session.threshold() && player.server.getTickCount() - session.startedAt() >= 220;
        AbilityUtil.sendActionBar(player, Component.translatable(success ? "lotmcraft.artifact_forging.success" : "lotmcraft.artifact_forging.failed",
                Math.round(Math.clamp(rhythm, 0f, 1f) * 100), Math.round(Math.clamp(heat, 0f, 1f) * 100)).withColor(success ? 0x55FF55 : 0xFF5555));
        session.result().accept(success);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Session session = SESSIONS.remove(event.getEntity().getUUID());
        if (session != null) session.result().accept(false);
    }
}
