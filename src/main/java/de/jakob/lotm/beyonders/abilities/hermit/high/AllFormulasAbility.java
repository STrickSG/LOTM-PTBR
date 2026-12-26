package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.gui.custom.recipe.RecipeMenu;
import de.jakob.lotm.gui.custom.recipe.RecipeMenuProvider;
import de.jakob.lotm.item.PotionIngredient;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class AllFormulasAbility extends PassiveAbility {
   public AllFormulasAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   @SubscribeEvent
   public static void onUse(RightClickItem event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || !player.isShiftKeyDown()) {
         return;
      }
      if (!HermitUtil.atLeast(player, 0)) {
         return;
      }
      ItemStack stack = event.getItemStack();
      Item item = stack.getItem();
      String pathway = null;
      int sequence = -1;
      if (item instanceof BeyonderPotion potion) {
         pathway = potion.getPathway();
         sequence = potion.getSequence();
      } else if (item instanceof BeyonderCharacteristicItem c) {
         pathway = c.getPathway();
         sequence = c.getSequence();
      } else if (item instanceof PotionIngredient ingredient && ingredient.getPathways().length > 0) {
         String first = ingredient.getPathways()[0].split(",")[0].trim();
         pathway = "wheel".equals(first) ? "wheel_of_fortune" : first;
         sequence = ingredient.getSequence();
      }

      if (pathway == null || sequence < 0) {
         return;
      }
      PotionRecipeItem recipeItem = PotionRecipeItemHandler.selectRecipeOfPathwayAndSequence(pathway, sequence);
      if (recipeItem == null || recipeItem.getRecipe() == null) {
         HermitUtil.warn(player, "lotm.hermit.formulas.none");
         return;
      }
      PotionRecipe recipe = recipeItem.getRecipe();
      List<ItemStack> ingredients = new ArrayList<>();
      ingredients.add(recipe.supplementaryIngredient1());
      ingredients.add(recipe.supplementaryIngredient2());
      ingredients.add(recipe.supplementaryIngredient3());
      ingredients.add(recipe.supplementaryIngredient4());
      ingredients.add(recipe.mainIngredient());
      RecipeMenu.Layout layout = new RecipeMenu.Layout(pathway, sequence, true, -1);
      player.openMenu(new RecipeMenuProvider(ingredients, List.of(), layout), layout::write);
      event.setCanceled(true);
      event.setCancellationResult(InteractionResult.SUCCESS);
   }
}
