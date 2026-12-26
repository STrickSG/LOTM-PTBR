package de.jakob.lotm.beyonders.abilities.moon.life;

import de.jakob.lotm.beyonders.abilities.common.RegenerationControlAbility;
import de.jakob.lotm.beyonders.abilities.death.passives.AbsoluteDeathAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.HealingBlock;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class MoonLifeBody extends SavedData {
   public static final String SUBSTITUTE = "lotm_moon_life_substitute";
   public static final String FRUIT = "lotm_fruit_of_life";
   private static final String DATA = "lotmcraft_moon_limbs";
   private static final int DOWNED_DEATH = 120;
   private final Map<UUID, Set<UUID>> limbs = new HashMap<>();
   private static final Map<UUID, Long> DOWNED = new ConcurrentHashMap<>();

   public static MoonLifeBody get(MinecraftServer server) {
      return (MoonLifeBody)server.overworld().getDataStorage().computeIfAbsent(new Factory<MoonLifeBody>(MoonLifeBody::new, MoonLifeBody::load), "lotmcraft_moon_limbs");
   }

   public static MoonLifeBody load(CompoundTag tag, Provider registries) {
      MoonLifeBody data = new MoonLifeBody();
      CompoundTag all = tag.getCompound("limbs");

      for (String key : all.getAllKeys()) {
         Set<UUID> set = new HashSet<>();

         for (Tag t : all.getList(key, 11)) {
            set.add(NbtUtils.loadUUID(t));
         }

         data.limbs.put(UUID.fromString(key), set);
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag, Provider registries) {
      CompoundTag all = new CompoundTag();

      for (Entry<UUID, Set<UUID>> e : this.limbs.entrySet()) {
         ListTag list = new ListTag();

         for (UUID id : e.getValue()) {
            list.add(NbtUtils.createUUID(id));
         }

         all.put(e.getKey().toString(), list);
      }

      tag.put("limbs", all);
      return tag;
   }

   public static void addLimb(MinecraftServer server, UUID owner, UUID limb) {
      MoonLifeBody data = get(server);
      data.limbs.computeIfAbsent(owner, k -> new HashSet<>()).add(limb);
      data.setDirty();
   }

   public static boolean destroyLimb(MinecraftServer server, UUID owner, UUID limb) {
      MoonLifeBody data = get(server);
      Set<UUID> set = data.limbs.get(owner);
      if (set != null && set.remove(limb)) {
         data.setDirty();
         return true;
      } else {
         return false;
      }
   }

   public static boolean limbAlive(MinecraftServer server, UUID owner, UUID limb) {
      Set<UUID> set = get(server).limbs.get(owner);
      return set != null && set.contains(limb);
   }

   public static int limbCount(MinecraftServer server, UUID owner) {
      Set<UUID> set = get(server).limbs.get(owner);
      return set == null ? 0 : set.size();
   }

   public static float powerFactor(LivingEntity entity) {
      if (entity.level() instanceof ServerLevel level) {
         float var6 = 1.0F;
         int count = limbCount(level.getServer(), entity.getUUID());
         if (count > 0) {
            int extra = Math.max(0, BeyonderData.getCurrentCharStack(entity) - 1);
            float penalty = Math.max(0.0F, 0.05F - 0.05F * extra);
            var6 *= (float)Math.pow(1.0F - penalty, count);
         }

         if (entity.getPersistentData().getBoolean("lotm_moon_life_substitute")) {
            var6 *= 0.5F;
         }

         return var6;
      } else {
         return 1.0F;
      }
   }

   private static boolean regenerating(LivingEntity entity) {
      return MoonUtil.isMoon(entity, 2)
         && !HealingBlock.blocked(entity)
         && !RegenerationControlAbility.suppressed(entity)
         && !MoonUtil.moonPowersSealed(entity);
   }

   public static boolean downed(LivingEntity entity) {
      return DOWNED.containsKey(entity.getUUID());
   }

   public static void tickLife(LivingEntity entity) {
      if (!regenerating(entity)) {
         DOWNED.remove(entity.getUUID());
      } else {
         float missing = entity.getMaxHealth() - entity.getHealth();
         if (missing > 0.0F) {
            entity.heal(Math.min(missing, entity.getMaxHealth() * 0.07F));
         }

         Long since = DOWNED.get(entity.getUUID());
         if (since != null && entity.getHealth() >= entity.getMaxHealth() * 0.25F) {
            DOWNED.remove(entity.getUUID());
            entity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onIncoming(LivingIncomingDamageEvent event) {
      LivingEntity e = event.getEntity();
      if (!e.level().isClientSide && e.getPersistentData().getBoolean("lotm_moon_life_substitute")) {
         event.setAmount(event.getAmount() * 5.0F);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity e = event.getEntity();
      if (e.level() instanceof ServerLevel level && !event.isCanceled()) {
         boolean total = event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || AbsoluteDeathAbility.isEffectedByAbsoluteDeath(e);
         if (!total && regenerating(e)) {
            long now = level.getGameTime();
            long since = DOWNED.computeIfAbsent(e.getUUID(), k -> now);
            if (now - since < 120L) {
               event.setCanceled(true);
               e.setHealth(1.0F);
               e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, false, false, true));
               if (since == now) {
                  level.sendParticles(MoonUtil.CRIMSON_DUST, e.getX(), e.getY(0.5), e.getZ(), 40, 0.4, 0.6, 0.4, 0.03);
                  level.playSound(null, e.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.5F);
               }

               return;
            }
         }

         DOWNED.remove(e.getUUID());
         if (e instanceof Player player && !total) {
            MoonLifeBody data = get(level.getServer());
            Set<UUID> set = data.limbs.get(player.getUUID());
            if (set != null && !set.isEmpty()) {
               UUID limb = set.iterator().next();
               set.remove(limb);
               data.setDirty();
               event.setCanceled(true);
               player.setHealth(player.getMaxHealth());
               MoonFx.send(level, MoonFx.Kind.FLASH, player.position().add(0.0, 1.0, 0.0), 2.2F, 14688314, 24);
               MoonFx.send(level, MoonFx.Kind.RING, player.position(), 3.0F, 9046554, 24);
               level.sendParticles(MoonUtil.BLOOD_DUST, player.getX(), player.getY(0.5), player.getZ(), 80, 0.5, 0.9, 0.5, 0.05);
               level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 0.5F);
               MoonUtil.msg(player, -706485, "lotm.moon.life.limb_resurrected", set.size());
            }
         }
      }
   }

   public static boolean ateFruit(LivingEntity entity) {
      return persisted(entity).getBoolean("lotm_fruit_of_life");
   }

   public static void eatFruit(LivingEntity entity) {
      CompoundTag tag = persisted(entity);
      tag.putBoolean("lotm_fruit_of_life", true);
      if (entity instanceof Player player) {
         player.getPersistentData().put("PlayerPersisted", tag);
      }
   }

   private static CompoundTag persisted(LivingEntity entity) {
      return entity instanceof Player player ? player.getPersistentData().getCompound("PlayerPersisted") : entity.getPersistentData();
   }
}
