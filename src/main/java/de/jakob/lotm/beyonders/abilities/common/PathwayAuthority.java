package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PathwayAuthoritySyncPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class PathwayAuthority {
    public static final int TOGGLE = 0;
    public static final int MAX_SHIFT = 2;
    private static final Set<String> ALWAYS_ON = Set.of("angel_authority_ability", "angel_authority_flight", "mythical_creature_form_ability",
            "divination_ability", "spirit_vision_ability", "cogitation_ability", "danger_premonition_ability", "danger_premonition_divination_ability");
    private static final String NAME = "lotmcraft_pathway_authority";
    private static Set<String> locked;

    private static Map<String, String> disabled = new HashMap<>();
    private static Map<String, Integer> shifts = new HashMap<>();
    private static Storage storage;

    private PathwayAuthority() {
    }

    public static final class Storage extends SavedData {
        private static Storage load(CompoundTag tag, HolderLookup.Provider provider) {
            Storage data = new Storage();
            CompoundTag disabledTag = tag.getCompound("disabled");
            for (String key : disabledTag.getAllKeys()) disabled.put(key, disabledTag.getString(key));
            CompoundTag shiftTag = tag.getCompound("shifts");
            for (String key : shiftTag.getAllKeys()) shifts.put(key, shiftTag.getInt(key));
            return data;
        }

        @Override
        public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
            CompoundTag disabledTag = new CompoundTag();
            disabled.forEach(disabledTag::putString);
            CompoundTag shiftTag = new CompoundTag();
            shifts.forEach(shiftTag::putInt);
            tag.put("disabled", disabledTag);
            tag.put("shifts", shiftTag);
            return tag;
        }
    }

    private static String key(String pathway, String abilityId) {
        return pathway + "|" + abilityId;
    }

    public static boolean canDisable(String abilityId) {
        if (locked == null) {
            Set<String> ids = new HashSet<>(ALWAYS_ON);
            for (Ability ability : LOTMCraft.abilityHandler.getAbilities()) {
                if (ability.getRequirements().containsValue(0)) ids.add(ability.getId());
            }
            for (PassiveAbility passive : PassiveAbilityHandler.passiveAbilities) {
                if (passive.getRequirements().containsValue(0)) ids.add(passive.getId());
            }
            locked = ids;
        }
        return !locked.contains(abilityId);
    }

    public static boolean isDisabled(String pathway, String abilityId) {
        return disabled.containsKey(key(pathway, abilityId));
    }

    public static int shift(String pathway, String abilityId) {
        return shifts.getOrDefault(key(pathway, abilityId), 0);
    }

    public static int effectiveSequence(int base, int shift) {
        return Math.clamp(base + shift, 0, 9);
    }

    public static boolean blocked(LivingEntity entity, String abilityId) {
        if (disabled.isEmpty() || !canDisable(abilityId) || !BeyonderData.isBeyonder(entity)) return false;
        String owner = disabled.get(key(BeyonderData.getPathway(entity, true), abilityId));
        if (owner == null) return false;
        return !owner.equals(entity.getUUID().toString()) || BeyonderData.getSequence(entity, false, true) > 0;
    }

    public static Boolean shiftedAccess(LivingEntity entity, Ability ability) {
        return shiftedAccess(entity, ability.getId(), ability.getRequirements());
    }

    public static Boolean shiftedAccess(LivingEntity entity, String abilityId, Map<String, Integer> requirements) {
        if (shifts.isEmpty() || !BeyonderData.isBeyonder(entity)) return null;
        String pathway = BeyonderData.getPathway(entity, true);
        Integer base = requirements.get(pathway);
        if (base == null) return null;
        if (!canDisable(abilityId)) return null;
        int shift = shift(pathway, abilityId);
        if (shift == 0) return null;
        return BeyonderData.getSequence(entity, false, true) <= effectiveSequence(base, shift);
    }

    public static boolean canEdit(ServerPlayer player, Ability ability) {
        if (ability == null || ability instanceof PathwayAuthorityAbility) return false;
        return canEdit(player, ability.getRequirements());
    }

    private static boolean canEdit(ServerPlayer player, Map<String, Integer> requirements) {
        if (requirements == null || !BeyonderData.isBeyonder(player)) return false;
        if (BeyonderData.getSequence(player, false, true) > 0) return false;
        return requirements.containsKey(BeyonderData.getPathway(player, true));
    }

    private static Map<String, Integer> requirements(String abilityId) {
        Ability ability = LOTMCraft.abilityHandler.getById(abilityId);
        if (ability != null) return ability instanceof PathwayAuthorityAbility ? null : ability.getRequirements();
        PassiveAbility passive = PassiveAbilityHandler.getById(abilityId);
        return passive == null ? null : passive.getRequirements();
    }

    public static void act(ServerPlayer player, String abilityId, int action) {
        Map<String, Integer> requirements = requirements(abilityId);
        if (!canEdit(player, requirements) || !canDisable(abilityId)) return;
        String pathway = BeyonderData.getPathway(player, true);
        if (action == TOGGLE) {
            if (disabled.remove(key(pathway, abilityId)) == null) disabled.put(key(pathway, abilityId), player.getUUID().toString());
        }
        else {
            int base = requirements.get(pathway);
            int shift = Math.clamp(shift(pathway, abilityId) + Integer.signum(action), -MAX_SHIFT, MAX_SHIFT);
            if (effectiveSequence(base, shift) != base + shift) return;
            if (shift == 0) shifts.remove(key(pathway, abilityId));
            else shifts.put(key(pathway, abilityId), shift);
        }
        if (storage != null) storage.setDirty();
        PacketHandler.sendToAllPlayers(packet());
    }

    public static PathwayAuthoritySyncPacket packet() {
        return new PathwayAuthoritySyncPacket(new HashMap<>(disabled), new HashMap<>(shifts));
    }

    public static void applySync(Map<String, String> newDisabled, Map<String, Integer> newShifts) {
        disabled = new HashMap<>(newDisabled);
        shifts = new HashMap<>(newShifts);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        disabled = new HashMap<>();
        shifts = new HashMap<>();
        storage = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Storage::new, Storage::load, null), NAME);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        storage = null;
        disabled = new HashMap<>();
        shifts = new HashMap<>();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) PacketHandler.sendToPlayer(player, packet());
    }
}
