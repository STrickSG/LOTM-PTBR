package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.SeaKingdom;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantWater;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.BalanceAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningEntity;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

public class MutualDestructionAbility extends Ability {
   public static final String ID = "mutual_destruction_ability";
   private static final int CHANNEL_TICKS = 200;
   private static final int COOLDOWN = 2400;
   private static final int HOLD_TIMEOUT = 10;
   private static final int INTERVAL = 2;
   private static final float[] COST = new float[]{16000.0F, 8000.0F, 5000.0F, 3500.0F};
   private static final double PULL_RADIUS = 96.0;
   private static final double ZONE_RADIUS = 14.0;
   private static final double CORE_RADIUS = 4.0;
   private static final double MIN_PULL = 0.08;
   private static final double MAX_PULL = 0.7;
   private static final double SWIRL = 0.35;
   private static final float TORNADO_SIZE = 2.5F;
   private static final float TORNADO_DAMAGE = 3.8F;
   private static final float WHIRLPOOL_DAMAGE = 3.8F;
   private static final float DETONATION_DAMAGE = 76.0F;
   private static final int BOLTS = 24;
   private static final int COLOR = 1157341;
   private static final int GLOBAL_INTERVAL = 100;
   private static final double GLOBAL_MIN_DISTANCE = 16.0;
   private static final double GLOBAL_MAX_DISTANCE = 40.0;
   private static final float RULER_DETONATION_FACTOR = 2.0F;
   private static final Map<UUID, MutualDestructionAbility.Channel> CHANNELS = new ConcurrentHashMap<>();

   public MutualDestructionAbility(String id) {
      super(id, 120.0F, "water", "water_strong", "explosion");
      this.isHoldable(200, new int[0]);
      this.canBeUsedByNPC = false;
      this.postsUsedAbilityEventManually = true;
      this.interactionRadius = 96.0;
      this.baseDamage = 1.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 670.0F;
   }

   private static float cost(int sequence) {
      return COST[Math.max(0, Math.min(sequence, COST.length - 1))];
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
   }

   @Override
   public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      MutualDestructionAbility.Channel channel = CHANNELS.get(entity.getUUID());
      if (channel == null) {
         if (ticks < holdTime) {
            this.start(level, entity);
         }
      } else {
         channel.lastHeld()[0] = level.getGameTime();
         if (ticks % 20 == 0 && ticks < holdTime) {
            level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2.0F, 0.5F + (float)ticks / holdTime);
            level.playSound(
               null,
               entity.blockPosition(),
               SoundEvents.LIGHTNING_BOLT_THUNDER,
               SoundSource.WEATHER,
               1.0F + (float)ticks / holdTime * 3.0F,
               1.6F - (float)ticks / holdTime
            );
         }

         if (ticks >= holdTime) {
            this.detonate(level, entity);
         }
      }
   }

   @Override
   public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      if (CHANNELS.containsKey(entity.getUUID())) {
         abort(level, entity);
      }
   }

   private void start(ServerLevel level, LivingEntity entity) {
      if (entity instanceof Player player && !player.isCreative()) {
         float cost = cost(AbilityUtil.getSeqWithArt(entity, this));
         if (BeyonderData.getSpirituality(entity) < cost) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.mutual_destruction.no_spirituality").withColor(1157341));
            return;
         }

         BeyonderData.reduceSpirituality(entity, cost);
      }

      Vec3 center = entity.position();
      float multiplier = this.multiplier(entity);
      TornadoEntity tornado = new TornadoEntity((EntityType<?>)ModEntities.TORNADO.get(), level, 0.0F, 3.8F * multiplier, entity, null, 2.5F);
      tornado.setPos(center);
      tornado.setRise(20);
      tornado.setSevering(true);
      tornado.setMaxLifeTicks(240);
      level.addFreshEntity(tornado);
      TyrantWater.addZone(level, entity, center, 14.0, 220, 0.0F);
      UUID[] fx = new UUID[]{
         EffectManager.playEffect(60, center.x, center.y + 0.2, center.z, level, EffectParams.of(200, 8.4F)),
         EffectManager.playEffect(76, center.x, center.y, center.z, level, EffectParams.of(200, 14.0F))
      };
      level.playSound(null, entity.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.PLAYERS, 4.0F, 0.5F);
      level.playSound(null, entity.blockPosition(), (SoundEvent)SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 3.0F, 0.4F);
      MutualDestructionAbility.Channel channel = new MutualDestructionAbility.Channel(
         center, tornado, new UUID[1], new HashSet<>(), new long[]{level.getGameTime()}, fx
      );
      CHANNELS.put(entity.getUUID(), channel);
      boolean ruler = SeaKingdom.ruler(entity);
      if (ruler) {
         ImmaterialForm.enter(entity, ImmaterialForm.Form.LIGHT, "mutual_destruction_ability");

         for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(Component.translatable("ability.lotmcraft.mutual_destruction.global_warning").withColor(1157341));
         }
      }

      int[] tick = new int[]{0};
      channel.task()[0] = ServerScheduler.scheduleUntil(
         level,
         () -> {
            if (ruler && tick[0] % 100 == 0) {
               calamities(level, entity, false);
            }

            tick[0] += 2;
            this.pull(level, entity, channel, multiplier, tick[0]);
         },
         2,
         () -> {
            if (CHANNELS.get(entity.getUUID()) == channel) {
               abort(level, entity);
            }
         },
         () -> CHANNELS.get(entity.getUUID()) != channel || !entity.isAlive() || entity.level() != level || level.getGameTime() - channel.lastHeld()[0] > 10L,
         () -> 1.0
      );
   }

   private void pull(ServerLevel level, LivingEntity entity, MutualDestructionAbility.Channel channel, float multiplier, int tick) {
      Vec3 center = channel.center();
      if (channel.tornado().isAlive()) {
         channel.tornado().setPos(center);
      }

      for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, 96.0)) {
         if (AbilityUtil.mayDamage(entity, target)) {
            Vec3 offset = center.subtract(target.position());
            double distance = offset.horizontalDistance();
            if (distance <= 14.0) {
               channel.dragged().add(target.getUUID());
            }

            double balance = BalanceAbility.pullFactor(target);
            if (balance > 0.0 && distance > 0.001) {
               Vec3 inward = new Vec3(offset.x, 0.0, offset.z).normalize();
               Vec3 tangent = new Vec3(-inward.z, 0.0, inward.x);
               if (distance <= 4.0) {
                  target.setDeltaMovement(inward.scale(0.15 * balance).add(tangent.scale(0.35 * balance)).add(0.0, -0.08, 0.0));
               } else {
                  double strength = Math.min(0.7, 0.08 + distance * 0.008) * balance;
                  Vec3 motion = inward.scale(strength).add(tangent.scale(0.105 * balance)).add(0.0, offset.y > 0.0 ? 0.04 : 0.0, 0.0);
                  target.setDeltaMovement(target.getDeltaMovement().scale(0.5).add(motion));
               }

               if (target instanceof Player player && player.getAbilities().flying) {
                  player.getAbilities().flying = false;
                  player.onUpdateAbilities();
               }

               target.hurtMarked = true;
            }

            if (distance <= 4.0 && tick % 10 == 0) {
               target.hurt(ModDamageTypes.source(level, ModDamageTypes.WATER, entity), 3.8F * multiplier);
               target.setAirSupply(Math.max(0, target.getAirSupply() - 30));
            }
         }
      }
   }

   private static void calamities(ServerLevel level, LivingEntity entity, boolean quake) {
      if (LOTMCraft.abilityHandler.getById("cataclysm_beaconing_ability") instanceof CataclysmBeaconingAbility cataclysm) {
         for (ServerPlayer player : level.players()) {
            if (player != entity && !player.isSpectator() && !AllyUtil.areAllies(entity, player)) {
               double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
               double distance = 16.0 + level.getRandom().nextDouble() * 24.0;
               double x = player.getX() + Math.cos(angle) * distance;
               double z = player.getZ() + Math.sin(angle) * distance;
               Vec3 at = new Vec3(x, level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(x), (int)Math.floor(z)), z);
               if (quake) {
                  cataclysm.quake(level, entity, player.position());
               } else {
                  cataclysm.unleash(level, entity, at);
               }
            }
         }
      }
   }

   private static MutualDestructionAbility.Channel end(ServerLevel level, LivingEntity entity) {
      ImmaterialForm.exit(entity, "mutual_destruction_ability");
      MutualDestructionAbility.Channel channel = CHANNELS.remove(entity.getUUID());
      if (channel == null) {
         return null;
      } else {
         if (channel.task()[0] != null) {
            ServerScheduler.cancel(channel.task()[0]);
         }

         if (channel.tornado().isAlive()) {
            channel.tornado().discard();
         }

         for (UUID fx : channel.fx()) {
            if (fx != null) {
               EffectManager.cancelEffect(fx, level);
            }
         }

         TyrantWater.drainNear(level, channel.center(), 1.0);
         return channel;
      }
   }

   private static void abort(ServerLevel level, LivingEntity entity) {
      MutualDestructionAbility.Channel channel = end(level, entity);
      if (channel != null) {
         Vec3 center = channel.center();
         level.playSound(null, center.x, center.y, center.z, (SoundEvent)SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.5F, 1.4F);
         AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.mutual_destruction.cancelled").withColor(1157341));
      }
   }

   private void detonate(ServerLevel level, LivingEntity entity) {
      MutualDestructionAbility.Channel channel = end(level, entity);
      if (channel != null) {
         ((AbilityCooldownComponent)entity.getData(ModAttachments.COOLDOWN_COMPONENT)).setCooldown(this.getId(), 2400);
         AbilityCooldownComponent.syncToClient(entity);
         Vec3 center = channel.center();
         boolean ruler = SeaKingdom.ruler(entity);
         float damage = 76.0F * this.multiplier(entity) * (ruler ? 2.0F : 1.0F);
         if (ruler) {
            calamities(level, entity, true);
         }

         EffectManager.playEffect(77, center.x, center.y, center.z, level, EffectParams.ofParams(14.0F));
         level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 10.0F, 0.4F);
         level.playSound(null, center.x, center.y, center.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.WEATHER, 8.0F, 0.5F);

         for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2) * i / 24.0;
            double distance = 14.0 * (0.2 + 0.8 * level.getRandom().nextDouble());
            Vec3 ground = center.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);
            level.addFreshEntity(new LightningEntity(level, entity, ground.add(0.0, 28.0, 0.0), 0.0, 3, 30.0F, new Vec3(0.0, -1.0, 0.0), 1157341));
         }

         Set<LivingEntity> victims = new HashSet<>();

         for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, 96.0)) {
            if (AbilityUtil.mayDamage(entity, target) && (channel.dragged().contains(target.getUUID()) || target.position().distanceTo(center) <= 14.0)) {
               victims.add(target);
            }
         }

         for (LivingEntity targetx : victims) {
            LightningAbility.smite(level, entity, targetx, damage);
            LightningAbility.stun(targetx, 60);
            EffectManager.playEffect(62, targetx.getX(), targetx.getY(), targetx.getZ(), level, EffectParams.ofParams(targetx.getBbHeight()));
         }

         NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, center, entity, this, this.getInteractionFlags(), 28.0, 200));

         for (ServerPlayer player : List.copyOf(level.players())) {
            if (player != entity && !player.isSpectator() && !player.isCreative()) {
               annihilate(level, entity, player);
            }
         }

         annihilate(level, entity, entity);
      }
   }

   private static void annihilate(ServerLevel level, LivingEntity caster, LivingEntity target) {
      if (target.isAlive()) {
         target.invulnerableTime = 0;
         ImmaterialForm.pierce(
            () -> SubstitutionHelper.bypass(target, () -> target.hurt(ModDamageTypes.source(level, ModDamageTypes.DESTRUCTION, caster), Float.MAX_VALUE))
         );
      }
   }

   private record Channel(Vec3 center, TornadoEntity tornado, UUID[] task, Set<UUID> dragged, long[] lastHeld, UUID[] fx) {
   }
}
