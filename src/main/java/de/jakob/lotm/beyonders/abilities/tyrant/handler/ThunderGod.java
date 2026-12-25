package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.AuthorityResistanceManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public final class ThunderGod {
   public static final List<ResourceKey<DamageType>> PUNISHMENT_TYPES = List.of(
      ModDamageTypes.LIGHTNING,
      ModDamageTypes.HOLY_BASED,
      ModDamageTypes.PURIFICATION,
      ModDamageTypes.INFORMATION_DESTRUCTION,
      ModDamageTypes.SPACE_DESTRUCTION,
      ModDamageTypes.DESTRUCTION
   );
   public static final List<ResourceKey<DamageType>> ROAR_TYPES = List.of(
      ModDamageTypes.MIND_BASED, ModDamageTypes.AWE, ModDamageTypes.HORROR, ModDamageTypes.LIGHTNING
   );
   private static final Set<String> DOUBLED_PATHWAYS = Set.of("moon", "hanged_man", "chained", "abyss", "death");
   private static final Set<String> LIGHTNING_ABILITIES = Set.of(
      "lightning_ability",
      "strong_lightning_ability",
      "thunderclap_ability",
      "heavenly_punishment_ability",
      "electromagnetic_tornado_ability",
      "roar_of_the_thunder_god_ability",
      "storm_hell_ability",
      "ocean_of_lightning_ability",
      "thunder_authority_ability",
      "lightning_storm_ability"
   );

   private ThunderGod() {
   }

   public static float boost(LivingEntity entity, Ability ability) {
      return LIGHTNING_ABILITIES.contains(ability.getId()) && "tyrant".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) == 1
         ? (float)(BeyonderData.getMultiplierForSequence(0) / BeyonderData.getMultiplierForSequence(1))
         : 1.0F;
   }

   private static boolean shadowCreature(LivingEntity target) {
      String path = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath();
      return path.contains("shadow") && !path.contains("shadowless") && !path.contains("unshadowed");
   }

   public static boolean doubled(LivingEntity target, boolean darkness) {
      if (!target.getType().is(EntityTypeTags.UNDEAD) && !target.hasEffect(ModEffects.LOOSING_CONTROL) && !HangedManUtil.data(target).isDegenerate()) {
         return (darkness ? !BeyonderData.isBeyonder(target) || !"darkness".equals(BeyonderData.getPathway(target)) : !shadowCreature(target))
            ? BeyonderData.isBeyonder(target) && DOUBLED_PATHWAYS.contains(BeyonderData.getPathway(target))
            : true;
      } else {
         return true;
      }
   }

   public static DamageSource weakest(ServerLevel level, LivingEntity caster, LivingEntity target, List<ResourceKey<DamageType>> types) {
      DamageSource best = null;
      float bestFactor = -1.0F;

      for (ResourceKey<DamageType> type : types) {
         DamageSource source = ModDamageTypes.source(level, type, caster);
         float factor = BeyonderData.isBeyonder(target)
            ? AuthorityResistanceManager.getResistance(target, source, BeyonderData.getPathway(target), BeyonderData.getSequence(target))
            : 1.0F;
         if (factor > bestFactor) {
            bestFactor = factor;
            best = source;
         }
      }

      return best;
   }

   public static void dispel(LivingEntity target) {
      target.removeEffect(MobEffects.DARKNESS);
      target.removeEffect(MobEffects.BLINDNESS);
   }

   public static void punish(ServerLevel level, LivingEntity caster, LivingEntity target, float amount) {
      DamageSource source = weakest(level, caster, target, PUNISHMENT_TYPES);
      float damage = doubled(target, false) ? amount * 2.0F : amount;
      dispel(target);
      ImmaterialForm.pierce(() -> SubstitutionHelper.bypass(target, () -> target.hurt(source, damage)));
   }
}
