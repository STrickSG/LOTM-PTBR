package de.jakob.lotm.beyonders.abilities.paragon.handler;

import net.neoforged.bus.api.EventPriority;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class KnowledgeModifications extends SavedData {
    private static final String NAME = "lotm_knowledge_modifications";
    public static final float FAIL_STEP = 0.05f;
    private static final float MAX_OFFSET = 1f;

    public static final Factory<KnowledgeModifications> FACTORY = new Factory<>(KnowledgeModifications::new, KnowledgeModifications::load, null);

    private static KnowledgeModifications instance;

    private final Map<Integer, Set<String>> disabledNegatives = new HashMap<>();
    private final Set<String> blockedAbilities = new HashSet<>();
    private float failOffset = 0f;
    private final Set<String> stagnatedRecipes = new HashSet<>();
    private final Set<String> propagatedRecipes = new HashSet<>();

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerStarted(ServerStartedEvent event) {
        instance = event.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public static boolean recipeStagnated(String id) {
        return instance != null && instance.stagnatedRecipes.contains(id);
    }

    public static boolean recipePropagated(String id) {
        return instance != null && instance.propagatedRecipes.contains(id);
    }

    public static void toggleStagnated(String id) {
        if (instance == null) return;
        if (!instance.stagnatedRecipes.remove(id)) instance.stagnatedRecipes.add(id);
        instance.setDirty();
    }

    public static void togglePropagated(String id) {
        if (instance == null) return;
        if (!instance.propagatedRecipes.remove(id)) instance.propagatedRecipes.add(id);
        instance.setDirty();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        instance = null;
    }

    public static boolean negativeAllowed(int sequence, String type) {
        return instance == null || !instance.disabledNegatives.getOrDefault(sequence, Set.of()).contains(type);
    }

    public static void toggleNegative(int sequence, String type) {
        if (instance == null) return;
        Set<String> disabled = instance.disabledNegatives.computeIfAbsent(sequence, key -> new HashSet<>());
        if (!disabled.remove(type)) disabled.add(type);
        instance.setDirty();
    }

    public static boolean abilityBlocked(String id) {
        return instance != null && instance.blockedAbilities.contains(id);
    }

    public static void toggleAbility(String id) {
        if (instance == null) return;
        if (!instance.blockedAbilities.remove(id)) instance.blockedAbilities.add(id);
        instance.setDirty();
    }

    public static float failOffset() {
        return instance == null ? 0f : instance.failOffset;
    }

    public static void adjustFailOffset(float delta) {
        if (instance == null) return;
        instance.failOffset = Math.max(-MAX_OFFSET, Math.min(MAX_OFFSET, instance.failOffset + delta));
        instance.setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag negatives = new CompoundTag();
        disabledNegatives.forEach((sequence, types) -> {
            ListTag list = new ListTag();
            for (String type : types) list.add(StringTag.valueOf(type));
            negatives.put(String.valueOf(sequence), list);
        });
        tag.put("negatives", negatives);
        ListTag abilities = new ListTag();
        for (String id : blockedAbilities) abilities.add(StringTag.valueOf(id));
        tag.put("abilities", abilities);
        tag.putFloat("fail_offset", failOffset);
        ListTag stagnated = new ListTag();
        for (String id : stagnatedRecipes) stagnated.add(StringTag.valueOf(id));
        tag.put("stagnated_recipes", stagnated);
        ListTag propagated = new ListTag();
        for (String id : propagatedRecipes) propagated.add(StringTag.valueOf(id));
        tag.put("propagated_recipes", propagated);
        return tag;
    }

    public static KnowledgeModifications load(CompoundTag tag, HolderLookup.Provider registries) {
        KnowledgeModifications data = new KnowledgeModifications();
        CompoundTag negatives = tag.getCompound("negatives");
        for (String key : negatives.getAllKeys()) {
            Set<String> types = new HashSet<>();
            for (Tag entry : negatives.getList(key, Tag.TAG_STRING)) types.add(entry.getAsString());
            try {
                data.disabledNegatives.put(Integer.parseInt(key), types);
            } catch (NumberFormatException ignored) {
            }
        }
        for (Tag entry : tag.getList("abilities", Tag.TAG_STRING)) data.blockedAbilities.add(entry.getAsString());
        data.failOffset = tag.getFloat("fail_offset");
        for (Tag entry : tag.getList("stagnated_recipes", Tag.TAG_STRING)) data.stagnatedRecipes.add(entry.getAsString());
        for (Tag entry : tag.getList("propagated_recipes", Tag.TAG_STRING)) data.propagatedRecipes.add(entry.getAsString());
        return data;
    }
}
