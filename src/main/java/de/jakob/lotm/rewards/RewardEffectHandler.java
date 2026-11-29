package de.jakob.lotm.rewards;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CancelPhotonEntityEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayPhotonEntityEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class RewardEffectHandler {

    private static final double RANGE = 160;
    private static final int KEEP_ALIVE_TICKS = 40;

    private static final Map<UUID, List<RewardEffect>> owned = new HashMap<>();
    private static final Map<UUID, Set<String>> previews = new HashMap<>();
    private static final Map<UUID, Set<String>> running = new HashMap<>();

    private RewardEffectHandler() {
    }

    public static List<RewardEffect> ownedEffects(ServerPlayer player) {
        return owned.computeIfAbsent(player.getUUID(),
                id -> ContestRewards.effectsOf(player.getGameProfile(), player.server.usesAuthentication()));
    }

    public static boolean togglePreview(ServerPlayer player, RewardEffect effect) {
        Set<String> set = previews.computeIfAbsent(player.getUUID(), id -> new HashSet<>());
        if (set.remove(effect.id)) return false;
        set.add(effect.id);
        return true;
    }

    private static List<RewardEffect> activeEffects(ServerPlayer player) {
        List<RewardEffect> own = ownedEffects(player);
        Set<String> preview = previews.get(player.getUUID());
        if (preview == null || preview.isEmpty()) return own;
        List<RewardEffect> all = new ArrayList<>(own);
        for (String id : preview) {
            RewardEffect effect = ContestRewards.effectById(id);
            if (effect != null && !all.contains(effect)) all.add(effect);
        }
        return all;
    }

    private static boolean canShow(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isInvisible()
                && player.getData(ModAttachments.COSMETIC_REWARD_COMPONENT).isEffectEnabled();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<RewardEffect> effects = activeEffects(player);
        Set<String> shown = running.get(player.getUUID());
        if (effects.isEmpty() && (shown == null || shown.isEmpty())) return;

        boolean canShow = canShow(player);
        Set<String> stillShown = new HashSet<>();
        for (RewardEffect effect : effects) {
            switch (effect.mode) {
                case LOOP -> {
                    if (canShow && effect.conditionsMet(player)) {
                        boolean wasShown = shown != null && shown.contains(effect.id);
                        if (!wasShown || player.tickCount % KEEP_ALIVE_TICKS == 0) play(player, effect, true);
                        stillShown.add(effect.id);
                    }
                }
                case REPEAT -> {
                    if (player.tickCount % effect.interval == 0 && canShow && effect.conditionsMet(player)) play(player, effect, false);
                }
                case ON_ABILITY_USE -> {
                }
            }
        }

        if (shown != null) {
            for (String id : shown) {
                if (stillShown.contains(id)) continue;
                RewardEffect effect = ContestRewards.effectById(id);
                if (effect != null) cancel(player, effect);
            }
        }
        if (stillShown.isEmpty()) running.remove(player.getUUID());
        else running.put(player.getUUID(), stillShown);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAbilityUse(AbilityUseEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        List<RewardEffect> effects = activeEffects(player);
        if (effects.isEmpty() || !canShow(player)) return;
        for (RewardEffect effect : effects) {
            if (effect.mode == RewardEffect.Mode.ON_ABILITY_USE && effect.triggeredBy(event.getAbility()) && effect.conditionsMet(player)) {
                play(player, effect, false);
            }
        }
    }

    private static void play(ServerPlayer player, RewardEffect effect, boolean loop) {
        double y = switch (effect.anchor) {
            case FEET -> -player.getEyeHeight();
            case BODY -> -player.getEyeHeight() + player.getBbHeight() * 0.5;
            case HEAD -> 0;
        } + effect.yOffset;
        double scale = Math.max(0.6, player.getBbHeight() / 1.8) * effect.scale;
        // loops: stable id + no duplicates, so re-sending only reaches clients that lack it
        UUID id = loop ? effect.instanceId(player) : UUID.randomUUID();
        PacketHandler.sendToNearbyPlayers(new PlayPhotonEntityEffectPacket(effect.fx, player.getId(), 0, y, 0, scale,
                null, false, !loop, id, effect.rotateWithLook), player.serverLevel(), player.position(), RANGE);
    }

    private static void cancel(ServerPlayer player, RewardEffect effect) {
        ServerLevel level = player.serverLevel();
        PacketHandler.sendToAllPlayersInSameLevel(new CancelPhotonEntityEffectPacket(effect.instanceId(player)), level);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        owned.remove(id);
        previews.remove(id);
        running.remove(id);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        running.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ContestRewards.validate();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        owned.clear();
        previews.clear();
        running.clear();
    }
}
