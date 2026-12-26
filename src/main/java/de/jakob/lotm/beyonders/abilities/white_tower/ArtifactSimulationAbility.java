package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.beyonders.artifacts.ArtifactFormationHandler;
import de.jakob.lotm.beyonders.artifacts.ArtifactGenerator;
import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ArtifactSimulationAbility extends Ability {
   public static final String ID = "artifact_simulation_ability";
   public static final float MIN_KNOWLEDGE = 30.0F;
   public static final int RITUAL_TICKS = 60;

   public ArtifactSimulationAbility(String id) {
      super(id, 60.0F);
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
      return new HashMap<>(Map.of("white_tower", 5));
   }

   @Override
   protected float getSpiritualityCost() {
      return 100.0F;
   }

   public static ArtifactGenerator.Source source(Player player, ItemStack stack) {
      if (stack.getItem() instanceof BeyonderCharacteristicItem characteristic && !ArtifactInfluenceHandler.isSealed(stack)) {
         return new ArtifactGenerator.Source(characteristic.getPathway(), characteristic.getSequence());
      } else if (stack.getItem() instanceof PotionIngredient ingredient && !WhiteTowerUtil.pathways(ingredient).isEmpty()) {
         KnowledgeComponent codex = WhiteTowerUtil.codex(player);
         String best = null;

         for (String pathway : WhiteTowerUtil.pathways(ingredient)) {
            if (best == null || codex.getKnowledge(pathway) > codex.getKnowledge(best)) {
               best = pathway;
            }
         }

         return new ArtifactGenerator.Source(best, ingredient.getSequence());
      } else {
         return null;
      }
   }

   @Override
   public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
      if (!super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied)) {
         return false;
      } else if (entity instanceof ServerPlayer player) {
         ArtifactGenerator.Source source = source(player, player.getOffhandItem());
         if (source == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.artifact_simulation.no_material").withStyle(ChatFormatting.GRAY));
            return false;
         } else if (tooStrong(player, source)) {
            AbilityUtil.sendActionBar(
               player,
               Component.translatable("ability.lotmcraft.artifact_simulation.too_strong", new Object[]{source.sequence()}).withStyle(ChatFormatting.GRAY)
            );
            return false;
         } else {
            float knowledge = WhiteTowerUtil.codex(player).getKnowledge(source.pathway());
            if (knowledge < 30.0F) {
               AbilityUtil.sendActionBar(
                  player,
                  Component.translatable(
                        "ability.lotmcraft.artifact_simulation.no_knowledge",
                        new Object[]{WhiteTowerUtil.pathwayName(source.pathway()), Math.round(knowledge), Math.round(30.0F)}
                     )
                     .withStyle(ChatFormatting.GRAY)
               );
               return false;
            } else {
               return true;
            }
         }
      } else {
         return true;
      }
   }

   private static boolean tooStrong(Player player, ArtifactGenerator.Source source) {
      return source.sequence() < BeyonderData.getSequence(player);
   }

   private static Vec3 hand(LivingEntity entity) {
      return entity.getEyePosition().add(entity.getLookAngle().scale(0.7)).subtract(0.0, 0.45, 0.0);
   }

   @Override
   public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      if (ticks == 1) {
         level.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 0.8F);
      }

      WhiteTowerFx.hold(entity, ticks, holdTime, 95, 0.0F);
   }

   @Override
   public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      WhiteTowerFx.endHold(entity);
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      WhiteTowerFx.endHold(entity);
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         ItemStack stack = player.getOffhandItem();
         ArtifactGenerator.Source source = source(player, stack);
         if (source != null && !tooStrong(player, source)) {
            float knowledge = WhiteTowerUtil.codex(player).getKnowledge(source.pathway());
            ItemStack consumed = stack.copyWithCount(1);
            if (!player.hasInfiniteMaterials()) {
               stack.shrink(1);
            }

            Vec3 hand = hand(player);
            if (player.getRandom().nextFloat() * 100.0F >= knowledge) {
               WhiteTowerFx.on(player, 95, 30, 0.0F, 1.0F, 0.0F);
               serverLevel.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 0.7F);
               AbilityUtil.sendActionBar(
                  player,
                  Component.translatable("ability.lotmcraft.artifact_simulation.failed", new Object[]{consumed.getHoverName()}).withStyle(ChatFormatting.GRAY)
               );
            } else {
               ItemStack artifact = ArtifactFormationHandler.createArtifact(
                  source, List.of(), ArtifactGenerator.Method.ANVIL, ItemStack.EMPTY, List.of(consumed), new Random(player.getRandom().nextLong())
               );
               if (!player.getInventory().add(artifact)) {
                  player.drop(artifact, false);
               }

               WhiteTowerFx.on(player, 95, 36, 0.0F, 1.0F, 1.0F);
               serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
               AbilityUtil.sendActionBar(
                  player, Component.translatable("ability.lotmcraft.artifact_simulation.success", new Object[]{artifact.getHoverName()}).withColor(9219583)
               );
            }
         }
      }
   }
}
