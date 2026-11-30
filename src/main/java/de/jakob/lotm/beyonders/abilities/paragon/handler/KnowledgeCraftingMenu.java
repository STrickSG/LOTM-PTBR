package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.paragon.passives.RecallAbility;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.gui.ModMenuTypes;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class KnowledgeCraftingMenu extends AbstractContainerMenu {
    public static final int RESULT_SLOT = 0;
    public static final int GRID_START = 1;
    public static final int GRID_END = 10;
    public static final int INV_START = 10;
    public static final int INV_END = 37;
    public static final int HOTBAR_START = 37;
    public static final int HOTBAR_END = 46;

    public static final int WIDTH = 256;
    public static final int HEIGHT = 206;

    public static final int GRID_X = 37, GRID_Y = 27;
    public static final int RESULT_X = 156, RESULT_Y = 46;
    public static final int INV_X = 47, INV_Y = 116, HOTBAR_Y = 174;

    private final CraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer result = new ResultContainer();
    private final Player player;
    private boolean knowledgeRecipe;

    public KnowledgeCraftingMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.KNOWLEDGE_CRAFTING_MENU.get(), containerId);
        this.player = inventory.player;
        addSlot(new RecallResultSlot(player, grid, result, 0, RESULT_X, RESULT_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) addSlot(new Slot(grid, column + row * 3, GRID_X + column * 18, GRID_Y + row * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column + row * 9 + 9, INV_X + column * 18, INV_Y + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, INV_X + column * 18, HOTBAR_Y));
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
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
    public void slotsChanged(@NotNull Container container) {
        Level level = player.level();
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) return;
        ItemStack output = recalledCopy();
        knowledgeRecipe = false;
        if (output.isEmpty() && "paragon".equals(BeyonderData.getPathway(player))) {
            CraftingRecipe special = KnowledgeRecipes.match(grid.asCraftInput(), level, BeyonderData.getSequence(player));
            if (special != null) {
                output = special.assemble(grid.asCraftInput(), level.registryAccess());
                knowledgeRecipe = true;
            }
        }
        if (output.isEmpty()) {
            CraftingInput input = grid.asCraftInput();
            Optional<RecipeHolder<CraftingRecipe>> recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            if (recipe.isPresent() && result.setRecipeUsed(level, serverPlayer, recipe.get())) {
                ItemStack assembled = recipe.get().value().assemble(input, level.registryAccess());
                if (assembled.isItemEnabled(level.enabledFeatures())) output = assembled;
            }
        }
        result.setItem(0, output);
        setRemoteSlot(0, output);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), 0, output));
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        clearContainer(player, grid);
    }

    @Override
    public boolean canTakeItemForPickAll(@NotNull ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            original = stack.copy();
            if (index == RESULT_SLOT) {
                if (!moveItemStackTo(stack, INV_START, HOTBAR_END, true)) return ItemStack.EMPTY;
                slot.onQuickCraft(stack, original);
            }
            else if (index >= INV_START && index < HOTBAR_END) {
                if (!moveItemStackTo(stack, GRID_START, GRID_END, false)) {
                    if (index < INV_END) {
                        if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) return ItemStack.EMPTY;
                    }
                    else if (!moveItemStackTo(stack, INV_START, INV_END, false)) return ItemStack.EMPTY;
                }
            }
            else if (!moveItemStackTo(stack, INV_START, HOTBAR_END, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, stack);
            if (index == RESULT_SLOT) player.drop(stack, false);
        }
        return original;
    }

    private class RecallResultSlot extends ResultSlot {
        RecallResultSlot(Player player, CraftingContainer grid, Container result, int slot, int x, int y) {
            super(player, grid, result, slot, x, y);
        }

        @Override
        public void onTake(@NotNull Player taker, @NotNull ItemStack stack) {
            if (knowledgeRecipe) {
                checkTakeAchievements(stack);
                for (int i = 0; i < grid.getContainerSize(); i++) {
                    if (!grid.getItem(i).isEmpty()) grid.removeItem(i, 1);
                }
                slotsChanged(grid);
                return;
            }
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
