package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.acting.method.ActingDetectors;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;

public class BeastTamingAbility extends Ability {
   public BeastTamingAbility(String id) {
      super(id, 4.0F);
      this.canBeUsedByNPC = false;
      this.optimalDistance = 8.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 9));
   }

   @Override
   protected float getSpiritualityCost() {
      return 30.0F;
   }

   public static boolean isBeast(LivingEntity e) {
      if (e instanceof Player || e instanceof AbstractGolem) {
         return false;
      }
      return e instanceof Animal
         || e instanceof Creeper
         || e instanceof Spider
         || e instanceof Slime
         || MoonMobs.isBeyonderAnimal(e)
         || e instanceof WaterAnimal
         || e instanceof AmbientCreature
         || e instanceof Mob && e.getPersistentData().getBoolean("lotmcraft_beyonder_mob_rolled") && !(e instanceof AbstractVillager);
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof Player player) {
         LivingEntity target = AbilityUtil.getTargetEntity(entity, 16, 1.5F, false, true);
         int seq = AbilityUtil.getSeqWithArt(entity, this);
         boolean plantsOnly = seq > 8;
         if (target instanceof Mob mob && (MoonMobs.isPlant(target) || !plantsOnly && isBeast(target))) {
            boolean nativeSeq = MoonMobs.hasNativeSequence(target);
            if ((nativeSeq || BeyonderData.isBeyonder(target)) && MoonMobs.creatureSequence(target) <= seq) {
               MoonUtil.fail(entity, this, "lotm.moon.taming.too_strong");
            } else {
               boolean special = false;
               if (mob instanceof TamableAnimal tamable) {
                  if (tamable.isTame()) {
                     MoonUtil.fail(entity, this, "lotm.moon.taming.already");
                     return;
                  }

                  tamable.tame(player);
                  tamable.setOrderedToSit(false);
                  EventHooks.onAnimalTame(tamable, player);
               } else if (mob instanceof AbstractHorse horse) {
                  if (horse.isTamed()) {
                     MoonUtil.fail(entity, this, "lotm.moon.taming.already");
                     return;
                  }

                  horse.tameWithName(player);
                  EventHooks.onAnimalTame(horse, player);
               } else {
                  if (SubordinateUtils.isSubordinate(mob) || !SubordinateUtils.turnEntityIntoSubordinate(mob, player)) {
                     MoonUtil.fail(entity, this, "lotm.moon.taming.already");
                     return;
                  }

                  mob.setTarget(null);
                  special = true;
                  if (player instanceof ServerPlayer sp) {
                     ActingDetectors.event(sp, "tame", mob);
                     ActingDetectors.event(sp, "tame_special", mob);
                  }
               }

               serverLevel.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getEyeY() + 0.3, mob.getZ(), 5, 0.3, 0.2, 0.3, 0.0);
               serverLevel.sendParticles(MoonUtil.MOON_DUST, mob.getX(), mob.getY(0.5), mob.getZ(), 12, 0.3, 0.4, 0.3, 0.01);
               serverLevel.playSound(null, mob.blockPosition(), SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.PLAYERS, 1.0F, 0.7F);
               MoonUtil.msg(entity, -4204801, "lotm.moon.taming.tamed", mob.getDisplayName());
            }
         } else {
            MoonUtil.fail(entity, this, plantsOnly ? "lotm.moon.taming.no_plant" : "lotm.moon.taming.no_beast");
         }
      }
   }
}
