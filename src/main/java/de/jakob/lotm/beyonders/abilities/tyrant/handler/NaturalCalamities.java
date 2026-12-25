package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.attachments.CalamityData;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Meteor;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.TsunamiEntity;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.PendingTeleportRequests;
import de.jakob.lotm.network.packets.handlers.TeleportUse;
import de.jakob.lotm.network.packets.toClient.OpenCalamitiesPacket;
import de.jakob.lotm.network.packets.toClient.OpenCoordinateScreenPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class NaturalCalamities {
   public static final List<String> TYPES = List.of("thunderstorm", "downpour", "drought", "earthquake", "hurricane", "meteor", "tsunami");
   private static final int DAY = 24000;
   private static final float NATURAL_DAMAGE = 6.0F;
   private static final float DIVINE_DAMAGE = 60.0F;
   private static final Earthquake QUAKE = new Earthquake();
   private static final Meteor METEOR = new Meteor();
   private static final Tornado TORNADO = new Tornado();
   private static final Map<UUID, String> infusing = new ConcurrentHashMap<>();

   private NaturalCalamities() {
   }

   public static void open(ServerPlayer player) {
      CalamityData data = CalamityData.get(player.serverLevel());
      List<Boolean> enabled = new ArrayList<>();
      List<Integer> chances = new ArrayList<>();

      for (String type : TYPES) {
         enabled.add(data.enabled(type));
         chances.add(data.chance(type));
      }

      PacketHandler.sendToPlayer(player, new OpenCalamitiesPacket(enabled, chances));
   }

   public static void configure(ServerPlayer player, int index, int action) {
      if (SeaKingdom.ruler(player) && index >= 0 && index < TYPES.size()) {
         String type = TYPES.get(index);
         CalamityData data = CalamityData.get(player.serverLevel());
         switch (action) {
            case 0:
               data.setEnabled(type, !data.enabled(type));
               break;
            case 1:
               data.setChance(type, data.chance(type) - 1);
               break;
            case 2:
               data.setChance(type, data.chance(type) + 1);
               break;
            case 3:
               infusing.put(player.getUUID(), type);
               PendingTeleportRequests.arm(player, TeleportUse.CALAMITY_INFUSION, Double.POSITIVE_INFINITY, 1200);
               PacketHandler.sendToPlayer(player, new OpenCoordinateScreenPacket("calamity_infusion"));
               return;
            default:
               return;
         }

         open(player);
      }
   }

   public static void infuse(ServerPlayer player, BlockPos target) {
      String type = infusing.remove(player.getUUID());
      if (type != null && SeaKingdom.ruler(player)) {
         float damage = 60.0F * (float)BeyonderData.getMultiplier(player);
         unleash(player.serverLevel(), type, Vec3.atBottomCenterOf(target), damage, BeyonderData.isGriefingEnabled(player), player, true);
         AbilityUtil.sendActionBar(
            player,
            Component.translatable(
                  "ability.lotmcraft.calamities_authority.infused", new Object[]{Component.translatable("ability.lotmcraft.calamities_authority." + type)}
               )
               .withColor(-14780161)
         );
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      ServerLevel overworld = server.overworld();
      if (overworld.getGameRules().getBoolean(ModGameRules.DO_CALAMITY_SYSTEM)) {
         long day = overworld.getDayTime() / 24000L;
         CalamityData data = CalamityData.get(overworld);
         if (data.lastDay() != day) {
            boolean first = data.lastDay() < 0L;
            data.setLastDay(day);
            if (!first) {
               for (String type : TYPES) {
                  if (data.enabled(type) && overworld.random.nextInt(100) < data.chance(type)) {
                     int delay = overworld.random.nextInt(24000);
                     ServerScheduler.scheduleDelayed(delay, () -> strikeRandom(server, type), overworld);
                  }
               }
            }
         }
      }
   }

   private static void strikeRandom(MinecraftServer server, String type) {
      List<ServerPlayer> candidates = new ArrayList<>();

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         ResourceKey<Level> dimension = player.level().dimension();
         if (dimension.equals(Level.OVERWORLD) || dimension.equals(ModDimensions.RIVER_OF_FATE_DIMENSION_KEY)) {
            candidates.add(player);
         }
      }

      if (!candidates.isEmpty()) {
         ServerPlayer victim = candidates.get(server.overworld().random.nextInt(candidates.size()));
         ServerLevel level = victim.serverLevel();
         double angle = level.random.nextDouble() * Math.PI * 2.0;
         double distance = 16 + level.random.nextInt(48);
         int x = (int)(victim.getX() + Math.cos(angle) * distance);
         int z = (int)(victim.getZ() + Math.sin(angle) * distance);
         int y = level.hasChunkAt(new BlockPos(x, 0, z)) ? level.getHeight(Types.MOTION_BLOCKING, x, z) : victim.getBlockY();
         unleash(level, type, new Vec3(x + 0.5, y, z + 0.5), 6.0F, level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING), null, false);
      }
   }

   public static void unleash(ServerLevel level, String type, Vec3 at, float damage, boolean griefing, @Nullable LivingEntity caster, boolean divine) {
      switch (type) {
         case "thunderstorm":
            thunderstorm(level, at, damage, caster, divine);
            break;
         case "downpour":
            downpour(level, at, divine);
            break;
         case "drought":
            drought(level, at, divine);
            break;
         case "earthquake":
            QUAKE.spawnCalamity(level, at, damage, griefing, caster);
            break;
         case "hurricane":
            TORNADO.spawnCalamity(level, at, damage, griefing, caster);
            break;
         case "meteor":
            METEOR.spawnCalamity(level, at, damage, griefing, caster);
            break;
         case "tsunami":
            tsunami(level, at, damage, griefing, caster, divine);
      }
   }

   private static void thunderstorm(ServerLevel level, Vec3 at, float damage, @Nullable LivingEntity caster, boolean divine) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         level.setWeatherParameters(0, divine ? 12000 : 6000, true, true);
      }

      int strikes = divine ? 30 : 10;
      int radius = divine ? 48 : 24;
      ServerScheduler.scheduleForDuration(0, 60, 60 * strikes, () -> {
         double angle = level.random.nextDouble() * Math.PI * 2.0;
         double distance = level.random.nextDouble() * radius;
         int x = (int)(at.x + Math.cos(angle) * distance);
         int z = (int)(at.z + Math.sin(angle) * distance);
         int y = level.getHeight(Types.MOTION_BLOCKING, x, z);
         LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
         if (bolt != null) {
            bolt.moveTo(x + 0.5, y, z + 0.5);
            bolt.setDamage(damage);
            if (caster instanceof ServerPlayer player) {
               bolt.setCause(player);
            }

            level.addFreshEntity(bolt);
         }
      }, level);
   }

   private static void downpour(ServerLevel level, Vec3 at, boolean divine) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         level.setWeatherParameters(0, divine ? 24000 : 12000, true, false);
      }

      int radius = divine ? 64 : 32;
      ServerScheduler.scheduleForDuration(0, 10, divine ? 2400 : 1200, () -> {
         level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 20.0, at.z, 120, radius * 0.5, 4.0, radius * 0.5, 0.0);

         for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(at)).inflate(radius))) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, divine ? 2 : 0, false, false));
         }
      }, level);
      level.playSound(null, BlockPos.containing(at), SoundEvents.WEATHER_RAIN_ABOVE, SoundSource.WEATHER, 6.0F, 0.6F);
   }

   private static void drought(ServerLevel level, Vec3 at, boolean divine) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         level.setWeatherParameters(divine ? '뮀' : 24000, 0, false, false);
      }

      int radius = divine ? 48 : 24;
      BlockPos center = BlockPos.containing(at);

      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -6, -radius), center.offset(radius, 6, radius))) {
         BlockState state = level.getBlockState(pos);
         if (state.getBlock() instanceof FarmBlock && (Integer)state.getValue(FarmBlock.MOISTURE) > 0) {
            level.setBlock(pos, (BlockState)state.setValue(FarmBlock.MOISTURE, 0), 2);
         }
      }

      for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(radius * 2))) {
         target.addEffect(new MobEffectInstance(MobEffects.HUNGER, divine ? 12000 : 6000, divine ? 2 : 0));
         target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, divine ? 6000 : 1200, 0));
      }

      level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 4.0, at.z, 200, radius * 0.5, 3.0, radius * 0.5, 0.02);
   }

   private static void tsunami(ServerLevel level, Vec3 at, float damage, boolean griefing, @Nullable LivingEntity caster, boolean divine) {
      double angle = level.random.nextDouble() * Math.PI * 2.0;
      Vec3 origin = at.add(Math.cos(angle) * 40.0, 0.0, Math.sin(angle) * 40.0);
      Vec3 direction = at.subtract(origin).multiply(1.0, 0.0, 1.0).normalize();
      TsunamiEntity tsunami = new TsunamiEntity(level, origin, direction, damage, griefing, caster);
      tsunami.setSize(divine ? 6.0F : 2.5F);
      level.addFreshEntity(tsunami);
      level.playSound(null, BlockPos.containing(origin), SoundEvents.GENERIC_SPLASH, SoundSource.WEATHER, 6.0F, 0.5F);
   }
}
