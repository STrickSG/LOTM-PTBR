package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import de.jakob.lotm.LOTMCraft;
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
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactForging {
    private record Session(int startedAt, float threshold, Consumer<Boolean> result) {
    }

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
        if (SESSIONS.putIfAbsent(player.getUUID(), new Session(player.server.getTickCount(), threshold, result)) != null) return false;
        player.closeContainer();
        PacketHandler.sendToPlayer(player, new OpenArtifactForgingPacket(player.getRandom().nextLong(), threshold));
        return true;
    }

    public static void forge(ServerPlayer player, ItemStack artifact, ItemStack refund) {
        start(player, success -> give(player, success ? artifact : refund));
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public static void finish(ServerPlayer player, float rhythm, float heat) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session == null) return;
        boolean success = rhythm >= session.threshold() && heat >= session.threshold() && player.server.getTickCount() - session.startedAt() >= 200;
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
