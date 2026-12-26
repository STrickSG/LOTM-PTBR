package de.jakob.lotm.beyonders.abilities.error.parasitism;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.events.BeyonderDataTickHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ParasiteAbilityAccess {

    private static final Map<UUID, Set<PassiveAbility>> GRANTED_PASSIVES = new ConcurrentHashMap<>();

    private ParasiteAbilityAccess() {
    }

    private static boolean matches(Map<String, Integer> requirements, String pathway, int sequence) {
        if (pathway == null || ParasiteState.NONE.equals(pathway) || sequence > 9) return false;
        Integer required = requirements.get(pathway);
        return required != null && required >= sequence;
    }

    public static boolean grants(LivingEntity entity, Ability ability) {
        return borrowedSequence(entity, ability.getRequirements()) != null;
    }

    @Nullable
    public static Integer borrowedSequence(LivingEntity entity, Ability ability) {
        return borrowedSequence(entity, ability.getRequirements());
    }

    @Nullable
    private static Integer borrowedSequence(LivingEntity entity, Map<String, Integer> ability) {
        if (entity instanceof Player player) {
            ParasiteState state = player.getData(ModAttachments.PARASITE_STATE);
            Integer best = null;
            if (state.vessel && state.controlling == null && matches(ability, state.vesselPathway, state.vesselSeq)) best = state.vesselSeq;
            if (state.controlling != null) {
                if (matches(ability, state.ctrlCharPathway, state.ctrlCharSeq)) best = min(best, state.ctrlCharSeq);
                if (matches(ability, state.ctrlHostPathway, state.ctrlHostSeq)) best = min(best, state.ctrlHostSeq);
            }
            return best;
        }
        ParasiteHostData data = ParasiteApi.hostData(entity);
        if (data == null || !data.isDeepAvatar()) return null;
        Integer best = null;
        if (matches(ability, data.charPathway, data.charSeq)) best = data.charSeq;
        if (matches(ability, data.hostPathway, data.hostSeq)) best = min(best, data.hostSeq);
        return best;
    }

    private static Integer min(@Nullable Integer a, int b) {
        return a == null ? b : Math.min(a, b);
    }

    public static boolean grantsPassive(LivingEntity entity, PassiveAbility passive) {
        if (!(entity instanceof Player) || passive instanceof PhysicalEnhancementsAbility) return false;
        return borrowedSequence(entity, passive.getRequirements()) != null;
    }

    public static void refresh(ServerPlayer player) {
        BeyonderDataTickHandler.invalidateCache(player);
        Set<PassiveAbility> now = new HashSet<>();
        for (PassiveAbility passive : PassiveAbilityHandler.passiveAbilities) {
            if (grantsPassive(player, passive)) now.add(passive);
        }
        Set<PassiveAbility> before = GRANTED_PASSIVES.getOrDefault(player.getUUID(), Set.of());
        for (PassiveAbility passive : before) {
            if (now.contains(passive)) continue;
            passive.invalidateOwnCache(player);
            if (!passive.shouldApplyTo(player)) passive.onPassiveAbilityRemoved(player, player.serverLevel());
        }
        if (now.isEmpty()) GRANTED_PASSIVES.remove(player.getUUID());
        else GRANTED_PASSIVES.put(player.getUUID(), now);
    }
}
