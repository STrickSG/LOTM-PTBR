package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.ThunderGod;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.ElectromagneticTornadoEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.GiantLightningEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public class DreadfulHeavenAbility extends ToggleAbility {
   private static final double RADIUS = 99.0;
   private static final int TORNADOES = 6;
   private static final float TORNADO_DAMAGE = 11.2F;
   private static final float PUNISHMENT_DAMAGE = 90.0F;
   private static final float FLOOD_DAMAGE = 8.4F;
   private static final int PUNISH_INTERVAL = 40;
   private static final int FLOOD_INTERVAL = 20;
   private static final int TERROR_INTERVAL = 200;
   private static final int TERROR_MIN = 40;
   private static final int TERROR_MAX = 80;
   private static final int FLOOD_FX_INTERVAL = 100;
   private static final int FLOOD_RISE = 30;
   private static final int DIVINATION_SEAL = 30;
   private static final String[] DIVINATION = new String[]{
      "decryption_ability",
      "revelation_of_fate_ability",
      "danger_premonition_ability",
      "danger_premonition_divination_ability",
      "spirit_vision_ability",
      "foresight_ability",
      "divination_ability"
   };
   private static final Map<UUID, DreadfulHeavenAbility.Heaven> HEAVENS = new ConcurrentHashMap<>();

   public DreadfulHeavenAbility(String id) {
      super(id, "explosion", "purification");
      this.tickRate = 5;
      this.canBeShared = false;
      this.canBeCopied = false;
      this.canBeImitated = false;
      this.interactionRadius = 99.0;
      this.interactionCacheTicks = 20;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 150.0F;
   }

   public static boolean blocksDivination(LivingEntity caster, LivingEntity target) {
      if (target == null) {
         return false;
      } else {
         for (Entry<UUID, DreadfulHeavenAbility.Heaven> entry : HEAVENS.entrySet()) {
            DreadfulHeavenAbility.Heaven heaven = entry.getValue();
            if ((caster == null || !entry.getKey().equals(caster.getUUID()))
               && target.level().dimension() == heaven.dimension()
               && target.position().distanceToSqr(heaven.center()) <= 9801.0) {
               return true;
            }
         }

         return false;
      }
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         Vec3 center = entity.position();
         serverLevel.setWeatherParameters(0, 1200, true, true);
         UUID cloud = EffectManager.playEffect(65, center.x, center.y + 50.0, center.z, serverLevel, EffectParams.of(72000, 99.0F, 1.0F));
         HEAVENS.put(
            entity.getUUID(),
            new DreadfulHeavenAbility.Heaven(serverLevel.dimension(), center, new ArrayList<>(), this.multiplier(entity), serverLevel.getGameTime(), cloud)
         );
         serverLevel.playSound(null, BlockPos.containing(center), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 16.0F, 0.3F);
         serverLevel.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_ROAR, SoundSource.WEATHER, 8.0F, 0.3F);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         DreadfulHeavenAbility.Heaven heaven = HEAVENS.get(entity.getUUID());
         if (heaven != null && serverLevel.dimension() == heaven.dimension()) {
            long now = serverLevel.getGameTime() - heaven.start();
            this.tornadoes(serverLevel, entity, heaven);
            if (now % 100L < this.tickRate) {
               double rise = Math.min(30.0, now / 100.0);
               EffectManager.playEffect(61, heaven.center().x, heaven.center().y + rise, heaven.center().z, serverLevel, EffectParams.of(110, 99.0F));
            }

            List<LivingEntity> inside = new ArrayList<>();

            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, heaven.center(), 99.0)) {
               if (!AllyUtil.areAllies(entity, target) && !(target instanceof Player player && (player.isCreative() || player.isSpectator()))) {
                  inside.add(target);
               }
            }

            int casterSequence = BeyonderData.getSequence(entity);
            boolean flood = now % 20L < this.tickRate;
            boolean terror = now % 200L < this.tickRate;

            for (LivingEntity target : inside) {
               blindDivination(serverLevel, entity, target);
               int targetSequence = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10;
               if (targetSequence - casterSequence >= 2) {
                  ImmaterialForm.pierce(
                     () -> SubstitutionHelper.bypass(
                        target, () -> target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.DESTRUCTION, entity), Float.MAX_VALUE)
                     )
                  );
               } else {
                  if (flood) {
                     target.invulnerableTime = 0;
                     target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.LIGHTNING, entity), 8.4F * heaven.multiplier());
                  }

                  if (terror) {
                     int ticks = FearResistanceAbility.duration(target, 40 + this.random.nextInt(41));
                     LightningAbility.stun(target, ticks);
                     AbilityUtil.sealAllTargetAbilities(entity, target, "dreadful_heaven", ticks);
                  }
               }
            }

            if (now % 40L < this.tickRate && !inside.isEmpty()) {
               LivingEntity victim = inside.get(this.random.nextInt(inside.size()));
               GiantLightningEntity lightning = new GiantLightningEntity(
                  serverLevel, entity, victim.position(), 50, 0, 90.0F * heaven.multiplier(), BeyonderData.isGriefingEnabled(entity), 0.0F, 120.0F, 6628008
               );
               lightning.clearBranches();
               lightning.setPiercing(true);
               lightning.setStriker((hit, amount) -> ThunderGod.punish(serverLevel, entity, hit, amount));
               serverLevel.addFreshEntity(lightning);
            }
         } else {
            this.cancel(serverLevel, entity);
         }
      }
   }

   private void tornadoes(ServerLevel level, LivingEntity entity, DreadfulHeavenAbility.Heaven heaven) {
      heaven.tornadoes().removeIf(id -> {
         Entity patt0$temp = level.getEntity(id);
         return !(patt0$temp instanceof Entity) || !patt0$temp.isAlive() || patt0$temp.position().distanceToSqr(heaven.center()) > 9801.0;
      });

      while (heaven.tornadoes().size() < 6) {
         double angle = this.random.nextDouble() * Math.PI * 2.0;
         double distance = 79.2 * Math.sqrt(this.random.nextDouble());
         double x = heaven.center().x + Math.cos(angle) * distance;
         double z = heaven.center().z + Math.sin(angle) * distance;
         ElectromagneticTornadoEntity tornado = new ElectromagneticTornadoEntity(
            (EntityType<?>)ModEntities.ELECTROMAGNETIC_TORNADO.get(), level, 0.4F, 11.2F * heaven.multiplier(), entity, null
         );
         tornado.setPos(x, level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(x), (int)Math.floor(z)), z);
         level.addFreshEntity(tornado);
         heaven.tornadoes().add(tornado.getUUID());
      }
   }

   private static void blindDivination(ServerLevel level, LivingEntity source, LivingEntity target) {
      for (String id : DIVINATION) {
         if (LOTMCraft.abilityHandler.getById(id) instanceof ToggleAbility toggle && toggle.isActiveForEntity(target)) {
            toggle.forceCancel(level, target);
         }

         AbilityUtil.sealSpecificTargetAbility(source, target, id, "dreadful_heaven", 30);
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      DreadfulHeavenAbility.Heaven heaven = HEAVENS.remove(entity.getUUID());
      if (heaven != null && level instanceof ServerLevel serverLevel) {
         ServerLevel heavenLevel = serverLevel.getServer().getLevel(heaven.dimension());
         if (heaven.cloud() != null) {
            EffectManager.cancelEffect(heaven.cloud(), heavenLevel != null ? heavenLevel : serverLevel);
         }

         for (UUID id : heaven.tornadoes()) {
            Entity tornado = serverLevel.getEntity(id);
            if (tornado != null) {
               tornado.discard();
            }
         }
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return NPCAI.attack(entity, 60.0) && NPCAI.worthy(entity);
   }

   private record Heaven(ResourceKey<Level> dimension, Vec3 center, List<UUID> tornadoes, float multiplier, long start, UUID cloud) {
   }
}
