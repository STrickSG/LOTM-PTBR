package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class CognizingAbility extends Ability {
   public static final String ID = "cognizing_ability";
   public static final int RANGE = 32;
   public static final float ANALYSIS_GAIN = 50.0F;
   public static final float KNOWLEDGE_GAIN = 10.0F;

   public CognizingAbility(String id) {
      super(id, 20.0F);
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
      return new HashMap<>(Map.of("white_tower", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 400.0F;
   }

   public static List<Ability> abilities(LivingEntity target) {
      return !BeyonderData.isBeyonder(target)
         ? List.of()
         : LOTMCraft.abilityHandler
            .getAbilities()
            .stream()
            .filter(ability -> !ability.getRequirements().isEmpty() && ability.hasNativeAbility(target, true))
            .toList();
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F);
         if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.deduction.no_target").withStyle(ChatFormatting.GRAY));
         } else {
            DeductionAbility.reveal(serverLevel, player, target, true);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 0.6F);
            boolean resists = BeyonderData.isBeyonder(target)
               && BeyonderData.getSequence(target) <= 2
               && BeyonderData.getSequence(target) < BeyonderData.getSequence(player);
            WhiteTowerFx.onFor(player, target, 98, 44, resists ? 1.0F : 0.0F);
            player.sendSystemMessage(Component.translatable("ability.lotmcraft.cognizing.header", new Object[]{target.getDisplayName()}).withColor(9219583));
            if (resists) {
               player.sendSystemMessage(Component.translatable("ability.lotmcraft.cognizing.resisted").withStyle(ChatFormatting.GRAY));
            } else if (!BeyonderData.isBeyonder(target)) {
               player.sendSystemMessage(Component.translatable("gui.lotmcraft.deduction.mundane").withStyle(ChatFormatting.GRAY));
            } else {
               String pathway = BeyonderData.getPathway(target);
               int sequence = BeyonderData.getSequence(target);
               float sanity = ((SanityComponent)target.getData(ModAttachments.SANITY_COMPONENT)).getSanity();
               Component digestion = target instanceof Player owner
                  ? Component.literal(String.format(Locale.ROOT, "%.0f%%", BeyonderData.getDigestionProgress(owner) * 100.0F))
                  : Component.literal("?");
               player.sendSystemMessage(
                  Component.translatable(
                        "ability.lotmcraft.cognizing.state",
                        new Object[]{WhiteTowerUtil.pathwayName(pathway), sequence, String.format(Locale.ROOT, "%.0f%%", sanity * 100.0F), digestion}
                     )
                     .withStyle(ChatFormatting.GRAY)
               );
               KnowledgeComponent codex = WhiteTowerUtil.codex(player);
               List<Ability> abilities = abilities(target);
               MutableComponent list = Component.empty();

               for (int i = 0; i < abilities.size(); i++) {
                  Ability ability = abilities.get(i);
                  if (i > 0) {
                     list.append(", ");
                  }

                  list.append(ability.getName().copy().withColor(WhiteTowerUtil.pathwayColor(pathway)));
                  codex.observeSequence(ability.getId(), sequence);
                  codex.setAnalysis(ability.getId(), Math.min(100.0F, codex.getAnalysis(ability.getId()) + 50.0F));
               }

               player.sendSystemMessage(
                  Component.translatable("ability.lotmcraft.cognizing.abilities", new Object[]{abilities.isEmpty() ? Component.literal("-") : list})
                     .withStyle(ChatFormatting.GRAY)
               );
               player.syncData(ModAttachments.KNOWLEDGE);
               WhiteTowerUtil.gain(player, pathway, 10.0F);
            }
         }
      }
   }
}
