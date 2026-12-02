package de.jakob.lotm.events;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.BestiaryData;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncBestiaryPacket;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bestiary in the guide book: counts each player's kills of lotmcraft mobs and remembers what those kills dropped.
 * Once a mob has been slain, the client is also told everything its loot table can drop.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class BestiaryHandler {
    private static final Map<EntityType<?>, Set<String>> LOOT_CACHE = new ConcurrentHashMap<>();

    private BestiaryHandler() {}

    private static boolean tracked(EntityType<?> type) {
        return LOTMCraft.MOD_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace());
    }

    private static String id(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    private static ServerPlayer killer(LivingEntity victim, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer player) return player;
        return victim.getKillCredit() instanceof ServerPlayer player ? player : null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || event.isCanceled() || !tracked(victim.getType())) return;
        ServerPlayer player = killer(victim, event.getSource());
        if (player == null) return;
        player.getData(ModAttachments.BESTIARY).addKill(id(victim.getType()));
        sync(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || event.isCanceled() || !tracked(victim.getType())) return;
        ServerPlayer player = killer(victim, event.getSource());
        if (player == null) return;
        BestiaryData data = player.getData(ModAttachments.BESTIARY);
        String mob = id(victim.getType());
        boolean changed = false;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (!stack.isEmpty()) changed |= data.addDrop(mob, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        }
        if (changed) sync(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        LOOT_CACHE.clear();
        if (event.getPlayer() != null) sync(event.getPlayer());
        else event.getPlayerList().getPlayers().forEach(BestiaryHandler::sync);
    }

    public static void sync(ServerPlayer player) {
        BestiaryData data = player.getData(ModAttachments.BESTIARY);
        CompoundTag kills = new CompoundTag();
        CompoundTag drops = new CompoundTag();
        for (Map.Entry<String, Integer> e : data.allKills().entrySet()) {
            kills.putInt(e.getKey(), e.getValue());
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, e.getKey()));
            Set<String> items = new LinkedHashSet<>(lootItems(player.server, type));
            items.addAll(data.seenDrops(e.getKey()));
            ListTag list = new ListTag();
            items.forEach(i -> list.add(StringTag.valueOf(i)));
            drops.put(e.getKey(), list);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("k", kills);
        tag.put("d", drops);
        PacketHandler.sendToPlayer(player, new SyncBestiaryPacket(tag));
    }

    /** Every item the mob's loot table can produce, read by walking the table's serialized form. */
    private static Set<String> lootItems(MinecraftServer server, EntityType<?> type) {
        return LOOT_CACHE.computeIfAbsent(type, t -> {
            Set<String> out = new LinkedHashSet<>();
            try {
                collect(server, t.getDefaultLootTable(), out, 0);
            } catch (Exception ex) {
                LOTMCraft.LOGGER.debug("Bestiary could not read loot table of {}", t, ex);
            }
            return out;
        });
    }

    private static void collect(MinecraftServer server, ResourceKey<LootTable> key, Set<String> out, int depth) {
        if (depth > 4) return;
        LootTable table = server.reloadableRegistries().getLootTable(key);
        if (table == LootTable.EMPTY) return;
        JsonElement json = LootTable.DIRECT_CODEC
                .encodeStart(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), table)
                .result().orElse(null);
        if (json != null) walk(server, json, out, depth);
    }

    private static void walk(MinecraftServer server, JsonElement json, Set<String> out, int depth) {
        if (json instanceof JsonArray array) {
            array.forEach(e -> walk(server, e, out, depth));
            return;
        }
        if (!(json instanceof JsonObject obj)) return;
        String type = obj.has("type") && obj.get("type").isJsonPrimitive() ? obj.get("type").getAsString() : "";
        switch (type) {
            case "minecraft:item" -> {
                if (obj.has("name")) out.add(obj.get("name").getAsString());
            }
            case "minecraft:tag" -> {
                if (obj.has("name")) {
                    TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(obj.get("name").getAsString()));
                    for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) out.add(BuiltInRegistries.ITEM.getKey(item.value()).toString());
                }
            }
            case "minecraft:loot_table" -> {
                JsonElement value = obj.get("value");
                if (value != null && value.isJsonPrimitive()) {
                    collect(server, ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(value.getAsString())), out, depth + 1);
                } else if (value != null) {
                    walk(server, value, out, depth + 1);
                }
            }
            default -> { }
        }
        for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
            if (e.getValue().isJsonObject() || e.getValue().isJsonArray()) {
                if (!"conditions".equals(e.getKey()) && !"functions".equals(e.getKey())) walk(server, e.getValue(), out, depth);
            }
        }
    }
}
