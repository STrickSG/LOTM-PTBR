package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionModifiers;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncCorruptionPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CorruptionManager {
    private static final Set<UUID> SPIRIT_VISION_USERS = ConcurrentHashMap.newKeySet();
    private CorruptionManager() {}
    public static CorruptionComponent get(LivingEntity entity) {
        return entity.getData(ModAttachments.CORRUPTION_COMPONENT);
    }
    //applying
    public static void applyCorruption(LivingEntity target, CorruptionSource source) {
        if (!(target instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (!BeyonderData.isBeyonder(player)) return;
        float amount = source.getBaseAmount();
        if (source.getSourceSequence().isPresent()) {
            int targetSeq = BeyonderData.getSequence(player, false, true);
            amount *= CorruptionSequenceScaling.getMultiplier(source.getSourceSequence().getAsInt(), targetSeq);
        }
        amount *= CorruptionModifiers.corruptionGainMultiplier(player);
        if (amount <= 0f) return;
        CorruptionComponent component = get(player);
        for (String pathway : resolvePathways(player, source)) {
            component.addTemporary(pathway, amount * (1f + StackCorruptionBonus.bonus(player, pathway)));
        }
        if (component.isMeterFull()) {
            awardPermanentTier(player);
        } else {
            sync(player);
        }
    }
    public static List<String> resolvePathways(LivingEntity target, CorruptionSource source) {
        List<String> result = new ArrayList<>();
        switch (source.getTargetMode()) {
            case CURRENT_PATHWAY -> {
                String current = BeyonderData.getPathway(target, true);
                if (isRealPathway(current)) result.add(current);
            }
            case SPECIFIC_PATHWAY -> {
                String specific = source.getSpecificPathway();
                if (isRealPathway(specific)) result.add(specific);
            }
            case ALL_PATHWAYS -> result.addAll(PathwayPriorityResolver.orderedPathways(target));
        }
        return result;
    }
    private static boolean isRealPathway(@Nullable String pathway) {
        return pathway != null && !pathway.isEmpty()
                && !pathway.equals(LOTMCraft.NON_BEYONDER_PATHWAY)
                && BeyonderData.pathwayInfos.containsKey(pathway);
    }
    //awarding
    public static void awardPermanentTier(ServerPlayer player) {
        CorruptionComponent component = get(player);

        String recipient = PathwayPriorityResolver.pickTierRecipient(
                player, component.getHighestTemporaryPathways(), component);

        component.clearTemporary();

        if (recipient != null) {
            component.setTier(recipient, component.getTier(recipient).next());
        }
        sync(player);

        // After the sync so the client sees the new tier even if this kills the player
        if (recipient != null) {
            CorruptionDeathHandler.checkAfterAward(player, recipient, component.getTier(recipient));
        }
    }
    //de-sequencing
    public static void enforceSurvivableTiers(ServerPlayer player) {
        if (!BeyonderData.isBeyonder(player)) return;
        if (player.isCreative() || player.isSpectator()) return;   // admins can test any tier in creative
        if (CorruptionImmunity.hasImmunity(player)) return;
        CorruptionTier cap = CorruptionDeathHandler.getSurvivableTier(BeyonderData.getSequence(player, false, true));
        CorruptionComponent component = get(player);
        boolean changed = false;
        for (Map.Entry<String, CorruptionTier> entry : new ArrayList<>(component.getPermanent().entrySet())) {
            if (entry.getValue().isAbove(cap)) {
                component.setTier(entry.getKey(), cap);   // cap == NONE removes the entry
                changed = true;
            }
        }
        if (changed) sync(player);
    }
    //admin / reset helpers
    public static void clearAll(ServerPlayer player) {
        get(player).clearAll();
        sync(player);
    }
    public static void setPermanentTier(ServerPlayer player, String pathway, CorruptionTier tier) {
        get(player).setTier(pathway, tier);
        sync(player);
        if (tier != CorruptionTier.NONE) {
            CorruptionDeathHandler.checkAfterAward(player, pathway, tier);
        }
    }
    public static void removePermanent(ServerPlayer player, String pathway) {
        get(player).setTier(pathway, CorruptionTier.NONE);
        sync(player);
    }
    //reducing / resetting
    public static CorruptionTier reduceTier(ServerPlayer player, String pathway) {
        CorruptionComponent component = get(player);
        CorruptionTier reduced = component.getTier(pathway).previous();
        component.setTier(pathway, reduced);
        sync(player);
        return reduced;
    }
    public static void reduceTemporary(ServerPlayer player, @Nullable String pathway, float percent) {
        CorruptionComponent component = get(player);
        if (pathway != null) {
            component.reduceTemporary(pathway, percent);
        } else {
            for (String p : new ArrayList<>(component.getTemporaryView().keySet())) {
                component.reduceTemporary(p, percent);
            }
        }
        sync(player);
    }
    public static void resetMeter(ServerPlayer player) {
        get(player).clearTemporary();
        sync(player);
    }
    //spirit vision flag
    public static void setSpiritVisionActive(ServerPlayer player, boolean active) {
        if (active) SPIRIT_VISION_USERS.add(player.getUUID());
        else SPIRIT_VISION_USERS.remove(player.getUUID());
        sync(player);
    }

    public static void forgetSpiritVision(UUID playerId) {SPIRIT_VISION_USERS.remove(playerId);}
    //sync
    public static void sync(ServerPlayer player) {
        CorruptionComponent component = get(player);
        Map<String, Integer> permanent = new LinkedHashMap<>();
        component.getPermanent().forEach((pathway, tier) -> permanent.put(pathway, tier.level()));
        String beneficial = PathwayPriorityResolver.getBeneficialPathway(player, component);
        PacketHandler.sendToPlayer(player, new SyncCorruptionPacket(
                permanent,
                new LinkedHashMap<>(component.getTemporaryView()),
                beneficial == null ? "" : beneficial,
                CorruptionImmunity.hasImmunity(player),
                SPIRIT_VISION_USERS.contains(player.getUUID())));
    }
}