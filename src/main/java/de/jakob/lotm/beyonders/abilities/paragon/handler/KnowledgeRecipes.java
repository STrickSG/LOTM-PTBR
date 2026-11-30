package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class KnowledgeRecipes {
    private record Entry(int sequence, CraftingRecipe recipe) {
    }

    private static List<Entry> recipes;

    private KnowledgeRecipes() {
    }

    private static ShapedRecipe shaped(ItemStack result, Object... spec) {
        List<String> pattern = new ArrayList<>();
        Map<Character, Ingredient> key = new HashMap<>();
        int i = 0;
        while (i < spec.length && spec[i] instanceof String row) {
            pattern.add(row);
            i++;
        }
        for (; i + 1 < spec.length; i += 2) {
            key.put((Character) spec[i], (Ingredient) spec[i + 1]);
        }
        return new ShapedRecipe("knowledge", CraftingBookCategory.MISC, ShapedRecipePattern.of(key, pattern.toArray(String[]::new)), result);
    }

    private static ShapelessRecipe shapeless(ItemStack result, Ingredient... ingredients) {
        return new ShapelessRecipe("knowledge", CraftingBookCategory.MISC, result, NonNullList.of(Ingredient.EMPTY, ingredients));
    }

    private static Ingredient of(ItemLike... items) {
        return Ingredient.of(items);
    }

    private static ItemStack stack(ItemLike item, int count) {
        return new ItemStack(item, count);
    }

    private static List<Entry> build() {
        List<Entry> list = new ArrayList<>();
        list.add(new Entry(9, shaped(stack(ModBlocks.SEALING_CASE.get(), 1), "I I", " C ", "I I", 'I', of(Items.IRON_INGOT), 'C', of(Items.CHEST))));
        list.add(new Entry(9, shaped(stack(ModBlocks.ARTIFACT_GATE.get(), 1), "B B", " D ", "B B", 'B', of(Items.STONE_BRICKS), 'D', of(Items.IRON_DOOR))));
        list.add(new Entry(9, shapeless(stack(Items.SCULK_SENSOR, 1), of(Items.DIRT), of(Items.INK_SAC), of(Items.INK_SAC))));
        list.add(new Entry(9, shaped(stack(Items.RAIL, 16), "S S", "I I", "S S", 'S', of(Items.STICK), 'I', of(Items.IRON_INGOT))));
        list.add(new Entry(9, shapeless(stack(Items.POWERED_RAIL, 6), of(Items.GOLD_INGOT), of(Items.RAIL))));
        list.add(new Entry(9, shapeless(stack(Items.DETECTOR_RAIL, 6), of(Items.STONE_PRESSURE_PLATE, Items.POLISHED_BLACKSTONE_PRESSURE_PLATE, Items.LIGHT_WEIGHTED_PRESSURE_PLATE, Items.HEAVY_WEIGHTED_PRESSURE_PLATE), of(Items.RAIL))));
        list.add(new Entry(9, shapeless(stack(Items.DETECTOR_RAIL, 6), Ingredient.of(ItemTags.WOODEN_PRESSURE_PLATES), of(Items.RAIL))));
        list.add(new Entry(9, shapeless(stack(Items.ACTIVATOR_RAIL, 6), of(Items.REDSTONE), of(Items.RAIL))));
        list.add(new Entry(9, shaped(stack(Items.MINECART, 1), "ISI", 'I', of(Items.IRON_INGOT), 'S', of(Items.STICK))));
        list.add(new Entry(9, shaped(stack(Items.ANVIL, 1), "III", " I ", "III", 'I', of(Items.IRON_INGOT))));
        list.add(new Entry(9, shapeless(stack(Items.GUNPOWDER, 1), of(Items.COAL, Items.CHARCOAL), of(Items.BONE_MEAL))));

        list.add(new Entry(8, shaped(stack(Items.WHITE_BED, 1), "SSS", "DDD", 'S', of(Items.STRING), 'D', of(Items.DIRT))));
        list.add(new Entry(8, shaped(stack(Items.FURNACE, 1), " C ", "C C", " C ", 'C', of(Items.COBBLESTONE))));
        list.add(new Entry(8, shapeless(stack(Items.COOKED_BEEF, 1), of(Items.BEEF))));
        list.add(new Entry(8, shapeless(stack(Items.COOKED_PORKCHOP, 1), of(Items.PORKCHOP))));
        list.add(new Entry(8, shapeless(stack(Items.COOKED_CHICKEN, 1), of(Items.CHICKEN))));
        list.add(new Entry(8, shapeless(stack(Items.COOKED_MUTTON, 1), of(Items.MUTTON))));
        list.add(new Entry(8, shapeless(stack(Items.COOKED_RABBIT, 1), of(Items.RABBIT))));
        list.add(new Entry(8, shapeless(stack(Items.COOKED_COD, 1), of(Items.COD))));
        list.add(new Entry(8, shapeless(stack(Items.COOKED_SALMON, 1), of(Items.SALMON))));
        list.add(new Entry(8, shapeless(stack(Items.FIRE_CHARGE, 1), of(Items.STICK), of(Items.STICK))));
        list.add(new Entry(8, shaped(stack(Items.RESPAWN_ANCHOR, 1), "OOO", "GGG", "OOO", 'O', of(Items.OBSIDIAN), 'G', of(Items.GLOWSTONE_DUST))));
        list.add(new Entry(8, shapeless(stack(Items.TORCH, 4), of(Items.STICK), of(Items.FIRE_CHARGE))));
        list.add(new Entry(8, shapeless(stack(ModItems.BANDAGE.get(), 1), of(Items.DRIED_KELP))));
        list.add(new Entry(8, shaped(stack(ModItems.SURGICAL_KIT.get(), 1), "SSS", "IPI", 'S', of(Items.STRING), 'I', of(Items.IRON_INGOT), 'P', Ingredient.of(ItemTags.PLANKS))));
        list.add(new Entry(8, shapeless(stack(ModItems.COLD_COMPRESS.get(), 2), of(Items.STRING), of(Items.ICE))));
        list.add(new Entry(8, shapeless(stack(ModItems.SPLINT.get(), 1), of(Items.STICK), of(Items.STICK), of(Items.STRING), of(Items.STRING))));
        list.add(new Entry(8, shapeless(stack(ModItems.BURN_SALVE.get(), 1), of(Items.KELP, Items.CACTUS))));
        return list;
    }

    public static List<CraftingRecipe> all() {
        if (recipes == null) recipes = build();
        List<CraftingRecipe> all = new ArrayList<>();
        for (Entry entry : recipes) all.add(entry.recipe());
        return all;
    }

    public static CraftingRecipe match(CraftingInput input, Level level, int sequence) {
        if (recipes == null) recipes = build();
        for (Entry entry : recipes) {
            if (sequence <= entry.sequence() && entry.recipe().matches(input, level)) return entry.recipe();
        }
        return null;
    }
}
