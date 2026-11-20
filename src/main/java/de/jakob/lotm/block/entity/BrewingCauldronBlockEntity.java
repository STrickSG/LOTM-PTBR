package de.jakob.lotm.block.entity;

import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.*;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.gui.custom.brewing_cauldron.BrewingCauldronMenu;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import de.jakob.lotm.beyonders.artifacts.ArtifactFormationHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BrewingCauldronBlockEntity extends BlockEntity implements MenuProvider {
    private static final int SLOT_COUNT = 7;

    private static final int INPUT_SLOT_SUPP_1 = 5;
    private static final int INPUT_SLOT_SUPP_2 = 0;
    private static final int INPUT_SLOT_SUPP_3 = 1;
    private static final int INPUT_SLOT_SUPP_4 = 6;
    private static final int[] SUPPLEMENTARY_SLOTS = {
            INPUT_SLOT_SUPP_1, INPUT_SLOT_SUPP_2, INPUT_SLOT_SUPP_3, INPUT_SLOT_SUPP_4
    };
    private static final int INPUT_SLOT_MAIN = 2;
    private static final int INPUT_SLOT_RECIPE = 4;
    private static final int OUTPUT_SLOT = 3;

    public final ItemStackHandler itemHandler = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if(level != null && !level.isClientSide()) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
        }
    };

    protected final ContainerData data;
    private int progress = 0;
    private int maxProgress = 144;
    @Nullable
    private UUID brewerId;

    public BrewingCauldronBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.BREWING_BLOCK_BE.get(), pos, blockState);
        data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch(index) {
                    case 0 -> BrewingCauldronBlockEntity.this.progress;
                    case 1 -> BrewingCauldronBlockEntity.this.maxProgress;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch(index) {
                    case 0 -> BrewingCauldronBlockEntity.this.progress = value;
                    case 1 -> BrewingCauldronBlockEntity.this.maxProgress = value;
                }
            }

            @Override
            public int getCount() {
                return 2;
            }
        };
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.lotmcraft.brewing_cauldron");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        brewerId = player.getUUID();
        return new BrewingCauldronMenu(i, inventory, this, this.data);
    }

    public void drops() {
        if(this.level == null)
            return;

        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }

        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Override
    protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        pTag.put("inventory", itemHandler.serializeNBT(pRegistries));
        pTag.putInt("brewing_cauldron.progress", progress);
        pTag.putInt("brewing_cauldron.max_progress", maxProgress);

        super.saveAdditional(pTag, pRegistries);
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(pTag, pRegistries);

        if (pTag.contains("inventory")) {
            CompoundTag inv = pTag.getCompound("inventory").copy();
            inv.putInt("Size", itemHandler.getSlots());
            itemHandler.deserializeNBT(pRegistries, inv);
        }

        progress = pTag.getInt("brewing_cauldron.progress");
        maxProgress = pTag.getInt("brewing_cauldron.max_progress");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        return saveWithoutMetadata(pRegistries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void tick(Level level, BlockPos blockPos, BlockState blockState) {
        if(level.isClientSide) {
            return;
        }

        if(hasRecipe()) {
            increaseCraftingProgress();
            setChanged(level, blockPos, blockState);

            if(hasCraftingFinished()) {
                craftItem(level);
                resetProgress();
            }
        } else {
            resetProgress();
        }
    }

    @Nullable
    private BeyonderPotion findPotion() {
        List<ItemStack> supplementaryStacks = new ArrayList<>();
        for (int slot : SUPPLEMENTARY_SLOTS) {
            ItemStack stack = itemHandler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                supplementaryStacks.add(stack);
            }
        }
        return PotionRecipes.getByIngredients(
                supplementaryStacks,
                itemHandler.getStackInSlot(INPUT_SLOT_MAIN)
        );
    }

    private void craftItem(Level level) {
        BeyonderPotion potion = findPotion();

        if(potion == null)
            return;
        ItemStack mainIngredient = itemHandler.getStackInSlot(INPUT_SLOT_MAIN);
        if (level instanceof ServerLevel server && ArtifactFormationHandler.expired(mainIngredient, level.getGameTime())) {
            itemHandler.setStackInSlot(INPUT_SLOT_MAIN, ArtifactFormationHandler.formSingle(server, worldPosition.getCenter(), mainIngredient));
            return;
        }
        CorruptedCharacteristics.Corruption corruption = level.getGameRules().getBoolean(ModGameRules.DO_CORRUPT_CHAR) ? CorruptedCharacteristics.read(mainIngredient) : null;

        for (int slot : SUPPLEMENTARY_SLOTS) {
            itemHandler.setStackInSlot(slot, ItemStack.EMPTY);
        }
        itemHandler.setStackInSlot(INPUT_SLOT_MAIN, ItemStack.EMPTY);

        if (!BeyonderData.playerMap.check(potion.getPathway(), potion.getSequence())) return;
        ItemStack result = new ItemStack(potion, 1);
        if (corruption != null) CorruptedCharacteristics.attach(result, corruption.pathway(), corruption.tier());
        // brewed from a formula the story handed out: the potion counts as a story item (kept on death, returned
        // after a failed advancement in story mode)
        if (de.jakob.lotm.story.engine.StoryItems.isStoryItem(itemHandler.getStackInSlot(INPUT_SLOT_RECIPE)))
            de.jakob.lotm.story.engine.StoryItems.mark(result);
        ServerPlayer brewer = brewingPlayer(level);
        if (brewer != null) LuckHandler.onBeyonderBrew(brewer, result, worldPosition);
        if (result.isEmpty()) itemHandler.setStackInSlot(INPUT_SLOT_RECIPE, ItemStack.EMPTY);
        itemHandler.setStackInSlot(OUTPUT_SLOT, result.isEmpty() ? ItemStack.EMPTY : result);
        if (brewer != null && brewer.containerMenu instanceof BrewingCauldronMenu menu && menu.blockEntity == this) {
            brewer.containerMenu.broadcastChanges();
        }
    }

    @Nullable
    private ServerPlayer brewingPlayer(Level level) {
        if (brewerId != null && level.getServer() != null) {
            ServerPlayer opened = level.getServer().getPlayerList().getPlayer(brewerId);
            if (opened != null && opened.level() == level) return opened;
        }
        if (!(level instanceof ServerLevel server)) return null;
        AABB area = new AABB(worldPosition).inflate(8);
        ServerPlayer nearest = null;
        double best = 64;
        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, area)) {
            if (player.containerMenu instanceof BrewingCauldronMenu menu && menu.blockEntity == this) return player;
            double dist = player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
            if (dist < best) {
                best = dist;
                nearest = player;
            }
        }
        return nearest;
    }

    private void resetProgress() {
        progress = 0;
        maxProgress = 72;
    }

    private boolean hasCraftingFinished() {
        return this.progress >= this.maxProgress;
    }

    private void increaseCraftingProgress() {
        progress++;
    }

    private boolean hasRecipe() {
        BeyonderPotion potion = findPotion();

        if (itemHandler.getStackInSlot(INPUT_SLOT_MAIN)
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .contains("VoidSummonTime")) {
            return false;
        }
        if(potion == null)
            return false;

        ItemStack recipeItem = itemHandler.getStackInSlot(INPUT_SLOT_RECIPE);
        if(recipeItem.isEmpty() || !(recipeItem.getItem() instanceof PotionRecipeItem recipe)) {
            return false;
        }

        if(recipe.getRecipe().potion().getSequence() != potion.getSequence() || !recipe.getRecipe().potion().getPathway().equals(potion.getPathway())) {
            return false;
        }

        if (!itemHandler.getStackInSlot(OUTPUT_SLOT).isEmpty()) return false;
        return true;
    }
}