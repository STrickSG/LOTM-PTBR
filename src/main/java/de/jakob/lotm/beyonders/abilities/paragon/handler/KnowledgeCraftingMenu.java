package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.paragon.passives.RecallAbility;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class KnowledgeCraftingMenu extends CraftingMenu {
    private final Player player;
    private final CraftingContainer grid;
    private final Container result;

    public KnowledgeCraftingMenu(int containerId, Inventory inventory, Player player) {
        super(containerId, inventory, ContainerLevelAccess.create(player.level(), player.blockPosition()));
        this.player = player;
        Slot oldResult = this.slots.get(0);
        this.grid = (CraftingContainer) this.slots.get(1).container;
        this.result = oldResult.container;
        RecallResultSlot recallSlot = new RecallResultSlot(player, grid, result, oldResult.getContainerSlot(), oldResult.x, oldResult.y);
        recallSlot.index = 0;
        this.slots.set(0, recallSlot);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    private boolean canRecall() {
        return LOTMCraft.passiveAbilityHandler.getPassiveAbilitiesForEntity(player).stream().anyMatch(ability -> ability instanceof RecallAbility);
    }

    private int paperSlot() {
        int paper = -1;
        boolean recipe = false;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof PotionRecipeItem && !recipe) recipe = true;
            else if (stack.is(Items.PAPER) && paper < 0) paper = i;
            else return -1;
        }
        return recipe ? paper : -1;
    }

    private ItemStack recalledCopy() {
        if (!canRecall() || paperSlot() < 0) return ItemStack.EMPTY;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (stack.getItem() instanceof PotionRecipeItem) return stack.copyWithCount(1);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container != grid || player.level().isClientSide) return;
        ItemStack copy = recalledCopy();
        if (copy.isEmpty()) return;
        result.setItem(0, copy);
        setRemoteSlot(0, copy);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), 0, copy));
        }
    }

    private class RecallResultSlot extends ResultSlot {
        RecallResultSlot(Player player, CraftingContainer grid, Container result, int slot, int x, int y) {
            super(player, grid, result, slot, x, y);
        }

        @Override
        public void onTake(Player taker, ItemStack stack) {
            int paper = paperSlot();
            if (paper < 0 || !canRecall()) {
                super.onTake(taker, stack);
                return;
            }
            grid.removeItem(paper, 1);
            slotsChanged(grid);
        }
    }
}
