package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DistortVisionLag;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.TeleportOrder;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.TeleportationUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class WorldDistortionAuthorityAbility extends SelectableAbility {
   private static final double FIELD_RADIUS = 30.0;
   private static final int DESTINATION_DURATION = 120;
   private static final int VISION_DURATION = 300;
   private static final int PROCESS_DURATION = 200;
   private static final List<WorldDistortionAuthorityAbility.Field> DESTINATIONS = new ArrayList<>();
   private static final List<WorldDistortionAuthorityAbility.Field> PROCESSES = new ArrayList<>();

   public static void clearServerState() {
      DESTINATIONS.clear();
      PROCESSES.clear();
   }

   public WorldDistortionAuthorityAbility(String id) {
      super(id, 100.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.canBeShared = false;
      this.canBeImitated = false;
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
         "ability.lotmcraft.world_distortion.distort_destination",
         "ability.lotmcraft.world_distortion.distort_vision",
         "ability.lotmcraft.world_distortion.distort_process"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         switch (selectedAbility) {
            case 0:
               this.distortDestination(serverLevel, player);
               break;
            case 1:
               this.distortVision(serverLevel, player);
               break;
            case 2:
               this.distortProcess(serverLevel, player);
         }
      }
   }

   private void distortDestination(ServerLevel level, ServerPlayer player) {
      DESTINATIONS.removeIf(fieldx -> fieldx.owner().equals(player.getUUID()));
      WorldDistortionAuthorityAbility.Field field = new WorldDistortionAuthorityAbility.Field(
         player.getUUID(), level, player.position(), level.getGameTime() + 120L
      );
      DESTINATIONS.add(field);
      show(DESTINATIONS, field, 120);
      level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0F, 0.6F);
      player.sendSystemMessage(
         Component.translatable("lotm.black_emperor.world_distortion_authority.every_step_taken_here_lands").withStyle(ChatFormatting.DARK_PURPLE)
      );
   }

   private void distortVision(ServerLevel level, ServerPlayer player) {
      DistortVisionLag.begin(player, 300);
      FxHandler.playAtFeet(level, "vision_distorted", player);
      level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2F, 0.7F);
      player.sendSystemMessage(
         Component.translatable("lotm.black_emperor.world_distortion_authority.you_see_the_place_i").withStyle(ChatFormatting.DARK_PURPLE)
      );
   }

   private void distortProcess(ServerLevel level, ServerPlayer player) {
      PROCESSES.removeIf(fieldx -> fieldx.owner().equals(player.getUUID()));
      WorldDistortionAuthorityAbility.Field field = new WorldDistortionAuthorityAbility.Field(
         player.getUUID(), level, player.position(), level.getGameTime() + 200L
      );
      PROCESSES.add(field);
      show(PROCESSES, field, 200);
      level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.5F);
      player.sendSystemMessage(
         Component.translatable("lotm.black_emperor.world_distortion_authority.what_you_began_here_does").withStyle(ChatFormatting.DARK_PURPLE)
      );
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      for (ServerLevel level : event.getServer().getAllLevels()) {
         long now = level.getGameTime();
         DESTINATIONS.removeIf(field -> field.level() == level && now >= field.until());
         PROCESSES.removeIf(field -> field.level() == level && now >= field.until());
      }
   }

   private static void show(List<WorldDistortionAuthorityAbility.Field> fields, WorldDistortionAuthorityAbility.Field field, int duration) {
      FxHandler.playWide(field.level(), "world_distortion_rise", field.center(), 1.0, 160.0);
      FxHandler.holdWide(field.level(), "world_distortion_hold", field.center(), 1.0, 160.0, 40, duration, () -> fields.contains(field));
   }

   private static boolean inside(List<WorldDistortionAuthorityAbility.Field> fields, ServerLevel level, Vec3 pos) {
      long now = level.getGameTime();

      for (WorldDistortionAuthorityAbility.Field field : List.copyOf(fields)) {
         if (field.level() == level && now < field.until() && !(field.center().distanceToSqr(pos) > 900.0)) {
            return true;
         }
      }

      return false;
   }

   private static boolean ownedBy(List<WorldDistortionAuthorityAbility.Field> fields, ServerLevel level, Vec3 pos, UUID owner) {
      long now = level.getGameTime();

      for (WorldDistortionAuthorityAbility.Field field : List.copyOf(fields)) {
         if (field.level() == level && now < field.until() && !(field.center().distanceToSqr(pos) > 900.0) && field.owner().equals(owner)) {
            return true;
         }
      }

      return false;
   }

   public static Vec3 distortStep(LivingEntity entity, Vec3 target) {
      if (entity.level() instanceof ServerLevel level) {
         long var8 = level.getGameTime();
         Vec3 from = entity.position();

         for (WorldDistortionAuthorityAbility.Field field : List.copyOf(DESTINATIONS)) {
            if (field.level() == level && var8 < field.until() && !field.owner().equals(entity.getUUID()) && !(field.center().distanceToSqr(from) > 900.0)) {
               return landing(level, field.center(), entity);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static Vec3 landing(ServerLevel level, Vec3 center, LivingEntity entity) {
      double angle = level.random.nextDouble() * Math.PI * 2.0;
      double distance = 20 + level.random.nextInt(21);
      Vec3 landing = TeleportationUtil.clampToBorder(
         level, new Vec3(center.x + Math.cos(angle) * distance, entity.getY(), center.z + Math.sin(angle) * distance)
      );

      for (int i = 0; i < 8 && !level.noCollision(entity, entity.getBoundingBox().move(landing.subtract(entity.position()))); i++) {
         landing = landing.add(0.0, 1.0, 0.0);
      }

      FxHandler.play(level, "destination_distorted", landing, FxHandler.bodyScale(entity));
      level.playSound(null, landing.x, landing.y, landing.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.6F);
      return landing;
   }

   @SubscribeEvent
   public static void onTeleport(EntityTeleportEvent event) {
      if (event.getEntity() instanceof LivingEntity entity) {
         Vec3 diverted = distortStep(entity, new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ()));
         if (diverted != null) {
            event.setCanceled(true);
            if (entity instanceof ServerPlayer player) {
               TeleportOrder.send(player, diverted);
               AuthoritySupport.bar(player, "lotm.black_emperor.world_distortion_authority.the_destination_was_distorted_you");
            } else {
               entity.teleportTo(diverted.x, diverted.y, diverted.z);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity entity = event.getEntity();
      if (!(entity.level() instanceof ServerLevel level)) return;
      if (!inside(PROCESSES, level, entity.position())) return;
      if (ownedBy(PROCESSES, level, entity.position(), entity.getUUID())) return;
      event.setCanceled(true);
      FxHandler.playOnBody(level, "process_distorted", entity);
      if (entity instanceof ServerPlayer player) {
         AuthoritySupport.bar(player, "lotm.black_emperor.world_distortion_authority.the_process_was_distorted_the");
      }
   }

   private record Field(UUID owner, ServerLevel level, Vec3 center, long until) {
   }
}
