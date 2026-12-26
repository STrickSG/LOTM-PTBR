package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.ability_entities.moon.MoonBoltEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DarknessSpellsAbility extends SelectableAbility {
   private static final double HOWL_RADIUS = 9.0;
   private static final double FIELD_RADIUS = 6.5;
   private static final int FIELD_TICKS = 300;

   public DarknessSpellsAbility(String id) {
      super(id, 6.0F);
      this.hasOptimalDistance = true;
      this.optimalDistance = 8.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 220.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.darkness_spells.howl", "ability.lotmcraft.darkness_spells.blood_moon_arrow", "ability.lotmcraft.darkness_spells.grand_shackles"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         switch (selected) {
            case 0:
               this.howl(server, entity);
               break;
            case 1:
               this.arrow(server, entity);
               break;
            case 2:
               this.grandShackles(server, entity);
         }
      }
   }

   private void howl(ServerLevel level, LivingEntity entity) {
      Vec3 center = entity.position();
      level.playSound(null, entity.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 3.0F, 0.55F);
      level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 0.8F, 1.4F);
      MoonFx.send(level, MoonFx.Kind.SPHERE, center.add(0.0, 1.0, 0.0), 9.0F, 14688314, 14);
      MoonFx.send(level, MoonFx.Kind.RING, center, 9.0F, 9046554, 18);

      for (LivingEntity e : level.getEntitiesOfClass(
         LivingEntity.class,
         entity.getBoundingBox().inflate(9.0),
         ex -> ex != entity && ex.isAlive() && ex.distanceTo(entity) <= 9.0 && AbilityUtil.mayTarget(entity, ex)
      )) {
         e.hurt(ModDamageTypes.source(level, ModDamageTypes.NATURE_BASED, entity), 20.0F * this.multiplier(entity) * this.damageScale(entity));
         e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3), entity);
         e.addEffect(new MobEffectInstance(ModEffects.FROSTBITE, 200, 2), entity);
      }
   }

   private void arrow(ServerLevel level, LivingEntity entity) {
      if (MoonUtil.moonPowersSealed(entity)) {
         MoonUtil.fail(entity, this, "lotm.moon.sealed");
      } else {
         float damage = 25.0F * this.multiplier(entity);
         Vec3 dir = AbilityUtil.getTargetLocation(entity, 96, 1.4F).subtract(entity.getEyePosition());
         level.playSound(null, entity.blockPosition(), (SoundEvent)SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.2F, 0.6F);
         MoonBoltEntity.shoot(
            level, entity, MoonBoltEntity.Kind.BLOOD_ARROW, entity.getEyePosition().add(entity.getLookAngle().scale(0.5)), dir, 2.6, 60, (bolt, hit) -> {
               hit.hurt(ModDamageTypes.source(level, ModDamageTypes.NATURE_BASED, entity), damage);
               MoonFx.send(level, MoonFx.Kind.FLASH, hit.position().add(0.0, hit.getBbHeight() * 0.5, 0.0), 1.2F, 14688314, 10);
               level.playSound(null, hit.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 0.6F);
            }
         );
      }
   }

   private void grandShackles(ServerLevel level, LivingEntity entity) {
      Vec3 center = AbilityUtil.getTargetLocation(entity, 24, 1.4F);
      BlockPos ground = BlockPos.containing(center);

      for (int i = 0; i < 6 && level.getBlockState(ground.below()).isAir(); i++) {
         ground = ground.below();
      }

      Vec3 c = new Vec3(center.x, ground.getY(), center.z);
      int seq = AbilityUtil.getSeqWithArt(entity, this);
      MoonFx.send(level, MoonFx.Kind.SIGIL, c, 6.5F, 14688314, 300);
      level.playSound(null, ground, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 2.0F, 0.4F);
      level.playSound(null, ground, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6F, 0.7F);
      float tear = 10.0F * this.multiplier(entity);
      Set<UUID> caught = new HashSet<>();
      ServerScheduler.scheduleForDuration(0, 20, 300, () -> {
         for (LivingEntity e : inside(level, entity, c)) {
            if (caught.add(e.getUUID())) {
               MoonShackles.bind(level, entity, e, seq, 100, 4);
               e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2), entity);
            }

            e.invulnerableTime = 0;
            e.hurt(ModDamageTypes.source(level, ModDamageTypes.PHYSICAL_BASED, entity), tear);
            level.sendParticles(MoonUtil.BLOOD_DUST, e.getX(), e.getY(0.5), e.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
         }
      }, level);
   }

   private static List<LivingEntity> inside(ServerLevel level, LivingEntity caster, Vec3 c) {
      return level.getEntitiesOfClass(
         LivingEntity.class,
         new AABB(c, c).inflate(6.5, 3.0, 6.5),
         e -> e != caster
            && e.isAlive()
            && e.position().distanceToSqr(c.x, e.getY(), c.z) <= 42.25
            && AbilityUtil.mayTarget(caster, e)
            && !AllyUtil.areAllies(caster, e)
      );
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      if (NPCAI.attack(entity, 7.0)) {
         return this.npcPick(entity, new int[]{0, 2});
      } else {
         return NPCAI.attack(entity, 30.0) ? this.npcPick(entity, new int[]{1, 2}) : -1;
      }
   }
}
