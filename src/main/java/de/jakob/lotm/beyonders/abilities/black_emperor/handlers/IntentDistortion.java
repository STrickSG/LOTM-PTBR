package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.TriggerBase;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.TriggerEnum;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.TriggerHelper;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.context.TriggerContextEnum;
import de.jakob.lotm.events.custom.TargetEntityEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class IntentDistortion {
   private static final Map<UUID, Long> WINDOW = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> CHARGES = new ConcurrentHashMap<>();
   private static final int WINDOW_TICKS = 40;

   private IntentDistortion() {
   }

   public static void empower(ServerPlayer emperor) {
      CHARGES.put(emperor.getUUID(), 1);
      WINDOW.put(emperor.getUUID(), emperor.serverLevel().getGameTime() + 100L);
   }

   public static void clear() {
      WINDOW.clear();
      CHARGES.clear();
   }

   public static boolean distorts(LivingEntity emperor, LivingEntity user) {
      if (emperor == null || user == null || emperor == user) {
         return false;
      } else if (emperor.level().isClientSide()) {
         return false;
      } else if (!BeyonderData.isBeyonder(emperor) || !BeyonderData.isBeyonder(user)) {
         return false;
      } else if (AllyUtil.areAllies(emperor, user)) {
         return false;
      } else if (AuthoritySupport.resists(emperor, user)) {
         return false;
      } else if (ErrorUtil.hasPassive(emperor, "redefine_target_ability")) {
         return true;
      } else {
         Integer uses = CHARGES.get(emperor.getUUID());
         if (uses != null && uses > 0) {
            Long until = WINDOW.get(emperor.getUUID());
            if (until != null && emperor.level().getGameTime() < until) {
               if (uses > 1) {
                  CHARGES.put(emperor.getUUID(), uses - 1);
               } else {
                  CHARGES.remove(emperor.getUUID());
                  WINDOW.remove(emperor.getUUID());
               }

               return true;
            } else {
               CHARGES.remove(emperor.getUUID());
               WINDOW.remove(emperor.getUUID());
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public static <T> T wrong(List<T> options, T intended, RandomSource random) {
      if (options != null && options.size() >= 2) {
         List<T> others = new ArrayList<>(options);
         others.remove(intended);
         return others.isEmpty() ? intended : others.get(random.nextInt(others.size()));
      } else {
         return intended;
      }
   }

   public static int wrongIndex(int size, int intended, RandomSource random) {
      if (size < 2) {
         return intended;
      } else {
         int pick = random.nextInt(size - 1);
         return pick >= intended ? pick + 1 : pick;
      }
   }

   public static TriggerBase wrongCue(TriggerBase trigger, Provider provider, RandomSource random) {
      TriggerEnum intended = trigger.getType();
      TriggerContextEnum context = TriggerHelper.getContextType(intended);
      List<TriggerEnum> same = new ArrayList<>();

      for (TriggerEnum type : TriggerEnum.values()) {
         if (type != intended && TriggerHelper.getContextType(type) == context) {
            same.add(type);
         }
      }

      if (same.isEmpty()) {
         return trigger;
      } else {
         TriggerEnum wrong = same.get(random.nextInt(same.size()));
         CompoundTag tag = trigger.toNBT(provider);
         wrong.toNBT(tag, "trigger_type");
         return TriggerBase.load(wrong, tag, provider);
      }
   }

   public static String wrongPathway(LivingEntity emperor, Random random) {
      List<String> others = new ArrayList<>(BeyonderData.pathways);
      others.remove(BeyonderData.getPathway(emperor));
      return others.isEmpty() ? null : others.get(random.nextInt(others.size()));
   }

   public static Ability wrongAbility(LivingEntity emperor, int sequence, Random random) {
      List<String> others = new ArrayList<>(BeyonderData.pathways);
      others.remove(BeyonderData.getPathway(emperor));
      if (others.isEmpty()) {
         return null;
      } else {
         for (int attempt = 0; attempt < 8; attempt++) {
            String pathway = others.get(random.nextInt(others.size()));
            List<Ability> pool = new ArrayList<>(LOTMCraft.abilityHandler.getByPathwayAndSequence(pathway, sequence));
            pool.removeIf(ability -> ability.cannotBeStolen);
            if (!pool.isEmpty()) {
               return pool.get(random.nextInt(pool.size()));
            }
         }

         return null;
      }
   }

   public static LivingEntity emperorNear(ServerLevel level, Vec3 center, double radius) {
      for (LivingEntity entity : AbilityUtil.getNearbyEntities(null, level, center, radius, false, true)) {
         if (ErrorUtil.hasPassive(entity, "redefine_target_ability")) {
            return entity;
         }
      }

      return null;
   }

   public static void feedback(LivingEntity emperor, LivingEntity user) {
      if (emperor.level() instanceof ServerLevel level) {
         if (user != null) {
            FxHandler.playAtHead(level, "intent_distorted", user);
         }

         if (emperor instanceof ServerPlayer player) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.your_intent_was_redefined");
         }

         if (user instanceof ServerPlayer player) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.intent_was_redefined");
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onTarget(TargetEntityEvent event) {
      LivingEntity emperor = event.getTargetEntity();
      LivingEntity user = event.getSourceEntity();
      if (emperor == null || user == null) {
         return;
      }
      if (!(emperor.level() instanceof ServerLevel level)) {
         return;
      }
      if (distorts(emperor, user)) {
         WINDOW.put(emperor.getUUID(), level.getGameTime() + 40L);
      }
   }

   @SubscribeEvent
   public static void onEffect(Applicable event) {
      LivingEntity emperor = event.getEntity();
      if (!(emperor.level() instanceof ServerLevel level)) {
         return;
      }
      Long until = WINDOW.get(emperor.getUUID());
      if (until == null || level.getGameTime() >= until) {
         return;
      }
      if (!ErrorUtil.hasPassive(emperor, "redefine_target_ability")) {
         return;
      }
      MobEffectInstance instance = event.getEffectInstance();
      if (((MobEffect)instance.getEffect().value()).getCategory() == MobEffectCategory.HARMFUL) {
         MobEffect wrong = wrongEffect((MobEffect)instance.getEffect().value(), level.random);
         if (wrong != null) {
            WINDOW.remove(emperor.getUUID());
            event.setResult(Result.DO_NOT_APPLY);
            emperor.addEffect(
               new MobEffectInstance(
                  BuiltInRegistries.MOB_EFFECT.wrapAsHolder(wrong),
                  instance.getDuration(),
                  instance.getAmplifier(),
                  instance.isAmbient(),
                  instance.isVisible(),
                  instance.showIcon()
               )
            );
            feedback(emperor, null);
         }
      }
   }

   private static MobEffect wrongEffect(MobEffect intended, RandomSource random) {
      List<MobEffect> harmful = new ArrayList<>();

      for (MobEffect effect : BuiltInRegistries.MOB_EFFECT) {
         if (effect != intended && effect.getCategory() == MobEffectCategory.HARMFUL && !effect.isInstantenous()) {
            harmful.add(effect);
         }
      }

      return harmful.isEmpty() ? null : harmful.get(random.nextInt(harmful.size()));
   }
}
