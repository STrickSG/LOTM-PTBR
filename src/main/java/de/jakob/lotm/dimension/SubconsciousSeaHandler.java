package de.jakob.lotm.dimension;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessConcealment;
import de.jakob.lotm.beyonders.abilities.hanged_man.passives.LordOfShadowsAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.SeaKingdom;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.SubconsciousProjectionEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class SubconsciousSeaHandler {
   public static final String RETURN = "lotm_socs_return";
   private static final String PROJECTION = "lotm_socs_projection";
   private static final int REFRESH = 12000;
   private static final int STRIKE_COOLDOWN = 100;
   private static final Map<UUID, UUID> projections = new HashMap<>();
   private static final Map<UUID, Long> struck = new HashMap<>();
   private static long generation = -1L;

   public static boolean inside(Entity entity) {
      return entity.level().dimension().equals(ModDimensions.SUBCONSCIOUS_SEA_DIMENSION_KEY);
   }

   public static boolean toggle(ServerLevel origin, LivingEntity caster) {
      if (origin.getServer().getLevel(ModDimensions.SUBCONSCIOUS_SEA_DIMENSION_KEY) == null) {
         return false;
      } else if (inside(caster)) {
         sendHome(origin.getServer(), caster);
         return true;
      } else {
         return enter(origin, caster);
      }
   }

   /** Enters the sea, remembering where to come back to. Also used by the dream routes (bed, crouch + dream power) */
   public static boolean enter(ServerLevel origin, LivingEntity caster) {
      MinecraftServer server = origin.getServer();
      ServerLevel sea = server.getLevel(ModDimensions.SUBCONSCIOUS_SEA_DIMENSION_KEY);
      if (sea == null) {
         return false;
      } else if (inside(caster)) {
         return true;
      } else {
         CompoundTag data = new CompoundTag();
         data.putString("dim", caster.level().dimension().location().toString());
         data.putDouble("x", caster.getX());
         data.putDouble("y", caster.getY());
         data.putDouble("z", caster.getZ());
         data.putFloat("yRot", caster.getYRot());
         data.putFloat("xRot", caster.getXRot());
         caster.getPersistentData().put("lotm_socs_return", data);
         caster.resetFallDistance();
         caster.teleportTo(sea, caster.getX(), 63.0, caster.getZ(), Set.of(), caster.getYRot(), caster.getXRot());
         sea.playSound(null, caster.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 2.0F, 0.6F);
         refresh(sea);
         return true;
      }
   }

   /** Where the entity entered the sea from (dim, x, y, z, yRot, xRot); empty if unknown */
   public static CompoundTag returnPoint(LivingEntity living) {
      return living.getPersistentData().getCompound("lotm_socs_return");
   }

   public static boolean isProjection(Entity entity) {
      return entity.getTags().contains("lotm_socs_projection");
   }

   /** The current projection of this player in the sea, or null */
   public static Entity projectionOf(ServerLevel sea, UUID owner) {
      UUID id = projections.get(owner);
      return id == null ? null : sea.getEntity(id);
   }

   public static void sendHome(MinecraftServer server, LivingEntity living) {
      CompoundTag data = living.getPersistentData().getCompound("lotm_socs_return");
      living.getPersistentData().remove("lotm_socs_return");
      living.resetFallDistance();
      if (data.isEmpty()) {
         ServerLevel overworld = server.overworld();
         BlockPos spawn = overworld.getSharedSpawnPos();
         living.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, Set.of(), living.getYRot(), living.getXRot());
      } else {
         ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(data.getString("dim")));
         ServerLevel home = server.getLevel(key);
         if (home == null) {
            home = server.overworld();
         }

         living.teleportTo(home, data.getDouble("x"), data.getDouble("y"), data.getDouble("z"), Set.of(), data.getFloat("yRot"), data.getFloat("xRot"));
      }
   }

   public static boolean tormentor(LivingEntity entity) {
      return SeaKingdom.ruler(entity) || "visionary".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= 5;
   }

   public static boolean dreamer(LivingEntity entity) {
      return entity != null && inside(entity) && "visionary".equals(BeyonderData.getPathway(entity));
   }

   public static ServerPlayer owner(Entity projection) {
      if (projection.getTags().contains("lotm_socs_projection") && projection.getPersistentData().hasUUID("owner")) {
         if (!(projection.level() instanceof ServerLevel level)) {
            return null;
         } else {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(projection.getPersistentData().getUUID("owner"));
            return player != null && player.isAlive() && !inside(player) && !hidden(player) ? player : null;
         }
      } else {
         return null;
      }
   }

   public static LivingEntity redirect(LivingEntity caster, Entity target) {
      return dreamer(caster) && target != null ? owner(target) : null;
   }

   public static boolean hidden(LivingEntity entity) {
      return ConcealmentAuthorityAbility.undivinable(entity)
         || LordOfShadowsAbility.concealed(entity)
         || DemonessConcealment.concealed(entity)
         || ConcealmentAbility.peaceful(entity);
   }

   private static void refresh(ServerLevel sea) {
      generation = sea.getGameTime();

      for (UUID id : projections.values()) {
         Entity old = sea.getEntity(id);
         if (old != null) {
            old.discard();
         }
      }

      projections.clear();

      for (ServerPlayer player : sea.getServer().getPlayerList().getPlayers()) {
         if (!inside(player) && !hidden(player)) {
            SubconsciousProjectionEntity stand = new SubconsciousProjectionEntity(ModEntities.SUBCONSCIOUS_PROJECTION.get(), sea);
            stand.moveTo(player.getX(), 63.0, player.getZ(), player.getYRot(), 0.0F);
            stand.setYHeadRot(player.getYRot());
            stand.setYBodyRot(player.getYRot());
            stand.setOwner(player.getUUID());
            stand.setGlowingTag(true);
            stand.setCustomName(player.getDisplayName());
            stand.setCustomNameVisible(true);
            stand.addTag("lotm_socs_projection");
            stand.getPersistentData().putUUID("owner", player.getUUID());
            stand.getPersistentData().putLong("generation", generation);
            sea.getChunk(stand.blockPosition().getX() >> 4, stand.blockPosition().getZ() >> 4);
            if (sea.addFreshEntity(stand)) {
               projections.put(player.getUUID(), stand.getUUID());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(Post event) {
      if (!(event.getLevel() instanceof ServerLevel level)) {
         return;
      }
      if (!level.dimension().equals(ModDimensions.SUBCONSCIOUS_SEA_DIMENSION_KEY)) {
         return;
      }
      if (level.players().isEmpty()) {
         return;
      }
      if (generation < 0L || level.getGameTime() - generation >= 12000L) {
         refresh(level);
      }

      if (level.getGameTime() % 40L == 0L) {
         for (UUID id : projections.values()) {
            Entity stand = level.getEntity(id);
            if (stand != null) {
               level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, stand.getX(), stand.getY() - 0.5, stand.getZ(), 6, 0.3, 0.2, 0.3, 0.05);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      Entity entity = event.getEntity();
      if (event.getLevel().isClientSide() || !entity.getTags().contains("lotm_socs_projection")) {
         return;
      }
      if (entity.getPersistentData().getLong("generation") != generation) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.getTags().contains("lotm_socs_projection") || !(target.level() instanceof ServerLevel level)) {
         return;
      }
      event.setCanceled(true);
      if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !tormentor(attacker)) {
         return;
      }
      if (target.getPersistentData().hasUUID("owner")) {
         UUID owner = target.getPersistentData().getUUID("owner");
         long now = level.getGameTime();
         Long last = struck.get(owner);
         if (last == null || now - last >= 100L) {
            struck.put(owner, now);
            ServerPlayer victim = level.getServer().getPlayerList().getPlayer(owner);
            if (victim != null && !hidden(victim)) {
               torment(victim);
               level.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + 1.5, target.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
               level.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.5F, 0.7F);
               AbilityUtil.sendActionBar(attacker, Component.translatable("lotmcraft.subconscious_sea.struck", new Object[]{victim.getDisplayName()}));
            }
         }
      }
   }

   private static void torment(ServerPlayer victim) {
      switch (victim.getRandom().nextInt(5)) {
         case 0:
            ((SanityComponent)victim.getData(ModAttachments.SANITY_COMPONENT)).increaseSanityAndSync(-0.1F, victim);
            break;
         case 1:
            victim.addEffect(new MobEffectInstance(ModEffects.FEAR, 200, 1));
            break;
         case 2:
            victim.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 100, 0));
            break;
         case 3:
            victim.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, 200, 0));
            break;
         default:
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
      }

      victim.playNotifySound(SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.6F, 0.6F);
      victim.displayClientMessage(Component.translatable("lotmcraft.subconscious_sea.torment"), true);
   }
}
