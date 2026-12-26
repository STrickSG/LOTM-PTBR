package de.jakob.lotm.beyonders.abilities.core;

import de.jakob.lotm.attachments.EntityControllingComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.black_emperor.ExploitMindAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ImitationHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.AbilitySelectionPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public abstract class SelectableAbility extends Ability {

    // Written by the client (next/previous ability) and by the server (selection packet); in singleplayer
    // both run in the same JVM on different threads, so these must be concurrent maps.
    protected final ConcurrentHashMap<UUID, Integer> selectedAbilities = new ConcurrentHashMap<>();
    protected final ConcurrentHashMap<UUID, Integer> castedSubAbility = new ConcurrentHashMap<>();
    protected final ConcurrentHashMap<UUID, Integer> pickedSubAbility = new ConcurrentHashMap<>();
    public SelectableAbility(String id, float cooldown, String... interactionFlags) {
        super(id, cooldown, interactionFlags);
    }

    public int getSelectedAbilityIndex(UUID uuid) {
        return selectedAbilities.getOrDefault(uuid, 0);
    }

    public int listSequence(LivingEntity entity) {
        int own = BeyonderData.getSequence(entity);
        if (ImitationHandler.imitates(entity, this)) {
            return Math.max(own, ImitationHandler.sequence(entity, this));
        }

        Integer artifact = artifactScalingMap.get(entity.getUUID());
        if (artifact != null) {
            return artifact;
        }

        Map<String, Integer> requirements = getRequirements();
        String pathway = BeyonderData.getPathway(entity);
        if (entity instanceof Player player) {
            EntityControllingComponent control = player.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
            if (control.isControlling()) {
                Integer borrowed = requirements.get(control.getControlledEntityPathway());
                boolean ownFirst = control.isCanUseOwnAbilities() && requirements.containsKey(pathway);
                if (borrowed != null && borrowed >= control.getControlledEntitySequence() && !ownFirst) {
                    return control.getControlledEntitySequence();
                }
            }
        }

        if (!requirements.isEmpty() && !requirements.containsKey(pathway)) {
            int base = requirements.values().stream().mapToInt(Integer::intValue).max().orElse(own);
            return Math.max(own, base);
        }

        return own;
    }

    protected abstract String[] getAllAbilityNames();

    public String[] getSequenceDependantAbilityNames(int sequence) {
        return getAllAbilityNames();
    }
    public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {return getSequenceDependantAbilityNames(sequence);}
    public String[] getAbilityNamesCopy() {
        return getAllAbilityNames().clone();
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(!(entity instanceof Player)) {
            int subAbility = consumeNPCSubAbility(entity, level);
            if(subAbility >= 0) castSelectedAbility(level, entity, subAbility);
            return;
        }

        if(!selectedAbilities.containsKey(entity.getUUID())) {
            selectedAbilities.put(entity.getUUID(), 0);
        }

        int selectedAbility = selectedAbilities.get(entity.getUUID());
        if(castedSubAbility.containsKey(entity.getUUID())) {
            selectedAbility = castedSubAbility.get(entity.getUUID());
            castedSubAbility.remove(entity.getUUID());
        }

        int chaotic = ExploitMindAbility.consume(entity, getSequenceDependantAbilityNames(entity, listSequence(entity)).length);
        if(chaotic >= 0) {
            selectedAbility = chaotic;
        }

        if(selectedAbility >= getSequenceDependantAbilityNames(entity, listSequence(entity)).length) {
            return;
        }

        castSelectedAbility(level, entity, selectedAbility);
    }

    /**
     * Replays a cast on the client with the sub-ability the server actually cast, which can differ from the
     * client's wheel selection when the cast came from a sub-ability keybind.
     */
    public void onClientAbilityUse(Level level, LivingEntity entity, int subAbility) {
        if(subAbility < 0 || !(entity instanceof Player)) {
            onAbilityUse(level, entity);
            return;
        }

        if(subAbility >= getSequenceDependantAbilityNames(entity, listSequence(entity)).length) {
            return;
        }

        castSelectedAbility(level, entity, subAbility);
    }

    /** The sub-ability the next cast will use: a pending keybind override, otherwise the wheel selection */
    public int getCastSubAbilityIndex(LivingEntity entity) {
        return castedSubAbility.getOrDefault(entity.getUUID(), selectedAbilities.getOrDefault(entity.getUUID(), 0));
    }

    protected abstract void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility);

    @Override
    public int getHoldTime(LivingEntity entity, int subIndex) {
        return super.getHoldTime(entity, subIndex >= 0 ? subIndex : getSelectedAbilityIndex(entity.getUUID()));
    }

    @Override
    public boolean showsHoldBar(LivingEntity entity, int subIndex) {
        return super.showsHoldBar(entity, subIndex >= 0 ? subIndex : getSelectedAbilityIndex(entity.getUUID()));
    }

    public void addSubAbilityOverride(LivingEntity entity, int selectedAbility) {
        castedSubAbility.put(entity.getUUID(), selectedAbility);
    }

    public int getPickedSubAbility(LivingEntity entity) {
        return pickedSubAbility.getOrDefault(entity.getUUID(), 0);
    }

    public void setPickedSubAbility(LivingEntity entity, int index) {
        pickedSubAbility.put(entity.getUUID(), Math.max(0, index));
    }

    public String[] getWheelOptions() {
        return new String[0];
    }

    public void nextAbility(LivingEntity entity) {
        int sequence = listSequence(entity);
        if(getSequenceDependantAbilityNames(entity, sequence).length == 0)
            return;

        if(!selectedAbilities.containsKey(entity.getUUID())) {
            selectedAbilities.put(entity.getUUID(), 0);
        }

        int selectedAbility = selectedAbilities.get(entity.getUUID());
        selectedAbility++;
        if(selectedAbility >= getSequenceDependantAbilityNames(entity, sequence).length) {
            selectedAbility = 0;
        }
        selectedAbilities.put(entity.getUUID(), selectedAbility);
        PacketHandler.sendToServer(new AbilitySelectionPacket(getId(), selectedAbility));
    }

    public String getSelectedAbility(LivingEntity entity) {
        int sequence = listSequence(entity);
        String[] names = getSequenceDependantAbilityNames(entity, sequence);

        if(names.length == 0)
            return "";

        if(!selectedAbilities.containsKey(entity.getUUID())) {
            selectedAbilities.put(entity.getUUID(), 0);
        }

        int selectedAbility = selectedAbilities.get(entity.getUUID());

        if(selectedAbility >= names.length) {
            selectedAbility = names.length -1;
            selectedAbilities.put(entity.getUUID(), selectedAbility);
        }

        // Index into the same list the bounds were checked against; it isn't always a prefix of all names
        return names[selectedAbility];
    }

    public void setSelectedAbility(ServerPlayer player, int selectedAbility) {
        setSelectedSlot(player, selectedAbility);
    }

    public void setSelectedSlot(LivingEntity entity, int selectedAbility) {
        int sequence = listSequence(entity);
        int count = getSequenceDependantAbilityNames(entity, sequence).length;
        if(count == 0)
            return;

        if(selectedAbility < 0 || selectedAbility >= count)
            return;

        selectedAbilities.put(entity.getUUID(), selectedAbility);
    }

    public void previousAbility(LivingEntity entity) {
        // Same sequence as nextAbility() and the server's setSelectedAbility(), so both sides agree on the selection
        int sequence = listSequence(entity);

        if(getSequenceDependantAbilityNames(entity, sequence).length == 0)
            return;

        if(!selectedAbilities.containsKey(entity.getUUID())) {
            selectedAbilities.put(entity.getUUID(), 0);
        }

        int selectedAbility = selectedAbilities.get(entity.getUUID());
        selectedAbility--;
        if(selectedAbility <= -1) {
            selectedAbility = getSequenceDependantAbilityNames(entity, sequence).length - 1;
        }
        selectedAbilities.put(entity.getUUID(), selectedAbility);
        PacketHandler.sendToServer(new AbilitySelectionPacket(getId(), selectedAbility));
    }

    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!de.jakob.lotm.entity.goals.NPCAI.hasTarget(entity)) return -1;
        int count = npcSubAbilityCount(entity);
        return count == 0 ? -1 : random.nextInt(count);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        int choice = getNPCSelectedAbility(entity, entity.level());
        if (choice < 0 || !npcHasSub(entity, choice)) {
            npcPlannedSubAbility.remove(entity.getUUID());
            return false;
        }
        npcPlannedSubAbility.put(entity.getUUID(), choice);
        return true;
    }

    private final HashMap<UUID, Integer> npcPlannedSubAbility = new HashMap<>();

    protected int consumeNPCSubAbility(LivingEntity entity, Level level) {
        Integer planned = npcPlannedSubAbility.remove(entity.getUUID());
        if (planned != null && npcHasSub(entity, planned)) return planned;
        int choice = getNPCSelectedAbility(entity, level);
        if (choice >= 0 && npcHasSub(entity, choice)) return choice;
        int count = npcSubAbilityCount(entity);
        return count == 0 ? -1 : random.nextInt(count);
    }

    protected int npcSubAbilityCount(LivingEntity entity) {
        return getSequenceDependantAbilityNames(entity, listSequence(entity)).length;
    }

    protected boolean npcHasSub(LivingEntity entity, int index) {
        return index >= 0 && index < npcSubAbilityCount(entity);
    }

    protected int npcPick(LivingEntity entity, int... candidates) {
        int[] valid = java.util.Arrays.stream(candidates).filter(i -> npcHasSub(entity, i)).toArray();
        return valid.length == 0 ? -1 : valid[random.nextInt(valid.length)];
    }

    protected int npcFirst(LivingEntity entity, int... candidates) {
        for (int candidate : candidates) {
            if (npcHasSub(entity, candidate)) return candidate;
        }
        return -1;
    }
}