package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Iterator;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryItems {

    public static final String MARKER = "lotmcraft_story";

    private StoryItems() {}

    public static ItemStack mark(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = data.copyTag();
        tag.putBoolean(MARKER, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static boolean isStoryItem(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(MARKER);
    }

    private record Drink(ItemStack potion, long at) {}

    private static final java.util.Map<java.util.UUID, Drink> drinks = new java.util.concurrent.ConcurrentHashMap<>();
    // The mod's ascension lasts seconds, up to about a minute
    private static final long DRINK_WINDOW_MS = 3 * 60 * 1000;

    public static void rememberDrink(ServerPlayer player, ItemStack potion) {
        drinks.put(player.getUUID(), new Drink(potion.copyWithCount(1), System.currentTimeMillis()));
    }

    @SubscribeEvent
    public static void onDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Drink drink = drinks.remove(player.getUUID());
        if (drink == null || System.currentTimeMillis() - drink.at() > DRINK_WINDOW_MS) return;
        if (!event.getSource().is(de.jakob.lotm.damage.ModDamageTypes.LOOSING_CONTROL)) return;
        if (!StoryManager.isEnabled(player.server)) return;
        StorySavedData data = StorySavedData.get(player.server);
        ListTag kept = data.keptItems(player.getUUID());
        ListTag list = kept == null ? new ListTag() : kept;
        list.add(drink.potion().save(player.registryAccess()));
        data.setKeptItems(player.getUUID(), list);
        returnedPotion.add(player.getUUID());
    }

    private static final java.util.Set<java.util.UUID> returnedPotion = java.util.concurrent.ConcurrentHashMap.newKeySet();

    // Low priority: other mods (graves, soulbound...) have had their say about the drops by now
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isCanceled()) return;
        ListTag kept = new ListTag();
        for (Iterator<ItemEntity> it = event.getDrops().iterator(); it.hasNext(); ) {
            ItemStack stack = it.next().getItem();
            if (stack.isEmpty() || !isStoryItem(stack)) continue;
            kept.add(stack.save(player.registryAccess()));
            it.remove();
        }
        if (!kept.isEmpty()) {
            StorySavedData data = StorySavedData.get(player.server);
            ListTag already = data.keptItems(player.getUUID());
            if (already != null) kept.addAll(0, already);
            data.setKeptItems(player.getUUID(), kept);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) giveBack(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // died, then the server stopped before they respawned: the respawn on joining fires the event above, but a
        // player who is already alive again still gets their things
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive()) giveBack(player);
    }

    private static void giveBack(ServerPlayer player) {
        StorySavedData data = StorySavedData.get(player.server);
        ListTag kept = data.keptItems(player.getUUID());
        if (kept == null) return;
        data.setKeptItems(player.getUUID(), null);
        if (returnedPotion.remove(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("story.lotmcraft.potion_returned")
                    .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC), false);
        }
        for (Tag t : kept) {
            ItemStack stack = ItemStack.parseOptional(player.registryAccess(), (CompoundTag) t);
            if (stack.isEmpty()) continue;
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
    }
}
