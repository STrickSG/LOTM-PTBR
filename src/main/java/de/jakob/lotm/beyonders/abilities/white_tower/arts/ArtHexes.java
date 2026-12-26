package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ArtHexes {
   public static final String MISFORTUNE = "lotmcraft_misfortune_until";
   public static final String MISFORTUNE_LEVEL = "lotmcraft_misfortune_level";
   public static final String STERILE = "lotmcraft_sterile_until";
   public static final String SEAL_CAUSE = "mystic_art_seal";
   public static final float WORM_FACTOR = 3.0F;
   public static final List<String> SUMMONS = List.of("summon", "servant", "minion", "messenger", "puppet", "marionette", "spawn");

   private ArtHexes() {
   }

   public static void misfortune(LivingEntity target, float magnitude, int ticks) {
      target.getPersistentData().putLong("lotmcraft_misfortune_until", target.level().getGameTime() + ticks);
      target.getPersistentData().putFloat("lotmcraft_misfortune_level", magnitude);
      target.addEffect(new MobEffectInstance(MobEffects.UNLUCK, ticks, Math.max(0, Math.round(magnitude) - 1)));
   }

   public static float misfortune(LivingEntity entity) {
      return entity.getPersistentData().getLong("lotmcraft_misfortune_until") > entity.level().getGameTime()
         ? entity.getPersistentData().getFloat("lotmcraft_misfortune_level")
         : 0.0F;
   }

   public static void seal(LivingEntity target, int ticks) {
      if (!BeyonderData.isBeyonder(target) || BeyonderData.getSequence(target) > 2) {
         ((DisabledAbilitiesComponent)target.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT)).disableAbilityUsageForTime("mystic_art_seal", ticks, target);
      }
   }

   public static boolean worm(LivingEntity target) {
      String path = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath().toLowerCase(Locale.ROOT);
      return path.contains("worm");
   }

   public static void sterilize(LivingEntity target, int ticks) {
      target.getPersistentData().putLong("lotmcraft_sterile_until", target.level().getGameTime() + ticks);
      if (target instanceof Animal animal) {
         animal.resetLove();
      }
   }

   public static boolean sterile(Entity entity) {
      return entity != null && entity.getPersistentData().getLong("lotmcraft_sterile_until") > entity.level().getGameTime();
   }

   public static boolean cleanse(LivingEntity target) {
      boolean removed = false;
      if (sterile(target)) {
         target.getPersistentData().remove("lotmcraft_sterile_until");
         removed = true;
      }

      if (misfortune(target) > 0.0F) {
         target.getPersistentData().remove("lotmcraft_misfortune_until");
         target.removeEffect(MobEffects.UNLUCK);
         removed = true;
      }

      return removed;
   }

   public static boolean summoning(String abilityId) {
      for (String word : SUMMONS) {
         if (abilityId.contains(word)) {
            return true;
         }
      }

      return false;
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity != null && !entity.level().isClientSide && sterile(entity) && summoning(event.getAbility().getId())) {
         event.setCanceled(true);
         AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.mystic_arts.sterile").withStyle(ChatFormatting.GRAY));
      }
   }

   @SubscribeEvent
   public static void onBreed(BabyEntitySpawnEvent event) {
      if (sterile(event.getParentA()) || sterile(event.getParentB())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      if (event.getSource().getEntity() instanceof LivingEntity attacker && event.getSource().getDirectEntity() == attacker) {
         float level = misfortune(attacker);
         if (!(level <= 0.0F) && !(attacker.getRandom().nextFloat() >= level * 0.05F)) {
            event.setCanceled(true);
            if (attacker.level() instanceof ServerLevel serverLevel) {
               serverLevel.sendParticles(
                  ParticleTypes.SMOKE,
                  event.getEntity().getX(),
                  event.getEntity().getY() + event.getEntity().getBbHeight() * 0.6,
                  event.getEntity().getZ(),
                  6,
                  0.2,
                  0.2,
                  0.2,
                  0.01
               );
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEntityTick(Post event) {
      if (event.getEntity() instanceof LivingEntity entity && !entity.level().isClientSide && entity.tickCount % 20 == 0) {
         float level = misfortune(entity);
         if (!(level <= 0.0F)) {
            if (entity.getRandom().nextFloat() < level * 0.01F && entity instanceof Player player && !player.getMainHandItem().isEmpty()) {
               ItemStack stack = player.getMainHandItem().copy();
               player.getInventory().removeItem(player.getInventory().selected, stack.getCount());
               player.drop(stack, true);
            }

            if (entity.getRandom().nextFloat() < level * 0.03F) {
               entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
               entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.2, 1.0, 0.2));
            }
         }
      }
   }
}
