package de.jakob.lotm.beyonders.corruption.effect.mother;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;

import java.util.HashSet;
import java.util.Set;


//Botanomania: carry at least 5 different seeds or saplings (anywhere in your inventory)
public class MinorMotherCorruptionEffects implements CorruptionEffectProvider {
    private static final int REQUIRED_TYPES = 5;
    @Override public String getPathway() { return "mother"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    @Override
    public float sanityCapReduction(ServerPlayer player, CorruptionTier tier) {return countPlantTypes(player) >= REQUIRED_TYPES ? 0f : 0.10f;}

    private static int countPlantTypes(ServerPlayer player) {
        Set<Item> types = new HashSet<>();
        for (ItemStack stack : player.getInventory().items) addIfPlant(types, stack);
        for (ItemStack stack : player.getInventory().offhand) addIfPlant(types, stack);
        return types.size();
    }
    private static void addIfPlant(Set<Item> types, ItemStack stack) {if (!stack.isEmpty() && (stack.is(ItemTags.SAPLINGS) || stack.is(Tags.Items.SEEDS))) types.add(stack.getItem());}
}