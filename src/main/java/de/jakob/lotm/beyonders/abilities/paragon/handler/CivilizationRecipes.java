package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CivilizationRecipes {
    private static final String KNOWLEDGE_PREFIX = "propagated/knowledge_";
    private static final Map<ResourceLocation, RecipeHolder<?>> REMOVED = new HashMap<>();

    public record Entry(String id, String result, boolean active) {
    }

    private CivilizationRecipes() {
    }

    private static ResourceLocation knowledgeId(int index) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, KNOWLEDGE_PREFIX + index);
    }

    private static int knowledgeIndex(ResourceLocation id) {
        if (!id.getNamespace().equals(LOTMCraft.MOD_ID) || !id.getPath().startsWith(KNOWLEDGE_PREFIX)) return -1;
        try {
            return Integer.parseInt(id.getPath().substring(KNOWLEDGE_PREFIX.length()));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String result(MinecraftServer server, RecipeHolder<?> holder) {
        ItemStack stack = holder.value().getResultItem(server.registryAccess());
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static List<Entry> entries(MinecraftServer server) {
        List<Entry> entries = new ArrayList<>();
        List<CraftingRecipe> knowledge = KnowledgeRecipes.all();
        for (int i = 0; i < knowledge.size(); i++) {
            ResourceLocation id = knowledgeId(i);
            String item = BuiltInRegistries.ITEM.getKey(knowledge.get(i).getResultItem(server.registryAccess()).getItem()).toString();
            entries.add(new Entry(id.toString(), item, KnowledgeModifications.recipePropagated(id.toString())));
        }
        List<Entry> crafting = new ArrayList<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            if (holder.value().getType() != RecipeType.CRAFTING || knowledgeIndex(holder.id()) >= 0) continue;
            crafting.add(new Entry(holder.id().toString(), result(server, holder), true));
        }
        for (RecipeHolder<?> holder : REMOVED.values()) {
            crafting.add(new Entry(holder.id().toString(), result(server, holder), false));
        }
        crafting.sort(Comparator.comparing(Entry::result).thenComparing(Entry::id));
        entries.addAll(crafting);
        return entries;
    }

    public static void toggle(MinecraftServer server, String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) return;
        if (knowledgeIndex(location) >= 0) KnowledgeModifications.togglePropagated(id);
        else KnowledgeModifications.toggleStagnated(id);
        apply(server);
    }

    public static void apply(MinecraftServer server) {
        RecipeManager manager = server.getRecipeManager();
        List<RecipeHolder<?>> recipes = new ArrayList<>();
        Map<ResourceLocation, RecipeHolder<?>> removedNow = new HashMap<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            if (knowledgeIndex(holder.id()) >= 0) continue;
            if (KnowledgeModifications.recipeStagnated(holder.id().toString())) removedNow.put(holder.id(), holder);
            else recipes.add(holder);
        }
        for (RecipeHolder<?> holder : REMOVED.values()) {
            if (removedNow.containsKey(holder.id())) continue;
            if (KnowledgeModifications.recipeStagnated(holder.id().toString())) removedNow.put(holder.id(), holder);
            else if (manager.byKey(holder.id()).isEmpty()) recipes.add(holder);
        }
        REMOVED.clear();
        REMOVED.putAll(removedNow);
        List<RecipeHolder<?>> propagated = new ArrayList<>();
        List<CraftingRecipe> knowledge = KnowledgeRecipes.all();
        for (int i = 0; i < knowledge.size(); i++) {
            ResourceLocation id = knowledgeId(i);
            if (!KnowledgeModifications.recipePropagated(id.toString())) continue;
            RecipeHolder<CraftingRecipe> holder = new RecipeHolder<>(id, knowledge.get(i));
            recipes.add(holder);
            propagated.add(holder);
        }
        manager.replaceRecipes(recipes);
        server.getPlayerList().broadcastAll(new ClientboundUpdateRecipesPacket(manager.getOrderedRecipes()));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.awardRecipes(propagated);
            player.getRecipeBook().sendInitialRecipeBook(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onServerStarted(ServerStartedEvent event) {
        REMOVED.clear();
        apply(event.getServer());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            REMOVED.clear();
            apply(event.getPlayerList().getServer());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<RecipeHolder<?>> propagated = new ArrayList<>();
        for (RecipeHolder<?> holder : player.server.getRecipeManager().getRecipes()) {
            if (knowledgeIndex(holder.id()) >= 0) propagated.add(holder);
        }
        player.awardRecipes(propagated);
    }
}
