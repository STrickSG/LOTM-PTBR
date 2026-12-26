package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.RuleContest;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class AutocratAuthorityAbility extends SelectableAbility {
   private static final int LAW_DURATION = 2400;
   private static final double RADIUS = 20.0;
   private static final int OUTSIDE_GRACE = 200;
   private static final float COST_PER_SECOND = 1200.0F;
   private static final float WEAKENED_HIT = 0.4F;
   private static final int WRITER_SLOWNESS = 1;
   private static final List<AutocratAuthorityAbility.Zone> ZONES = new ArrayList<>();
   private static final Map<AutocratAuthorityAbility.Zone, Set<UUID>> HELD = new HashMap<>();
   private static final Map<AutocratAuthorityAbility.Zone, Set<UUID>> OUTSIDE = new HashMap<>();
   private static final double NEAR = 12.0;

   public AutocratAuthorityAbility(String id) {
      super(id, 90.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeImitated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
      this.canBeUsedByNPC = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 0);
   }

   @Override
   protected float getSpiritualityCost() {
      return 12000.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.autocrat_authority.no_passage",
         "ability.lotmcraft.autocrat_authority.no_mending",
         "ability.lotmcraft.autocrat_authority.no_rising",
         "ability.lotmcraft.autocrat_authority.no_witnessing"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         switch (selectedAbility) {
            case 0:
               this.decree(serverLevel, player, AutocratAuthorityAbility.Law.NO_PASSAGE, "lotm.black_emperor.autocrat.no_passage");
               break;
            case 1:
               this.decree(serverLevel, player, AutocratAuthorityAbility.Law.NO_MENDING, "lotm.black_emperor.autocrat.no_mending");
               break;
            case 2:
               this.decree(serverLevel, player, AutocratAuthorityAbility.Law.NO_RISING, "lotm.black_emperor.autocrat.no_rising");
               break;
            case 3:
               this.decree(serverLevel, player, AutocratAuthorityAbility.Law.NO_WITNESSING, "lotm.black_emperor.autocrat.no_witnessing");
         }
      }
   }

   private void decree(ServerLevel level, ServerPlayer player, AutocratAuthorityAbility.Law law, String message) {
      write(player, level, law, 2400);
      FxHandler.playWide(level, "autocrat_decree", player.position(), 1.0, 160.0);
      level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4F, 0.6F);

      for (LivingEntity entity : AbilityUtil.getNearbyEntities(null, level, player.position(), 20.0)) {
         if (entity instanceof ServerPlayer target) {
            AuthoritySupport.sendAuthorityMessage(player, target, message);
         }
      }

      AuthoritySupport.bar(player, "lotm.black_emperor.autocrat.law_written_for", 120);
   }

   private static void write(ServerPlayer owner, ServerLevel level, AutocratAuthorityAbility.Law law, int ticks) {
      ZONES.removeIf(zone -> zone.owner.equals(owner.getUUID()) && zone.law == law);
      ZONES.add(new AutocratAuthorityAbility.Zone(owner.getUUID(), level, owner.position(), law, BeyonderData.getSequence(owner), level.getGameTime() + ticks));
   }

   public static void clearServerState() {
      ZONES.clear();
      HELD.clear();
      OUTSIDE.clear();
   }

   public static boolean abolish(LivingEntity owner) {
      if (owner == null) {
         return false;
      } else {
         boolean removed = false;

         for (AutocratAuthorityAbility.Zone zone : List.copyOf(ZONES)) {
            if (zone.owner.equals(owner.getUUID())) {
               ZONES.remove(zone);
               HELD.remove(zone);
               OUTSIDE.remove(zone);
               removed = true;
            }
         }

         return removed;
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (ZONES.isEmpty()) {
         return;
      }
      if (!(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      if (!(player.level() instanceof ServerLevel level)) {
         return;
      }

      long var13 = level.getGameTime();

      for (AutocratAuthorityAbility.Zone zone : List.copyOf(ZONES)) {
         if (zone.law == AutocratAuthorityAbility.Law.NO_PASSAGE && zone.level == level && var13 < zone.until && zone.holds(player)) {
            boolean within = insideRing(zone, level, player.position(), var13);
            if (zone.owner.equals(player.getUUID())) {
               if (within) {
                  player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 1, false, false, false));
               }
            } else {
               Set<UUID> held = HELD.computeIfAbsent(zone, z -> new HashSet<>());
               Set<UUID> outside = OUTSIDE.computeIfAbsent(zone, z -> new HashSet<>());
               if (within) {
                  if (outside.remove(player.getUUID())) {
                     moveToEdge(zone, player, false);
                     AuthoritySupport.bar(player, "lotm.black_emperor.autocrat_authority.no_passage_the_law_holds");
                  } else {
                     held.add(player.getUUID());
                  }
               } else {
                  double near = 1024.0;
                  if (held.contains(player.getUUID())) {
                     if (flatDistanceSqr(player.position(), zone.center) > near) {
                        held.remove(player.getUUID());
                     } else {
                        moveToEdge(zone, player, true);
                        AuthoritySupport.bar(player, "lotm.black_emperor.autocrat_authority.no_passage_the_law_holds");
                     }
                  } else if (flatDistanceSqr(player.position(), zone.center) < near) {
                     outside.add(player.getUUID());
                  }
               }
            }
         }
      }
   }

   private static void moveToEdge(AutocratAuthorityAbility.Zone zone, ServerPlayer player, boolean inside) {
      Vec3 offset = player.position().subtract(zone.center);
      double distance = Math.sqrt(offset.x * offset.x + offset.z * offset.z);
      if (distance < 0.001) {
         offset = new Vec3(1.0, 0.0, 0.0);
         distance = 1.0;
      }

      double radius = inside ? 19.5 : 20.5;
      double x = zone.center.x + offset.x / distance * radius;
      double z = zone.center.z + offset.z / distance * radius;
      Vec3 radial = new Vec3(offset.x / distance, 0.0, offset.z / distance);
      Vec3 motion = player.getDeltaMovement();
      Vec3 along = motion.subtract(radial.scale(motion.x * radial.x + motion.z * radial.z));
      player.connection.teleport(x, player.getY(), z, player.getYRot(), player.getXRot());
      player.setDeltaMovement(along.x, motion.y, along.z);
      player.hurtMarked = true;
   }

   private static void clear(LivingEntity owner) {
      if (owner != null) {
         for (AutocratAuthorityAbility.Zone zone : List.copyOf(ZONES)) {
            if (zone.owner.equals(owner.getUUID())) {
               ZONES.remove(zone);
               HELD.remove(zone);
               OUTSIDE.remove(zone);
            }
         }
      }
   }

   private static void drawZone(AutocratAuthorityAbility.Zone zone) {
      String fx = switch (zone.law) {
         case NO_PASSAGE -> "autocrat_law_passage";
         case NO_MENDING -> "autocrat_law_mending";
         case NO_RISING -> "autocrat_law_rising";
         case NO_WITNESSING -> "autocrat_law_witnessing";
      };
      FxHandler.playWide(zone.level, fx, zone.center, 1.0, 160.0);
   }

   private static double flatDistanceSqr(Vec3 a, Vec3 b) {
      double dx = a.x - b.x;
      double dz = a.z - b.z;
      return dx * dx + dz * dz;
   }

   private static boolean insideRing(AutocratAuthorityAbility.Zone zone, ServerLevel level, Vec3 pos, long now) {
      return zone.level == level && now < zone.until && flatDistanceSqr(zone.center, pos) <= 400.0;
   }

   private static boolean inside(AutocratAuthorityAbility.Zone zone, ServerLevel level, Vec3 pos, long now) {
      return zone.level == level && now < zone.until && zone.center.distanceToSqr(pos) <= 400.0;
   }

   private static boolean inside(AutocratAuthorityAbility.Law law, ServerLevel level, Vec3 pos) {
      return zoneOf(law, level, pos) != null;
   }

   private static AutocratAuthorityAbility.Zone zoneOf(AutocratAuthorityAbility.Law law, ServerLevel level, Vec3 pos) {
      long now = level.getGameTime();

      for (AutocratAuthorityAbility.Zone zone : List.copyOf(ZONES)) {
         if (zone.law == law && inside(zone, level, pos, now)) {
            return zone;
         }
      }

      return null;
   }

   private static ServerPlayer writerOf(AutocratAuthorityAbility.Zone zone) {
      ServerPlayer owner = zone.level.getServer().getPlayerList().getPlayer(zone.owner);
      return owner != null && owner.level() == zone.level ? owner : null;
   }

   public static boolean blocksPassage(ServerLevel level, Vec3 pos) {
      return inside(AutocratAuthorityAbility.Law.NO_PASSAGE, level, pos);
   }

   public static boolean blocksPassage(ServerLevel level, Vec3 from, Vec3 to) {
      return blocksPassage(level, from) || blocksPassage(level, to);
   }

   public static boolean blocksPassage(LivingEntity entity, ServerLevel level, Vec3 from, Vec3 to) {
      AutocratAuthorityAbility.Zone zone = zoneOf(AutocratAuthorityAbility.Law.NO_PASSAGE, level, from);
      if (zone == null) {
         zone = zoneOf(AutocratAuthorityAbility.Law.NO_PASSAGE, level, to);
      }

      return zone != null && zone.holds(entity) && !zone.owner.equals(entity.getUUID());
   }

   @SubscribeEvent
   public static void onTeleport(EntityTeleportEvent event) {
      if (!(event.getEntity() instanceof LivingEntity entity)) {
         return;
      }
      if (!(entity.level() instanceof ServerLevel level)) {
         return;
      }

      Vec3 var8 = entity.position();
      Vec3 to = new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ());
      AutocratAuthorityAbility.Zone zone = zoneOf(AutocratAuthorityAbility.Law.NO_PASSAGE, level, var8);
      if (zone == null) {
         zone = zoneOf(AutocratAuthorityAbility.Law.NO_PASSAGE, level, to);
      }

      if (zone == null || !zone.holds(entity)) {
         return;
      }
      if (zone.owner.equals(entity.getUUID())) {
         return;
      }

      event.setCanceled(true);
      if (entity instanceof ServerPlayer player) {
         AuthoritySupport.bar(player, "lotm.black_emperor.autocrat_authority.no_passage_the_law_holds");
      }

      AuthoritySupport.brokenLaw(entity, writerOf(zone));
   }

   @SubscribeEvent
   public static void onHeal(LivingHealEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level().isClientSide()) {
         return;
      }
      if (!(entity.level() instanceof ServerLevel level)) {
         return;
      }

      AutocratAuthorityAbility.Zone zone = zoneOf(AutocratAuthorityAbility.Law.NO_MENDING, level, entity.position());
      if (zone != null && zone.holds(entity)) {
         event.setAmount(0.0F);
      }
   }

   @SubscribeEvent
   public static void onEffect(Applicable event) {
      LivingEntity entity = event.getEntity();
      if (entity.level().isClientSide()) {
         return;
      }
      if (!(entity.level() instanceof ServerLevel level)) {
         return;
      }

      MobEffect effect = (MobEffect)event.getEffectInstance().getEffect().value();
      if (effect != MobEffects.LEVITATION.value() && effect != MobEffects.SLOW_FALLING.value()) {
         if (effect == MobEffects.REGENERATION.value() || effect == MobEffects.ABSORPTION.value() || effect == MobEffects.HEALTH_BOOST.value()) {
            AutocratAuthorityAbility.Zone zone = zoneOf(AutocratAuthorityAbility.Law.NO_MENDING, level, entity.position());
            if (zone == null || !zone.holds(entity)) {
               return;
            }

            event.setResult(Result.DO_NOT_APPLY);
            AuthoritySupport.brokenLaw(entity, writerOf(zone));
         }
      } else {
         AutocratAuthorityAbility.Zone zone = zoneOf(AutocratAuthorityAbility.Law.NO_RISING, level, entity.position());
         if (zone != null && zone.holds(entity)) {
            event.setResult(Result.DO_NOT_APPLY);
            AuthoritySupport.brokenLaw(entity, writerOf(zone));
         }
      }
   }

   @SubscribeEvent
   public static void onJump(LivingJumpEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level() instanceof ServerLevel level) {
         AutocratAuthorityAbility.Zone zone = zoneOf(AutocratAuthorityAbility.Law.NO_RISING, level, entity.position());
         if (zone != null && zone.holds(entity)) {
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x, 0.0, motion.z);
            entity.resetFallDistance();
            AuthoritySupport.brokenLaw(entity, writerOf(zone));
         }
      }
   }

   @SubscribeEvent
   public static void onTarget(LivingChangeTargetEvent event) {
      LivingEntity next = event.getNewAboutToBeSetTarget();
      if (next == null) {
         return;
      }
      if (AuthoritySupport.breaking(event.getEntity())) {
         return;
      }
      if (!(event.getEntity().level() instanceof ServerLevel level)) {
         return;
      }

      AutocratAuthorityAbility.Zone zone = zoneOf(AutocratAuthorityAbility.Law.NO_WITNESSING, level, next.position());
      if (zone != null && zone.holds(event.getEntity())) {
         event.setCanceled(true);
         if (event.getEntity() instanceof Mob mob) {
            mob.setTarget(null);
         }
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      LivingEntity victim = event.getEntity();
      if (victim.level().isClientSide()) {
         return;
      }
      if (!(victim.level() instanceof ServerLevel level)) {
         return;
      }
      if (AuthoritySupport.breaking(victim)) {
         return;
      }
      if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) {
         return;
      }
      if (attacker == victim) {
         return;
      }

      AutocratAuthorityAbility.Zone zone = zoneOf(AutocratAuthorityAbility.Law.NO_WITNESSING, level, victim.position());
      if (zone == null || !zone.holds(victim)) {
         return;
      }
      if (!zone.owner.equals(attacker.getUUID())) {
         event.setAmount(event.getAmount() * 0.4F);
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      clear(event.getEntity());
   }

   @SubscribeEvent
   public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
      if (event.getServer().getTickCount() % 20 == 0) {
         for (AutocratAuthorityAbility.Zone zone : List.copyOf(ZONES)) {
            long now = zone.level.getGameTime();
            if (now >= zone.until) {
               ZONES.remove(zone);
               HELD.remove(zone);
               OUTSIDE.remove(zone);
            } else {
               if (event.getServer().getTickCount() % 40 == 0) {
                  drawZone(zone);
               }

               ServerPlayer owner = zone.level.getServer().getPlayerList().getPlayer(zone.owner);
               if (owner != null && owner.level() == zone.level) {
                  if (inside(zone, zone.level, owner.position(), now)) {
                     zone.outsideSince = -1L;
                  } else if (zone.outsideSince < 0L) {
                     zone.outsideSince = now;
                  } else if (now - zone.outsideSince >= 200L) {
                     ZONES.remove(zone);
                     HELD.remove(zone);
                     OUTSIDE.remove(zone);
                     AuthoritySupport.bar(owner, "lotm.black_emperor.autocrat_authority.the_law_lapses_you_left");
                  }
               } else {
                  zone.outsideSince = -1L;
               }
            }
         }

         drain(event.getServer());
      }
   }

   private static void drain(MinecraftServer server) {
      Set<UUID> owners = new HashSet<>();

      for (AutocratAuthorityAbility.Zone zone : ZONES) {
         owners.add(zone.owner);
      }

      for (UUID ownerId : owners) {
         ServerPlayer owner = server.getPlayerList().getPlayer(ownerId);
         if (owner != null && !owner.hasInfiniteMaterials()) {
            if (BeyonderData.getSpirituality(owner) < 1200.0F) {
               for (AutocratAuthorityAbility.Zone zone : List.copyOf(ZONES)) {
                  if (zone.owner.equals(ownerId)) {
                     ZONES.remove(zone);
                     HELD.remove(zone);
                     OUTSIDE.remove(zone);
                  }
               }

               AuthoritySupport.bar(owner, "lotm.black_emperor.autocrat_authority.the_law_lapses_nothing_is");
            } else {
               BeyonderData.reduceSpirituality(owner, 1200.0F);
            }
         }
      }
   }

   public static enum Law {
      NO_PASSAGE,
      NO_MENDING,
      NO_RISING,
      NO_WITNESSING;
   }

   private static final class Zone {
      final UUID owner;
      final ServerLevel level;
      final Vec3 center;
      final AutocratAuthorityAbility.Law law;
      final int sequence;
      final long until;
      long outsideSince = -1L;

      Zone(UUID owner, ServerLevel level, Vec3 center, AutocratAuthorityAbility.Law law, int sequence, long until) {
         this.owner = owner;
         this.level = level;
         this.center = center;
         this.law = law;
         this.sequence = sequence;
         this.until = until;
      }

      boolean holds(LivingEntity entity) {
         return RuleContest.sequenceOf(entity) >= this.sequence;
      }
   }
}
