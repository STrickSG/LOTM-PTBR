package de.jakob.lotm.beyonders.abilities.moon.potion;

import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Phantom.PhantomFormAttachment;
import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.effect.ModEffects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Start;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonPotions {
   public static final String TAG = "lotm_moon_potion";
   private static final String POTENT_UNTIL = "lotm_moon_potent_until";
   private static final String PHANTOM_BY_POTION = "lotm_moon_phantom";

   private MoonPotions() {
   }

   public static CompoundTag data(ItemStack stack) {
      CustomData custom = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return custom == null ? new CompoundTag() : custom.copyTag().getCompound("lotm_moon_potion");
   }

   public static boolean professorBrew(ItemStack stack) {
      return data(stack).getBoolean("professor");
   }

   public static String type(ItemStack stack) {
      return data(stack).getString("type");
   }

   @SubscribeEvent
   public static void onStartDrinking(Start event) {
      if (!event.getEntity().level().isClientSide && data(event.getItem()).getBoolean("potent")) {
         event.getEntity()
            .getPersistentData()
            .putLong("lotm_moon_potent_until", event.getEntity().level().getGameTime() + event.getDuration() + 4L + regenTicks(event.getItem()));
      }
   }

   private static int regenTicks(ItemStack stack) {
      PotionContents contents = (PotionContents)stack.get(DataComponents.POTION_CONTENTS);
      if (contents == null) {
         return 0;
      } else {
         int ticks = 0;

         for (MobEffectInstance e : contents.getAllEffects()) {
            if (e.getEffect().equals(MobEffects.REGENERATION)) {
               ticks = Math.max(ticks, e.getDuration());
            }
         }

         return ticks;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onHeal(LivingHealEvent event) {
      LivingEntity e = event.getEntity();
      if (e.getPersistentData().getLong("lotm_moon_potent_until") > e.level().getGameTime()) {
         PhysicalEnhancementsAbility.reducedRegen.remove(e.getUUID());
      }
   }

   @SubscribeEvent
   public static void onDrink(Finish event) {
      LivingEntity drinker = event.getEntity();
      ItemStack stack = event.getItem();
      if (!drinker.level().isClientSide && stack.is(Items.POTION)) {
         if (!data(stack).isEmpty()) {
            MoonBrewEffects.apply(stack, drinker, drinker, 1.0F);
         }

         if (professorBrew(stack)) {
            overDrink(drinker);
         }
      }
   }

   @SubscribeEvent
   public static void onSplash(ProjectileImpactEvent event) {
      if (event.getProjectile() instanceof ThrownPotion potion && potion.level() instanceof ServerLevel level) {
         ItemStack stack = potion.getItem();
         CompoundTag d = data(stack);
         if (!d.isEmpty()) {
            if ("curse_bottle".equals(d.getString("type"))) {
               MoonBrewEffects.curseBottle(level, d, potion.position());
            } else {
               LivingEntity thrower = potion.getOwner() instanceof LivingEntity l ? l : null;

               for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(potion.position(), potion.position()).inflate(4.0, 2.0, 4.0))) {
                  double dist = e.distanceToSqr(potion);
                  if (!(dist >= 16.0)) {
                     float strength = (float)(1.0 - Math.sqrt(dist) / 4.0);
                     if (d.getBoolean("potent")) {
                        e.getPersistentData().putLong("lotm_moon_potent_until", e.level().getGameTime() + 4L + regenTicks(stack));
                     }

                     MoonBrewEffects.apply(stack, e, thrower, strength);
                  }
               }
            }
         }
      }
   }

   private static void overDrink(LivingEntity drinker) {
      CompoundTag tag = drinker.getPersistentData().getCompound("lotm_moon_overdrink");
      long now = drinker.level().getGameTime();
      long burnUntil = tag.getLong("volatile_until");
      if (burnUntil > now) {
         explode(drinker);
         tag.putLong("volatile_until", now + 12000L);
      } else {
         List<Long> recent = new ArrayList<>();

         for (long t : tag.getLongArray("recent")) {
            if (now - t < 1200L) {
               recent.add(t);
            }
         }

         recent.add(now);
         if (recent.size() > 3) {
            drinker.igniteForSeconds(10.0F);
            drinker.level().playSound(null, drinker.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.7F);
            if (drinker instanceof Player p) {
               MoonUtil.msg(p, -6090721, "lotm.moon.potion.overdrink");
            }

            tag.putLong("volatile_until", now + 12000L);
            recent.clear();
         }

         tag.putLongArray("recent", recent.stream().mapToLong(Long::longValue).toArray());
      }

      drinker.getPersistentData().put("lotm_moon_overdrink", tag);
   }

   private static void explode(LivingEntity drinker) {
      Level level = drinker.level();
      level.explode(null, drinker.getX(), drinker.getY(0.5), drinker.getZ(), 1.5F, ExplosionInteraction.NONE);
      drinker.invulnerableTime = 0;
      drinker.hurt(drinker.damageSources().explosion(null, null), 10.0F);
      if (drinker instanceof Player p) {
         MoonUtil.msg(p, -6090721, "lotm.moon.potion.overdrink_explode");
      }
   }

   @SubscribeEvent
   public static void onEntityTick(Post event) {
      if (event.getEntity() instanceof LivingEntity e && !e.level().isClientSide && e.tickCount % 5 == 0) {
         boolean phantom = e.hasEffect(ModEffects.SHADOW_PHANTOM);
         boolean ours = e.getPersistentData().getBoolean("lotm_moon_phantom");
         if (phantom) {
            boolean inside = !e.level().noCollision(e, e.getBoundingBox().deflate(0.05));
            boolean dim = e.level().getMaxLocalRawBrightness(e.blockPosition()) <= 7;
            if (!PhantomFormAttachment.isGhost(e) && dim) {
               PhantomFormAttachment.setGhost(e, true);
               e.getPersistentData().putBoolean("lotm_moon_phantom", true);
            } else if (ours && PhantomFormAttachment.isGhost(e) && !inside && !dim) {
               PhantomFormAttachment.setGhost(e, false);
            } else if (ours && inside && !dim) {
               Vec3 v = e.getDeltaMovement();
               e.setDeltaMovement(-v.x, v.y, -v.z);
               e.hurtMarked = true;
            }

            e.setInvisible(true);
            e.fallDistance = 0.0F;
         } else if (ours) {
            e.getPersistentData().remove("lotm_moon_phantom");
            PhantomFormAttachment.setGhost(e, false);
            e.setInvisible(false);
            if (e instanceof ServerPlayer player && !player.serverLevel().noCollision(player)) {
               BlockPos pos = player.blockPosition();

               for (int dy = 0; dy < 12 && !player.serverLevel().noCollision(player); dy++) {
                  player.teleportTo(pos.getX() + 0.5, pos.getY() + dy, pos.getZ() + 0.5);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onApplicable(Applicable event) {
      if (event.getEffectInstance() != null
         && event.getEffectInstance().getEffect().equals(ModEffects.ASLEEP)
         && event.getEntity().hasEffect(ModEffects.ANTI_DREAMING)) {
         event.setResult(Result.DO_NOT_APPLY);
      }
   }
}
