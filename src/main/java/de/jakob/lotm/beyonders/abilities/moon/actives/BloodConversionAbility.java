package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.beyonders.abilities.moon.servants.MoonServants;
import de.jakob.lotm.entity.custom.ability_entities.moon.MoonBoltEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class BloodConversionAbility extends Ability {
   public BloodConversionAbility(String id) {
      super(id, 1.5F);
      this.moonSealable = true;
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.hasOptimalDistance = true;
      this.optimalDistance = 8.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 20.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         ItemStack blood = entity.getOffhandItem();
         UUID donorId = MoonBlood.isBlood(blood) ? MoonBlood.owner(blood) : null;
         LivingEntity donor = donorId == null ? null : find(server, donorId);
         if (MoonBlood.isMoonBlood(blood) || donor != null && this.hasAbility(donor, true)) {
            if (donor == null) {
               MoonUtil.fail(entity, this, "lotm.moon.conversion.donor_absent");
            } else {
               if (!(entity instanceof Player p && p.getAbilities().instabuild)) {
                  blood.shrink(1);
               }

               server.playSound(null, entity.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 1.0F, 0.6F);
               MoonBoltEntity.shoot(
                  server,
                  entity,
                  MoonBoltEntity.Kind.CONVERSION,
                  entity.getEyePosition().add(entity.getLookAngle().scale(0.4)),
                  entity.getLookAngle(),
                  1.4,
                  12,
                  (bolt, hit) -> {
                     if (AbilityUtil.mayTarget(entity, hit)) {
                        hit.hurt(server.damageSources().indirectMagic(bolt, entity), 1.0F);
                     }

                     LivingEntity owner = find(server, donorId);
                     if (owner != null) {
                        MoonServants.addServitude(server, hit, owner, entity);
                     }
                  }
               );
            }
         } else {
            MoonUtil.fail(entity, this, "lotm.moon.conversion.no_blood");
         }
      }
   }

   @Nullable
   private static LivingEntity find(ServerLevel level, UUID id) {
      Player player = level.getServer().getPlayerList().getPlayer(id);
      if (player != null) {
         return player;
      } else {
         for (ServerLevel l : level.getServer().getAllLevels()) {
            if (l.getEntity(id) instanceof LivingEntity living && living.isAlive()) {
               return living;
            }
         }

         return null;
      }
   }
}
