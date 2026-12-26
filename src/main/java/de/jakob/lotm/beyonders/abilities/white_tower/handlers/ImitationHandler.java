package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.CopiedAbilityComponent;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.TowerOfOmniscienceAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.WhiteTowerExploitAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.CopiedAbilityHelper;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ImitationHandler {
   public static final String COPY_TYPE = "imitation";
   public static final String MISFIRE_FX = "ability_misfire";
   private static final Map<UUID, Float> ART_FACTOR = new HashMap<>();

   private ImitationHandler() {
   }

   public static boolean imitable(Ability ability) {
      return ability != null && ability.canBeCopied && ability.canBeImitated && !ability.getId().contains("authority") && !ability.getRequirements().isEmpty();
   }

   public static boolean imitable(PassiveAbility passive) {
      return passive != null
         && passive.canBeImitated
         && !(passive instanceof PhysicalEnhancementsAbility)
         && !passive.getRequirements().isEmpty()
         && !passive.getRequirements().containsKey("white_tower")
         && !passive.getId().contains("authority");
   }

   public static String pathwayOf(Ability ability) {
      return ability.getRequirements().keySet().stream().sorted().findFirst().orElse(null);
   }

   public static String pathwayOf(PassiveAbility passive) {
      return passive.getRequirements().keySet().stream().sorted().findFirst().orElse(null);
   }

   public static boolean learned(LivingEntity entity, String abilityId) {
      CopiedAbilityComponent component = (CopiedAbilityComponent)entity.getData(ModAttachments.COPIED_ABILITY_COMPONENT);

      for (CopiedAbilityComponent.CopiedAbilityData data : component.getAbilities()) {
         if (data.abilityId().equals(abilityId) && "imitation".equals(data.copyType())) {
            return true;
         }
      }

      return false;
   }

   public static boolean imitates(LivingEntity entity, Ability ability) {
      return entity instanceof Player && learned(entity, ability.getId()) && !ability.hasNativeAbility(entity, true);
   }

   public static int sequence(LivingEntity entity, Ability ability) {
      KnowledgeComponent codex = WhiteTowerUtil.codex(entity);
      int sequence = codex.getAnalysis().containsKey(ability.getId()) ? codex.getAnalysisSequence(ability.getId()) : ability.lowestSequenceUsable();
      return Math.max(sequence, highestImitable(pathwayOf(ability)));
   }

   public static int highestImitable(String pathway) {
      if (pathway == null) {
         return 0;
      } else {
         return switch (pathway) {
            case "fool", "door", "visionary", "twilight_giant", "demoness", "paragon", "mother", "chained" -> 2;
            case "error", "sun", "tyrant", "hanged_man", "darkness", "death", "red_priest", "hermit", "wheel_of_fortune", "moon", "abyss", "black_emperor", "justiciar" -> 3;
            default -> 0;
         };
      }
   }

   public static int cap(int sequence) {
      return switch (sequence) {
         case 5 -> 60;
         case 4 -> 80;
         case 3 -> 85;
         case 2 -> 90;
         case 0, 1 -> 100;
         default -> 50;
      };
   }

   public static float potency(LivingEntity entity, String pathway) {
      int sequence = BeyonderData.getSequence(entity);
      float knowledge = pathway == null ? 0.0F : WhiteTowerUtil.codex(entity).getKnowledge(pathway);
      if (TowerOfOmniscienceAbility.inside(entity)) {
         return 1.2F;
      } else if (sequence == 0 && knowledge >= 100.0F) {
         return 1.2F;
      } else if (sequence <= 1) {
         return 1.0F;
      } else {
         int base = knowledge < 40.0F ? 20 : (knowledge <= 70.0F ? 35 : 50);
         return Math.min(cap(sequence), base + 15 * Math.max(0, 6 - sequence)) / 100.0F;
      }
   }

   public static float potency(LivingEntity entity, Ability ability) {
      if (entity == null || !imitates(entity, ability)) {
         return 1.0F;
      }
      return potency(entity, pathwayOf(ability)) * ART_FACTOR.getOrDefault(entity.getUUID(), 1.0F);
   }

   public static float failureChance(LivingEntity entity, Ability ability) {
      int casterSequence = BeyonderData.getSequence(entity);
      int gap = Math.max(0, casterSequence - sequence(entity, ability));

      float chance = switch (casterSequence) {
         case 5 -> 0.05F + 0.08F * gap;
         case 4 -> 0.03F + 0.06F * gap;
         case 3 -> 0.03F + 0.05F * gap;
         case 2 -> 0.02F + 0.04F * gap;
         case 0, 1 -> 0.0F;
         default -> 0.05F + 0.1F * gap;
      };
      if (WhiteTowerUtil.inForm(entity)) {
         chance *= 0.5F;
      }

      return Math.min(1.0F, chance);
   }

   public static void castFromArt(ServerLevel level, LivingEntity entity, Ability ability, float factor) {
      ART_FACTOR.put(entity.getUUID(), factor);

      try {
         ability.useAbility(level, entity, false, true, true, true);
      } finally {
         ART_FACTOR.remove(entity.getUUID());
      }
   }

   public static boolean intercept(ServerLevel level, LivingEntity entity, Ability ability) {
      if (!imitates(entity, ability)) {
         return false;
      } else {
         int sequence = sequence(entity, ability);
         if (!WhiteTowerExploitAbility.guaranteed(entity) && entity.getRandom().nextFloat() < failureChance(entity, ability)) {
            Ability mutation = entity.getRandom().nextBoolean() ? mutation(entity, ability) : null;
            if (mutation != null) {
               message(entity, Component.translatable("ability.lotmcraft.imitation.mutated", new Object[]{ability.getName(), mutation.getName()}));
               FxHandler.playOnBody(level, "ability_misfire", entity);
               mutation.useAbility(level, entity, true, false, true, true);
            } else {
               fizzle(level, entity, ability, sequence);
            }

            return true;
         } else {
            ability.artifactScalingMap.put(entity.getUUID(), sequence);
            WhiteTowerFx.flare(level, WhiteTowerFx.chest(entity), 0.7F, 0);
            return false;
         }
      }
   }

   private static void fizzle(ServerLevel level, LivingEntity entity, Ability ability, int sequence) {
      BeyonderData.reduceSpirituality(entity, ability.getInflatedSpiritualityCost(entity, level, sequence));
      AbilityCooldownComponent cooldowns = (AbilityCooldownComponent)entity.getData(ModAttachments.COOLDOWN_COMPONENT);
      cooldowns.setCooldown(ability.getId(), ability.getCooldown(sequence));
      AbilityCooldownComponent.syncToClient(entity);
      FxHandler.playOnBody(level, "ability_misfire", entity);
      message(entity, Component.translatable("ability.lotmcraft.imitation.fizzled", new Object[]{ability.getName()}));
   }

   private static Ability mutation(LivingEntity entity, Ability ability) {
      String pathway = pathwayOf(ability);
      if (pathway == null) {
         return null;
      } else {
         int required = ability.getRequirements().get(pathway);
         List<Ability> options = new ArrayList<>();

         for (Ability other : LOTMCraft.abilityHandler.getAbilities()) {
            if (other == ability || !imitable(other) || other.hasHold()) {
               continue;
            }
            Integer otherRequired = other.getRequirements().get(pathway);
            if (otherRequired != null && otherRequired > required) {
               options.add(other);
            }
         }

         return options.isEmpty() ? null : options.get(entity.getRandom().nextInt(options.size()));
      }
   }

   private static void message(LivingEntity entity, Component text) {
      if (entity instanceof ServerPlayer player) {
         AbilityUtil.sendActionBar(player, text.copy().withStyle(ChatFormatting.GRAY));
      }
   }

   public static boolean canImitate(LivingEntity entity, Ability ability) {
      return WhiteTowerUtil.isWhiteTower(entity, 6) && imitable(ability) && WhiteTowerUtil.codex(entity).getAnalysis(ability.getId()) >= 100.0F;
   }

   public static boolean toggleLearned(ServerPlayer player, Ability ability) {
      if (learned(player, ability.getId())) {
         CopiedAbilityComponent component = (CopiedAbilityComponent)player.getData(ModAttachments.COPIED_ABILITY_COMPONENT);
         component.getAbilities().removeIf(data -> data.abilityId().equals(ability.getId()) && "imitation".equals(data.copyType()));
         ability.artifactScalingMap.remove(player.getUUID());
         CopiedAbilityHelper.syncToClient(player);
         return false;
      } else if (!canImitate(player, ability)) {
         return false;
      } else {
         CopiedAbilityHelper.addAbility(player, new CopiedAbilityComponent.CopiedAbilityData(ability.getId(), "imitation", -1, null));
         return true;
      }
   }

   public static boolean canImitate(LivingEntity entity, PassiveAbility passive) {
      if (!WhiteTowerUtil.isWhiteTower(entity, 6) || !imitable(passive)) {
         return false;
      }
      KnowledgeComponent codex = WhiteTowerUtil.codex(entity);

      for (Entry<String, Integer> requirement : passive.getRequirements().entrySet()) {
         if (codex.hasStudied(requirement.getKey())
            && requirement.getValue() >= Math.max(codex.getStudiedSequence(requirement.getKey()), BeyonderData.getSequence(entity))) {
            return true;
         }
      }

      return false;
   }

   public static boolean grantsPassive(LivingEntity entity, PassiveAbility passive) {
      return entity instanceof Player && WhiteTowerUtil.codex(entity).isImitatingPassive(passive.getId()) && canImitate(entity, passive);
   }

   public static float passiveDrain(LivingEntity entity, PassiveAbility passive) {
      int required = passive.getRequirements().values().stream().max(Integer::compareTo).orElse(9);
      int gap = BeyonderData.getSequence(entity) - required;
      float factor = gap > 0 ? 1.0F + 0.5F * gap : 1.0F / (1 - gap);
      return (1.0F + 0.5F * Math.max(0, 9 - required)) * factor;
   }

   public static void setPassive(ServerPlayer player, PassiveAbility passive, boolean active) {
      KnowledgeComponent codex = WhiteTowerUtil.codex(player);
      if (active && !canImitate(player, passive)) {
         return;
      }
      if (codex.isImitatingPassive(passive.getId()) == active) {
         return;
      }
      codex.setImitatingPassive(passive.getId(), active);
      passive.invalidateCache(player);
      if (active) {
         passive.onPassiveAbilityGained(player, player.serverLevel());
         WhiteTowerFx.flare(player.serverLevel(), WhiteTowerFx.chest(player), 0.7F, 0);
      } else if (!passive.shouldApplyTo(player)) {
         passive.onPassiveAbilityRemoved(player, player.serverLevel());
      }

      player.syncData(ModAttachments.KNOWLEDGE);
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
         return;
      }
      KnowledgeComponent codex = WhiteTowerUtil.codex(player);
      if (codex.getImitatedPassives().isEmpty()) {
         return;
      }
      float drain = 0.0F;
      List<PassiveAbility> active = new ArrayList<>();

      for (String id : codex.getImitatedPassives()) {
         PassiveAbility passive = PassiveAbilityHandler.getById(id);
         if (passive == null) {
            continue;
         }
         active.add(passive);
         drain += passiveDrain(player, passive);
      }

      boolean allowed = WhiteTowerUtil.isWhiteTower(player, 6);
      if (allowed && (player.hasInfiniteMaterials() || BeyonderData.getSpirituality(player) > drain)) {
         if (!player.hasInfiniteMaterials()) {
            BeyonderData.reduceSpirituality(player, drain);
         }
         return;
      }
      for (PassiveAbility passive : active) {
         setPassive(player, passive, false);
      }

      for (String id : new ArrayList<>(codex.getImitatedPassives())) {
         codex.setImitatingPassive(id, false);
      }

      player.syncData(ModAttachments.KNOWLEDGE);
      message(player, Component.translatable("ability.lotmcraft.imitation.passives_lost"));
   }
}
