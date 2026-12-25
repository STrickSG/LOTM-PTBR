package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HarvestBloodAbility extends SelectableAbility {
   public HarvestBloodAbility(String id) {
      super(id, 1.5F);
      this.hasOptimalDistance = true;
      this.optimalDistance = 4.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 8.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.harvest_blood.others", "ability.lotmcraft.harvest_blood.self"};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         if (selected == 1) {
            if (entity.getHealth() <= 2.0F) {
               MoonUtil.fail(entity, this, "lotm.moon.harvest.too_weak");
            } else {
               entity.hurt(server.damageSources().magic(), 1.0F);
               give(entity, MoonBlood.bloodOf(entity));
               MoonFx.send(server, MoonFx.Kind.FLASH, entity.position().add(0.0, entity.getBbHeight() * 0.6, 0.0), 0.35F, 9046554, 10);
               server.playSound(null, entity.blockPosition(), SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 0.8F, 0.5F);
            }
         } else {
            LivingEntity target = AbilityUtil.getTargetEntity(entity, 6, 1.4F);
            if (target == null) {
               MoonUtil.fail(entity, this, "lotm.moon.no_target");
            } else {
               target.hurt(server.damageSources().indirectMagic(entity, entity), 2.0F);
               MoonFx.strand(
                  server,
                  target.position().add(0.0, target.getBbHeight() * 0.6, 0.0),
                  entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0),
                  14688314,
                  16
               );
               server.playSound(null, target.blockPosition(), SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 0.9F, 0.6F);
               if (entity instanceof Player) {
                  give(entity, MoonBlood.bloodOf(target));
               } else {
                  entity.heal(2.0F);
               }
            }
         }
      }
   }

   private static void give(LivingEntity entity, ItemStack stack) {
      if (entity instanceof Player player && !player.getInventory().add(stack)) {
         player.drop(stack, false);
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return NPCAI.attack(entity, 6.0) ? 0 : -1;
   }
}
