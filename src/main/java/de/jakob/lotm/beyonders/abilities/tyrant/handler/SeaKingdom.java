package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.attachments.SeaKingdomData;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.door.SpaceConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.FogOfWarAbility;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class SeaKingdom {
   private static final Set<ResourceLocation> SEAS = Set.of(
      ModDimensions.RIVER_OF_FATE_DIMENSION_KEY.location(), ModDimensions.SUBCONSCIOUS_SEA_DIMENSION_KEY.location()
   );
   public static final int RADIUS = 128;
   private static final int MIN_WATER = 1000;
   private static final int SUBORDINATES = 25;
   private static final int RESPAWN_TICKS = 12000;
   private static final int RAGE_TICKS = 6000;
   private static final int ECHO_LIMIT = 64;
   private static final double ECHO_VIEW = 48.0;
   private static final int MONITOR_COOLDOWN = 100;
   private static final double UNNOTICED_RANGE = 48.0;
   private static final int TOWER_RADIUS = 3;
   private static final int TOWER_HEIGHT = 24;
   private static final double TOWER_DISTANCE = 6.0;
   private static final int COLOR = 3123400;
   private static final String TAG = "lotm_sea_kingdom";
   private static final String[] AQUATIC = new String[]{
      "dolphin", "cod", "salmon", "squid", "glow_squid", "tropical_fish", "pufferfish", "turtle", "axolotl", "guardian"
   };
   private static final Set<String> MONITORED = Set.of(
      "door_to_the_underworld_ability",
      "devil_worship_ability",
      "nation_of_the_dead_ability",
      "door_to_the_abyss_ability",
      "abyssal_awakening_ability",
      "divine_kingdom_abyss_ability",
      "commanding_presence_ability",
      "majesty_ability",
      "definition_authority_ability",
      "distortion_authority_ability",
      "night_domain_ability",
      "concealed_domain_ability",
      "misfortune_authority_ability",
      "concealment_ability",
      "mirror_area_ability",
      "disaster_manifestation_ability",
      "apocalypse_ability",
      "stillness_and_stagnation_ability",
      "travelers_door_ability",
      "space_concealment_ability",
      "space_tearing_ability",
      "space_distortion_ability",
      "black_hole_ability",
      "space_fragmentation_ability",
      "space_time_storm_ability",
      "time_manipulation_ability",
      "miracle_creation_ability",
      "grafting_ability",
      "devouring_darkness_ability",
      "ocean_of_darkness_ability",
      "jurisdiction_ability",
      "prohibition_ability",
      "law_ability",
      "order_proxy_ability",
      "ancient_court_of_judgment_ability",
      "evil_spirit_transformation_ability",
      "area_desolation_ability",
      "blooming_area_ability",
      "reshaping_environment_ability",
      "wrath_of_nature_ability",
      "mother_authority_ability",
      "natures_domain_ability",
      "principles_authority_ability",
      "civilization_authority_ability",
      "fog_of_war_ability",
      "weather_manipulation_ability",
      "destruction_authority_ability",
      "unshadowed_domain_ability",
      "justice_halo_ability",
      "divine_kingdom_manifestation_ability",
      "sun_creation_ability",
      "true_sun_creation_ability",
      "sun_embodiment_ability",
      "eternal_daytime_ability",
      "twilight_authority_ability",
      "disaster_fantasia_ability",
      "misfortune_field_ability",
      "light_cone_world_ability",
      "cycle_of_fate_ability",
      "words_of_misfortune_ability",
      "global_luck_ability"
   );
   private static final Set<String> HIDDEN_DIRECTION = Set.of("concealment_ability", "space_concealment_ability", "fog_of_war_ability", "grafting_ability");
   private static final double DESTRUCTION_RANGE = 80.0;
   private static final Set<UUID> MONITORING = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Long> LAST_NOTICE = EntityCleanup.track(new ConcurrentHashMap<>());
   public static final int REPORT_INTRUDERS = 0;
   public static final int REPORT_ABILITIES = 1;
   public static final int REPORT_DEATHS = 2;
   private static final int REPORT_LIMIT = 50;
   private static final String[] REPORT_TABS = new String[]{"intruders", "abilities", "deaths"};
   private static final Map<UUID, List<SeaKingdom.Report>> REPORTS = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> PRESENCE = new HashMap<>();

   public static void report(ServerPlayer owner, int tab, Component text) {
      report(owner, tab, text, null);
   }

   public static void report(ServerPlayer owner, int tab, Component text, BlockPos position) {
      List<SeaKingdom.Report> reports = REPORTS.computeIfAbsent(owner.getUUID(), id -> new ArrayList<>());
      synchronized (reports) {
         reports.add(new SeaKingdom.Report(tab, text, System.currentTimeMillis(), position));
         int count = 0;

         for (int i = reports.size() - 1; i >= 0; i--) {
            if (reports.get(i).tab() == tab) {
               if (++count > 50) {
                  reports.remove(i);
               }
            }
         }
      }

      AbilityUtil.sendActionBar(
         owner,
         Component.translatable(
               "ability.lotmcraft.sea_master.report_new", new Object[]{Component.translatable("lotmcraft.sea_master.reports." + REPORT_TABS[tab])}
            )
            .withColor(3123400)
      );
      owner.playNotifySound(SoundEvents.CONDUIT_AMBIENT_SHORT, SoundSource.PLAYERS, 1.0F, tab == 2 ? 0.6F : (tab == 1 ? 0.8F : 1.4F));
   }

   public static List<SeaKingdom.Report> reports(UUID owner) {
      List<SeaKingdom.Report> reports = REPORTS.get(owner);
      if (reports == null) {
         return List.of();
      } else {
         synchronized (reports) {
            return new ArrayList<>(reports);
         }
      }
   }

   private SeaKingdom() {
   }

   public static SeaKingdomData.Kingdom of(MinecraftServer server, UUID owner) {
      return server == null ? null : SeaKingdomData.get(server).get(owner);
   }

   public static SeaKingdomData.Kingdom at(Level level, Vec3 position) {
      if (level instanceof ServerLevel serverLevel) {
         for (SeaKingdomData.Kingdom kingdom : SeaKingdomData.get(serverLevel.getServer()).all()) {
            if (kingdom.contains(level, position)) {
               return kingdom;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static SeaKingdomData.Kingdom ownKingdom(LivingEntity entity) {
      if (!(entity.level() instanceof ServerLevel level)) {
         return null;
      } else {
         SeaKingdomData.Kingdom kingdom = of(level.getServer(), entity.getUUID());
         return kingdom != null && kingdom.contains(level, entity.position()) ? kingdom : null;
      }
   }

   public static boolean inOwn(LivingEntity entity) {
      return ownKingdom(entity) != null;
   }

   public static boolean ruler(LivingEntity entity) {
      return "tyrant".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= 0;
   }

   public static boolean seaAt(Level level, Vec3 position) {
      return SEAS.contains(level.dimension().location())
         ? true
         : level.dimension() == Level.OVERWORLD && level.getBiome(BlockPos.containing(position)).is(BiomeTags.IS_OCEAN);
   }

   public static boolean extended(LivingEntity entity) {
      return ruler(entity) && seaAt(entity.level(), entity.position());
   }

   public static boolean inDomain(LivingEntity entity) {
      return inOwn(entity) || extended(entity);
   }

   public static boolean hidden(LivingEntity viewer, LivingEntity target) {
      return ConcealmentAbility.veiled(viewer, target)
         || SpaceConcealmentAbility.isInsideConcealedSpace(target.position())
         || FogOfWarAbility.isInsideFog(target);
   }

   public static boolean monitoring(LivingEntity entity) {
      return MONITORING.contains(entity.getUUID());
   }

   public static boolean toggleMonitor(LivingEntity entity) {
      if (MONITORING.remove(entity.getUUID())) {
         return false;
      } else {
         MONITORING.add(entity.getUUID());
         return true;
      }
   }

   public static void toggle(ServerLevel level, ServerPlayer owner, int sequence) {
      SeaKingdomData data = SeaKingdomData.get(level.getServer());
      if (data.get(owner.getUUID()) != null) {
         dispel(level.getServer(), owner.getUUID());
         AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.sea_master.kingdom_dispelled").withColor(3123400));
      } else {
         Vec3 forward = owner.getLookAngle().multiply(1.0, 0.0, 1.0);
         if (forward.lengthSqr() < 1.0E-4) {
            forward = new Vec3(0.0, 0.0, 1.0);
         }

         Vec3 spot = owner.position().add(forward.normalize().scale(6.0));
         int x = (int)Math.floor(spot.x);
         int z = (int)Math.floor(spot.z);
         BlockPos center = new BlockPos(x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
         int water = countWater(level, center);
         if (water < 1000) {
            AbilityUtil.sendActionBar(
               owner, Component.translatable("ability.lotmcraft.sea_master.not_enough_water", new Object[]{water, 1000}).withColor(3123400)
            );
         } else {
            SeaKingdomData.Kingdom kingdom = new SeaKingdomData.Kingdom(
               owner.getUUID(), level.dimension(), center, sequence <= 0 ? 1024 : (sequence == 1 ? 512 : (sequence <= 2 ? 256 : 128)), sequence
            );
            kingdom.tower = BeyonderData.isGriefingEnabled(owner);
            data.put(kingdom);
            if (kingdom.tower) {
               buildTower(level, center);
            }

            for (int i = 0; i < 25; i++) {
               spawnSubordinate(level, owner, kingdom);
            }

            data.setDirty();
            level.playSound(null, center, SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 6.0F, 0.5F);
            level.playSound(null, center, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 3.0F, 0.6F);
            level.sendParticles(ParticleTypes.NAUTILUS, center.getX() + 0.5, center.getY() + 12.0, center.getZ() + 0.5, 400, 6.0, 12.0, 6.0, 0.5);
            AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.sea_master.kingdom_established").withColor(3123400));
         }
      }
   }

   private static int countWater(ServerLevel level, BlockPos center) {
      int count = 0;

      for (int dx = -128; dx <= 128; dx++) {
         for (int dz = -128; dz <= 128; dz++) {
            if (dx * dx + dz * dz <= 16384) {
               int x = center.getX() + dx;
               int z = center.getZ() + dz;
               if (level.hasChunkAt(new BlockPos(x, 0, z))) {
                  int top = level.getHeight(Types.WORLD_SURFACE, x, z) - 1;
                  MutableBlockPos pos = new MutableBlockPos(x, top, z);

                  for (int depth = 0; depth < 32 && level.getFluidState(pos).is(FluidTags.WATER); depth++) {
                     if (++count >= 1000) {
                        return count;
                     }

                     pos.move(0, -1, 0);
                  }
               }
            }
         }
      }

      return count;
   }

   private static List<BlockPos> towerBlocks(BlockPos center) {
      List<BlockPos> blocks = new ArrayList<>();

      for (int y = 0; y <= 25; y++) {
         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               double distance = Math.sqrt(dx * dx + dz * dz);
               if (!(distance > 3.5)) {
                  boolean wall = distance > 2.5;
                  boolean floor = y == 24;
                  boolean lantern = y == 25 && dx == 0 && dz == 0;
                  boolean door = y >= 1 && y <= 2 && dz == -3 && dx == 0;
                  if (wall && y < 24 && !door || floor || lantern || y == 0 && distance <= 3.5) {
                     blocks.add(center.offset(dx, y, dz));
                  }
               }
            }
         }
      }

      return blocks;
   }

   private static Block towerMaterial(BlockPos center, BlockPos pos) {
      int y = pos.getY() - center.getY();
      if (y == 25) {
         return Blocks.SEA_LANTERN;
      } else if (y != 24 && y != 0) {
         return y % 6 == 3 ? Blocks.PRISMARINE_BRICKS : Blocks.STONE_BRICKS;
      } else {
         return Blocks.CHISELED_STONE_BRICKS;
      }
   }

   private static void buildTower(ServerLevel level, BlockPos center) {
      for (BlockPos pos : towerBlocks(center)) {
         BlockState state = level.getBlockState(pos);
         if (state.canBeReplaced() || state.isAir()) {
            level.setBlockAndUpdate(pos, towerMaterial(center, pos).defaultBlockState());
         }
      }
   }

   private static void removeTower(ServerLevel level, BlockPos center) {
      for (BlockPos pos : towerBlocks(center)) {
         if (level.getBlockState(pos).is(towerMaterial(center, pos))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
         }
      }
   }

   public static void dispel(MinecraftServer server, UUID owner) {
      SeaKingdomData.Kingdom kingdom = SeaKingdomData.get(server).remove(owner);
      MONITORING.remove(owner);
      PRESENCE.remove(owner);
      if (kingdom != null) {
         ServerLevel level = server.getLevel(kingdom.dimension);
         if (level != null) {
            if (kingdom.tower) {
               removeTower(level, kingdom.center);
            }

            for (UUID id : kingdom.subordinates) {
               if (level.getEntity(id) instanceof LivingEntity subordinate) {
                  level.sendParticles(ParticleTypes.SPLASH, subordinate.getX(), subordinate.getY() + 0.5, subordinate.getZ(), 20, 0.4, 0.4, 0.4, 0.1);
                  subordinate.discard();
               }
            }

            level.playSound(null, kingdom.center, SoundEvents.CONDUIT_DEACTIVATE, SoundSource.PLAYERS, 6.0F, 0.5F);
         }
      }
   }

   private static BlockPos randomSpot(ServerLevel level, SeaKingdomData.Kingdom kingdom, RandomSource random) {
      for (int attempt = 0; attempt < 20; attempt++) {
         double distance = kingdom.radius * Math.sqrt(random.nextDouble());
         double angle = random.nextDouble() * Math.PI * 2.0;
         int x = kingdom.center.getX() + (int)(Math.cos(angle) * distance);
         int z = kingdom.center.getZ() + (int)(Math.sin(angle) * distance);
         if (level.hasChunkAt(new BlockPos(x, 0, z))) {
            return new BlockPos(x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
         }
      }

      return null;
   }

   public static BlockPos divinedPosition(ServerPlayer diviner, ServerPlayer target) {
      SeaKingdomData.Kingdom kingdom = at(target.level(), target.position());
      if (kingdom != null && !kingdom.owner.equals(diviner.getUUID())) {
         BlockPos spot = randomSpot((ServerLevel)target.level(), kingdom, diviner.getRandom());
         return spot == null ? kingdom.center : spot;
      } else {
         return target.blockPosition();
      }
   }

   public static boolean prayerReaches(LivingEntity king, LivingEntity worshipper) {
      if (!(king.level() instanceof ServerLevel level)) {
         return false;
      } else {
         SeaKingdomData.Kingdom kingdom = of(level.getServer(), king.getUUID());
         return kingdom != null && kingdom.contains(worshipper.level(), worshipper.position())
            || ruler(king) && seaAt(worshipper.level(), worshipper.position());
      }
   }

   private static void spawnSubordinate(ServerLevel level, ServerPlayer owner, SeaKingdomData.Kingdom kingdom) {
      BlockPos spot = randomSpot(level, kingdom, owner.getRandom());
      if (spot == null) {
         spot = kingdom.tower ? kingdom.center.above(26) : kingdom.center;
      }

      BlockPos below = spot.below();
      LivingEntity subordinate;
      if (level.getFluidState(below).is(FluidTags.WATER)) {
         EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE
            .get(ResourceLocation.withDefaultNamespace(AQUATIC[owner.getRandom().nextInt(AQUATIC.length)]));
         if (!(type.create(level) instanceof LivingEntity living)) {
            return;
         }

         subordinate = living;
         spot = below;
      } else {
         int sequence = Math.min(9, kingdom.sequence + 2);

         while (sequence < 9 && !BeyonderData.playerMap.check("tyrant", sequence)) {
            sequence++;
         }

         subordinate = new BeyonderNPCEntity(
            (EntityType<? extends PathfinderMob>)ModEntities.BEYONDER_NPC.get(), level, false, "?random", "tyrant", sequence, false, false
         );
      }

      subordinate.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, owner.getRandom().nextFloat() * 360.0F, 0.0F);
      if (subordinate instanceof Mob mob) {
         mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.MOB_SUMMONED, null);
      }

      subordinate.getPersistentData().putUUID("lotm_sea_kingdom", owner.getUUID());
      kingdom.subordinates.add(subordinate.getUUID());
      if (!level.addFreshEntity(subordinate)) {
         kingdom.subordinates.remove(subordinate.getUUID());
      } else {
         SubordinateUtils.turnEntityIntoSubordinate(subordinate, owner);
      }
   }

   public static List<LivingEntity> loadedSubordinates(ServerLevel level, SeaKingdomData.Kingdom kingdom) {
      List<LivingEntity> loaded = new ArrayList<>();

      for (UUID id : kingdom.subordinates) {
         if (level.getEntity(id) instanceof LivingEntity living && living.isAlive()) {
            loaded.add(living);
         }
      }

      return loaded;
   }

   public static SeaKingdomData.Echo nearestEcho(SeaKingdomData.Kingdom kingdom, Vec3 position, double range) {
      SeaKingdomData.Echo best = null;
      double bestDistance = range * range;

      for (SeaKingdomData.Echo echo : kingdom.echoes) {
         double distance = echo.position().distanceToSqr(position);
         if (distance <= bestDistance) {
            bestDistance = distance;
            best = echo;
         }
      }

      return best;
   }

   public static Component readComponent(ServerLevel level, String json) {
      if (json != null && !json.isEmpty()) {
         Component parsed = Serializer.fromJson(json, level.registryAccess());
         return (Component)(parsed == null ? Component.literal(json) : parsed);
      } else {
         return Component.translatable("ability.lotmcraft.sea_master.unknown");
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (victim.level() instanceof ServerLevel level) {
         SeaKingdomData data = SeaKingdomData.get(level.getServer());
         if (!data.all().isEmpty()) {
            if (victim instanceof ServerPlayer && data.get(victim.getUUID()) != null) {
               dispel(level.getServer(), victim.getUUID());
            } else {
               if (victim.getPersistentData().hasUUID("lotm_sea_kingdom")) {
                  SeaKingdomData.Kingdom kingdom = data.get(victim.getPersistentData().getUUID("lotm_sea_kingdom"));
                  if (kingdom != null && kingdom.subordinates.remove(victim.getUUID())) {
                     kingdom.respawns.add(level.getGameTime() + 12000L);
                     data.setDirty();
                  }
               }

               if (victim instanceof Player || BeyonderData.isBeyonder(victim) || victim.hasCustomName()) {
                  SeaKingdomData.Kingdom kingdom = at(level, victim.position());
                  if (kingdom != null) {
                     Entity killer = event.getSource().getEntity();
                     String cause = Serializer.toJson(event.getSource().getLocalizedDeathMessage(victim), level.registryAccess());
                     String victimName = Serializer.toJson(victim.getDisplayName(), level.registryAccess());
                     String killerName = killer == null ? "" : Serializer.toJson(killer.getDisplayName(), level.registryAccess());
                     kingdom.echoes
                        .add(
                           new SeaKingdomData.Echo(
                              victim.position(), victimName, cause, killerName, killer == null ? null : killer.position(), level.getGameTime()
                           )
                        );
                     ServerPlayer owner = level.getServer().getPlayerList().getPlayer(kingdom.owner);
                     if (owner != null) {
                        BlockPos at = victim.blockPosition();
                        report(
                           owner,
                           2,
                           Component.translatable(
                              "ability.lotmcraft.sea_master.report_death",
                              new Object[]{event.getSource().getLocalizedDeathMessage(victim), at.getX(), at.getY(), at.getZ()}
                           ),
                           at
                        );
                     }

                     while (kingdom.echoes.size() > 64) {
                        kingdom.echoes.remove(0);
                     }

                     data.setDirty();
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof LivingEntity living)) {
         return;
      }
      if (living.getPersistentData().hasUUID("lotm_sea_kingdom")) {
         SeaKingdomData.Kingdom kingdom = SeaKingdomData.get(level.getServer()).get(living.getPersistentData().getUUID("lotm_sea_kingdom"));
         if (kingdom == null || !kingdom.subordinates.contains(living.getUUID())) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 20 == 0) {
         SeaKingdomData data = SeaKingdomData.get(server);
         if (!data.all().isEmpty()) {
            boolean maintain = server.getTickCount() % 100 == 0;

            for (SeaKingdomData.Kingdom kingdom : new ArrayList<>(data.all())) {
               ServerPlayer owner = server.getPlayerList().getPlayer(kingdom.owner);
               ServerLevel level = server.getLevel(kingdom.dimension);
               if (owner != null && level != null) {
                  boolean inside = kingdom.contains(owner.level(), owner.position());
                  if (inside || extended(owner)) {
                     int presence = PRESENCE.merge(kingdom.owner, 20, Integer::sum);
                     if (presence >= 6000) {
                        PRESENCE.put(kingdom.owner, 0);
                        if (RageHandler.hasRage(owner)) {
                           RageHandler.add(owner, 100.0F);
                        }
                     }
                  }

                  if (inside) {
                     showEchoes(level, owner, kingdom);
                  }

                  if (maintain) {
                     long now = level.getGameTime();
                     boolean changed = kingdom.respawns.removeIf(time -> {
                        if (time > now) {
                           return false;
                        } else {
                           spawnSubordinate(level, owner, kingdom);
                           return true;
                        }
                     });

                     for (LivingEntity subordinate : loadedSubordinates(level, kingdom)) {
                        if (!kingdom.contains(level, subordinate.position())) {
                           BlockPos spot = randomSpot(level, kingdom, owner.getRandom());
                           if (spot != null) {
                              subordinate.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
                           }
                        }
                     }

                     if (changed) {
                        data.setDirty();
                     }
                  }
               }
            }
         }
      }
   }

   private static void showEchoes(ServerLevel level, ServerPlayer owner, SeaKingdomData.Kingdom kingdom) {
      for (SeaKingdomData.Echo echo : kingdom.echoes) {
         Vec3 at = echo.position();
         if (!(at.distanceToSqr(owner.position()) > 2304.0)) {
            level.sendParticles(owner, ParticleTypes.FALLING_WATER, true, at.x, at.y + 1.0, at.z, 12, 0.25, 0.6, 0.25, 0.0);
            level.sendParticles(owner, ParticleTypes.BUBBLE_POP, true, at.x, at.y + 0.2, at.z, 6, 0.3, 0.1, 0.3, 0.02);
            level.sendParticles(owner, ParticleTypes.SOUL, true, at.x, at.y + 1.2, at.z, 2, 0.2, 0.4, 0.2, 0.01);
         }
      }
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity user = event.getEntity();
      if (MONITORING.isEmpty() || !(user.level() instanceof ServerLevel level)) {
         return;
      }
      Ability ability = event.getAbility();
      String id = ability.getId();
      if (!MONITORED.contains(id)) {
         return;
      }
      if (id.equals("concealment_ability") && (!(ability instanceof SelectableAbility selectable) || selectable.getCastSubAbilityIndex(user) != 1)) {
         return;
      }
      if (id.equals("destruction_authority_ability") && AbilityUtil.getTargetEntity(user, 80, 1.5F) != null) {
         return;
      }
      SeaKingdomData.Kingdom kingdom = at(level, user.position());
      if (kingdom == null || kingdom.owner.equals(user.getUUID()) || !MONITORING.contains(kingdom.owner)) {
         return;
      }
      ServerPlayer owner = level.getServer().getPlayerList().getPlayer(kingdom.owner);
      if (owner == null || AllyUtil.areAllies(owner, user)) {
         return;
      }
      if (id.equals("nation_of_the_dead_ability") && (owner.level() != level || owner.distanceToSqr(user) > 2304.0)) {
         return;
      }
      long now = level.getGameTime();
      Long last = LAST_NOTICE.get(owner.getUUID());
      if (last == null || now - last >= 100L || now < last) {
         LAST_NOTICE.put(owner.getUUID(), now);
         BlockPos position = null;
         Component message;
         if (!HIDDEN_DIRECTION.contains(id) && owner.level() == level) {
            int dx = user.getBlockX() - owner.getBlockX();
            int dz = user.getBlockZ() - owner.getBlockZ();
            message = Component.translatable(
               "ability.lotmcraft.sea_master.monitor_alert", new Object[]{Component.translatable(direction(dx, dz))}
            );
            position = user.blockPosition();
         } else {
            message = Component.translatable("ability.lotmcraft.sea_master.monitor_alert_hidden");
         }

         report(owner, 1, message, position);
      }
   }

   public static String direction(int dx, int dz) {
      double angle = Math.toDegrees(Math.atan2(dz, dx));
      if (angle < 0.0) {
         angle += 360.0;
      }

      String[] directions = new String[]{"east", "south_east", "south", "south_west", "west", "north_west", "north", "north_east", "east"};
      return "ability.lotmcraft.sea_master.direction." + directions[(int)Math.floor((angle + 22.5) / 45.0)];
   }

   public record Report(int tab, Component text, long time, BlockPos position) {
   }
}
