package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.door.SpaceTimeLabyrinthAbility;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncNavigationPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class NavigationAbility extends ToggleAbility {
   public static final String ID = "navigation_ability";
   private static final double AIM_RANGE = 16.0;
   private static final double AIM_CONE = Math.toRadians(30.0);
   private static final double AIM_TURN = Math.toRadians(10.0);
   private static final Map<UUID, BlockPos> SENT = new ConcurrentHashMap<>();
   private static final String RETURN_KEY = "lotm_labyrinth_return";
   private static final String EXIT_KEY = "lotm_labyrinth_exit";
   private static final int EXIT_DISTANCE = 150;
   private static final double EXIT_REACH = 3.0;
   private static NavigationAbility instance;

   public NavigationAbility(String id) {
      super(id);
      this.hasOptimalDistance = false;
      this.canBeUsedByNPC = false;
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1.0F;
   }

   public static boolean activeFor(LivingEntity entity) {
      return instance != null && entity != null && instance.isActiveForEntity(entity);
   }

   private static BlockPos respawnTarget(ServerPlayer player) {
      BlockPos respawn = player.getRespawnPosition();
      ResourceKey<Level> dimension = player.getRespawnDimension();
      if (respawn == null) {
         respawn = player.server.overworld().getSharedSpawnPos();
         dimension = Level.OVERWORLD;
      }

      return player.level().dimension() == dimension ? respawn : null;
   }

   public static boolean inLabyrinth(Level level) {
      return level.dimension().location().equals(ModDimensions.SPACE_TIME_LABYRINTH_LEVEL_KEY.location());
   }

   public static void rememberReturn(LivingEntity entity) {
      if (!inLabyrinth(entity.level())) {
         CompoundTag tag = new CompoundTag();
         tag.putString("dimension", entity.level().dimension().location().toString());
         tag.putDouble("x", entity.getX());
         tag.putDouble("y", entity.getY());
         tag.putDouble("z", entity.getZ());
         entity.getPersistentData().put("lotm_labyrinth_return", tag);
         entity.getPersistentData().remove("lotm_labyrinth_exit");
      }
   }

   private static BlockPos labyrinthExit(ServerPlayer player, ServerLevel level) {
      CompoundTag data = player.getPersistentData();
      if (data.contains("lotm_labyrinth_exit")) {
         return BlockPos.of(data.getLong("lotm_labyrinth_exit"));
      } else {
         double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
         BlockPos guess = player.blockPosition().offset((int)(Math.cos(angle) * 150.0), 0, (int)(Math.sin(angle) * 150.0));
         BlockPos exit = SpaceTimeLabyrinthAbility.findSafeSpawn(level, guess, 20).orElse(guess);
         data.putLong("lotm_labyrinth_exit", exit.asLong());
         return exit;
      }
   }

   private static void escape(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      CompoundTag back = data.getCompound("lotm_labyrinth_return");
      data.remove("lotm_labyrinth_return");
      data.remove("lotm_labyrinth_exit");
      ServerLevel destination = back.contains("dimension")
         ? player.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(back.getString("dimension"))))
         : null;
      Vec3 at;
      if (destination == null) {
         destination = player.server.overworld();
         at = Vec3.atBottomCenterOf(destination.getSharedSpawnPos());
      } else {
         at = new Vec3(back.getDouble("x"), back.getDouble("y"), back.getDouble("z"));
      }

      player.teleportTo(destination, at.x, at.y, at.z, Set.of(), player.getYRot(), player.getXRot());
      destination.playSound(null, BlockPos.containing(at), SoundEvents.ENDER_CHEST_CLOSE, SoundSource.PLAYERS, 0.6F, 1.4F);
      SENT.remove(player.getUUID());
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         SENT.remove(entity.getUUID());
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player) {
         BlockPos target = respawnTarget(player);
         if (inLabyrinth(level) && BeyonderData.getSequence(player) <= 3) {
            ServerLevel serverLevel = (ServerLevel)level;
            target = labyrinthExit(player, serverLevel);
            Vec3 exit = Vec3.atBottomCenterOf(target);
            if (player.tickCount % 10 < 5) {
               serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, exit.x, exit.y + 1.0, exit.z, 30, 0.5, 1.0, 0.5, 0.05);
               serverLevel.sendParticles(ParticleTypes.END_ROD, exit.x, exit.y + 1.5, exit.z, 6, 0.2, 1.5, 0.2, 0.01);
            }

            if (player.position().distanceToSqr(exit) <= 9.0) {
               escape(player);
               return;
            }
         }

         BlockPos sent = SENT.get(player.getUUID());
         if (target == null) {
            if (sent != null && sent != BlockPos.ZERO) {
               PacketHandler.sendToPlayer(player, new SyncNavigationPacket(false, BlockPos.ZERO));
            }

            SENT.put(player.getUUID(), BlockPos.ZERO);
         } else if (!target.equals(sent)) {
            SENT.put(player.getUUID(), target);
            PacketHandler.sendToPlayer(player, new SyncNavigationPacket(true, target));
         }
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         SENT.remove(entity.getUUID());
         if (entity instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new SyncNavigationPacket(false, BlockPos.ZERO));
         }
      }
   }

   @SubscribeEvent
   public static void onEntityTick(Post event) {
      if (!(event.getEntity() instanceof Projectile projectile) || !(projectile.level() instanceof ServerLevel level)) {
         return;
      }
      if (!(projectile.getOwner() instanceof LivingEntity owner) || !activeFor(owner)) {
         return;
      }

      Vec3 velocity = projectile.getDeltaMovement();
      double speed = velocity.length();
      if (speed < 0.1) {
         return;
      }

      Vec3 heading = velocity.scale(1.0 / speed);
      LivingEntity best = null;
      double bestAngle = AIM_CONE;

      for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, projectile.getBoundingBox().inflate(16.0))) {
         if (candidate != owner && candidate.isAlive() && !candidate.isSpectator() && !AllyUtil.areAllies(owner, candidate)) {
            Vec3 to = candidate.getBoundingBox().getCenter().subtract(projectile.position());
            if (!(to.lengthSqr() < 1.0E-4)) {
               double angle = Math.acos(Math.max(-1.0, Math.min(1.0, heading.dot(to.normalize()))));
               if (angle < bestAngle) {
                  bestAngle = angle;
                  best = candidate;
               }
            }
         }
      }

      if (best != null) {
         Vec3 to = best.getBoundingBox().getCenter().subtract(projectile.position()).normalize();
         Vec3 direction = bestAngle <= AIM_TURN ? to : heading.add(to.subtract(heading).scale(AIM_TURN / bestAngle)).normalize();
         projectile.setDeltaMovement(direction.scale(speed));
         projectile.hurtMarked = true;
      }
   }
}
