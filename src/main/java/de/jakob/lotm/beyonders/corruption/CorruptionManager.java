package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.beyonders.abilities.darkness.handlers.NightmareWorld;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionImmunity;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayPriorityResolver;
import de.jakob.lotm.beyonders.corruption.characteristic.StackCorruptionBonus;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectRegistry;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionModifiers;
import de.jakob.lotm.beyonders.corruption.effect.cosmos.CosmosVeil;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.beyonders.corruption.source.CorruptionSequenceScaling;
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

    public static CorruptionComponent get(LivingEntity entity) {  return entity.getData(ModAttachments.CORRUPTION_COMPONENT);}

    //applying
    public static void applyCorruption(LivingEntity target, CorruptionSource source,boolean isAbility) {
        if (target instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) return;
        float amount = source.getBaseAmount();
        if (source.getSourceSequence().isPresent()) {
            int targetSeq = BeyonderData.getSequence(target, false, true);
            int sourceSeq = source.getSourceSequence().getAsInt();
            float scaling = isAbility ? CorruptionSequenceScaling.getAbilityMultiplier(sourceSeq, targetSeq) : CorruptionSequenceScaling.getMultiplier(sourceSeq, targetSeq);
            amount *= scaling;
        }
        amount *= CorruptionModifiers.corruptionGainMultiplier(target);
        amount *= CorruptionResistance.multiplier(target);
        amount *= NightmareWorld.resistance(target);
        if (amount <= 0f) return;
        CorruptionComponent component = get(target);
        for (String pathway : resolvePathways(target, source)) {
            if (CorruptionResistance.ignores(target, pathway)) continue;
            float finalAmount = amount * (1f + StackCorruptionBonus.bonus(target, pathway));
            component.addTemporary(pathway, finalAmount);

        }
        if (component.isMeterFull()) awardPermanentTier(target);
        else sync(target);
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
        return pathway != null && !pathway.isEmpty()  && !pathway.equals(LOTMCraft.NON_BEYONDER_PATHWAY)  && BeyonderData.pathwayInfos.containsKey(pathway);
    }
    //awarding
    public static void awardPermanentTier(LivingEntity player) {
        CorruptionComponent component = get(player);
        String recipient = PathwayPriorityResolver.pickTierRecipient( player, component.getHighestTemporaryPathways(), component);
        component.clearTemporary();
        if (recipient != null) component.setTier(recipient, component.getTier(recipient).next());
        sync(player);
        if (recipient != null) CorruptionDeathHandler.checkAfterAward(player, recipient, component.getTier(recipient));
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
                component.setTier(entry.getKey(), cap);
                CorruptionEffectRegistry.onTierChanged(player, entry.getKey(), cap);
                changed = true;
            }
        }
        if (changed) sync(player);
    }
    /**
     * Runs on respawn after a real death. Tiers are copied on death and only leave the player when they are moved onto a dropped
     * characteristic, so without this a COMPLETE tier (or one above what the regressed Sequence survives) would outlive the death
     * and kill the player again. Death has paid for COMPLETE, so it falls to MAJOR, then everything is capped to the survivable tier.
     */
    public static void afterDeath(ServerPlayer player) {
        CorruptionComponent component = get(player);
        boolean changed = false;
        for (Map.Entry<String, CorruptionTier> entry : new ArrayList<>(component.getPermanent().entrySet())) {
            if (entry.getValue() == CorruptionTier.COMPLETE) {
                component.setTier(entry.getKey(), CorruptionTier.MAJOR);
                CorruptionEffectRegistry.onTierChanged(player, entry.getKey(), CorruptionTier.MAJOR);
                changed = true;
            }
        }
        enforceSurvivableTiers(player);
        if (changed) sync(player);
    }
    //admin/reset helpers
    public static void clearAll(ServerPlayer player) {
        get(player).clearAll();
        CorruptionEffectRegistry.resetAll(player);
        sync(player);
    }
    public static void setPermanentTier(LivingEntity player, String pathway, CorruptionTier tier) {
        get(player).setTier(pathway, tier);
        CorruptionEffectRegistry.onTierChanged(player, pathway, tier);
        sync(player);
        if (tier != CorruptionTier.NONE) CorruptionDeathHandler.checkAfterAward(player, pathway, tier);
    }
    public static void removePermanent(ServerPlayer player, String pathway) {
        get(player).setTier(pathway, CorruptionTier.NONE);
        CorruptionEffectRegistry.onTierChanged(player, pathway, CorruptionTier.NONE);
        sync(player);
    }
    //reducing / resetting
    public static CorruptionTier reduceTier(ServerPlayer player, String pathway) {
        CorruptionComponent component = get(player);
        if (!component.canLower(pathway)) return component.getTier(pathway);   // locked by a non-adjacent characteristic
        CorruptionTier reduced = component.getTier(pathway).previous();
        component.setTier(pathway, reduced);
        CorruptionEffectRegistry.onTierChanged(player, pathway, reduced);
        sync(player);
        return reduced;
    }
    public static void reduceTemporary(ServerPlayer player, @Nullable String pathway, float percent) {
        CorruptionComponent component = get(player);
        if (pathway != null) component.reduceTemporary(pathway, percent);
        else {
            for (String p : new ArrayList<>(component.getTemporaryView().keySet())) component.reduceTemporary(p, percent);
        }
        sync(player);
    }
    public static void resetMeter(LivingEntity player) {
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
    public static void sync(LivingEntity target) {
        if (!(target instanceof ServerPlayer player)) return;
        CorruptionComponent component = get(target);
        Set<String> hidden = CosmosVeil.hidden(player, component);
        Map<String, Integer> permanent = new LinkedHashMap<>();
        component.getPermanent().forEach((pathway, tier) -> {
            if (!hidden.contains(pathway)) permanent.put(pathway, tier.level());
        });
        var temporary = new LinkedHashMap<>(component.getTemporaryView());
        temporary.keySet().removeAll(hidden);
        String beneficial = PathwayPriorityResolver.getBeneficialPathway(target, component);
        if (beneficial != null && hidden.contains(beneficial)) beneficial = null;
        PacketHandler.sendToPlayer(player, new SyncCorruptionPacket(
                permanent,
                temporary,
                beneficial == null ? "" : beneficial,
                CorruptionImmunity.hasImmunity(player),
                SPIRIT_VISION_USERS.contains(player.getUUID()),
                component.nonAdjChars()));
    }
}