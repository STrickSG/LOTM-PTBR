package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.SelfSealAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.TowerOfOmniscienceAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.KnowledgeAddictionAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionResistance;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionImmunity;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionModifiers;
import de.jakob.lotm.beyonders.rituals.RitualMemory;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public final class WhiteTowerUtil {
   public static final int COLOR = 9219583;
   public static final float MAX_KNOWLEDGE = 100.0F;
   public static final float FORBIDDEN_SANITY = 0.03F;
   public static final float FORBIDDEN_CORRUPTION = 10.0F;
   public static final double WITNESS_RADIUS = 16.0;
   public static final float MAX_ANALYSIS = 100.0F;
   public static final float ANALYSIS_BASE = 10.0F;

   private WhiteTowerUtil() {
   }

   public static boolean isWhiteTower(LivingEntity entity, int maxSequence) {
      return BeyonderData.isBeyonder(entity) && "white_tower".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= maxSequence;
   }

   public static KnowledgeComponent codex(LivingEntity entity) {
      return (KnowledgeComponent)entity.getData(ModAttachments.KNOWLEDGE);
   }

   public static boolean inForm(LivingEntity entity) {
      if (!isWhiteTower(entity, 4)) {
         return false;
      } else {
         TransformationComponent transformation = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
         return transformation.isTransformed()
            && transformation.getTransformationIndex() == TransformationComponent.TransformationType.MYTHICAL_CREATURE.getIndex();
      }
   }

   public static void formLossOfControl(LivingEntity entity) {
      if (!isWhiteTower(entity, 4) || BeyonderData.getSequence(entity) <= 2 || SelfSealAbility.sealed(entity)) {
         return;
      }
      if (entity.getRandom().nextFloat() >= 0.5F) {
         return;
      }
      ((SanityComponent)entity.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(0.15F, entity);
      entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
      AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.self_seal.lost_control").withStyle(ChatFormatting.DARK_RED));
   }

   public static boolean study(LivingEntity entity, String pathway, int sequence) {
      KnowledgeComponent codex = codex(entity);
      int next = Math.max(Math.max(sequence, BeyonderData.getSequence(entity)), codex.getStudiedSequence(pathway) - 1);
      return codex.study(pathway, next);
   }

   public static boolean has(LivingEntity entity, String passiveId) {
      PassiveAbility passive = PassiveAbilityHandler.getById(passiveId);
      return passive != null && passive.shouldApplyTo(entity);
   }

   public static int pathwayColor(String pathway) {
      return BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).color() & 16777215 : 9219583;
   }

   public static List<String> pathways(PotionIngredient ingredient) {
      return ingredient.getPathways() == null
         ? List.of()
         : Arrays.stream(String.join(",", ingredient.getPathways()).split(","))
            .map(String::trim)
            .map(pathway -> "wheel".equals(pathway) ? "wheel_of_fortune" : pathway)
            .filter(BeyonderData.implementedPathways::contains)
            .distinct()
            .toList();
   }

   public static Component pathwayName(String pathway) {
      return Component.translatable("lotm.pathway." + pathway).withColor(pathwayColor(pathway));
   }

   public static String randomPathway(LivingEntity entity) {
      List<String> pathways = BeyonderData.implementedPathways;
      return pathways.get(entity.getRandom().nextInt(pathways.size()));
   }

   public static float gain(ServerPlayer player, String pathway, float amount) {
      return gain(player, pathway, amount, 10);
   }

   public static float gain(ServerPlayer player, String pathway, float amount, int sourceSequence) {
      if (isWhiteTower(player, 9) && !(amount <= 0.0F) && pathway != null && BeyonderData.pathwayInfos.containsKey(pathway)) {
         int gap = BeyonderData.getSequence(player) - sourceSequence;
         boolean forbidden = gap > 0 && !has(player, "omniscient_knowledge_ability");
         if (forbidden) {
            forbidden(player, pathway, gap);
         }

         KnowledgeComponent codex = codex(player);
         float before = codex.getKnowledge(pathway);
         float after = Math.min(100.0F, before + amount);
         if (after <= before) {
            return 0.0F;
         } else {
            codex.setKnowledge(pathway, after);
            codex.setLastGain(player.level().getGameTime());
            codex.setRestless(false);
            KnowledgeAddictionAbility.eureka(player);
            player.syncData(ModAttachments.KNOWLEDGE);
            Component value = Component.literal(String.format(Locale.ROOT, "+%.1f", after - before));
            AbilityUtil.sendActionBar(
               player,
               forbidden
                  ? Component.translatable("ability.lotmcraft.knowledge.forbidden", new Object[]{value, pathwayName(pathway)})
                     .withStyle(ChatFormatting.DARK_RED)
                  : Component.translatable("ability.lotmcraft.knowledge.gain", new Object[]{value, pathwayName(pathway)}).withColor(9219583)
            );
            return after - before;
         }
      } else {
         return 0.0F;
      }
   }

   private static void forbidden(ServerPlayer player, String pathway, int gap) {
      ((SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(Math.min(0.9F, 0.03F * gap * gap), player);
      if (gap >= 2) {
         player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100 * gap, 0));
         player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60 * gap, 0));
         if (gap >= 3) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100 * gap, gap - 3));
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.knowledge.lost_control").withStyle(ChatFormatting.DARK_RED));
            if (!CorruptionImmunity.hasImmunity(player) && !CorruptionResistance.ignores(player, pathway)) {
               float corruption = 10.0F * (gap - 2) * CorruptionModifiers.corruptionGainMultiplier(player) * CorruptionResistance.multiplier(player);
               if (!(corruption <= 0.0F)) {
                  CorruptionComponent component = CorruptionManager.get(player);
                  component.addTemporary(pathway, corruption);
                  if (component.isMeterFull()) {
                     CorruptionManager.awardPermanentTier(player);
                  } else {
                     CorruptionManager.sync(player);
                  }
               }
            }
         }
      }
   }

   public static float analyze(ServerPlayer player, String ability, String pathway, int castSequence) {
      if (isWhiteTower(player, 7) && ability != null && pathway != null && BeyonderData.pathwayInfos.containsKey(pathway)) {
         KnowledgeComponent codex = codex(player);
         float amount = 10.0F * (1.0F + codex.getKnowledge(pathway) / 50.0F);
         if (castSequence < BeyonderData.getSequence(player)) {
            amount *= 0.5F;
         }

         if (inForm(player)) {
            amount *= 3.0F;
         }

         if (TowerOfOmniscienceAbility.inside(player)) {
            amount = 100.0F;
         }

         float before = codex.getAnalysis(ability);
         float after = Math.min(100.0F, before + amount);
         int bestBefore = codex.getAnalysisSequence(ability);
         codex.observeSequence(ability, castSequence);
         if (after <= before) {
            if (codex.getAnalysisSequence(ability) < bestBefore) {
               player.syncData(ModAttachments.KNOWLEDGE);
            }

            return 0.0F;
         } else {
            codex.setAnalysis(ability, after);
            player.syncData(ModAttachments.KNOWLEDGE);
            AbilityUtil.sendActionBar(
               player,
               Component.translatable(
                     "ability.lotmcraft.analysis.gain",
                     new Object[]{
                        Component.translatable("lotmcraft." + ability).withColor(pathwayColor(pathway)),
                        Component.literal(String.format(Locale.ROOT, "%.0f%%", after))
                     }
                  )
                  .withColor(9219583)
            );
            return after - before;
         }
      } else {
         return 0.0F;
      }
   }

   public static String abilityPathway(LivingEntity user, Ability ability) {
      String own = BeyonderData.isBeyonder(user) ? BeyonderData.getPathway(user) : null;
      return own != null && ability.getRequirements().containsKey(own) ? own : ability.getRequirements().keySet().stream().sorted().findFirst().orElse(own);
   }

   public static int castSequence(LivingEntity user, Ability ability) {
      return BeyonderData.isBeyonder(user) ? BeyonderData.getSequence(user) : ability.lowestSequenceUsable();
   }

   public static void witnessRitual(ServerPlayer performer, BlockPos tablePos, ResourceLocation ritual) {
      for (ServerPlayer player : performer.serverLevel().players()) {
         if (player != performer
            && !(player.distanceToSqr(tablePos.getCenter()) > 256.0)
            && (has(player, "enhanced_memory_ability") || has(player, "mental_enhancements_tyrant_ability"))) {
            RitualMemory.memorize(player, ritual);
         }
      }
   }
}
