package de.jakob.lotm.block.entity;

import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.gui.custom.ritualistic_table.RitualMenu;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class RitualisticTableBlockEntity extends BlockEntity implements MenuProvider {

    private String honorificLine1 = "";
    private String honorificLine2 = "";
    private String honorificLine3 = "";

    private static final int SLOT_COUNT = 4;

    public final ItemStackHandler itemHandler = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.getChunkSource().getLightEngine().checkBlock(worldPosition);

                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
        }
    };

    public RitualisticTableBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.RITUALISTIC_TABLE_BE.get(), pos, blockState);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.lotmcraft.ritualistic_table");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        return new RitualMenu(i, inventory, this);
    }

    public void drops() {
        if (this.level == null)
            return;

        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }

        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    public String getHonorificLine1() { return honorificLine1; }
    public String getHonorificLine2() { return honorificLine2; }
    public String getHonorificLine3() { return honorificLine3; }

    public void setHonorificLines(String line1, String line2, String line3) {
        this.honorificLine1 = line1 == null ? "" : line1;
        this.honorificLine2 = line2 == null ? "" : line2;
        this.honorificLine3 = line3 == null ? "" : line3;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    public void prepareRitual(Player player, RitualRecipe ritual) {
        Requirement[] requirements = new Requirement[SLOT_COUNT];
        requirements[0] = itemRequirement(ritual.candle(), 1, false);
        for (int i = 0; i < ritual.sacrifices().size() && i + 1 < SLOT_COUNT; i++) {
            RitualRecipe.Sacrifice sacrifice = ritual.sacrifices().get(i);
            requirements[i + 1] = "lotmcraft:beyonder_characteristic".equals(sacrifice.item())
                    ? new Requirement(RitualisticTableBlockEntity::isValidCharacteristic, sacrifice.count(), true, Component.translatable("lotm.beyonder_characteristic"))
                    : itemRequirement(sacrifice.item(), sacrifice.count(), true);
        }

        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack current = itemHandler.getStackInSlot(slot);
            if (current.isEmpty() || (requirements[slot] != null && requirements[slot].isMetBy(current))) continue;
            itemHandler.setStackInSlot(slot, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(current);
        }

        List<Component> missing = new ArrayList<>();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            Requirement requirement = requirements[slot];
            if (requirement == null || !itemHandler.getStackInSlot(slot).isEmpty()) continue;
            ItemStack taken = takeFromInventory(player, requirement);
            if (taken.isEmpty()) missing.add(requirement.name());
            else itemHandler.setStackInSlot(slot, taken);
        }
        player.getInventory().setChanged();

        List<String> lines = ritual.honorific().lines();
        setHonorificLines(lines.size() > 0 ? lines.get(0) : "", lines.size() > 1 ? lines.get(1) : "", lines.size() > 2 ? lines.get(2) : "");

        if (!missing.isEmpty()) {
            MutableComponent missingList = Component.empty();
            for (int i = 0; i < missing.size(); i++) {
                if (i > 0) missingList.append(", ");
                missingList.append(missing.get(i));
            }
            AbilityUtil.sendActionBar(player, Component.translatable("gui.lotmcraft.ritual.prepare_missing", missingList).withStyle(ChatFormatting.RED));
        }
    }

    private static Requirement itemRequirement(String itemId, int count, boolean exactCount) {
        Component name = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId)).getDescription();
        return new Requirement(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(itemId), count, exactCount,
                Component.literal(count > 1 ? count + "x " : "").append(name));
    }

    private static boolean isValidCharacteristic(ItemStack stack) {
        return stack.getItem() instanceof BeyonderCharacteristicItem characteristic
                && PotionRecipeItemHandler.selectRecipeOfPathwayAndSequence(characteristic.getPathway(), characteristic.getSequence() + 1) != null;
    }

    private static ItemStack takeFromInventory(Player player, Requirement requirement) {
        List<ItemStack> stacks = new ArrayList<>(player.getInventory().items);
        stacks.addAll(player.getInventory().offhand);
        for (ItemStack candidate : stacks) {
            if (candidate.isEmpty() || !requirement.filter().test(candidate) || candidate.getMaxStackSize() < requirement.count()) continue;
            int available = stacks.stream().filter(s -> ItemStack.isSameItemSameComponents(s, candidate)).mapToInt(ItemStack::getCount).sum();
            if (available < requirement.count()) continue;
            ItemStack result = candidate.copyWithCount(requirement.count());
            int remaining = requirement.count();
            for (ItemStack stack : stacks) {
                if (remaining == 0) break;
                if (!ItemStack.isSameItemSameComponents(stack, result)) continue;
                int taken = Math.min(remaining, stack.getCount());
                stack.shrink(taken);
                remaining -= taken;
            }
            return result;
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        pTag.put("inventory", itemHandler.serializeNBT(pRegistries));
        pTag.putString("honorific1", honorificLine1);
        pTag.putString("honorific2", honorificLine2);
        pTag.putString("honorific3", honorificLine3);
        super.saveAdditional(pTag, pRegistries);
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(pTag, pRegistries);

        CompoundTag inv = pTag.getCompound("inventory");
        if (inv.contains("Size") && inv.getInt("Size") == itemHandler.getSlots()) {
            itemHandler.deserializeNBT(pRegistries, inv);
        }

        honorificLine1 = pTag.getString("honorific1");
        honorificLine2 = pTag.getString("honorific2");
        honorificLine3 = pTag.getString("honorific3");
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

    private record Requirement(Predicate<ItemStack> filter, int count, boolean exactCount, Component name) {
        boolean isMetBy(ItemStack stack) {
            return !stack.isEmpty() && filter.test(stack) && (exactCount ? stack.getCount() == count : stack.getCount() >= count);
        }
    }
}