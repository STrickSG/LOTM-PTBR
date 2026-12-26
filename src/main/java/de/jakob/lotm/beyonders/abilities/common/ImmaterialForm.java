package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DreamMazeData;
import de.jakob.lotm.beyonders.abilities.black_emperor.DistortionSpaceAbility;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.darkness.handlers.NightmareWorld;
import de.jakob.lotm.beyonders.abilities.demoness.common.FrostSeal;
import de.jakob.lotm.beyonders.abilities.demoness.common.PetrifyStacks;
import de.jakob.lotm.beyonders.abilities.justiciar.ImprisonAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.MathMaze;
import de.jakob.lotm.beyonders.abilities.paragon.handler.StorytellingHandler;
import de.jakob.lotm.beyonders.permanentWounds.InjuryType;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.DreamMazeEventHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ImmaterialForm {
   private static final Map<UUID, ImmaterialForm.State> FORMS = new ConcurrentHashMap<>();
   private static final ThreadLocal<Boolean> PIERCING = ThreadLocal.withInitial(() -> false);
   private static final ThreadLocal<Boolean> HALVING = ThreadLocal.withInitial(() -> false);
   private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "immaterial_form_speed");
   private static final double SPEED_BONUS = 1.0;
   private static final float MENTAL_FACTOR = 0.5F;
   private static final float INFORMATION_FACTOR = 2.0F;
   private static final int PHASE_COOLDOWN = 10;
   private static final int MAX_PHASE = 2;
   private static final String PHASE_KEY = "lotm_immaterial_phase";
   private static final List<ResourceKey<DamageType>> STRUCTURE_BREAKERS = List.of(
      ModDamageTypes.INFORMATION_DESTRUCTION,
      ModDamageTypes.SPACE_DESTRUCTION,
      ModDamageTypes.CORROSION,
      ModDamageTypes.CORRUPTION,
      ModDamageTypes.DEGENERATION,
      ModDamageTypes.LIFE_DEPRIVATION,
      ModDamageTypes.RETURN_TO_EARTH
   );
   private static final Set<String> INFORMATION_PATHWAYS = Set.of("hermit", "paragon");
   private static final List<Holder<MobEffect>> CLEANSED = List.of(
      MobEffects.POISON,
      MobEffects.WITHER,
      MobEffects.MOVEMENT_SLOWDOWN,
      MobEffects.BLINDNESS,
      MobEffects.DARKNESS,
      ModEffects.PETRIFICATION,
      ModEffects.PETRIFYING,
      ModEffects.FROST_SEALED,
      ModEffects.MUTATED,
      ModEffects.GESTATION
   );
   private static final List<Holder<MobEffect>> MENTAL_CONTROL = List.of(ModEffects.ASLEEP, ModEffects.FEAR, ModEffects.LOOSING_CONTROL);

   private ImmaterialForm() {
   }

   public static void enter(LivingEntity entity, ImmaterialForm.Form form, String ability) {
      FORMS.put(entity.getUUID(), new ImmaterialForm.State(form, ability));
      if (!entity.level().isClientSide) {
         if (form.full()) {
            reform(entity);
         }

         release(entity, form);
      }
   }

   public static void exit(LivingEntity entity) {
      ImmaterialForm.State state = FORMS.remove(entity.getUUID());
      if (state != null) {
         AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
         if (speed != null) {
            speed.removeModifier(SPEED_ID);
         }
      }
   }

   public static void exit(LivingEntity entity, String ability) {
      ImmaterialForm.State state = FORMS.get(entity.getUUID());
      if (state != null && state.ability().equals(ability)) {
         exit(entity);
      }
   }

   public static ImmaterialForm.Form form(LivingEntity entity) {
      ImmaterialForm.State state = FORMS.get(entity.getUUID());
      return state == null ? null : state.form();
   }

   public static boolean inForm(LivingEntity entity) {
      ImmaterialForm.Form form = form(entity);
      return form != null && form.full();
   }

   public static boolean escapes(LivingEntity entity) {
      return form(entity) != null;
   }

   public static boolean informational(LivingEntity entity) {
      ImmaterialForm.Form form = form(entity);
      return form != null && form.informational();
   }

   public static boolean errorVulnerable(LivingEntity entity) {
      return informational(entity);
   }

   public static void pierce(Runnable damage) {
      boolean previous = PIERCING.get();
      PIERCING.set(true);

      try {
         damage.run();
      } finally {
         PIERCING.set(previous);
      }
   }

   public static void forceOut(ServerLevel level, LivingEntity entity) {
      ImmaterialForm.State state = FORMS.get(entity.getUUID());
      if (state != null) {
         if (LOTMCraft.abilityHandler.getById(state.ability()) instanceof ToggleAbility toggle) {
            toggle.forceCancel(level, entity);
         }

         exit(entity);
         AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.immaterial_form.forced_out").withColor(-8410881));
      }
   }

   private static void reform(LivingEntity entity) {
      if (entity instanceof ServerPlayer player && Wounds.enabled(player.level())) {
         Wounds.update(player, wounds -> {
            wounds.injuries().removeIf(injury -> InjuryType.SEVERED.id().equals(injury.type()));
            float total = 0.0F;
            float shares = 0.0F;

            for (WoundData.BodyPart part : WoundData.BodyPart.values()) {
               total += wounds.health(part) * part.share;
               shares += part.share;
            }

            float average = total / shares;

            for (WoundData.BodyPart part : WoundData.BodyPart.values()) {
               wounds.setHealth(part, average);
            }

            wounds.clampHealth();
         });
      }
   }

   private static void release(LivingEntity entity, ImmaterialForm.Form form) {
      FrostSeal.release(entity, false);
      if (form.full()) {
         for (Holder<MobEffect> effect : CLEANSED) {
            if (entity.hasEffect(effect)) {
               entity.removeEffect(effect);
            }
         }

         PetrifyStacks.clear(entity);
         ImprisonAbility.releaseTarget(entity.getUUID());
         if (form.informational()) {
            escapeDimensions(entity);
         }
      }
   }

   private static void escapeDimensions(LivingEntity entity) {
      NightmareWorld.escape(entity);
      DistortionSpaceAbility.escape(entity);
      if (entity instanceof ServerPlayer player) {
         MathMaze.free(player);
         StorytellingHandler.escape(player);
         DreamMazeData data = DreamMazeData.get(player.server);
         if (data.isOccupant(player.getUUID())) {
            DreamMazeEventHandler.ejectPlayer(player, player.server, data);
         }
      }
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (!FORMS.isEmpty() && event.getEntity() instanceof LivingEntity entity && !entity.level().isClientSide) {
         ImmaterialForm.State state = FORMS.get(entity.getUUID());
         if (state != null) {
            if (!entity.isAlive()) {
               exit(entity);
            } else {
               ImmaterialForm.Form form = state.form();
               if (form.full()) {
                  AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
                  if (speed != null && speed.getModifier(SPEED_ID) == null) {
                     speed.addTransientModifier(new AttributeModifier(SPEED_ID, 1.0, Operation.ADD_MULTIPLIED_BASE));
                  }

                  if (entity instanceof Player player) {
                     player.setDeltaMovement(Vec3.ZERO);
                     player.hurtMarked = false;
                     phase(player);
                  }
               }

               if (entity.tickCount % 5 == 0) {
                  release(entity, form);
               }
            }
         }
      }
   }

   private static void phase(Player player) {
      if (player.horizontalCollision) {
         long now = player.level().getGameTime();
         if (now >= player.getPersistentData().getLong("lotm_immaterial_phase")) {
            Vec3 look = player.getLookAngle();
            Vec3 direction = new Vec3(look.x, 0.0, look.z);
            if (!(direction.lengthSqr() < 1.0E-4)) {
               direction = direction.normalize();
               Level level = player.level();
               Vec3 feet = player.position();
               if (!free(level, BlockPos.containing(feet.add(direction)))) {
                  for (int distance = 2; distance <= 3; distance++) {
                     BlockPos target = BlockPos.containing(feet.add(direction.scale(distance)));
                     if (free(level, target)) {
                        player.teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
                        player.getPersistentData().putLong("lotm_immaterial_phase", now + 10L);
                        return;
                     }
                  }

                  player.getPersistentData().putLong("lotm_immaterial_phase", now + 10L);
               }
            }
         }
      }
   }

   private static boolean free(Level level, BlockPos pos) {
      return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
         && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity entity = event.getEntity();
      ImmaterialForm.State state = FORMS.get(entity.getUUID());
      if (state != null && state.form().full() && !PIERCING.get()) {
         DamageSource source = event.getSource();
         if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            ImmaterialForm.Form form = state.form();
            if (form != ImmaterialForm.Form.CONCEPTUALIZATION) {
               for (ResourceKey<DamageType> type : STRUCTURE_BREAKERS) {
                  if (source.is(type)) {
                     if (type == ModDamageTypes.INFORMATION_DESTRUCTION) {
                        event.setAmount(event.getAmount() * 2.0F);
                     }

                     return;
                  }
               }

               if (source.getEntity() instanceof LivingEntity attacker && INFORMATION_PATHWAYS.contains(BeyonderData.getPathway(attacker))) {
                  return;
               }
            }

            if (!source.is(ModDamageTypes.SOUL)) {
               if (source.is(ModDamageTypes.MIND)) {
                  event.setAmount(event.getAmount() * 0.5F);
               } else {
                  event.setCanceled(true);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      ImmaterialForm.State state = FORMS.get(event.getEntity().getUUID());
      if (state == null || !state.form().sealsAbilities()) {
         return;
      }
      if (!event.getAbility().getId().equals(state.ability())) {
         event.setCanceled(true);
         AbilityUtil.sendActionBar(event.getEntity(), Component.translatable("ability.lotmcraft.immaterial_form.sealed").withColor(-8410881));
      }
   }

   @SubscribeEvent
   public static void onEffectApplicable(Applicable event) {
      if (!HALVING.get() && inForm(event.getEntity())) {
         MobEffectInstance instance = event.getEffectInstance();
         if (instance != null && MENTAL_CONTROL.contains(instance.getEffect()) && instance.getDuration() > 1) {
            event.setResult(Result.DO_NOT_APPLY);
            HALVING.set(true);

            try {
               event.getEntity()
                  .addEffect(
                     new MobEffectInstance(
                        instance.getEffect(),
                        instance.getDuration() / 2,
                        instance.getAmplifier(),
                        instance.isAmbient(),
                        instance.isVisible(),
                        instance.showIcon()
                     )
                  );
            } finally {
               HALVING.set(false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      exit(event.getEntity());
   }

   public static enum Form {
      LIGHT,
      INFORMATION,
      SYMBOLIZATION,
      CONCEPTUALIZATION,
      FLAME;

      public boolean full() {
         return this != FLAME;
      }

      public boolean informational() {
         return this == INFORMATION || this == SYMBOLIZATION || this == CONCEPTUALIZATION;
      }

      public boolean sealsAbilities() {
         return this.informational();
      }
   }

   private record State(ImmaterialForm.Form form, String ability) {
   }
}
