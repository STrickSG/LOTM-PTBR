package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.beyonders.abilities.moon.potion.MoonLabRecipes;
import de.jakob.lotm.beyonders.abilities.moon.potion.MoonPotions;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipes;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.BeyonderData;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class DiscernSpiritualMaterialsAbility extends Ability {
   public DiscernSpiritualMaterialsAbility(String id) {
      super(id, 1.0F);
      this.canBeUsedByNPC = false;
      this.hasOptimalDistance = false;
      this.doesNotIncreaseDigestion = true;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 6));
   }

   @Override
   protected float getSpiritualityCost() {
      return 10.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player) {
         ItemStack stack = player.getMainHandItem().isEmpty() ? player.getOffhandItem() : player.getMainHandItem();
         if (stack.isEmpty()) {
            MoonUtil.fail(player, this, "lotm.moon.discern.empty");
         } else {
            player.sendSystemMessage(Component.translatable("lotm.moon.discern.header", new Object[]{stack.getHoverName()}).withColor(-706485));
            boolean said = false;
            if (MoonBlood.isBlood(stack)) {
               said = true;
               String path = MoonBlood.pathway(stack);
               if ("none".equals(path)) {
                  line(player, Component.translatable("lotm.moon.discern.blood_mortal"));
               } else {
                  line(player, Component.translatable("lotm.moon.discern.blood", new Object[]{pathway(path), MoonBlood.sequence(stack)}));
                  if (MoonBlood.isMoonBlood(stack)) {
                     line(player, Component.translatable("lotm.moon.discern.blood_moon"));
                  }

                  line(
                     player,
                     Component.translatable(
                        "lotm.moon.discern.blood_potency",
                        new Object[]{Component.translatable("item.lotmcraft.moon_lab.potency." + MoonLabRecipes.potency(MoonBlood.sequence(stack)))}
                     )
                  );
               }
            }

            if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic) {
               said = true;
               line(player, Component.translatable("lotm.moon.discern.main", new Object[]{potions(stack, true)}));
               line(
                  player,
                  Component.translatable("lotm.moon.discern.characteristic", new Object[]{pathway(characteristic.getPathway()), characteristic.getSequence()})
               );
            } else if (stack.getItem() instanceof BeyonderPotion potion) {
               said = true;
               line(player, Component.translatable("lotm.moon.discern.potion", new Object[]{pathway(potion.getPathway()), potion.getSequence()}));
            } else if (!MoonPotions.type(stack).isEmpty()) {
               said = true;
               line(
                  player,
                  Component.translatable(
                     "lotm.moon.discern.moon_potion", new Object[]{Component.translatable("item.lotmcraft.moon_potion." + MoonPotions.type(stack))}
                  )
               );
            } else if (stack.getItem() instanceof PotionIngredient) {
               said = true;
               MutableComponent list = potions(stack, false);
               line(
                  player,
                  list.getString().isEmpty()
                     ? Component.translatable("lotm.moon.discern.ingredient_unknown")
                     : Component.translatable("lotm.moon.discern.ingredient", new Object[]{list})
               );
            } else if (!MoonBlood.isBlood(stack) && !potions(stack, false).getString().isEmpty()) {
               said = true;
               line(player, Component.translatable("lotm.moon.discern.supplementary"));
            }

            for (Component recipe : MoonLabRecipes.describeUses(stack)) {
               said = true;
               line(player, recipe);
            }

            CorruptedCharacteristics.Corruption corruption = CorruptedCharacteristics.read(stack);
            if (corruption != null) {
               said = true;
               line(
                  player,
                  Component.translatable("lotm.moon.discern.corrupted", new Object[]{pathway(corruption.pathway()), corruption.tier().name()})
                     .withStyle(ChatFormatting.RED)
               );
            } else if (stack.getItem() instanceof BeyonderCharacteristicItem) {
               line(player, Component.translatable("lotm.moon.discern.clean"));
            }

            if (!said) {
               line(player, Component.translatable("lotm.moon.discern.nothing"));
            }

            level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.4F, 1.6F);
         }
      }
   }

   private static MutableComponent potions(ItemStack stack, boolean main) {
      Set<String> seen = new LinkedHashSet<>();
      MutableComponent out = Component.empty();

      for (PotionRecipe recipe : PotionRecipes.RECIPES) {
         boolean uses = main
            ? recipe.mainIngredient().is(stack.getItem())
            : recipe.supplementaryIngredients().stream().anyMatch(s -> !s.isEmpty() && s.is(stack.getItem()));
         if (uses) {
            BeyonderPotion potion = recipe.potion();
            if (seen.add(potion.getPathway() + potion.getSequence())) {
               if (!out.getString().isEmpty()) {
                  out.append(", ");
               }

               out.append(new ItemStack(potion).getHoverName());
            }
         }
      }

      return out;
   }

   private static Component pathway(String path) {
      return BeyonderData.pathwayInfos.containsKey(path) ? Component.translatable("lotm.pathway." + path) : Component.literal(path);
   }

   private static void line(ServerPlayer player, Component text) {
      player.sendSystemMessage(Component.literal(" - ").withColor(-706485).append(text.copy().withStyle(ChatFormatting.GRAY)));
   }
}
