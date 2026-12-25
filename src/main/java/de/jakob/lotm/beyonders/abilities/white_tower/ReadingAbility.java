package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipes;
import de.jakob.lotm.beyonders.rituals.RitualBookItem;
import de.jakob.lotm.beyonders.rituals.RitualMemory;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.item.custom.BeyonderBloodItem;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public class ReadingAbility extends Ability {
   private static final Set<String> HIDDEN_MARKERS = Set.of("player", "player_off_map", "player_off_limits", "frame");

   public ReadingAbility(String id) {
      super(id, 1.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
      this.isHoldable(60, new int[0]);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 9));
   }

   @Override
   protected float getSpiritualityCost() {
      return 4.0F;
   }

   @Override
   public int getHoldTime(LivingEntity entity, int subIndex) {
      return BeyonderData.getSequence(entity) <= 8 ? 40 : 60;
   }

   private static ItemStack book(LivingEntity entity) {
      ItemStack offhand = entity.getOffhandItem();
      return offhand.isEmpty() ? entity.getMainHandItem() : offhand;
   }

   @Override
   public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      if (!book(entity).isEmpty()) {
         WhiteTowerFx.hold(entity, ticks, holdTime, 90);
         if (ticks % 20 == 0) {
            level.playSound(null, entity.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.6F, 1.1F);
         }
      }
   }

   @Override
   public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      WhiteTowerFx.endHold(entity);
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      WhiteTowerFx.endHold(entity);
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         ItemStack stack = book(player);
         if (stack.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.reading.nothing").withStyle(ChatFormatting.GRAY));
         } else {
            KnowledgeComponent codex = WhiteTowerUtil.codex(player);
            int hash = readKey(stack);
            boolean consumed = stack.getItem() instanceof BeyonderBloodItem;
            if (!consumed
               && codex.hasRead(hash)
               && stack.getItem() instanceof BeyonderCharacteristicItem characteristic
               && WhiteTowerUtil.study(player, characteristic.getPathway(), characteristic.getSequence())) {
               player.syncData(ModAttachments.KNOWLEDGE);
               WhiteTowerFx.flare(serverLevel, WhiteTowerFx.hand(player), 0.8F, 1);
               serverLevel.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
            } else if (!consumed && codex.hasRead(hash)) {
               player.sendSystemMessage(
                  Component.translatable("ability.lotmcraft.reading.already", new Object[]{stack.getHoverName()}).withStyle(ChatFormatting.GRAY)
               );
            } else if (!this.read(serverLevel, player, stack, codex)) {
               AbilityUtil.sendActionBar(
                  player, Component.translatable("ability.lotmcraft.reading.empty", new Object[]{stack.getHoverName()}).withStyle(ChatFormatting.GRAY)
               );
            } else {
               if (consumed) {
                  if (!player.hasInfiniteMaterials()) {
                     stack.shrink(1);
                  }
               } else {
                  codex.markRead(hash);
               }

               player.syncData(ModAttachments.KNOWLEDGE);
               WhiteTowerFx.flare(serverLevel, WhiteTowerFx.hand(player), 0.8F, 0);
               serverLevel.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
            }
         }
      }
   }

   private static int readKey(ItemStack stack) {
      SealedArtifactData artifact = (SealedArtifactData)stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
      if (artifact == null) {
         return ItemStack.hashItemAndComponents(stack);
      } else {
         StringBuilder key = new StringBuilder(stack.getItem().builtInRegistryHolder().key().location().toString())
            .append('|')
            .append(artifact.pathway())
            .append('|')
            .append(artifact.sequence());

         for (Ability ability : artifact.abilities()) {
            key.append('|').append(ability.getId());
         }

         return key.toString().hashCode();
      }
   }

   private boolean read(ServerLevel level, ServerPlayer player, ItemStack stack, KnowledgeComponent codex) {
      float bonus = BeyonderData.getSequence(player) <= 8 ? 1.5F : 1.0F;
      if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic) {
         WhiteTowerUtil.study(player, characteristic.getPathway(), characteristic.getSequence());
         WhiteTowerUtil.gain(player, characteristic.getPathway(), 5 * (10 - characteristic.getSequence()), characteristic.getSequence());
         return true;
      } else if (stack.getItem() instanceof BeyonderBloodItem) {
         String pathway = (String)stack.get(ModDataComponents.BLOOD_PATHWAY);
         Integer sequence = (Integer)stack.get(ModDataComponents.BLOOD_SEQUENCE);
         if (pathway != null && sequence != null) {
            WhiteTowerUtil.gain(player, pathway, 2 * (10 - sequence) * bonus, sequence);
            return true;
         } else {
            return false;
         }
      } else {
         SealedArtifactData artifact = (SealedArtifactData)stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
         if (artifact != null) {
            MutableComponent abilities = Component.empty();

            for (int i = 0; i < artifact.abilities().size(); i++) {
               if (i > 0) {
                  abilities.append(", ");
               }

               abilities.append(artifact.abilities().get(i).getName());
            }

            player.sendSystemMessage(
               Component.translatable(
                     "ability.lotmcraft.reading.artifact", new Object[]{WhiteTowerUtil.pathwayName(artifact.pathway()), artifact.sequence(), abilities}
                  )
                  .withColor(9219583)
            );
            WhiteTowerUtil.gain(player, artifact.pathway(), 5.0F, artifact.sequence());
            return true;
         } else if (stack.getItem() instanceof RitualBookItem) {
            if (RitualBookItem.getRitualId(stack) == null) {
               return false;
            } else {
               RitualMemory.memorize(player, RitualBookItem.getRitualId(stack));
               WhiteTowerUtil.gain(player, WhiteTowerUtil.randomPathway(player), 2.0F * bonus);
               return true;
            }
         } else if (stack.getItem() instanceof PotionRecipeItem recipeItem) {
            if (recipeItem.getRecipe() == null) {
               return false;
            } else {
               WhiteTowerUtil.gain(player, recipeItem.getRecipe().potion().getPathway(), 3.0F * bonus, recipeItem.getRecipe().potion().getSequence());
               return true;
            }
         } else if (stack.getItem() instanceof BeyonderPotion potion) {
            WhiteTowerUtil.gain(player, potion.getPathway(), 2.0F * bonus, potion.getSequence());
            return true;
         } else if (stack.getItem() instanceof PotionIngredient) {
            return this.readIngredient(player, stack, codex, bonus);
         } else {
            return stack.is(Items.FILLED_MAP) ? this.readMap(level, player, stack, bonus) : false;
         }
      }
   }

   private boolean readIngredient(ServerPlayer player, ItemStack stack, KnowledgeComponent codex, float bonus) {
      Set<BeyonderPotion> potions = new LinkedHashSet<>();

      for (PotionRecipe recipe : PotionRecipes.RECIPES) {
         List<ItemStack> parts = new ArrayList<>(recipe.supplementaryIngredients());
         parts.add(recipe.mainIngredient());
         if (parts.stream().anyMatch(part -> part.is(stack.getItem()))) {
            potions.add(recipe.potion());
         }
      }

      codex.identify(stack.getItem().builtInRegistryHolder().key().location().toString());
      if (potions.isEmpty()) {
         player.sendSystemMessage(Component.translatable("ability.lotmcraft.reading.ingredient_unused", new Object[]{stack.getHoverName()}).withColor(9219583));
         WhiteTowerUtil.gain(player, WhiteTowerUtil.randomPathway(player), 0.5F * bonus);
         return true;
      } else {
         MutableComponent list = Component.empty();
         int i = 0;

         for (BeyonderPotion potion : potions) {
            if (i++ > 0) {
               list.append(", ");
            }

            list.append(potion.getName(new ItemStack(potion)).copy().withColor(WhiteTowerUtil.pathwayColor(potion.getPathway())));
         }

         player.sendSystemMessage(Component.translatable("ability.lotmcraft.reading.ingredient", new Object[]{stack.getHoverName(), list}).withColor(9219583));
         WhiteTowerUtil.gain(player, potions.iterator().next().getPathway(), bonus);
         return true;
      }
   }

   private boolean readMap(ServerLevel level, ServerPlayer player, ItemStack stack, float bonus) {
      MapItemSavedData data = MapItem.getSavedData(stack, level);
      if (data == null) {
         return false;
      } else {
         int step = 1 << data.scale;
         List<Component> lines = new ArrayList<>();

         for (MapDecoration decoration : data.getDecorations()) {
            String type = decoration.type().unwrapKey().map(key -> key.location().getPath()).orElse("");
            if (!HIDDEN_MARKERS.contains(type)) {
               int x = data.centerX + decoration.x() * step / 2;
               int z = data.centerZ + decoration.y() * step / 2;
               Component name = (Component)decoration.name()
                  .orElse(Component.translatableWithFallback("ability.lotmcraft.reading.marker." + type, type.replace('_', ' ')));
               lines.add(Component.translatable("ability.lotmcraft.reading.map_marker", new Object[]{name, x, z}).withStyle(ChatFormatting.GRAY));
            }
         }

         player.sendSystemMessage(Component.translatable("ability.lotmcraft.reading.map", new Object[]{data.centerX, data.centerZ}).withColor(9219583));
         if (lines.isEmpty()) {
            player.sendSystemMessage(Component.translatable("ability.lotmcraft.reading.map_empty").withStyle(ChatFormatting.GRAY));
         }

         lines.forEach(player::sendSystemMessage);
         WhiteTowerUtil.gain(player, WhiteTowerUtil.randomPathway(player), bonus);
         return true;
      }
   }
}
