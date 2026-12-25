package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFields;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class SpiritualityAuthorityAbility extends SelectableAbility {
   private static final double AREA = 20.0;
   private static final int DESTABILISE_TICKS = 400;
   private static final List<String> SENSES = List.of(
      "danger_premonition_divination_ability",
      "revelation_of_fate_ability",
      "decryption_ability",
      "environment_controller_ability",
      "luck_perception_ability",
      "treasure_hunter_ability"
   );

   public SpiritualityAuthorityAbility(String id) {
      super(id, 10.0F);
      this.hasOptimalDistance = true;
      this.optimalDistance = 12.0F;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1200.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.spirituality_authority.restore_area",
         "ability.lotmcraft.spirituality_authority.restore",
         "ability.lotmcraft.spirituality_authority.consumption",
         "ability.lotmcraft.spirituality_authority.destabilise"
      };
   }

   private static float max(LivingEntity e) {
      if (!BeyonderData.isBeyonder(e)) {
         return 0.0F;
      } else {
         return e instanceof Player p
            ? BeyonderData.getMaxSpirituality(p)
            : BeyonderData.getMaxSpirituality(BeyonderData.getPathway(e), BeyonderData.getSequence(e));
      }
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         switch (selected) {
            case 0:
               for (LivingEntity e : server.getEntitiesOfClass(
                  LivingEntity.class,
                  entity.getBoundingBox().inflate(20.0),
                  ex -> ex != entity && ex.isAlive() && ex.distanceTo(entity) <= 20.0 && BeyonderData.isBeyonder(ex)
               )) {
                  BeyonderData.incrementSpirituality(e, max(e) * 0.25F);
                  MoonFx.send(server, MoonFx.Kind.FLASH, e.position().add(0.0, e.getBbHeight() * 0.5, 0.0), 0.7F, 15214142, 12);
               }

               MoonFx.send(server, MoonFx.Kind.RING, entity.position(), 20.0F, 15214142, 24);
               server.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0F, 1.2F);
               break;
            case 1: {
               LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 1.5F, false, true);
               LivingEntity who = target == null ? entity : target;
               float amount = max(who) / 3.0F;
               BeyonderData.incrementSpirituality(who, amount);
               MoonFx.send(server, MoonFx.Kind.FLASH, who.position().add(0.0, who.getBbHeight() * 0.5, 0.0), 1.2F, 15214142, 16);
               server.playSound(null, who.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.2F);
               break;
            }
            case 2:
               MoonFields.removeOwned(server, entity.getUUID(), MoonFields.Type.CONSUMPTION);
               MoonFields.add(server, entity, entity.position(), 20.0, MoonFields.Type.CONSUMPTION, 400, false);
               MoonFx.send(server, MoonFx.Kind.SIGIL, entity.position(), 4.0F, 9059008, 40);
               server.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2.0F, 0.5F);
               break;
            case 3: {
               LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 1.5F);
               if (target == null) {
                  MoonUtil.fail(entity, this, "lotm.moon.no_target");
                  return;
               }

               destabilise(server, target);
            }
         }
      }
   }

   private static void destabilise(ServerLevel level, LivingEntity target) {
      target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 0));
      BeyonderData.reduceSpirituality(target, BeyonderData.getSpirituality(target) * 0.25F);
      MoonState.destabilise(target, 400);

      for (String id : SENSES) {
         if (LOTMCraft.abilityHandler.getById(id) instanceof ToggleAbility toggle) {
            toggle.forceCancel(level, target);
         }
      }

      MoonFx.send(level, MoonFx.Kind.SPHERE, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), 1.6F, 9059008, 14);
      level.playSound(null, target.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.6F);
      MoonUtil.msg(target, -6090721, "lotm.moon.destabilised");
   }

   public static boolean blocksSense(LivingEntity entity, Ability ability) {
      return MoonState.premonitionDestabilised(entity) && SENSES.contains(ability.getId());
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return NPCAI.attack(entity, 22.0) ? this.npcPick(entity, new int[]{2, 3}) : -1;
   }
}
