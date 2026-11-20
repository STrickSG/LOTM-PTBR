package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipes;
import de.jakob.lotm.gui.ModMenuTypes;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class IngredientSummonMenu extends ManufacturingMenu {
    private static final float COST = 15f;
    private static final String WATER = "water";

    private final List<String> pending = new ArrayList<>();
    private boolean initialized = false;

    public IngredientSummonMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.INGREDIENT_SUMMON_MENU.get(), containerId, inventory, false);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!initialized && player instanceof ServerPlayer) {
            initialized = true;
            refreshOptions();
        }
    }

    @Override
    public boolean searchable() {
        return true;
    }

    private static Set<String> summonable() {
        Set<String> ids = new LinkedHashSet<>();
        ids.add(WATER);
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(Tags.Items.INGOTS)) {
            ids.add(BuiltInRegistries.ITEM.getKey(holder.value()).toString());
        }
        List<String> supplementary = new ArrayList<>();
        for (PotionRecipe recipe : PotionRecipes.RECIPES) {
            for (ItemStack stack : recipe.supplementaryIngredients()) {
                if (!stack.isEmpty()) supplementary.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            }
        }
        supplementary.sort(String::compareTo);
        ids.addAll(supplementary);
        return ids;
    }

    @Override
    protected void computeOptions(List<String> options, List<Float> costs) {
        pending.clear();
        for (String id : summonable()) {
            options.add("T:" + id);
            pending.add(id);
            costs.add(COST);
        }
    }

    @Override
    protected ItemStack craft(ServerPlayer player, int option) {
        if (option >= pending.size()) return ItemStack.EMPTY;
        String id = pending.get(option);
        if (id.equals(WATER)) return PotionContents.createItemStack(Items.POTION, Potions.WATER);
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
