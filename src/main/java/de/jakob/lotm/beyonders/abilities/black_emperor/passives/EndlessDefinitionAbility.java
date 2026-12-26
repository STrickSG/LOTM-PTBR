package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class EndlessDefinitionAbility extends PassiveAbility {
   public static final String ID = "endless_definition_ability";
   private static final double RANGE = 40.0;
   private static final int WINDOW_TICKS = 120;
   private static final int REROLL_TICKS = 1000;
   private static final Map<UUID, EndlessDefinitionAbility.Roll> ROLLS = new ConcurrentHashMap<>();
   private static final Set<UUID> REDIRECTING = ConcurrentHashMap.newKeySet();
   private static final Map<String, List<Ability>> POOLS = new ConcurrentHashMap<>();

   public static void clearServerState() {
      ROLLS.clear();
      REDIRECTING.clear();
   }

   public EndlessDefinitionAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 1);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
         return;
      }
      if (player.tickCount % 100 != 0) {
         return;
      }
      long now = serverLevel.getGameTime();

      for (LivingEntity enemy : AbilityUtil.getNearbyEntities(player, serverLevel, player.position(), 40.0)) {
         if (enemy == player) {
            continue;
         }
         if (!BeyonderData.isBeyonder(enemy)) {
            continue;
         }
         if (!AbilityUtil.mayTarget(player, enemy)) {
            continue;
         }
         EndlessDefinitionAbility.Roll armed = ROLLS.get(enemy.getUUID());
         if (armed != null && armed.owner.equals(player.getUUID()) && now < armed.nextRoll) {
            continue;
         }
         Ability replacement = replacement(enemy, null);
         if (replacement == null) {
            continue;
         }
         ROLLS.put(enemy.getUUID(), new EndlessDefinitionAbility.Roll(player.getUUID(), replacement, now + 120L, now + 1000L));
      }
   }

   private static Ability replacement(LivingEntity enemy, Ability excluded) {
      int sequence = BeyonderData.getSequence(enemy);
      String pathway = BeyonderData.getPathway(enemy, true);
      if (pathway == null) {
         return null;
      } else {
         List<Ability> all = POOLS.computeIfAbsent(pathway + ":" + sequence, key -> {
            List<Ability> found = new ArrayList<>();

            for (int weaker = sequence; weaker <= Math.min(9, sequence + 2); weaker++) {
               found.addAll(LOTMCraft.abilityHandler.getByPathwayAndSequenceExact(pathway, weaker));
            }

            return found;
         });
         List<Ability> pool = new ArrayList<>(all);
         pool.remove(excluded);
         if (pool.isEmpty()) {
            return null;
         }
         return pool.get(enemy.getRandom().nextInt(pool.size()));
      }
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity enemy = event.getEntity();
      if (REDIRECTING.contains(enemy.getUUID())) {
         return;
      }
      EndlessDefinitionAbility.Roll roll = ROLLS.get(enemy.getUUID());
      if (roll == null || roll.caught) {
         return;
      }
      if (!(enemy.level() instanceof ServerLevel level)) {
         return;
      }
      long now = level.getGameTime();
      if (now >= roll.windowEnd) {
         return;
      }
      ServerPlayer owner = level.getServer().getPlayerList().getPlayer(roll.owner);
      if (owner == null || owner.level() != level) {
         return;
      }
      if (owner.position().distanceToSqr(enemy.position()) > 1600.0) {
         return;
      }
      Ability replacement = roll.ability == event.getAbility() ? replacement(enemy, event.getAbility()) : roll.ability;
      if (replacement == null) {
         return;
      }
      roll.caught = true;
      event.setCanceled(true);
      REDIRECTING.add(enemy.getUUID());

      try {
         replacement.useAbility(level, enemy, true, true, true, false);
      } finally {
         REDIRECTING.remove(enemy.getUUID());
      }

      FxHandler.playOnBody(level, "endless_definition", enemy);
      level.playSound(null, enemy.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.4F);
      if (enemy instanceof ServerPlayer target) {
         target.sendSystemMessage(
            Component.translatable("lotm.black_emperor.endless_definition.the_definition_of_what_you")
               .withStyle(ChatFormatting.DARK_PURPLE)
         );
      }
   }

   private static final class Roll {
      final UUID owner;
      final Ability ability;
      final long windowEnd;
      final long nextRoll;
      boolean caught;

      Roll(UUID owner, Ability ability, long windowEnd, long nextRoll) {
         this.owner = owner;
         this.ability = ability;
         this.windowEnd = windowEnd;
         this.nextRoll = nextRoll;
      }
   }
}
