package de.jakob.lotm.beyonders.corruption.source;

import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionExposureHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionSource;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.OptionalInt;

public record RecipeCorruptionSource(String recipePathway, int recipeSequence, CorruptionTarget mode) implements CorruptionSource {

    public static final float BASE_PER_SECOND =  1.0f;

    public RecipeCorruptionSource(String recipePathway, int recipeSequence) {
        this(recipePathway, recipeSequence, CorruptionTarget.SPECIFIC_PATHWAY);
    }

    @Override public float getBaseAmount() { return BASE_PER_SECOND; }
    @Override public CorruptionTarget getTargetMode() { return mode; }
    @Override public String getSpecificPathway() { return recipePathway; }
    @Override public String getSourcePathway() { return recipePathway; }
    @Override public OptionalInt getSourceSequence() { return OptionalInt.of(recipeSequence); }

    public static void applyForHeldRecipes(ServerPlayer player) {
        if (!BeyonderData.isBeyonder(player)) return;
        int playerSeq = BeyonderData.getSequence(player, false, true);
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof PotionRecipeItem recipeItem)) continue;
            var recipe = recipeItem.getRecipe();
            if (recipe == null || recipe.potion() == null) continue;
            int recipeSequence = recipe.potion().getSequence();
            String recipePathway = recipe.potion().getPathway();
            if (!CorruptionExposureHandler.shouldCorrupt(recipeSequence, playerSeq)) continue;
            CorruptionManager.applyCorruption(player, new RecipeCorruptionSource(recipePathway, recipeSequence),false);
        }
    }
}