package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.helper.AbilityUtil;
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
            AbilityUtil.sendActionBar(player, net.minecraft.network.chat.Component.translatable("story.lotmcraft.potion_returned")
                    .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
        }
        for (Tag t : kept) {
            ItemStack stack = ItemStack.parseOptional(player.registryAccess(), (CompoundTag) t);
            if (stack.isEmpty()) continue;
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
    }

    public static void give(ServerPlayer p, ItemStack stack) {
        give(p, stack, -1);
    }

    public static void give(ServerPlayer p, ItemStack stack, int untilSequence) {
        if (stack.isEmpty()) return;
        mark(stack);
        record(p, stack, untilSequence);
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    public static boolean sameStoryItem(ItemStack owned, ItemStack known) {
        return !owned.isEmpty() && owned.is(known.getItem()) && isStoryItem(owned)
                && java.util.Objects.equals(owned.get(DataComponents.CUSTOM_NAME), known.get(DataComponents.CUSTOM_NAME));
    }

    private static boolean recoverable(ItemStack stack, int until) {
        if (until >= 0) return true;
        if (stack.has(DataComponents.FOOD)) return false;
        if (stack.has(DataComponents.CUSTOM_NAME)) return true;
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(LOTMCraft.MOD_ID)
                || ingredientSequence(stack) >= 0;
    }

    private static int ingredientSequence(ItemStack stack) {
        int seq = -1;
        for (de.jakob.lotm.beyonders.potions.PotionRecipe r : de.jakob.lotm.beyonders.potions.PotionRecipes.RECIPES) {
            for (ItemStack need : de.jakob.lotm.story.action.StoryExtras.ingredients(r)) {
                if (need != null && stack.is(need.getItem())) seq = Math.max(seq, r.potion().getSequence());
            }
        }
        return seq;
    }

    private static void record(ServerPlayer p, ItemStack stack, int until) {
        if (!StoryManager.isEnabled(p.server)) return;
        int seq = until >= 0 ? until : (stack.has(DataComponents.CUSTOM_NAME) ? -1 : ingredientSequence(stack));
        if (!recoverable(stack, until)) return;
        StorySavedData data = StorySavedData.get(p.server);
        ListTag ledger = data.itemLedger(p.getUUID());
        for (Tag t : ledger) {
            CompoundTag e = (CompoundTag) t;
            ItemStack known = ItemStack.parseOptional(p.registryAccess(), e.getCompound("Item"));
            if (!known.isEmpty() && sameStoryItem(stack, known)) {
                e.putInt("Count", e.getInt("Count") + stack.getCount());
                e.putInt("Until", seq);
                data.setDirty();
                return;
            }
        }
        CompoundTag e = new CompoundTag();
        e.put("Item", stack.copyWithCount(1).save(p.registryAccess()));
        e.putInt("Count", stack.getCount());
        e.putInt("Until", seq);
        ledger.add(e);
        data.setDirty();
    }

    public static void forget(ServerPlayer p, java.util.function.Predicate<ItemStack> matcher, int count) {
        if (count <= 0) return;
        StorySavedData data = StorySavedData.get(p.server);
        ListTag ledger = data.itemLedger(p.getUUID());
        for (Iterator<Tag> it = ledger.iterator(); it.hasNext() && count > 0; ) {
            CompoundTag e = (CompoundTag) it.next();
            ItemStack known = ItemStack.parseOptional(p.registryAccess(), e.getCompound("Item"));
            if (known.isEmpty() || !matcher.test(known)) continue;
            int n = Math.min(count, e.getInt("Count"));
            count -= n;
            if (e.getInt("Count") - n <= 0) it.remove(); else e.putInt("Count", e.getInt("Count") - n);
            data.setDirty();
        }
    }

    public static void updateRecord(ServerPlayer p, ItemStack stack) {
        StorySavedData data = StorySavedData.get(p.server);
        for (Tag t : data.itemLedger(p.getUUID())) {
            CompoundTag e = (CompoundTag) t;
            ItemStack known = ItemStack.parseOptional(p.registryAccess(), e.getCompound("Item"));
            if (!known.isEmpty() && sameStoryItem(stack, known)) {
                e.put("Item", stack.copyWithCount(1).save(p.registryAccess()));
                data.setDirty();
                return;
            }
        }
    }

    public static int recover(ServerPlayer p) {
        StorySavedData data = StorySavedData.get(p.server);
        ListTag ledger = data.itemLedger(p.getUUID());
        int sequence = de.jakob.lotm.util.BeyonderData.isBeyonder(p) ? de.jakob.lotm.util.BeyonderData.getSequence(p) : 10;
        java.util.List<ItemStack> owned = new java.util.ArrayList<>();
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) owned.add(inv.getItem(i));
        for (int i = 0; i < p.getEnderChestInventory().getContainerSize(); i++) owned.add(p.getEnderChestInventory().getItem(i));
        owned.add(p.containerMenu.getCarried());
        ListTag kept = data.keptItems(p.getUUID());
        if (kept != null) for (Tag t : kept) owned.add(ItemStack.parseOptional(p.registryAccess(), (CompoundTag) t));
        int given = 0;
        for (Iterator<Tag> it = ledger.iterator(); it.hasNext(); ) {
            CompoundTag e = (CompoundTag) it.next();
            ItemStack known = ItemStack.parseOptional(p.registryAccess(), e.getCompound("Item"));
            int until = e.getInt("Until");
            if (known.isEmpty() || (until >= 0 && sequence <= until)) {
                it.remove();
                data.setDirty();
                continue;
            }
            int have = 0;
            for (ItemStack s : owned) if (sameStoryItem(s, known)) have += s.getCount();
            int missing = e.getInt("Count") - have;
            while (missing > 0) {
                int n = Math.min(missing, known.getMaxStackSize());
                ItemStack back = known.copyWithCount(n);
                if (!inv.add(back)) p.drop(back, false);
                missing -= n;
                given += n;
            }
        }
        return given;
    }
}
