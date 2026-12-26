package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantWater;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.BalanceAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.WrathPassiveAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.TsunamiEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

public class CataclysmBeaconingAbility extends SelectableAbility {
   public static final String ID = "cataclysm_beaconing_ability";
   private static final int COOLDOWN = 1200;
   private static final float[] HURRICANE_COST = new float[]{9000.0F, 4000.0F, 2250.0F, 1500.0F, 1200.0F};
   private static final float[] TSUNAMI_COST = new float[]{8500.0F, 3400.0F, 2000.0F, 1300.0F, 1000.0F};
   private static final float[] EARTHQUAKE_COST = new float[]{8500.0F, 3400.0F, 2000.0F, 1300.0F, 1000.0F};
   private static final float[] DOWNPOUR_COST = new float[]{12500.0F, 6500.0F, 3500.0F, 2500.0F, 2500.0F};
   private static final float[] WHIRLPOOL_COST = new float[]{9000.0F, 4500.0F, 2600.0F, 1800.0F};
   private static final float HURRICANE_DAMAGE = 3.0F;
   private static final float TORNADO_SIZE = 1.5F;
   private static final int RISE_TICKS = 60;
   private static final float RAIN_BONUS = 1.2F;
   private static final float THUNDER_BONUS = 1.5F;
   private static final double SUCTION_RADIUS = 20.0;
   private static final double SUCTION_STRENGTH = 0.12;
   private static final double CLOSE_RADIUS = 12.0;
   private static final int PERCEPTION_SEAL_TICKS = 40;
   private static final int DARKNESS_TICKS = 60;
   private static final int STORM_INTERVAL = 2;
   private static final double WRATH_TORNADO_GROWTH = 1.5;
   private static final int CONTROL_MAX_TICKS = 12000;
   private static final float CONTROL_DRAIN = 20.0F;
   private static final float FINALE_DAMAGE = 12.0F;
   private static final int FINALE_BOLTS = 14;
   private static final String[] PERCEPTION = new String[]{
      "spirit_vision_ability",
      "decryption_ability",
      "danger_premonition_ability",
      "danger_premonition_divination_ability",
      "dimension_sight_ability",
      "luck_perception_ability",
      "lucky_sense_ability",
      "evil_detection_ability",
      "holy_eye_ability",
      "eye_of_demon_hunting_ability"
   };
   private static final float TSUNAMI_DAMAGE = 20.0F;
   private static final float TSUNAMI_SIZE = 1.5F;
   private static final int FLASH_INTERVAL = 10;
   private static final int FLASH_STUN = 30;
   private static final int FLASH_COLOR = 1157341;
   private static final float SEA_KING_TSUNAMI_GROWTH = 1.4F;
   private static final int SURFACE_TICKS = 1200;
   private static final Earthquake QUAKE = new Earthquake();
   private static final int CHARGE_TICKS = 100;
   private static final float EARTHQUAKE_DAMAGE = 2.5F;
   private static final int MIN_RADIUS = 20;
   private static final int EXTRA_RADIUS = 45;
   private static final int MIN_DURATION = 100;
   private static final int EXTRA_DURATION = 300;
   private static final int RIFT_LENGTH = 22;
   private static final int RIFT_DEPTH = 4;
   private static final int ERUPTIONS = 4;
   private static final double ERUPTION_RADIUS = 3.5;
   private static final float ERUPTION_FACTOR = 2.0F;
   private static final int ERUPTION_FIRE = 100;
   private static final int ERUPTION_LAVA_TICKS = 200;
   private static final double DOWNPOUR_RADIUS = 36.0;
   private static final double GREAT_DOWNPOUR_RADIUS = 72.0;
   private static final int HIGHLIGHT_TICKS = 30;
   private static final double DOWNPOUR_HEIGHT = 12.0;
   private static final int DOWNPOUR_TICKS = 600;
   private static final int DOWNPOUR_WATER_TICKS = 600;
   private static final int WHIRLPOOL_TICKS = 200;
   private static final double WHIRLPOOL_RADIUS = 22.0;
   private static final double WHIRLPOOL_CORE = 3.0;
   private static final double WHIRLPOOL_WATER_PULL = 0.14;
   private static final double WHIRLPOOL_AIR_PULL = 0.035;
   private static final double WHIRLPOOL_SWIRL = 0.6;
   private static final float WHIRLPOOL_DAMAGE = 4.0F;
   private static final double WRATH_SUCTION = 0.25;
   private static final HashSet<CataclysmBeaconingAbility.TorrentialDownpourData> activeDownpours = new HashSet<>();
   private static final Map<UUID, CataclysmBeaconingAbility.Controlled> CONTROLLED = new ConcurrentHashMap<>();
   private static final ThreadLocal<Vec3> FORCED_AT = new ThreadLocal<>();

   public CataclysmBeaconingAbility(String id) {
      super(id, 60.0F, "water", "water_strong", "explosion");
      this.optimalDistance = 15.0F;
      this.postsUsedAbilityEventManually = true;
      this.baseDamage = 1.8F;
      this.isHoldable(100, new int[]{3});
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 520.0F;
   }

   private static float cost(float[] costs, int sequence) {
      return costs[Math.max(0, Math.min(sequence, costs.length - 1))];
   }

   @Override
   public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
      if (CONTROLLED.containsKey(entity.getUUID())) {
         return 0.0F;
      } else if (!(entity instanceof Player)) {
         return super.getInflatedSpiritualityCost(entity, level, seq);
      } else {
         return switch (this.getCastSubAbilityIndex(entity)) {
            case 2 -> cost(TSUNAMI_COST, seq);
            case 3 -> cost(EARTHQUAKE_COST, seq);
            case 4 -> cost(DOWNPOUR_COST, seq);
            case 5 -> cost(WHIRLPOOL_COST, seq);
            default -> cost(HURRICANE_COST, seq);
         };
      }
   }

   @Override
   public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
      return CONTROLLED.containsKey(entity.getUUID())
         ? super.canUse(entity, hasToHaveAbility, false, isCopied)
         : super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.cataclysm_beaconing.hurricane",
         "ability.lotmcraft.cataclysm_beaconing.controlled_hurricane",
         "ability.lotmcraft.cataclysm_beaconing.tsunami",
         "ability.lotmcraft.cataclysm_beaconing.earthquake",
         "ability.lotmcraft.cataclysm_beaconing.torrential_downpour",
         "ability.lotmcraft.cataclysm_beaconing.whirlpool"
      };
   }

   @Override
   public String[] getSequenceDependantAbilityNames(int sequence) {
      String[] all = this.getAllAbilityNames();
      return sequence <= 3 ? all : Arrays.copyOf(all, 5);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
      if (level instanceof ServerLevel serverLevel) {
         if (CONTROLLED.containsKey(entity.getUUID())) {
            this.stopControlled(entity);
         } else {
            if (!(entity instanceof Player) && abilityIndex == 1) {
               abilityIndex = 0;
            }

            switch (abilityIndex) {
               case 0:
                  this.hurricane(serverLevel, entity, false);
                  break;
               case 1:
                  this.hurricane(serverLevel, entity, true);
                  break;
               case 2:
                  this.tsunami(serverLevel, entity);
                  break;
               case 3:
                  if (!(entity instanceof Player)) {
                     this.npcEarthquake(serverLevel, entity);
                  }
                  break;
               case 4:
                  this.downpour(serverLevel, entity);
                  break;
               case 5:
                  this.whirlpool(serverLevel, entity);
            }
         }
      }
   }

   private static boolean wrath(LivingEntity entity, int needed) {
      return forced() || WrathPassiveAbility.active(entity) && RageHandler.reachedThresholds(entity) >= needed;
   }

   private static boolean forced() {
      return FORCED_AT.get() != null;
   }

   private static int thresholds(LivingEntity entity) {
      return forced() ? Math.max(3, RageHandler.reachedThresholds(entity)) : RageHandler.reachedThresholds(entity);
   }

   private static void spend(LivingEntity entity, int amount) {
      if (!forced()) {
         RageHandler.spend(entity, amount);
      }
   }

   private static Vec3 aim(LivingEntity entity, int distance) {
      Vec3 at = FORCED_AT.get();
      return at != null ? at : AbilityUtil.getTargetLocation(entity, distance, 2.0F);
   }

   private static Vec3 origin(LivingEntity entity) {
      Vec3 at = FORCED_AT.get();
      return at != null ? at : entity.position();
   }

   public void quake(ServerLevel level, LivingEntity entity, Vec3 at) {
      FORCED_AT.set(at);

      try {
         this.npcEarthquake(level, entity);
      } finally {
         FORCED_AT.remove();
      }
   }

   public void unleash(ServerLevel level, LivingEntity entity, Vec3 at) {
      FORCED_AT.set(at);

      try {
         switch (this.random.nextInt(5)) {
            case 0:
               this.hurricane(level, entity, false);
               break;
            case 1:
               this.tsunami(level, entity);
               break;
            case 2:
               this.npcEarthquake(level, entity);
               break;
            case 3:
               this.downpour(level, entity);
               break;
            default:
               this.whirlpool(level, entity);
         }
      } finally {
         FORCED_AT.remove();
      }
   }

   private static void setCooldown(LivingEntity entity, String id, int ticks) {
      ((AbilityCooldownComponent)entity.getData(ModAttachments.COOLDOWN_COMPONENT)).setCooldown(id, ticks);
      AbilityCooldownComponent.syncToClient(entity);
   }

   private void postUsed(ServerLevel level, Vec3 position, LivingEntity entity, double radius, int cacheTicks, String... flags) {
      NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, position, entity, this, flags, radius, cacheTicks));
   }

   private void hurricane(ServerLevel level, LivingEntity entity, boolean controlled) {
      LivingEntity target = !controlled && !forced() ? AbilityUtil.getTargetEntity(entity, this.baseDistance, 3.0F) : null;
      Vec3 pos = aim(entity, this.baseDistance);
      float weather = level.isThundering() ? 1.5F : (level.isRaining() ? 1.2F : 1.0F);
      float size = 1.5F;
      if (wrath(entity, 3)) {
         size *= (float)Math.pow(1.5, thresholds(entity) / 2);
         spend(entity, 200);
      }

      TornadoEntity tornado = new TornadoEntity((EntityType<?>)ModEntities.TORNADO.get(), level, 0.15F, 3.0F * this.baseDamage * weather, entity, target, size);
      tornado.setPos(pos);
      tornado.setRise(60);
      tornado.setFollowCursor(controlled);
      tornado.setSevering(true);
      if (controlled) {
         tornado.setMaxLifeTicks(12000);
      }

      level.addFreshEntity(tornado);
      level.playSound(null, pos.x, pos.y, pos.z, (SoundEvent)SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), entity.getSoundSource(), 3.0F, 0.4F);
      this.postUsed(level, entity.position(), entity, this.interactionRadius, this.interactionCacheTicks, "explosion");
      float scale = size / 1.5F;
      CataclysmBeaconingAbility.Finale finale = AbilityUtil.getSeqWithArt(entity, this) <= 3
         ? new CataclysmBeaconingAbility.Finale(20.0 * scale, 12.0F * this.baseDamage * weather)
         : null;
      UUID task = ServerScheduler.scheduleUntil(level, () -> this.storm(level, entity, tornado, scale, controlled), 2, () -> {
         if (controlled && CONTROLLED.containsKey(entity.getUUID()) && CONTROLLED.get(entity.getUUID()).tornado() == tornado) {
            this.stopControlled(entity);
         } else if (!controlled && finale != null) {
            finale(level, entity, tornado.position(), finale);
         }
      }, () -> !tornado.isAlive(), () -> 1.0);
      if (controlled) {
         CONTROLLED.put(entity.getUUID(), new CataclysmBeaconingAbility.Controlled(tornado, task, finale));
         setCooldown(entity, this.getId(), 0);
      }
   }

   private void storm(ServerLevel level, LivingEntity entity, TornadoEntity tornado, float scale, boolean controlled) {
      if (!controlled || entity.isAlive() && entity.level() == level && drain(entity)) {
         Vec3 center = tornado.position();
         boolean senses = level.getGameTime() % 10L == 0L;

         for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, 20.0 * scale, false, true)) {
            Vec3 pull = center.subtract(target.position()).multiply(1.0, 0.0, 1.0);
            double distance = pull.length();
            if (distance > 1.0) {
               Vec3 motion = pull.normalize().scale(0.12).add(0.0, 0.02, 0.0).scale(BalanceAbility.pullFactor(target));
               target.setDeltaMovement(target.getDeltaMovement().add(motion));
               target.hurtMarked = true;
            }

            if (senses && !(distance > 12.0 * scale)) {
               target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, true));
               blindPerception(level, entity, target);
            }
         }
      } else {
         this.stopControlled(entity);
      }
   }

   private static void blindPerception(ServerLevel level, LivingEntity source, LivingEntity target) {
      for (String id : PERCEPTION) {
         Ability ability = LOTMCraft.abilityHandler.getById(id);
         if (ability != null) {
            if (ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(target)) {
               toggle.forceCancel(level, target);
            }

            AbilityUtil.sealSpecificTargetAbility(source, target, id, "cataclysm_hurricane", 40);
         }
      }
   }

   private static boolean drain(LivingEntity entity) {
      if (entity instanceof Player player && !player.isCreative()) {
         float cost = 40.0F;
         if (BeyonderData.getSpirituality(entity) < cost) {
            return false;
         } else {
            BeyonderData.reduceSpirituality(entity, cost);
            return true;
         }
      } else {
         return true;
      }
   }

   private void stopControlled(LivingEntity entity) {
      CataclysmBeaconingAbility.Controlled controlled = CONTROLLED.remove(entity.getUUID());
      if (controlled != null) {
         ServerScheduler.cancel(controlled.task());
         if (controlled.finale() != null && controlled.tornado().level() instanceof ServerLevel level) {
            finale(level, entity, controlled.tornado().position(), controlled.finale());
         }

         if (controlled.tornado().isAlive()) {
            controlled.tornado().discard();
         }

         setCooldown(entity, this.getId(), 1200);
         entity.level().playSound(null, entity.blockPosition(), (SoundEvent)SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), entity.getSoundSource(), 1.5F, 1.2F);
      }
   }

   private static void finale(ServerLevel level, LivingEntity entity, Vec3 center, CataclysmBeaconingAbility.Finale finale) {
      RandomSource random = level.getRandom();
      LightningAbility.pillar(level, center);
      FxHandler.play(level, "lightning_explosion", center, finale.radius() / 10.0);
      level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 8.0F, 0.6F);
      level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 5.0F, 0.8F);

      for (int i = 0; i < 14; i++) {
         double angle = (Math.PI * 2) * i / 14.0 + random.nextDouble() * 0.4;
         double distance = finale.radius() * (0.3 + 0.7 * random.nextDouble());
         Vec3 ground = center.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);
         level.addFreshEntity(new LightningEntity(level, entity, ground.add(0.0, 24.0, 0.0), 0.0, 2, 26.0F, new Vec3(0.0, -1.0, 0.0), 1157341));
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, ground.x, ground.y + 0.5, ground.z, 20, 1.2, 0.6, 1.2, 0.3);
      }

      for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, finale.radius(), false, true)) {
         if (AbilityUtil.mayDamage(entity, target)) {
            LightningAbility.smite(level, entity, target, finale.damage());
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() / 2.0F, target.getZ(), 12, 0.4, 0.6, 0.4, 0.2);
         }
      }
   }

   private void tsunami(ServerLevel level, LivingEntity entity) {
      Vec3 targetPos = aim(entity, 40);
      double angle = this.random.nextDouble() * Math.PI * 2.0;
      Vec3 position = forced()
         ? targetPos.add(Math.cos(angle) * 40.0, 0.0, Math.sin(angle) * 40.0)
         : VectorUtil.getRelativePosition(entity.position(), entity.getLookAngle().normalize(), 10.0, this.random.nextDouble(-6.0, 6.0), 0.0);
      Vec3 direction = targetPos.subtract(position).normalize();
      level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 5.0F, 0.6F);
      level.playSound(null, entity.blockPosition(), (SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), entity.getSoundSource(), 3.0F, 0.5F);
      TsunamiEntity tsunami = new TsunamiEntity(level, position, direction, 20.0F * this.baseDamage, BeyonderData.isGriefingEnabled(entity), entity);
      int sequence = AbilityUtil.getSeqWithArt(entity, this);
      tsunami.setSize(1.5F + Math.max(0, 4 - sequence) * 0.6F);
      if (sequence <= 3) {
         tsunami.setSize(tsunami.getSize() * 1.4F);
      }

      tsunami.setCarry(true);
      level.addFreshEntity(tsunami);
      if (sequence <= 3) {
         ServerScheduler.scheduleUntil(
            level,
            () -> TyrantWater.addZone(level, entity, tsunami.position(), 11.0F * tsunami.getSize(), 1200, 0.0F),
            20,
            null,
            () -> !tsunami.isAlive(),
            () -> 1.0
         );
      }

      this.postUsed(level, entity.position(), entity, this.interactionRadius, this.interactionCacheTicks, "water", "water_strong");
      if (wrath(entity, 2)) {
         spend(entity, 100);
         ServerScheduler.scheduleUntil(level, () -> this.flashes(level, entity, tsunami), 10, null, () -> !tsunami.isAlive(), () -> 1.0);
      }
   }

   private void flashes(ServerLevel level, LivingEntity entity, TsunamiEntity tsunami) {
      Vec3 facing = tsunami.getDirectionFacing();
      Vec3 flat = new Vec3(facing.x, 0.0, facing.z);
      if (!(flat.lengthSqr() < 1.0E-4)) {
         flat = flat.normalize();
         Vec3 side = new Vec3(-flat.z, 0.0, flat.x);
         double halfWidth = 11.0F * tsunami.getSize();
         double height = 18.0F * tsunami.getSize();
         Vec3 center = tsunami.position().add(flat.scale(1.5)).add(0.0, height / 2.0, 0.0);
         double radius = Math.sqrt(halfWidth * halfWidth + height * height / 4.0 + 49.0);

         for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, radius)) {
            Vec3 relative = target.position().subtract(tsunami.position());
            double forward = relative.dot(flat);
            if (!(relative.y < -3.0)
               && !(relative.y > height)
               && !(forward < -5.0)
               && !(forward > 8.0)
               && !(Math.abs(relative.dot(side)) > halfWidth)
               && AbilityUtil.mayDamage(entity, target)) {
               Vec3 start = target.position().add(0.0, target.getBbHeight() + 5.0F, 0.0);
               level.addFreshEntity(new LightningEntity(level, entity, start, 0.0, 2, 6.0F, new Vec3(0.0, -1.0, 0.0), 1157341));
               level.sendParticles(
                  ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() / 2.0F, target.getZ(), 12, 0.4, 0.6, 0.4, 0.2
               );
               level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, entity.getSoundSource(), 1.2F, 1.4F);
               LightningAbility.stun(target, 30);
            }
         }
      }
   }

   @Override
   public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      if (subIndex == 3 && !CONTROLLED.containsKey(entity.getUUID())) {
         if (ticks % 10 == 0 && ticks < holdTime) {
            level.playSound(
               null, entity.blockPosition(), SoundEvents.ANCIENT_DEBRIS_BREAK, entity.getSoundSource(), 1.5F, 0.4F + (float)ticks / holdTime * 0.4F
            );
         }

         if (ticks % 4 == 0) {
            double radius = 1.5 + (double)ticks / holdTime * 4.0;

            for (int i = 0; i < 6; i++) {
               double angle = this.random.nextDouble() * Math.PI * 2.0;
               level.sendParticles(
                  ModParticles.EARTHQUAKE.get(),
                  entity.getX() + Math.cos(angle) * radius,
                  entity.getY() + 0.1,
                  entity.getZ() + Math.sin(angle) * radius,
                  1,
                  0.0,
                  0.0,
                  0.0,
                  0.0
               );
            }
         }

         if (ticks == holdTime) {
            level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_EMERGE, entity.getSoundSource(), 2.0F, 0.7F);
         }
      }
   }

   @Override
   public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      if (subIndex == 3 && !CONTROLLED.containsKey(entity.getUUID())) {
         int sequence = AbilityUtil.getSeqWithArt(entity, this);
         float cost = cost(EARTHQUAKE_COST, sequence);
         if (entity instanceof Player player && !player.isCreative()) {
            if (BeyonderData.getSpirituality(entity) < cost) {
               return;
            }

            BeyonderData.reduceSpirituality(entity, cost);
         }

         setCooldown(entity, this.getId(), 1200);
         float charge = (float)Math.min(ticks, holdTime) / Math.max(1, holdTime);
         double multiplier = this.multiplier(entity);
         int radius = (int)((20.0F + 45.0F * charge) * multiplier);
         float damage = 2.5F * (float)multiplier * (0.6F + 1.4F * charge);
         int duration = (int)(100.0F + 300.0F * charge);
         boolean griefing = BeyonderData.isGriefingEnabled(entity);
         QUAKE.spawnCalamity(level, entity.position(), griefing, radius, damage, entity, false, duration);
         this.postUsed(level, entity.position(), entity, 70.0, 500, "explosion");
         if (charge >= 1.0F) {
            this.peak(level, entity, griefing, damage);
         }

         if (wrath(entity, 3)) {
            spend(entity, 200);
            this.eruptions(level, entity, entity.position(), radius, damage, duration, griefing);
         }
      }
   }

   private void npcEarthquake(ServerLevel level, LivingEntity entity) {
      boolean griefing = BeyonderData.isGriefingEnabled(entity);
      int radius = (int)(65.0F * this.multiplier(entity));
      float damage = 2.5F * this.baseDamage;
      Vec3 center = origin(entity);
      QUAKE.spawnCalamity(level, center, griefing, radius, damage, entity, false);
      this.postUsed(level, center, entity, 70.0, 500, "explosion");
      if (wrath(entity, 3)) {
         spend(entity, 200);
         this.eruptions(level, entity, center, radius, damage, 400, griefing);
      }
   }

   private void eruptions(ServerLevel level, LivingEntity entity, Vec3 center, int radius, float damage, int duration, boolean griefing) {
      ServerScheduler.scheduleForDuration(20, 20, duration, () -> {
         for (int i = 0; i < 4; i++) {
            double distance = radius * Math.sqrt(this.random.nextDouble());
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            int x = (int)Math.floor(center.x + Math.cos(angle) * distance);
            int z = (int)Math.floor(center.z + Math.sin(angle) * distance);
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            this.erupt(level, entity, new BlockPos(x, y, z), damage, griefing);
         }
      }, level);
   }

   private void erupt(ServerLevel level, LivingEntity entity, BlockPos pos, float damage, boolean griefing) {
      Vec3 at = Vec3.atBottomCenterOf(pos);
      FxHandler.play(level, "explosion", at, 0.8);
      level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, 20, 0.8, 1.2, 0.8, 0.2);
      level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.5, at.z, 30, 1.0, 1.5, 1.0, 0.08);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1.0, at.z, 15, 1.0, 1.5, 1.0, 0.05);
      level.playSound(null, pos, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2.0F, 0.7F + this.random.nextFloat() * 0.3F);
      level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 2.0F, 0.8F);

      for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, at, 3.5)) {
         if (AbilityUtil.mayDamage(entity, target)) {
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.FIRE, entity), damage * 2.0F);
            target.igniteForTicks(100);
         }
      }

      if (griefing && level.getBlockState(pos).isAir()) {
         level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
         ServerScheduler.scheduleDelayed(200, () -> {
            if (level.getBlockState(pos).is(Blocks.LAVA)) {
               level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
         }, level);
      }
   }

   private void peak(ServerLevel level, LivingEntity entity, boolean griefing, float damage) {
      Vec3 center = entity.position();
      FxHandler.play(level, "explosion", center, 3.0);
      level.playSound(null, entity.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), entity.getSoundSource(), 6.0F, 0.5F);
      level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, entity.getSoundSource(), 3.0F, 0.4F);
      AbilityUtil.damageNearbyEntities(level, entity, 8.0, ModDamageTypes.IMPACT, damage * 4.0F, center, true, true);
      if (griefing) {
         this.rift(level, entity);
      }
   }

   private void rift(ServerLevel level, LivingEntity entity) {
      Vec3 direction = entity.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
      if (direction.lengthSqr() < 0.01) {
         direction = new Vec3(1.0, 0.0, 0.0);
      }

      Vec3 side = new Vec3(-direction.z, 0.0, direction.x);
      int baseY = entity.blockPosition().getY() - 1;

      for (int step = 2; step <= 22; step++) {
         int width = step >= 5 && step <= 19 ? 1 : 0;

         for (int offset = -width; offset <= width; offset++) {
            Vec3 at = entity.position().add(direction.scale(step)).add(side.scale(offset));

            for (int depth = 0; depth <= 4; depth++) {
               BlockPos pos = BlockPos.containing(at.x, baseY - depth, at.z);
               BlockState state = level.getBlockState(pos);
               if (!(state.getDestroySpeed(level, pos) < 0.0F)) {
                  level.setBlockAndUpdate(pos, depth == 4 ? Blocks.LAVA.defaultBlockState() : Blocks.AIR.defaultBlockState());
               }
            }

            for (int up = 1; up <= 3; up++) {
               BlockPos above = BlockPos.containing(at.x, baseY + up, at.z);
               BlockState state = level.getBlockState(above);
               if (!state.isAir() && state.getDestroySpeed(level, above) >= 0.0F) {
                  level.setBlockAndUpdate(above, Blocks.AIR.defaultBlockState());
               }
            }
         }
      }

      FxHandler.play(level, "eruption", entity.position().add(direction.scale(11.0)), 0.6);
   }

   private void downpour(ServerLevel level, LivingEntity entity) {
      Vec3 startPos = aim(entity, 25);
      Vec3 cloudPos = startPos.add(0.0, 9.0, 0.0);
      this.postUsed(level, startPos, entity, 25.0, 600, "water", "water_strong");
      int sequence = AbilityUtil.getSeqWithArt(entity, this);
      double radius = sequence <= 3 ? 72.0 : 36.0;
      List<BlockPos> blocks = new ArrayList<>(AbilityUtil.getBlocksInCircle(level, startPos.add(0.0, -2.0, 0.0), radius));

      for (int i = -12; i < 13; i++) {
         blocks.addAll(AbilityUtil.getBlocksInCircle(level, startPos.add(0.0, i, 0.0), radius));
      }

      List<BlockPos> validBlocks = blocks.stream()
         .filter(
            b -> !level.getBlockState(b).getCollisionShape(level, b).isEmpty()
               && level.getBlockState(b.above()).getCollisionShape(level, b).isEmpty()
               && !level.getBlockState(b).is(Blocks.WATER)
         )
         .toList();
      boolean griefing = BeyonderData.isGriefingEnabled(entity);
      UUID downpourId = UUID.randomUUID();
      CataclysmBeaconingAbility.TorrentialDownpourData data = new CataclysmBeaconingAbility.TorrentialDownpourData(
         new Location(startPos, level), downpourId, false, BeyonderData.getSequence(entity), entity.getUUID(), radius
      );
      activeDownpours.add(data);
      TyrantWater.addDownpour(level, entity, startPos, radius, 12.0, 1200);
      PacketHandler.sendToNearbyPlayers(
         new PlayPhotonBlockEffectPacket("torrential_downpour", BlockPos.containing(cloudPos), 0.0, 0.0, 0.0, 1.6 * radius / 36.0, null, -1, false, true, null),
         level,
         startPos,
         Math.max(128.0, radius * 2.0)
      );
      int[] pulse = new int[]{0};
      ServerScheduler.scheduleForDuration(0, 4, 600, () -> {
         boolean isFrozen = isFrozen(downpourId);
         if (sequence <= 3 && entity instanceof ServerPlayer player && ++pulse[0] % 5 == 0) {
            highlight(level, player, startPos, radius);
         }

         level.playSound(null, cloudPos.x, cloudPos.y, cloudPos.z, SoundEvents.WEATHER_RAIN, SoundSource.WEATHER, 2.0F, 1.0F);
         if (griefing && !validBlocks.isEmpty()) {
            for (int i = 0; i < 10; i++) {
               BlockPos pos = validBlocks.get(this.random.nextInt(validBlocks.size()));
               BlockState state = level.getBlockState(pos);
               if (!state.getCollisionShape(level, pos).isEmpty() && !state.is(Blocks.WATER)) {
                  if (!isFrozen) {
                     level.setBlockAndUpdate(pos, this.random.nextBoolean() ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState());
                  } else {
                     level.setBlockAndUpdate(pos, this.random.nextBoolean() ? Blocks.AIR.defaultBlockState() : Blocks.ICE.defaultBlockState());
                  }
               }
            }
         }
      }, () -> activeDownpours.remove(data), level, () -> AbilityUtil.getTimeInArea(entity, new Location(startPos, level)));
      if (!level.isRaining()) {
         level.setWeatherParameters(0, 600, true, false);
      }
   }

   private static void highlight(ServerLevel level, ServerPlayer owner, Vec3 center, double radius) {
      AABB area = new AABB(center, center).inflate(radius, 24.0, radius);

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class, area, t -> t != owner && t.isAlive() && t.position().subtract(center).horizontalDistanceSqr() <= radius * radius
      )) {
         SubordinateUtils.highlightFor(target, owner, 30);
      }
   }

   private static Vec3 findWater(Level level, Vec3 around) {
      BlockPos origin = BlockPos.containing(around);
      BlockPos best = null;
      double bestDistance = Double.MAX_VALUE;

      for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-8, -6, -8), origin.offset(8, 6, 8))) {
         if (level.getFluidState(pos).is(FluidTags.WATER)) {
            double distance = pos.distSqr(origin);
            if (distance < bestDistance) {
               bestDistance = distance;
               best = pos.immutable();
            }
         }
      }

      if (best == null) {
         return null;
      } else {
         BlockPos surface = best;

         while (level.getFluidState(surface.above()).is(FluidTags.WATER) && surface.getY() < best.getY() + 32) {
            surface = surface.above();
         }

         return Vec3.atBottomCenterOf(surface).add(0.0, 0.9, 0.0);
      }
   }

   private void whirlpool(ServerLevel level, LivingEntity entity) {
      Vec3 aim = aim(entity, 30);
      Vec3 center = findWater(level, aim);
      if (center == null) {
         center = TyrantWater.surfaceAt(level, aim);
      }

      if (center == null && entity.isInWater()) {
         center = findWater(level, entity.position());
      }

      if (center == null) {
         center = TyrantWater.surfaceAt(level, entity.position());
      }

      if (center == null) {
         if (!forced()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.whirlpool.no_water").withColor(-14780161));
            setCooldown(entity, this.getId(), 0);
         }
      } else {
         Vec3 whirl = center;
         boolean wrathful = forced();
         int whirlThresholds = thresholds(entity);
         float damage = 4.0F * this.baseDamage;
         EffectManager.playEffect(60, whirl.x, whirl.y, whirl.z, level, EffectParams.of(200, 13.2F));
         level.playSound(null, BlockPos.containing(whirl), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.PLAYERS, 4.0F, 0.5F);
         this.postUsed(level, whirl, entity, 22.0, 200, "water", "water_strong");
         int[] tick = new int[]{0};
         ServerScheduler.scheduleForDuration(
            0,
            2,
            200,
            () -> {
               tick[0] += 2;
               if (tick[0] % 4 == 0) {
                  level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, whirl.x, whirl.y - 1.5, whirl.z, 4, 1.2000000000000002, 1.0, 1.2000000000000002, 0.05);
               }

               if (tick[0] % 20 == 0) {
                  level.playSound(null, BlockPos.containing(whirl), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, SoundSource.PLAYERS, 3.0F, 0.6F);
               }

               double suction = wrathful
                  ? 1.0 + 0.25 * whirlThresholds
                  : (WrathPassiveAbility.active(entity) ? 1.0 + 0.25 * RageHandler.reachedThresholds(entity) : 1.0);

               for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, whirl, 22.0)) {
                  if (!AllyUtil.areAllies(entity, target)) {
                     Vec3 offset = whirl.subtract(target.position());
                     double distance = offset.length();
                     if (!(distance < 0.001)) {
                        double balance = BalanceAbility.pullFactor(target);
                        if (balance > 0.0) {
                           Vec3 inward = offset.normalize();
                           Vec3 tangent = new Vec3(-inward.z, 0.0, inward.x);
                           boolean wet = target.isInWater() || TyrantWater.inZone(target);
                           boolean core = distance <= 3.0;
                           double pull = (wet ? 0.14 : 0.035) * Math.min(distance, 10.0) * suction * balance;
                           Vec3 motion = inward.scale(pull).add(tangent.scale((wet ? 0.6 : 0.12) * balance));
                           if (!wet && !core) {
                              target.setDeltaMovement(target.getDeltaMovement().add(motion));
                           } else {
                              target.setDeltaMovement(motion.add(0.0, -0.08, 0.0));
                              if (target instanceof Player player && player.getAbilities().flying) {
                                 player.getAbilities().flying = false;
                                 player.onUpdateAbilities();
                              }
                           }

                           target.hurtMarked = true;
                        }

                        if (distance <= 3.0 && tick[0] % 10 == 0 && AbilityUtil.mayDamage(entity, target)) {
                           target.hurt(ModDamageTypes.source(level, ModDamageTypes.WATER, entity), damage);
                           target.setAirSupply(Math.max(0, target.getAirSupply() - 30));
                        }
                     }
                  }
               }
            },
            level
         );
      }
   }

   private static boolean isFrozen(UUID downpourId) {
      return activeDownpours.stream().filter(d -> d.downpourId.equals(downpourId)).map(d -> d.frozen).findFirst().orElse(false);
   }

   public static HashSet<CataclysmBeaconingAbility.TorrentialDownpourData> getActiveDownpours() {
      return new HashSet<>(activeDownpours);
   }

   public static void freezeDownpour(UUID downpourId) {
      activeDownpours.stream().filter(d -> d.downpourId.equals(downpourId)).findFirst().ifPresent(d -> {
         activeDownpours.remove(d);
         activeDownpours.add(new CataclysmBeaconingAbility.TorrentialDownpourData(d.loc, d.downpourId, true, d.sequence, d.owner, d.radius));
      });
   }

   public static void cancelDownpour(UUID downpourId) {
      activeDownpours.removeIf(d -> d.downpourId.equals(downpourId));
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return NPCAI.attack(entity, 25.0) && NPCAI.worthy(entity) ? this.npcPick(entity, new int[]{0, 2, 3, 4, 5}) : -1;
   }

   private record Controlled(TornadoEntity tornado, UUID task, CataclysmBeaconingAbility.Finale finale) {
   }

   private record Finale(double radius, float damage) {
   }

   public record TorrentialDownpourData(Location loc, UUID downpourId, boolean frozen, int sequence, UUID owner, double radius) {
   }
}
