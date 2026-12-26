package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class DefinitionRules {
   public static final int NO_SEQUENCE = Integer.MIN_VALUE;
   public static final double DOMAIN_RADIUS = 15.0;
   private static final int PRUNE_INTERVAL = 20;
   private static final Map<UUID, DefinitionRules.Window> REGEN = new ConcurrentHashMap<>();
   private static final Map<UUID, Double> RADII = new ConcurrentHashMap<>();
   private static final Map<UUID, DefinitionRules.DefinedSequence> SEQUENCES = new ConcurrentHashMap<>();
   private static final List<DefinitionRules.Domain> INVERTED_DOMAINS = new ArrayList<>();
   private static boolean inverting = false;

   public static void clearServerState() {
      REGEN.clear();
      RADII.clear();
      SEQUENCES.clear();
      INVERTED_DOMAINS.clear();
      inverting = false;
   }

   private DefinitionRules() {
   }

   public static void defineRegen(LivingEntity target, float factor, int ticks) {
      REGEN.put(target.getUUID(), new DefinitionRules.Window(factor, now(target) + ticks));
   }

   public static float regenFactor(LivingEntity entity) {
      if (entity == null) {
         return 1.0F;
      } else {
         DefinitionRules.Window window = REGEN.get(entity.getUUID());
         if (window == null) {
            return 1.0F;
         } else if (now(entity) >= window.until()) {
            REGEN.remove(entity.getUUID());
            return 1.0F;
         } else {
            return window.factor();
         }
      }
   }

   public static void defineSequence(LivingEntity target, int sequence, int ticks) {
      int current = BeyonderData.getSequence(target, false, true);
      int defined = Math.min(9, sequence);
      if (defined > current) {
         SEQUENCES.put(target.getUUID(), new DefinitionRules.DefinedSequence(defined, now(target) + ticks));
      }
   }

   public static int definedSequence(LivingEntity entity) {
      if (entity != null && !SEQUENCES.isEmpty()) {
         DefinitionRules.DefinedSequence sequence = SEQUENCES.get(entity.getUUID());
         if (sequence == null) {
            return Integer.MIN_VALUE;
         } else if (now(entity) >= sequence.until()) {
            SEQUENCES.remove(entity.getUUID());
            return Integer.MIN_VALUE;
         } else {
            return sequence.value();
         }
      } else {
         return Integer.MIN_VALUE;
      }
   }

   public static boolean magnifyDomain(UUID owner, double radius) {
      if (INVERTED_DOMAINS.stream().noneMatch(domain -> domain.owner().equals(owner))) {
         return false;
      } else {
         RADII.put(owner, radius);
         return true;
      }
   }

   private static double domainRadius(UUID owner) {
      return RADII.getOrDefault(owner, 15.0);
   }

   public static void openInversionDomain(ServerPlayer owner, ServerLevel level, Vec3 center, int ticks) {
      INVERTED_DOMAINS.removeIf(domain -> domain.owner().equals(owner.getUUID()));
      INVERTED_DOMAINS.add(new DefinitionRules.Domain(owner.getUUID(), level, center, level.getGameTime() + ticks));
   }

   @SubscribeEvent
   public static void onHeal(LivingHealEvent event) {
      LivingEntity entity = event.getEntity();
      if (!entity.level().isClientSide() && !inverting) {
         float amount = event.getAmount();
         if (!(amount <= 0.0F)) {
            ServerPlayer player = inversionPlayerOf(entity);
            if (player != null) {
               event.setCanceled(true);
               inverting = true;

               try {
                  entity.invulnerableTime = 0;
                  entity.hurt(player.damageSources().magic(), amount);
               } finally {
                  inverting = false;
               }

               AuthoritySupport.negationBurst(entity);
               AuthoritySupport.bar(entity, "lotm.black_emperor.definition_rules.healing_has_been_defined_as");
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      if (event.getServer().getTickCount() % 20 == 0) {
         long now = event.getServer().overworld().getGameTime();
         INVERTED_DOMAINS.stream().filter(domain -> now >= domain.until()).map(DefinitionRules.Domain::owner).forEach(RADII::remove);
         INVERTED_DOMAINS.removeIf(domain -> now >= domain.until());
         REGEN.entrySet().removeIf(entry -> now >= entry.getValue().until());
         SEQUENCES.entrySet().removeIf(entry -> now >= entry.getValue().until());
      }
   }

   private static ServerPlayer inversionPlayerOf(LivingEntity entity) {
      if (!INVERTED_DOMAINS.isEmpty() && entity.level() instanceof ServerLevel level) {
         for (DefinitionRules.Domain domain : List.copyOf(INVERTED_DOMAINS)) {
            if (domain.level() == level && level.getGameTime() < domain.until()) {
               ServerPlayer player = level.getServer().getPlayerList().getPlayer(domain.owner());
               if (player != null && player != entity && player.level() == level) {
                  double radius = domainRadius(domain.owner());
                  if (!(domain.center().distanceToSqr(entity.position()) > radius * radius) && !AllyUtil.areAllies(player, entity)) {
                     return player;
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static boolean stretch(LivingEntity target, int ticks) {
      if (target == null) {
         return false;
      } else {
         UUID id = target.getUUID();
         boolean any = false;
         DefinitionRules.Window window = REGEN.get(id);
         if (window != null) {
            REGEN.put(id, new DefinitionRules.Window(window.factor(), window.until() + ticks));
            any = true;
         }

         DefinitionRules.DefinedSequence sequence = SEQUENCES.get(id);
         if (sequence != null) {
            SEQUENCES.put(id, new DefinitionRules.DefinedSequence(sequence.value(), sequence.until() + ticks));
            any = true;
         }

         return any;
      }
   }

   public static void clearDefinitions(LivingEntity target) {
      if (target != null) {
         REGEN.remove(target.getUUID());
         SEQUENCES.remove(target.getUUID());
      }
   }

   public static int rotForeignDomains(LivingEntity player, ServerLevel level, Vec3 center, double radius) {
      long now = level.getGameTime();
      double radiusSq = radius * radius;
      int rotted = 0;

      for (DefinitionRules.Domain domain : List.copyOf(INVERTED_DOMAINS)) {
         if (domain.level() == level && now < domain.until() && !domain.owner().equals(player.getUUID()) && !(domain.center().distanceToSqr(center) > radiusSq)
            )
          {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(domain.owner());
            if (owner == null || !AuthoritySupport.atCrown(owner) || AuthoritySupport.atCrown(player)) {
               INVERTED_DOMAINS.remove(domain);
               rotted++;
            }
         }
      }

      return rotted;
   }

   private static long now(LivingEntity entity) {
      return entity.level().getGameTime();
   }

   private record DefinedSequence(int value, long until) {
   }

   private record Domain(UUID owner, ServerLevel level, Vec3 center, long until) {
   }

   private record Window(float factor, long until) {
   }
}
