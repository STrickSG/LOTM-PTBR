package de.jakob.lotm.item.custom;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

public class FigurineInfusionRecipe extends CustomRecipe {

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, LOTMCraft.MOD_ID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FigurineInfusionRecipe>> SERIALIZER =
            SERIALIZERS.register("figurine_infusion", () -> new SimpleCraftingRecipeSerializer<>(FigurineInfusionRecipe::new));

    public FigurineInfusionRecipe(CraftingBookCategory category) {
        super(category);
    }

    private record Parts(ItemStack figurine, BeyonderCharacteristicItem characteristic) {
    }

    private static Parts parts(CraftingInput input) {
        ItemStack figurine = ItemStack.EMPTY;
        BeyonderCharacteristicItem characteristic = null;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof MetallicFigurineItem && MetallicFigurineItem.infusion(stack) == null && figurine.isEmpty()) {
                figurine = stack;
            } else if (stack.getItem() instanceof BeyonderCharacteristicItem item && characteristic == null) {
                characteristic = item;
            } else {
                return null;
            }
        }
        return figurine.isEmpty() || characteristic == null ? null : new Parts(figurine, characteristic);
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        return parts(input) != null;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
        Parts parts = parts(input);
        if (parts == null) return ItemStack.EMPTY;
        return MetallicFigurineItem.infused(parts.figurine(), parts.characteristic().getPathway(), parts.characteristic().getSequence());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }
}
