package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class CorrosiveClawAbility extends ToggleAbility {
   public static final String ID = "corrosive_claw_ability";
   private static final float CLAW_DAMAGE = 9.0F;
   private static final Map<UUID, Float> CHARGE = new ConcurrentHashMap<>();
   private static final Set<UUID> SECOND_STRIKE = ConcurrentHashMap.newKeySet();

   public CorrosiveClawAbility(String id) {
      super(id);
      this.moonSealable = true;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 3.0F;
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         level.playSound(null, entity.blockPosition(), (SoundEvent)SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return entity.getMainHandItem().isEmpty();
   }

   private static boolean clawed(LivingEntity entity) {
      return entity.getMainHandItem().isEmpty()
         && LOTMCraft.abilityHandler.getById("corrosive_claw_ability") instanceof ToggleAbility claw
         && claw.isActiveForEntity(entity);
   }

   @SubscribeEvent
   public static void onAttack(AttackEntityEvent event) {
      Player player = event.getEntity();
      if (!player.level().isClientSide && clawed(player)) {
         CHARGE.put(player.getUUID(), player.getAttackStrengthScale(0.5F));
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      DamageSource source = event.getSource();
      if (!(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker) {
         return;
      }
      if (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK)) {
         return;
      }
      if (!(attacker.level() instanceof ServerLevel level) || !clawed(attacker)) {
         return;
      }

      LivingEntity target = event.getEntity();
      if (SECOND_STRIKE.remove(attacker.getUUID())) {
         target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0), attacker);
         return;
      }

      float charge = CHARGE.getOrDefault(attacker.getUUID(), 1.0F);
      CHARGE.remove(attacker.getUUID());
      float scale = 0.2F + 0.8F * charge * charge;
      float amount = event.getAmount() + 8.0F * scale;
      event.setAmount(amount);
      target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0), attacker);
      Vec3 look = attacker.getLookAngle();
      Vec3 chest = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0).subtract(look.scale(target.getBbWidth() * 0.5));
      float size = Math.max(0.8F, target.getBbHeight() * 0.55F);
      MoonFx.send(level, MoonFx.Kind.CLAW, chest, look, size, 14688314, 9, null);
      level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.5F);
      if (scale < 0.5F) {
         return;
      }

      ServerScheduler.scheduleDelayed(4, () -> {
         if (target.isAlive() && attacker.isAlive() && !(attacker.distanceTo(target) > 6.0F) && clawed(attacker)) {
            SECOND_STRIKE.add(attacker.getUUID());
            target.invulnerableTime = 0;
            DamageSource second = attacker instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(attacker);
            target.hurt(second, 9.0F * scale);
            SECOND_STRIKE.remove(attacker.getUUID());
            Vec3 mirrored = new Vec3(-look.z, look.y, look.x).scale(0.35).add(look).normalize();
            MoonFx.send(level, MoonFx.Kind.CLAW, chest, mirrored, size, 14688314, 9, null);
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7F, 1.7F);
         }
      }, level);
   }
}
