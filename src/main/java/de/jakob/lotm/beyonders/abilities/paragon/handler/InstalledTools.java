package de.jakob.lotm.beyonders.abilities.paragon.handler;

import net.minecraft.world.entity.item.ItemEntity;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class InstalledTools {
    public static final String ID = "installed_tool";
    public static final int MAX = 2;

    private InstalledTools() {
    }

    public static boolean installable(ItemStack stack) {
        if (stack.isEmpty() || stack.has(ModDataComponents.INSTALLED_TOOL)) return false;
        if (stack.getItem() instanceof SealedArtifactItem) return stack.has(ModDataComponents.SEALED_ARTIFACT_DATA) && !stack.has(ModDataComponents.MANUFACTURED_EXPIRES);
        return stack.getItem() instanceof TieredItem || stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem
                || stack.getItem() instanceof TridentItem || stack.getItem() instanceof MaceItem || stack.getItem() instanceof ShearsItem
                || stack.getItem() instanceof FishingRodItem || stack.getItem() instanceof ShieldItem
                || stack.getMaxStackSize() == 1 && stack.isDamageableItem();
    }

    public static List<ItemStack> get(LivingEntity entity) {
        return entity.getData(ModAttachments.INSTALLED_TOOLS);
    }

    private static void set(LivingEntity entity, List<ItemStack> tools) {
        entity.setData(ModAttachments.INSTALLED_TOOLS, new ArrayList<>(tools));
        if (entity instanceof Mob mob) equipGolem(mob);
    }

    public static void add(LivingEntity entity, ItemStack tool) {
        List<ItemStack> tools = new ArrayList<>(get(entity));
        if (tools.size() >= MAX) return;
        ItemStack stored = tool.copyWithCount(1);
        stored.remove(ModDataComponents.INSTALLED_TOOL);
        tools.add(stored);
        set(entity, tools);
    }

    public static ItemStack removeLast(LivingEntity entity) {
        List<ItemStack> tools = new ArrayList<>(get(entity));
        if (tools.isEmpty()) return ItemStack.EMPTY;
        int index = tools.size() - 1;
        if (entity instanceof Player player) collect(player);
        tools = new ArrayList<>(get(entity));
        ItemStack removed = tools.remove(index);
        if (entity instanceof Player player) strip(player, index);
        set(entity, tools);
        removed.remove(ModDataComponents.INSTALLED_TOOL);
        return removed;
    }

    private static ItemStack marked(ItemStack tool, int index) {
        ItemStack copy = tool.copy();
        copy.set(ModDataComponents.INSTALLED_TOOL, index);
        return copy;
    }

    private static Integer index(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(ModDataComponents.INSTALLED_TOOL);
    }

    private static void store(LivingEntity entity, int index, ItemStack stack) {
        List<ItemStack> tools = new ArrayList<>(get(entity));
        if (index < 0 || index >= tools.size()) return;
        ItemStack stored = stack.copyWithCount(1);
        stored.remove(ModDataComponents.INSTALLED_TOOL);
        if (ItemStack.matches(stored, tools.get(index))) return;
        tools.set(index, stored);
        entity.setData(ModAttachments.INSTALLED_TOOLS, tools);
    }

    private static void strip(Player player, int only) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            Integer index = index(inventory.getItem(i));
            if (index != null && (only < 0 || index == only)) inventory.setItem(i, ItemStack.EMPTY);
        }
        Integer carried = index(player.containerMenu.getCarried());
        if (carried != null && (only < 0 || carried == only)) player.containerMenu.setCarried(ItemStack.EMPTY);
    }

    private static void collect(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            Integer index = index(inventory.getItem(i));
            if (index != null) store(player, index, inventory.getItem(i));
        }
    }

    private static void tick(ServerPlayer player) {
        List<ItemStack> tools = get(player);
        boolean active = BodyModifications.count(player, ID) > 0;
        Inventory inventory = player.getInventory();
        int selected = inventory.selected;
        int offhand = Inventory.SLOT_OFFHAND;
        boolean mainShown = false;
        boolean offShown = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            Integer index = index(stack);
            if (index == null) continue;
            store(player, index, stack);
            boolean keep = active && index < tools.size() && (index == 0 && i == selected && !mainShown || index == 1 && i == offhand && !offShown);
            if (keep) {
                if (index == 0) mainShown = true;
                else offShown = true;
                continue;
            }
            inventory.setItem(i, ItemStack.EMPTY);
        }
        ItemStack carried = player.containerMenu.getCarried();
        Integer carriedIndex = index(carried);
        if (carriedIndex != null) {
            store(player, carriedIndex, carried);
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
        if (player.containerMenu != player.inventoryMenu) {
            for (Slot slot : player.containerMenu.slots) {
                if (slot.container == inventory) continue;
                Integer index = index(slot.getItem());
                if (index == null) continue;
                store(player, index, slot.getItem());
                slot.set(ItemStack.EMPTY);
            }
        }
        if (!active) return;
        tools = get(player);
        if (!mainShown && tools.size() > 0 && inventory.getItem(selected).isEmpty()) inventory.setItem(selected, marked(tools.get(0), 0));
        if (!offShown && tools.size() > 1 && inventory.getItem(offhand).isEmpty()) inventory.setItem(offhand, marked(tools.get(1), 1));
    }

    public static void equipGolem(Mob mob) {
        List<ItemStack> tools = get(mob);
        mob.setItemSlot(EquipmentSlot.MAINHAND, tools.size() > 0 ? marked(tools.get(0), 0) : ItemStack.EMPTY);
        mob.setItemSlot(EquipmentSlot.OFFHAND, tools.size() > 1 ? marked(tools.get(1), 1) : ItemStack.EMPTY);
        mob.setDropChance(EquipmentSlot.MAINHAND, 0f);
        mob.setDropChance(EquipmentSlot.OFFHAND, 0f);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && (!get(player).isEmpty() || player.tickCount % 20 == 0)) tick(player);
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (index(event.getEntity().getItem()) == null) return;
        store(event.getPlayer(), index(event.getEntity().getItem()), event.getEntity().getItem());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreak(PlayerDestroyItemEvent event) {
        Integer index = index(event.getOriginal());
        if (index == null) return;
        Player player = event.getEntity();
        List<ItemStack> tools = new ArrayList<>(get(player));
        if (index >= tools.size()) return;
        tools.remove((int) index);
        player.setData(ModAttachments.INSTALLED_TOOLS, tools);
        strip(player, -1);
        Set<String> installed = new HashSet<>(BodyModifications.installed(player));
        BodyModifications.removeInstance(installed, ID);
        BodyModifications.setInstalled(player, installed);
        BodyModificationHandler.onChanged(player);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        event.getDrops().removeIf(item -> index(item.getItem()) != null);
        if (entity instanceof Player || get(entity).isEmpty()) return;
        for (ItemStack tool : get(entity)) {
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), tool.copy()));
        }
    }
}
