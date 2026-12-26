package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtHexes;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class PrinciplesDomainAbility extends Ability {
   public static final String ID = "principles_domain_ability";
   public static final double RADIUS = 64.0;
   public static final int DURATION = 1200;
   public static final double JUMP = 6.0;
   private static final Map<UUID, PrinciplesDomainAbility.Domain> DOMAINS = new HashMap<>();
   private static final Map<UUID, Vec3> LAST = new HashMap<>();

   public PrinciplesDomainAbility(String id) {
      super(id, 180.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 5000.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         DOMAINS.put(player.getUUID(), new PrinciplesDomainAbility.Domain(player.getUUID(), serverLevel, player.position(), serverLevel.getGameTime() + 1200L));
         WhiteTowerFx.keyed(player, "principles_domain", WhiteTowerFx.at(serverLevel, player.position(), 108, 1200, 64.0F));
         serverLevel.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.8F, 1.4F);
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.principles_domain.cast", new Object[]{60}).withColor(9219583));
      }
   }

   private static PrinciplesDomainAbility.Domain domainAt(Entity entity, Vec3 pos) {
      for (PrinciplesDomainAbility.Domain domain : DOMAINS.values()) {
         if (domain.level() == entity.level() && !entity.getUUID().equals(domain.owner()) && domain.contains(pos)) {
            return domain;
         }
      }

      return null;
   }

   @SubscribeEvent
   public static void onTravel(EntityTravelToDimensionEvent event) {
      if (domainAt(event.getEntity(), event.getEntity().position()) != null) {
         event.setCanceled(true);
         AbilityUtil.sendActionBar(event.getEntity(), Component.translatable("ability.lotmcraft.principles_domain.sealed").withStyle(ChatFormatting.GRAY));
      }
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity == null || entity.level().isClientSide || DOMAINS.isEmpty()) {
         return;
      }
      if (ArtHexes.summoning(event.getAbility().getId()) && domainAt(entity, entity.position()) != null) {
         event.setCanceled(true);
         AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.principles_domain.no_summon").withStyle(ChatFormatting.GRAY));
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      if (DOMAINS.isEmpty()) {
         LAST.clear();
      } else {
         DOMAINS.values().removeIf(domainx -> domainx.until() <= domainx.level().getGameTime());
         Map<UUID, Vec3> seen = new HashMap<>();

         for (PrinciplesDomainAbility.Domain domain : DOMAINS.values()) {
            ServerLevel level = domain.level();
            AABB box = new AABB(domain.center(), domain.center()).inflate(88.0);

            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, living -> !living.getUUID().equals(domain.owner()))) {
               Vec3 now = entity.position();
               Vec3 before = LAST.get(entity.getUUID());
               seen.put(entity.getUUID(), now);
               if (before != null && !(before.distanceToSqr(now) < 36.0) && domain.contains(before) != domain.contains(now)) {
                  WhiteTowerFx.flare(level, WhiteTowerFx.chest(entity), 0.8F, 0);
                  entity.teleportTo(before.x, before.y, before.z);
                  seen.put(entity.getUUID(), before);
                  AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.principles_domain.sealed").withStyle(ChatFormatting.GRAY));
               }
            }
         }

         LAST.clear();
         LAST.putAll(seen);
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      DOMAINS.clear();
      LAST.clear();
   }

   private record Domain(UUID owner, ServerLevel level, Vec3 center, long until) {
      boolean contains(Vec3 pos) {
         return pos.distanceToSqr(this.center) <= 4096.0;
      }
   }
}
