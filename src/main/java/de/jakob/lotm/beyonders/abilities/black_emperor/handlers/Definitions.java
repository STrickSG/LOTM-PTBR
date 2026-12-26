package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CopiedAbilityComponent;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarRegistry;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteHostData;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.entity.custom.AvatarEntity;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ability_entities.ControlBodyDouble;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import de.jakob.lotm.util.helper.CopiedAbilityHelper;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.ChorusFruit;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderPearl;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.TeleportCommand;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck.Result;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class Definitions {
   public static final int REAL_TICKS = 1200;
   public static final int MIND_TICKS = 600;
   public static final int TIME_TICKS = 600;
   public static final int UNIVERSE_TICKS = 600;
   public static final int CAST_MARK_TICKS = 1200;
   public static final int FLOW_TICKS = 600;
   public static final double UNIVERSE_RADIUS = 32.0;
   public static final float FLOW_FAST = 3.0F;
   public static final float FLOW_SLOW = 0.25F;
   public static final String EXCHANGE_SELECTION = "substitute_exchange";
   private static final int EXCHANGE_TICKS = 1200;
   private static final int COPY_GAP_TICKS = 100;
   public static final float MIND_FAST = 0.6F;
   public static final float MIND_SLOW = 1.6F;
   public static final float TIME_FAST = 3.0F;
   public static final float TIME_SLOW = 0.25F;
   private static final int PRUNE = 40;
   private static final Map<UUID, Definitions.Link> LINKS = new ConcurrentHashMap<>();
   private static final Map<UUID, UUID> SUBSTITUTE_OF = new ConcurrentHashMap<>();
   private static final Map<UUID, Definitions.Mind> MINDS = new ConcurrentHashMap<>();
   private static final Map<UUID, Definitions.Time> TIMES = new ConcurrentHashMap<>();
   private static final String VAULT_KEY = "LotmCorruptionVault";
   private static final Map<UUID, Float> RAW = new ConcurrentHashMap<>();
   private static final Set<UUID> APPLYING = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Definitions.Universe> UNIVERSES = new ConcurrentHashMap<>();
   private static final Map<UUID, Definitions.CastMark> CAST_MARKS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_COPY = new ConcurrentHashMap<>();
   private static final Map<UUID, Definitions.Flow> FLOWS = new ConcurrentHashMap<>();
   private static final Map<UUID, Float> UNIVERSE_SCALE = new ConcurrentHashMap<>();

   private Definitions() {
   }

   public static void clearServerState() {
      LINKS.clear();
      SUBSTITUTE_OF.clear();
      MINDS.clear();
      TIMES.clear();
      RAW.clear();
      APPLYING.clear();
      UNIVERSES.clear();
      CAST_MARKS.clear();
      LAST_COPY.clear();
      FLOWS.clear();
      UNIVERSE_SCALE.clear();
   }

   public static boolean stretch(LivingEntity target, int ticks) {
      if (target == null) {
         return false;
      } else {
         UUID id = target.getUUID();
         boolean any = false;
         Definitions.Link link = LINKS.get(id);
         if (link != null) {
            LINKS.put(id, new Definitions.Link(link.substitute(), link.real(), link.owner(), link.until() + ticks));
            any = true;
         }

         Definitions.Mind mind = MINDS.get(id);
         if (mind != null) {
            MINDS.put(id, new Definitions.Mind(mind.cost(), mind.cooldown(), mind.until() + ticks));
            any = true;
         }

         Definitions.Time time = TIMES.get(id);
         if (time != null) {
            TIMES.put(id, new Definitions.Time(time.aging(), time.owner(), time.until() + ticks));
            any = true;
         }

         Definitions.Flow flow = FLOWS.get(id);
         if (flow != null) {
            FLOWS.put(id, new Definitions.Flow(flow.factor(), flow.until() + ticks));
            any = true;
         }

         Definitions.CastMark mark = CAST_MARKS.get(id);
         if (mark != null) {
            CAST_MARKS.put(id, new Definitions.CastMark(mark.owner(), mark.until() + ticks));
            any = true;
         }

         return any;
      }
   }

   public static boolean magnifyUniverse(ServerPlayer owner, float factor) {
      Definitions.Universe universe = UNIVERSES.get(owner.getUUID());
      if (universe == null) {
         return false;
      } else {
         UNIVERSE_SCALE.put(owner.getUUID(), factor);
         return true;
      }
   }

   private static double universeRadius(UUID owner) {
      return 32.0 * UNIVERSE_SCALE.getOrDefault(owner, 1.0F).floatValue();
   }

   public static boolean closeUniverse(ServerPlayer player) {
      if (player.level() instanceof ServerLevel level) {
         UNIVERSES.put(player.getUUID(), new Definitions.Universe(player.getUUID(), level, player.position(), level.getGameTime() + 600L));
         FxHandler.playWide(level, "world_distortion_rise", player.position(), 1.0666666666666667, 160.0);
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.this_place_is_closed_nothing");
         return true;
      } else {
         return false;
      }
   }

   public static boolean takeCast(ServerPlayer player, LivingEntity target) {
      if (target == player) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.you_already_own_every_word");
         return false;
      } else if (AuthoritySupport.resists(player, target)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.their_words_were_written_before");
         return false;
      } else {
         CAST_MARKS.put(target.getUUID(), new Definitions.CastMark(player.getUUID(), target.level().getGameTime() + 1200L));
         if (target.level() instanceof ServerLevel level) {
            AuthoritySupport.defined(player, target);
         }

         if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, "lotm.black_emperor.definitions.your_next_words_will_be");
         }

         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.for_a_minute_what_they");
         return true;
      }
   }

   @SubscribeEvent
   public static void onAbilityUsed(AbilityUsedEvent event) {
      if (CAST_MARKS.isEmpty() || event.getAbility() == null) return;

      LivingEntity user = event.getEntity();
      Ability ability = event.getAbility();
      Definitions.CastMark mark = CAST_MARKS.get(user.getUUID());
      if (mark == null) return;

      long now = user.level().getGameTime();
      if (now >= mark.until()) {
         CAST_MARKS.remove(user.getUUID());
         return;
      }

      if (!ability.canBeCopied) return;
      Long last = LAST_COPY.get(user.getUUID());
      if (last != null && now - last < 100L) return;

      ServerPlayer owner = user.level().getServer().getPlayerList().getPlayer(mark.owner());
      if (owner == null) return;
      if (CopiedAbilityHelper.hasCopiedAbility(owner, ability.getId())) return;

      LAST_COPY.put(user.getUUID(), now);
      CopiedAbilityHelper.addAbility(
         owner, new CopiedAbilityComponent.CopiedAbilityData(ability.getId(), "stolen", 1, user.getUUID().toString())
      );
      AuthoritySupport.bar(owner, "lotm.black_emperor.definitions.cast_is_yours", ability.getName().getString());
   }

   public static boolean defineFlow(ServerPlayer player, LivingEntity target, boolean faster) {
      if (target != player && AuthoritySupport.resists(player, target)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.their_time_was_written_before");
         return false;
      } else {
         FLOWS.put(target.getUUID(), new Definitions.Flow(faster ? 3.0F : 0.25F, target.level().getGameTime() + 600L));
         if (target.level() instanceof ServerLevel level) {
            AuthoritySupport.defined(player, target);
         }

         if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, faster ? "lotm.black_emperor.definitions.time_quick_self" : "lotm.black_emperor.definitions.time_slow_self");
         }

         AuthoritySupport.bar(player, faster ? "lotm.black_emperor.definitions.time_quick_target" : "lotm.black_emperor.definitions.time_slow_target");
         return true;
      }
   }

   public static float flowFactor(LivingEntity entity) {
      if (entity == null) {
         return 1.0F;
      } else {
         Definitions.Flow flow = FLOWS.get(entity.getUUID());
         if (flow == null) {
            return 1.0F;
         } else if (entity.level().getGameTime() >= flow.until()) {
            FLOWS.remove(entity.getUUID());
            return 1.0F;
         } else {
            return flow.factor();
         }
      }
   }

   private static boolean sealed(Entity entity) {
      if (!UNIVERSES.isEmpty() && entity.level() instanceof ServerLevel level) {
         for (Definitions.Universe universe : UNIVERSES.values()) {
            if (universe.level() == level && !universe.owner().equals(entity.getUUID())) {
               double radius = universeRadius(universe.owner());
               if (!(entity.position().distanceToSqr(universe.center()) > radius * radius)) {
                  if (entity instanceof ServerPlayer player) {
                     AuthoritySupport.bar(player, "lotm.black_emperor.definitions.nothing_leaves_this_place_the");
                  }

                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onTeleport(TeleportCommand event) {
      if (sealed(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onPearl(EnderPearl event) {
      if (sealed(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onChorus(ChorusFruit event) {
      if (sealed(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onTravel(EntityTravelToDimensionEvent event) {
      if (sealed(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onSpawn(PositionCheck event) {
      if (UNIVERSES.isEmpty()) return;
      if (sealed(event.getEntity())) event.setResult(Result.FAIL);
   }

   public static LivingEntity realBodyOf(LivingEntity target) {
      if (target.level() instanceof ServerLevel level) {
         if (target instanceof AvatarEntity avatar) {
            UUID original = avatar.getOriginalOwner();
            if (original != null && findLiving(level, original) != null) {
               return findLiving(level, original);
            }
         }

         if (target instanceof ControlBodyDouble bodyDouble) {
            LivingEntity owner = findLiving(level, bodyDouble.getOwnerUUID());
            if (owner != null) {
               return owner;
            }
         }

         LivingEntity main = ErrorUtil.getMainBody(level, target);
         if (main != null && main != target) {
            return main;
         } else {
            ParasiteHostData data = ParasiteApi.hostData(target);
            if (data != null && data.isAvatar() && data.owner != null) {
               LivingEntity owner = findLiving(level, data.owner);
               if (owner != null) {
                  return owner;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean defineReal(ServerPlayer player, LivingEntity target) {
      LivingEntity real = realBodyOf(target);
      if (real == null && SUBSTITUTE_OF.containsKey(target.getUUID())) {
         UUID owner = SUBSTITUTE_OF.get(target.getUUID());
         real = findLiving(player.serverLevel(), owner);
      }

      if (real == null || real == target) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.that_shape_is_already_a");
         return false;
      } else if (real != player && AuthoritySupport.resists(player, real)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.their_definition_was_written_before");
         return false;
      } else {
         long until = target.level().getGameTime() + 1200L;
         LINKS.put(target.getUUID(), new Definitions.Link(target.getUUID(), real.getUUID(), player.getUUID(), until));
         RAW.remove(target.getUUID());
         if (target.level() instanceof ServerLevel level) {
            AuthoritySupport.defined(player, target);
         }

         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.defined_as_real", real.getName().getString());
         return true;
      }
   }

   public static LivingEntity substituteOwnerOf(LivingEntity target) {
      if (!(target.level() instanceof ServerLevel level)) return null;

      if (target instanceof AvatarEntity avatar) {
         return findLiving(level, avatar.getOriginalOwner());
      }
      if (target instanceof ControlBodyDouble bodyDouble) {
         return findLiving(level, bodyDouble.getOwnerUUID());
      }
      ParasiteHostData data = ParasiteApi.hostData(target);
      if (data != null && data.isAvatar() && data.owner != null) return findLiving(level, data.owner);
      return null;
   }

   public static boolean defineSubstitute(ServerPlayer player, LivingEntity target) {
      if (target == player) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.you_can_t_define_your");
         return false;
      } else {
         LivingEntity owner = substituteOwnerOf(target);
         if (owner == null && !(target instanceof BeyonderNPCEntity)) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definitions.that_body_is_no_one");
            return false;
         } else if (owner == player) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definitions.that_substitute_already_answers_to");
            return false;
         } else if (owner != null && AuthoritySupport.resists(player, owner)) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definitions.their_hold_was_written_before");
            return false;
         } else if (!(target.level() instanceof ServerLevel level)) {
            return false;
         } else {
            ParasiteHostData data = ParasiteApi.hostData(target);
            if (data != null && data.isAvatar() && data.avatarId != null && data.owner != null) {
               AvatarRegistry registry = AvatarRegistry.get(level.getServer());
               AvatarRegistry.Record record = registry.get(data.owner, data.avatarId);
               if (record != null) {
                  registry.remove(data.owner, data.avatarId);
                  registry.put(player.getUUID(), record);
               }

               data.owner = player.getUUID();
               data.goalsInstalled = false;
            } else if (target instanceof AvatarEntity avatar) {
               avatar.setOriginalOwner(player.getUUID());
            } else if (target instanceof ControlBodyDouble bodyDouble) {
               bodyDouble.setOwnerUUID(player.getUUID());
            }

            SUBSTITUTE_OF.put(target.getUUID(), player.getUUID());
            if (target instanceof Mob mob) {
               mob.setTarget(null);
            }

            LINKS.remove(target.getUUID());
            AuthoritySupport.defined(player, target);
            if (owner instanceof ServerPlayer ownerPlayer) {
               AuthoritySupport.bar(ownerPlayer, "lotm.black_emperor.definitions.definition_severed", target.getName().getString());
            }

            AuthoritySupport.bar(player, "lotm.black_emperor.definitions.now_substitute", target.getName().getString());
            return true;
         }
      }
   }

   public static boolean defineMind(ServerPlayer player, LivingEntity target, boolean faster) {
      if (target != player && AuthoritySupport.resists(player, target)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.their_mind_was_written_before");
         return false;
      } else {
         float factor = faster ? 0.6F : 1.6F;
         MINDS.put(target.getUUID(), new Definitions.Mind(factor, factor, target.level().getGameTime() + 600L));
         if (target.level() instanceof ServerLevel level) {
            AuthoritySupport.defined(player, target);
         }

         if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, faster ? "lotm.black_emperor.definitions.mind_quick_self" : "lotm.black_emperor.definitions.mind_slow_self");
         }

         AuthoritySupport.bar(player, faster ? "lotm.black_emperor.definitions.mind_quick_target" : "lotm.black_emperor.definitions.mind_slow_target");
         return true;
      }
   }

   public static float mindCostFactor(LivingEntity entity) {
      Definitions.Mind mind = entity == null ? null : MINDS.get(entity.getUUID());
      if (mind == null) {
         return 1.0F;
      } else if (entity.level().getGameTime() >= mind.until()) {
         MINDS.remove(entity.getUUID());
         return 1.0F;
      } else {
         return mind.cost();
      }
   }

   public static float mindCooldownFactor(LivingEntity entity) {
      Definitions.Mind mind = entity == null ? null : MINDS.get(entity.getUUID());
      if (mind == null) {
         return 1.0F;
      } else if (entity.level().getGameTime() >= mind.until()) {
         MINDS.remove(entity.getUUID());
         return 1.0F;
      } else {
         return mind.cooldown();
      }
   }

   public static boolean defineTime(ServerPlayer player, LivingEntity target, boolean faster) {
      if (target != player && AuthoritySupport.resists(player, target)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.their_years_were_written_before");
         return false;
      } else {
         TIMES.put(target.getUUID(), new Definitions.Time(faster ? 3.0F : 0.25F, player.getUUID(), target.level().getGameTime() + 600L));
         if (target.level() instanceof ServerLevel level) {
            AuthoritySupport.defined(player, target);
         }

         if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, faster ? "lotm.black_emperor.definitions.years_fast_self" : "lotm.black_emperor.definitions.years_slow_self");
         }

         AuthoritySupport.bar(player, faster ? "lotm.black_emperor.definitions.years_fast_target" : "lotm.black_emperor.definitions.years_slow_target");
         return true;
      }
   }

   public static float agingFactor(LivingEntity entity) {
      Definitions.Time time = entity == null ? null : TIMES.get(entity.getUUID());
      if (time == null) {
         return 1.0F;
      } else if (entity.level().getGameTime() >= time.until()) {
         TIMES.remove(entity.getUUID());
         return 1.0F;
      } else {
         return time.aging();
      }
   }

   public static boolean timeRunsFast(LivingEntity entity) {
      Definitions.Time time = entity == null ? null : TIMES.get(entity.getUUID());
      return time != null && time.aging() > 1.0F && entity.level().getGameTime() < time.until();
   }

   public static boolean takeCorruption(ServerPlayer player, LivingEntity target) {
      if (holdsCorruption(player)) {
         return false;
      } else {
         CorruptionComponent component = CorruptionManager.get(target);
         Map<String, CorruptionTier> permanent = new LinkedHashMap<>(component.getPermanent());
         Map<String, Float> temporary = new LinkedHashMap<>(component.getTemporaryView());
         if (permanent.isEmpty() && temporary.isEmpty()) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definitions.no_corruption_is_written_in");
            return false;
         } else if (target != player && AuthoritySupport.resists(player, target)) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definitions.their_corruption_is_bound_too");
            return false;
         } else {
            writeVault(player, new Definitions.Vault(permanent, temporary));

            for (String pathway : permanent.keySet()) {
               CorruptionManager.setPermanentTier(target, pathway, CorruptionTier.NONE);
            }

            if (!temporary.isEmpty()) {
               component.clearTemporary();
               CorruptionManager.sync(target);
            }

            if (target.level() instanceof ServerLevel level) {
               AuthoritySupport.defined(player, target);
            }

            if (target instanceof ServerPlayer targetPlayer) {
               AuthoritySupport.bar(targetPlayer, "lotm.black_emperor.definitions.your_corruption_was_defined_as");
            }

            AuthoritySupport.bar(player, "lotm.black_emperor.definitions.the_corruption_is_taken_and");
            return true;
         }
      }
   }

   public static boolean placeCorruption(ServerPlayer player, LivingEntity target) {
      Definitions.Vault vault = readVault(player);
      if (vault == null) {
         return false;
      } else if (target != player && AuthoritySupport.resists(player, target)) {
         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.their_body_refuses_the_definition");
         return false;
      } else {
         persisted(player).remove("LotmCorruptionVault");

         for (Entry<String, CorruptionTier> entry : vault.permanent().entrySet()) {
            CorruptionManager.setPermanentTier(target, entry.getKey(), entry.getValue());
         }

         if (!vault.temporary().isEmpty()) {
            CorruptionComponent component = CorruptionManager.get(target);
            vault.temporary().forEach(component::addTemporary);
            CorruptionManager.sync(target);
         }

         if (target.level() instanceof ServerLevel level) {
            AuthoritySupport.defined(player, target);
         }

         if (target instanceof ServerPlayer targetPlayer) {
            AuthoritySupport.bar(targetPlayer, "lotm.black_emperor.definitions.you_are_defined_as_the");
         }

         AuthoritySupport.bar(player, "lotm.black_emperor.definitions.corruption_placed", target.getName().getString());
         return true;
      }
   }

   public static boolean holdsCorruption(ServerPlayer player) {
      return persisted(player).contains("LotmCorruptionVault", 10);
   }

   private static CompoundTag persisted(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      if (!data.contains("PlayerPersisted", 10)) {
         data.put("PlayerPersisted", new CompoundTag());
      }

      return data.getCompound("PlayerPersisted");
   }

   private static void writeVault(ServerPlayer player, Definitions.Vault vault) {
      CompoundTag permanent = new CompoundTag();
      vault.permanent().forEach((pathway, tier) -> permanent.putString(pathway, tier.name()));
      CompoundTag temporary = new CompoundTag();
      vault.temporary().forEach(temporary::putFloat);
      CompoundTag tag = new CompoundTag();
      tag.put("permanent", permanent);
      tag.put("temporary", temporary);
      persisted(player).put("LotmCorruptionVault", tag);
   }

   private static Definitions.Vault readVault(ServerPlayer player) {
      CompoundTag stored = persisted(player);
      if (!stored.contains("LotmCorruptionVault", 10)) {
         return null;
      } else {
         CompoundTag tag = stored.getCompound("LotmCorruptionVault");
         Map<String, CorruptionTier> permanent = new LinkedHashMap<>();
         CompoundTag permanentTag = tag.getCompound("permanent");

         for (String pathway : permanentTag.getAllKeys()) {
            try {
               permanent.put(pathway, CorruptionTier.valueOf(permanentTag.getString(pathway)));
            } catch (IllegalArgumentException var9) {
            }
         }

         Map<String, Float> temporary = new LinkedHashMap<>();
         CompoundTag temporaryTag = tag.getCompound("temporary");

         for (String pathway : temporaryTag.getAllKeys()) {
            temporary.put(pathway, temporaryTag.getFloat(pathway));
         }

         return new Definitions.Vault(permanent, temporary);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onIncoming(LivingIncomingDamageEvent event) {
      if (!LINKS.containsKey(event.getEntity().getUUID())) return;
      if (event.getAmount() > 0.0F) RAW.put(event.getEntity().getUUID(), event.getAmount());
   }

   @SubscribeEvent
   public static void onDamage(Post event) {
      LivingEntity substitute = event.getEntity();
      if (!(substitute.level() instanceof ServerLevel level)) return;

      Definitions.Link link = LINKS.get(substitute.getUUID());
      if (link == null) return;
      if (level.getGameTime() >= link.until()) {
         LINKS.remove(substitute.getUUID());
         RAW.remove(substitute.getUUID());
         return;
      }

      Float raw = RAW.remove(substitute.getUUID());
      float amount = raw != null ? raw : event.getNewDamage();
      if (amount <= 0.0F) return;

      LivingEntity real = findLiving(level, link.real());
      if (real == null || real == substitute || !real.isAlive()) return;
      if (!APPLYING.add(real.getUUID())) return;

      try {
         ServerPlayer owner = level.getServer().getPlayerList().getPlayer(link.owner());
         DamageSource source = owner != null ? level.damageSources().indirectMagic(substitute, owner) : level.damageSources().magic();
         real.invulnerableTime = 0;
         real.hurt(source, amount);
      } finally {
         APPLYING.remove(real.getUUID());
      }

      if (real.level().dimension().equals(level.dimension())) {
         Vec3 from = substitute.position().add(0.0, substitute.getBbHeight() * 0.5, 0.0);
         Vec3 to = real.position().add(0.0, real.getBbHeight() * 0.5, 0.0);
         FxHandler.playBeam(level, "definition_link", from, to);
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         UUID id = event.getEntity().getUUID();
         LINKS.remove(id);
         SUBSTITUTE_OF.remove(id);
         MINDS.remove(id);
         TIMES.remove(id);
         RAW.remove(id);
      }
   }

   @SubscribeEvent
   public static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 40 == 0) {
         long now = server.overworld().getGameTime();
         LINKS.entrySet().removeIf(entry -> now >= entry.getValue().until());
         RAW.keySet().removeIf(id -> !LINKS.containsKey(id));
         MINDS.entrySet().removeIf(entry -> now >= entry.getValue().until());
         TIMES.entrySet().removeIf(entry -> now >= entry.getValue().until());
         FLOWS.entrySet().removeIf(entry -> now >= entry.getValue().until());
         CAST_MARKS.entrySet().removeIf(entry -> now >= entry.getValue().until());
         LAST_COPY.values().removeIf(tick -> now - tick > 400L);
         tickUniverses(server, now);
         if (server.getTickCount() % 20 == 0) {
            TIMES.forEach((id, time) -> {
               if (!(time.aging() <= 1.0F)) {
                  ServerPlayer owner = server.getPlayerList().getPlayer(time.owner());
                  if (owner != null && owner.isAlive()) {
                     ServerLevel level = everyLevel(server, id);
                     if (level != null) {
                        LivingEntity body = findLiving(level, id);
                        if (body != null && body.isAlive()) {
                           TwilightAging.age(level, body, owner, 1.0F);
                        }
                     }
                  }
               }
            });
         }
      }
   }

   private static void tickUniverses(MinecraftServer server, long now) {
      for (Definitions.Universe universe : new ArrayList<>(UNIVERSES.values())) {
         if (now >= universe.until()) {
            UNIVERSES.remove(universe.owner());
            UNIVERSE_SCALE.remove(universe.owner());
         } else {
            ServerLevel level = universe.level();
            double radius = universeRadius(universe.owner());
            FxHandler.playWide(level, "world_distortion_hold", universe.center(), radius / 30.0, 160.0);
            AABB reach = AABB.ofSize(universe.center(), radius * 4.0, radius * 4.0, radius * 4.0);

            for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, reach)) {
               if (body.isAlive()) {
                  double distance = body.position().distanceTo(universe.center());
                  if (distance > radius && distance < radius * 2.0) {
                     Vec3 back = universe.center().add(body.position().subtract(universe.center()).normalize().scale(radius - 1.0));
                     body.teleportTo(back.x, back.y, back.z);
                     body.resetFallDistance();
                  }

                  if (body instanceof ServerPlayer inside && distance <= radius && !inside.getUUID().equals(universe.owner())) {
                     inside.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false, false));
                  }
               }
            }
         }
      }
   }

   private static ServerLevel everyLevel(MinecraftServer server, UUID id) {
      for (ServerLevel level : server.getAllLevels()) {
         if (level.getEntity(id) instanceof LivingEntity) {
            return level;
         }
      }

      return null;
   }

   public static LivingEntity findLiving(ServerLevel level, UUID id) {
      if (id == null) {
         return null;
      } else {
         ServerPlayer online = level.getServer().getPlayerList().getPlayer(id);
         if (online != null) {
            return online;
         } else {
            for (ServerLevel other : level.getServer().getAllLevels()) {
               if (other.getEntity(id) instanceof LivingEntity living) {
                  return living;
               }
            }

            return null;
         }
      }
   }

   public static boolean isSubstituteOf(LivingEntity entity, ServerPlayer player) {
      return entity != null && player != null && player.getUUID().equals(SUBSTITUTE_OF.get(entity.getUUID()));
   }

   public static boolean isDefinedSubstitute(LivingEntity entity) {
      return entity != null && SUBSTITUTE_OF.containsKey(entity.getUUID());
   }

   public static void armExchange(ServerPlayer player, Collection<String> choices) {
      PendingSelectionRequests.arm(player, "substitute_exchange", 1200, choices);
   }

   public static Set<UUID> substitutesOf(ServerPlayer player) {
      Set<UUID> found = new HashSet<>();
      SUBSTITUTE_OF.forEach((id, owner) -> {
         if (owner.equals(player.getUUID())) {
            found.add(id);
         }
      });
      return found;
   }

   public static boolean exchangeWith(ServerPlayer player, UUID targetId) {
      if (player.level() instanceof ServerLevel level) {
         if (!PendingSelectionRequests.consume(player, "substitute_exchange", targetId.toString())) {
            return false;
         } else {
            Ability distortion = LOTMCraft.abilityHandler.getById("distortion_authority_ability");
            if (distortion != null && distortion.hasAbility(player, false)) {
               LivingEntity target = findLiving(level, targetId);
               if (target != null && target.isAlive() && target != player) {
                  if (target.level() != level) {
                     AuthoritySupport.bar(player, "lotm.black_emperor.definitions.that_substitute_is_in_another");
                     return false;
                  } else if (!isSubstituteOf(target, player) && !SubordinateUtils.isSubordinateOf(target, player.getUUID())) {
                     AuthoritySupport.bar(player, "lotm.black_emperor.definitions.that_body_doesn_t_answer");
                     return false;
                  } else {
                     Vec3 playerPos = player.position();
                     Vec3 targetPos = target.position();
                     player.teleportTo(targetPos.x, targetPos.y, targetPos.z);
                     target.teleportTo(playerPos.x, playerPos.y, playerPos.z);
                     player.resetFallDistance();
                     target.resetFallDistance();
                     FxHandler.play(level, "places_exchanged", playerPos, 1.0);
                     FxHandler.play(level, "places_exchanged", targetPos, 1.0);
                     AuthoritySupport.bar(player, "lotm.black_emperor.definitions.places_are_exchanged_u201cyou_were");
                     return true;
                  }
               } else {
                  AuthoritySupport.bar(player, "lotm.black_emperor.definitions.that_substitute_isn_t_here");
                  return false;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private record CastMark(UUID owner, long until) {
   }

   private record Flow(float factor, long until) {
   }

   private record Link(UUID substitute, UUID real, UUID owner, long until) {
   }

   private record Mind(float cost, float cooldown, long until) {
   }

   private record Time(float aging, UUID owner, long until) {
   }

   private record Universe(UUID owner, ServerLevel level, Vec3 center, long until) {
   }

   private record Vault(Map<String, CorruptionTier> permanent, Map<String, Float> temporary) {
   }
}
