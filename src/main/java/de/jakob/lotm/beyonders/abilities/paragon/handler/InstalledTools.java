package de.jakob.lotm.beyonders.abilities.paragon.handler;

import com.mojang.datafixers.util.Pair;
import net.minecraft.world.entity.item.ItemEntity;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class InstalledTools {
    public static final String ID = "installed_tool";
    public static final int MAX = 2;
    private static final Set<UUID> LENT = ConcurrentHashMap.newKeySet();
    private static final Map<Player, List<Pair<Holder<Attribute>, AttributeModifier>>> APPLIED = Collections.synchronizedMap(new WeakHashMap<>());

    private InstalledTools() {
    }

    public static boolean installable(ItemStack stack) {
        if (stack.isEmpty() || stack.has(ModDataComponents.INSTALLED_TOOL)) return false;
        return stack.getItem() instanceof TieredItem || stack.getItem() instanceof TridentItem || stack.getItem() instanceof MaceItem
                || stack.getItem() instanceof ShearsItem;
    }

    public static boolean bareHand(Player player) {
        return player.getMainHandItem().isEmpty() && !player.isSpectator() && BodyModifications.count(player, ID) > 0 && !get(player).isEmpty();
    }

    private static int toolFor(Player player, BlockState state) {
        List<ItemStack> tools = get(player);
        int best = 0;
        float bestScore = -1f;
        for (int i = 0; i < tools.size(); i++) {
            ItemStack tool = tools.get(i);
            float score = tool.getDestroySpeed(state) + (tool.isCorrectToolForDrops(state) ? 1000f : 0f);
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    private static int weapon(Player player) {
        List<ItemStack> tools = get(player);
        int best = 0;
        double bestDamage = -1;
        for (int i = 0; i < tools.size(); i++) {
            double[] damage = {0};
            tools.get(i).forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
                if (attribute.equals(Attributes.ATTACK_DAMAGE)) damage[0] += modifier.amount();
            });
            if (damage[0] > bestDamage) {
                bestDamage = damage[0];
                best = i;
            }
        }
        return best;
    }

    private static float efficiency(Player player, ItemStack tool) {
        int level = EnchantmentHelper.getItemEnchantmentLevel(player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.EFFICIENCY), tool);
        return level > 0 ? level * level + 1 : 0;
    }

    private static void lend(ServerPlayer player, int index) {
        List<ItemStack> tools = get(player);
        if (index >= tools.size()) return;
        player.getInventory().setItem(player.getInventory().selected, marked(tools.get(index), index));
        LENT.add(player.getUUID());
    }

    private static void applyModifiers(Player player) {
        List<Pair<Holder<Attribute>, AttributeModifier>> wanted = new ArrayList<>();
        if (bareHand(player)) {
            get(player).get(weapon(player)).forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> wanted.add(Pair.of(attribute,
                    new AttributeModifier(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "installed_tool/" + modifier.id().getNamespace() + "/" + modifier.id().getPath()),
                            modifier.amount(), modifier.operation()))));
        }
        List<Pair<Holder<Attribute>, AttributeModifier>> previous = APPLIED.get(player);
        if (previous != null && !previous.equals(wanted)) {
            for (Pair<Holder<Attribute>, AttributeModifier> entry : previous) {
                AttributeInstance instance = player.getAttribute(entry.getFirst());
                if (instance != null) instance.removeModifier(entry.getSecond().id());
            }
        }
        for (Pair<Holder<Attribute>, AttributeModifier> entry : wanted) {
            AttributeInstance instance = player.getAttribute(entry.getFirst());
            if (instance != null && !instance.hasModifier(entry.getSecond().id())) instance.addTransientModifier(entry.getSecond());
        }
        if (wanted.isEmpty()) APPLIED.remove(player);
        else APPLIED.put(player, wanted);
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
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            Integer index = index(stack);
            if (index == null) continue;
            store(player, index, stack);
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
    public static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (APPLIED.containsKey(player) || !get(player).isEmpty()) applyModifiers(player);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Pre event) {
        if (LENT.isEmpty()) return;
        for (UUID uuid : LENT) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(uuid);
            if (player != null) tick(player);
        }
        LENT.clear();
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!bareHand(player)) return;
        BlockState state = event.getState();
        ItemStack tool = get(player).get(toolFor(player, state));
        float speed = tool.getDestroySpeed(state);
        if (speed <= 1f) return;
        speed += (float) player.getAttributeValue(Attributes.MINING_EFFICIENCY) + efficiency(player, tool);
        event.setNewSpeed(event.getNewSpeed() * speed);
    }

    @SubscribeEvent
    public static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        Player player = event.getEntity();
        if (event.canHarvest() || !bareHand(player)) return;
        BlockState state = event.getTargetBlock();
        if (get(player).get(toolFor(player, state)).isCorrectToolForDrops(state)) event.setCanHarvest(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player) || player.isCreative() || !bareHand(player)) return;
        lend(player, toolFor(player, event.getState()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || !bareHand(player)) return;
        lend(player, weapon(player));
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
