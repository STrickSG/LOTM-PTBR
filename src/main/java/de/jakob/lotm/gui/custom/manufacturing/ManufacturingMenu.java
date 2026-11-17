package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncManufacturingOptionsPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public abstract class ManufacturingMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 16;
    public static final int MAIN_Y = 30;
    public static final int INGREDIENT_Y = 56;
    public static final int INVENTORY_X = 47;
    public static final int INVENTORY_Y = 104;
    public static final int SECONDARY_OFFSET = 10000;

    protected final Player player;
    protected final SimpleContainer inputs = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            ManufacturingMenu.this.slotsChanged(this);
        }
    };
    private List<String> options = new ArrayList<>();
    private final List<Float> costs = new ArrayList<>();
    private final int inputSlots;

    protected ManufacturingMenu(MenuType<?> type, int containerId, Inventory inventory) {
        this(type, containerId, inventory, true);
    }

    protected ManufacturingMenu(MenuType<?> type, int containerId, Inventory inventory, boolean withInputs) {
        super(type, containerId);
        this.player = inventory.player;
        this.inputSlots = withInputs ? 2 : 0;
        if (withInputs) {
            addSlot(new Slot(inputs, 0, INPUT_X, MAIN_Y));
            addSlot(new Slot(inputs, 1, INPUT_X, INGREDIENT_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
    }

    protected ItemStack main() {
        return inputs.getItem(0);
    }

    protected ItemStack ingredient() {
        return inputs.getItem(1);
    }

    public void refreshOptions() {
        slotsChanged(inputs);
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options = new ArrayList<>(options);
    }

    protected abstract void computeOptions(List<String> options, List<Float> costs);

    protected abstract ItemStack craft(ServerPlayer player, int option);

    @Override
    public void slotsChanged(@NotNull Container container) {
        super.slotsChanged(container);
        if (!(player instanceof ServerPlayer serverPlayer) || container != inputs) return;
        List<String> computed = new ArrayList<>();
        costs.clear();
        computeOptions(computed, costs);
        for (int i = 0; i < computed.size(); i++) {
            if (costs.get(i) > 0) computed.set(i, computed.get(i) + ";$:" + Math.round(costs.get(i)));
        }
        options = computed;
        PacketHandler.sendToPlayer(serverPlayer, new SyncManufacturingOptionsPacket(containerId, computed));
    }

    public boolean searchable() {
        return false;
    }

    protected ItemStack craftSecondary(ServerPlayer player, int option) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(@NotNull Player clicker, int id) {
        if (clicker instanceof ServerPlayer secondaryPlayer && id >= SECONDARY_OFFSET && id - SECONDARY_OFFSET < costs.size()) {
            ItemStack result = craftSecondary(secondaryPlayer, id - SECONDARY_OFFSET);
            if (!result.isEmpty() && !secondaryPlayer.getInventory().add(result)) secondaryPlayer.drop(result, false);
            slotsChanged(inputs);
            return true;
        }
        if (!(clicker instanceof ServerPlayer serverPlayer) || id < 0 || id >= costs.size()) return false;
        float cost = costs.get(id);
        if (!serverPlayer.isCreative()) {
            if (!BeyonderData.isBeyonder(serverPlayer) || BeyonderData.getSpirituality(serverPlayer) < cost) {
                AbilityUtil.sendActionBar(serverPlayer, Component.translatable("gui.lotmcraft.manufacturing.no_spirituality", Math.round(cost)).withStyle(ChatFormatting.RED));
                return false;
            }
            BeyonderData.reduceSpirituality(serverPlayer, cost);
        }
        ItemStack result = craft(serverPlayer, id);
        if (!result.isEmpty() && !serverPlayer.getInventory().add(result)) serverPlayer.drop(result, false);
        slotsChanged(inputs);
        return true;
    }

    @Override
    public void removed(@NotNull Player removed) {
        super.removed(removed);
        clearContainer(removed, inputs);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player mover, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (inputSlots == 0) return ItemStack.EMPTY;
        if (index < inputSlots) {
            if (!moveItemStackTo(stack, inputSlots, slots.size(), true)) return ItemStack.EMPTY;
        }
        else if (!moveItemStackTo(stack, 0, inputSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return true;
    }
}
