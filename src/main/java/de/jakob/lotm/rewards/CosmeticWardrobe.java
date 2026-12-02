package de.jakob.lotm.rewards;

import com.mojang.authlib.GameProfile;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CosmeticRewardComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncCosmeticsPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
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
public final class CosmeticWardrobe {

    private static final int SYNC_INTERVAL = 10;

    private record Access(boolean all, Set<String> owned) {
        boolean none() {
            return !all && owned.isEmpty();
        }
    }

    private static final Map<UUID, Access> access = new HashMap<>();
    private static final Map<UUID, Set<String>> previews = new HashMap<>();
    private static final Map<UUID, List<String>> shown = new HashMap<>();

    private CosmeticWardrobe() {
    }

    private static Access access(ServerPlayer player) {
        return access.computeIfAbsent(player.getUUID(), id -> {
            GameProfile profile = player.getGameProfile();
            boolean online = player.server.usesAuthentication();
            Set<String> owned = new HashSet<>();
            for (RewardEffect effect : ContestRewards.EFFECTS) {
                if (ContestRewards.ownedBy(effect.owners, profile, online)) owned.add(effect.id);
            }
            for (RewardCosmetic cosmetic : ContestRewards.COSMETICS) {
                if (ContestRewards.ownedBy(cosmetic.owners, profile, online)) owned.add(cosmetic.id);
            }
            return new Access(ContestRewards.hasAllAccess(profile), Set.copyOf(owned));
        });
    }

    private static CosmeticRewardComponent data(ServerPlayer player) {
        return player.getData(ModAttachments.COSMETIC_REWARD_COMPONENT);
    }

    public static boolean hasAllAccess(ServerPlayer player) {
        return access(player).all;
    }

    public static boolean canWear(ServerPlayer player, String id) {
        Access a = access(player);
        return a.owned.contains(id) || (a.all && ContestRewards.allIds().contains(id));
    }

    public static List<String> available(ServerPlayer player) {
        List<String> ids = new ArrayList<>();
        for (String id : ContestRewards.allIds()) if (canWear(player, id)) ids.add(id);
        return ids;
    }

    /** Chosen to be worn, ignoring the master switch. Owners wear their own by default, all-access extras are opt-in. */
    public static boolean isChosen(ServerPlayer player, String id) {
        if (!canWear(player, id)) return false;
        Boolean choice = data(player).getChoice(id);
        return choice != null ? choice : access(player).owned.contains(id);
    }

    public static boolean isWorn(ServerPlayer player, String id) {
        return data(player).isEffectEnabled() && isChosen(player, id);
    }

    public static void setChosen(ServerPlayer player, String id, boolean worn) {
        data(player).setChoice(id, worn);
        sync(player);
    }

    public static void setAllEnabled(ServerPlayer player, boolean enabled) {
        data(player).setEffectEnabled(enabled);
        sync(player);
    }

    public static void setStrictConditions(ServerPlayer player, boolean strict) {
        data(player).setStrictConditions(strict);
        sync(player);
    }

    /**
     * Whether the pathway/sequence conditions of this effect/cosmetic apply to the player. They always do, except for an
     * all-access player wearing something they don't own themselves (unless they asked for strict conditions).
     */
    public static boolean checksConditions(ServerPlayer player, String id) {
        Access a = access(player);
        return !a.all || a.owned.contains(id) || data(player).isStrictConditions();
    }

    public static boolean togglePreview(ServerPlayer player, String id) {
        Set<String> set = previews.computeIfAbsent(player.getUUID(), uuid -> new HashSet<>());
        boolean on = !set.remove(id);
        if (on) set.add(id);
        if (set.isEmpty()) previews.remove(player.getUUID());
        sync(player);
        return on;
    }

    private static boolean isPreviewing(ServerPlayer player, String id) {
        Set<String> set = previews.get(player.getUUID());
        return set != null && set.contains(id);
    }

    public static List<RewardEffect> activeEffects(ServerPlayer player) {
        Access a = access(player);
        Set<String> preview = previews.get(player.getUUID());
        if (a.none() && preview == null) return List.of();
        List<RewardEffect> result = new ArrayList<>();
        for (RewardEffect effect : ContestRewards.EFFECTS) {
            if ((preview != null && preview.contains(effect.id)) || isWorn(player, effect.id)) result.add(effect);
        }
        return result;
    }

    public static boolean effectConditionsMet(ServerPlayer player, RewardEffect effect) {
        if (!isPreviewing(player, effect.id) && !checksConditions(player, effect.id)) return true;
        return effect.conditionsMet(player);
    }

    /** Op previews skip conditions. */
    public static List<String> shownCosmetics(ServerPlayer player) {
        Access a = access(player);
        Set<String> preview = previews.get(player.getUUID());
        if (a.none() && preview == null) return List.of();
        List<String> ids = new ArrayList<>();
        for (RewardCosmetic cosmetic : ContestRewards.COSMETICS) {
            if (preview != null && preview.contains(cosmetic.id)) {
                ids.add(cosmetic.id);
            } else if (isWorn(player, cosmetic.id)
                    && (!checksConditions(player, cosmetic.id) || cosmetic.conditionsMet(player))) {
                ids.add(cosmetic.id);
            }
        }
        return ids;
    }

    public static boolean hidesSunHalo(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return false;
        for (String id : shownCosmetics(player)) {
            RewardCosmetic cosmetic = ContestRewards.cosmeticById(id);
            if (cosmetic != null && cosmetic.replacesSunHalo) return true;
        }
        return false;
    }

    public static void sync(ServerPlayer player) {
        List<String> now = shownCosmetics(player);
        List<String> before = shown.getOrDefault(player.getUUID(), List.of());
        if (now.equals(before)) return;
        if (now.isEmpty()) shown.remove(player.getUUID());
        else shown.put(player.getUUID(), List.copyOf(now));
        PacketHandler.sendToTrackingAndSelf(player, new SyncCosmeticsPacket(player.getUUID(), now));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % SYNC_INTERVAL != 0) return;
        if (access(player).none() && !previews.containsKey(player.getUUID()) && !shown.containsKey(player.getUUID())) return;
        sync(player);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof ServerPlayer target) || !(event.getEntity() instanceof ServerPlayer viewer)) return;
        List<String> ids = shown.get(target.getUUID());
        if (ids != null) PacketHandler.sendToPlayer(viewer, new SyncCosmeticsPacket(target.getUUID(), ids));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        access.remove(id);
        previews.remove(id);
        if (shown.remove(id) != null) PacketHandler.sendToAllPlayers(new SyncCosmeticsPacket(id, List.of()));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        access.clear();
        previews.clear();
        shown.clear();
    }
}
