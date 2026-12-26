package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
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
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class TowerOfOmniscienceAbility extends Ability {
   public static final String ID = "tower_of_omniscience_ability";
   public static final double RADIUS = 48.0;
   public static final int DURATION = 1800;
   public static final double HEIGHT = 58.0;
   private static final Map<UUID, TowerOfOmniscienceAbility.Kingdom> KINGDOMS = new HashMap<>();

   public TowerOfOmniscienceAbility(String id) {
      super(id, 300.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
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
      return 10000.0F;
   }

   public static boolean inside(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         TowerOfOmniscienceAbility.Kingdom kingdom = KINGDOMS.get(entity.getUUID());
         return kingdom != null
            && kingdom.level() == entity.level()
            && kingdom.until() > kingdom.level().getGameTime()
            && entity.distanceToSqr(kingdom.center()) <= 2304.0;
      }
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         KINGDOMS.put(player.getUUID(), new TowerOfOmniscienceAbility.Kingdom(serverLevel, player.position(), serverLevel.getGameTime() + 1800L));
         WhiteTowerFx.keyed(player, "tower", WhiteTowerFx.at(serverLevel, player.position(), 111, 1800, 48.0F, 58.0F));
         serverLevel.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.2F, 0.8F);
         serverLevel.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 2.0F, 0.5F);
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.tower_of_omniscience.cast", new Object[]{90}).withColor(9219583));
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      if (!KINGDOMS.isEmpty()) {
         KINGDOMS.values().removeIf(kingdom -> kingdom.until() <= kingdom.level().getGameTime());
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      KINGDOMS.clear();
   }

   private record Kingdom(ServerLevel level, Vec3 center, long until) {
   }
}
