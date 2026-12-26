package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipes;
import de.jakob.lotm.item.custom.UniquenessItem;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public class CreationAbility extends Ability {
   public static final String ID = "creation_ability";

   public CreationAbility(String id) {
      super(id, 5.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   public static float cost(ItemStack stack) {
      return switch (stack.getRarity()) {
         case COMMON -> 50.0F;
         case UNCOMMON -> 200.0F;
         case RARE -> 600.0F;
         case EPIC -> 2000.0F;
         default -> throw new MatchException(null, null);
      };
   }

   private static List<String> pathways(ItemStack stack) {
      List<String> pathways = new ArrayList<>();

      for (PotionRecipe recipe : PotionRecipes.RECIPES) {
         List<ItemStack> parts = new ArrayList<>(recipe.supplementaryIngredients());
         parts.add(recipe.mainIngredient());
         if (parts.stream().anyMatch(part -> part.is(stack.getItem())) && !pathways.contains(recipe.potion().getPathway())) {
            pathways.add(recipe.potion().getPathway());
         }
      }

      return pathways;
   }

   private static Component forbidden(ServerPlayer player, ItemStack stack) {
      if (!(stack.getItem() instanceof BeyonderCharacteristicItem)
         && !(stack.getItem() instanceof UniquenessItem)
         && !(stack.getItem() instanceof SealedArtifactItem)
         && !(stack.getItem() instanceof BeyonderPotion)
         && !(stack.getItem() instanceof BundleItem)
         && !(stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock)) {
         String id = stack.getItem().builtInRegistryHolder().key().location().toString();
         if (!id.startsWith("lotmcraft:")) {
            return null;
         } else {
            KnowledgeComponent codex = WhiteTowerUtil.codex(player);
            if (!codex.identified(id)) {
               return Component.translatable("ability.lotmcraft.creation.unknown", new Object[]{stack.getHoverName()});
            } else {
               for (String pathway : pathways(stack)) {
                  if (codex.getKnowledge(pathway) < 100.0F) {
                     return Component.translatable(
                        "ability.lotmcraft.creation.knowledge", new Object[]{stack.getHoverName(), WhiteTowerUtil.pathwayName(pathway)}
                     );
                  }
               }

               return null;
            }
         }
      } else {
         return Component.translatable("ability.lotmcraft.creation.forbidden", new Object[]{stack.getHoverName()});
      }
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         ItemStack template = player.getOffhandItem();
         if (template.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.creation.no_template").withStyle(ChatFormatting.GRAY));
         } else {
            Component error = forbidden(player, template);
            if (error != null) {
               AbilityUtil.sendActionBar(player, error.copy().withStyle(ChatFormatting.GRAY));
            } else {
               float cost = cost(template) * BeyonderData.getSpiritualityCostMultiplier();
               if (!player.hasInfiniteMaterials()) {
                  if (BeyonderData.getSpirituality(player) < cost) {
                     AbilityUtil.sendActionBar(
                        player,
                        Component.translatable("ability.lotmcraft.mystic_arts.no_spirituality", new Object[]{Math.round(cost)}).withStyle(ChatFormatting.GRAY)
                     );
                     return;
                  }

                  BeyonderData.reduceSpirituality(player, cost);
               }

               ItemStack created = template.copyWithCount(1);
               if (!player.getInventory().add(created)) {
                  player.drop(created, false);
               }

               WhiteTowerFx.on(player, 110, 40, BuiltInRegistries.ITEM.getId(template.getItem()));
               serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.5F);
               AbilityUtil.sendActionBar(
                  player, Component.translatable("ability.lotmcraft.creation.created", new Object[]{template.getHoverName()}).withColor(9219583)
               );
            }
         }
      }
   }
}
