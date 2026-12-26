package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtPrinciple;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.HashMap;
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
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class AstralWorldMentorAbility extends SelectableAbility {
   public static final String ID = "astral_world_mentor_ability";
   public static final double RADIUS = 32.0;
   public static final int DURATION = 400;
   public static final float AMPLIFY = 1.5F;
   public static final List<ArtPrinciple> CONCEPTS = List.of(
      ArtPrinciple.FROST, ArtPrinciple.FIRE, ArtPrinciple.LIGHT, ArtPrinciple.SHADOW, ArtPrinciple.SPACE, ArtPrinciple.MIND
   );
   public static final List<String> NAMES = List.of("water", "fire", "light", "shadow", "space", "mind");
   private static final Map<UUID, AstralWorldMentorAbility.Zone> ZONES = new HashMap<>();

   public AstralWorldMentorAbility(String id) {
      super(id, 60.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1500.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      String[] names = new String[NAMES.size() * 2];

      for (int i = 0; i < NAMES.size(); i++) {
         names[i * 2] = "ability.lotmcraft.astral_world_mentor.void_" + NAMES.get(i);
         names[i * 2 + 1] = "ability.lotmcraft.astral_world_mentor.amplify_" + NAMES.get(i);
      }

      return names;
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         int concept = selectedAbility / 2;
         boolean amplify = selectedAbility % 2 == 1;
         ZONES.put(
            player.getUUID(),
            new AstralWorldMentorAbility.Zone(
               player.getUUID(), serverLevel, player.position(), CONCEPTS.get(concept), amplify, serverLevel.getGameTime() + 400L
            )
         );
         WhiteTowerFx.keyed(player, "concept_zone", WhiteTowerFx.at(serverLevel, player.position(), 106, 400, 32.0F, concept, amplify ? 1.0F : 0.0F));
         serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2F, amplify ? 1.4F : 0.6F);
         AbilityUtil.sendActionBar(
            player,
            Component.translatable(
                  amplify ? "ability.lotmcraft.astral_world_mentor.amplified" : "ability.lotmcraft.astral_world_mentor.voided",
                  new Object[]{Component.translatable("ability.lotmcraft.astral_world_mentor.concept." + NAMES.get(concept)), 20}
               )
               .withColor(9219583)
         );
      }
   }

   private static boolean concerns(AstralWorldMentorAbility.Zone zone, Ability ability) {
      return ArtPrinciple.of(ability).contains(zone.concept());
   }

   public static float factor(LivingEntity entity, Ability ability) {
      float factor = 1.0F;

      for (AstralWorldMentorAbility.Zone zone : ZONES.values()) {
         if (zone.amplify() && zone.contains(entity) && concerns(zone, ability)) {
            LivingEntity owner = zone.level().getPlayerByUUID(zone.owner());
            if (entity.getUUID().equals(zone.owner()) || owner != null && AllyUtil.areAllies(owner, entity)) {
               factor = 1.5F;
            }
         }
      }

      return factor;
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity != null && !entity.level().isClientSide && !ZONES.isEmpty()) {
         for (AstralWorldMentorAbility.Zone zone : ZONES.values()) {
            if (!zone.amplify() && !entity.getUUID().equals(zone.owner()) && zone.contains(entity) && concerns(zone, event.getAbility())) {
               event.setCanceled(true);
               if (entity.level() instanceof ServerLevel level) {
                  WhiteTowerFx.flare(level, WhiteTowerFx.chest(entity), 0.8F, 3);
               }

               AbilityUtil.sendActionBar(
                  entity,
                  Component.translatable("ability.lotmcraft.astral_world_mentor.failed", new Object[]{event.getAbility().getName()})
                     .withStyle(ChatFormatting.GRAY)
               );
               return;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      if (!ZONES.isEmpty()) {
         ZONES.values().removeIf(zone -> zone.until() <= zone.level().getGameTime());
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      ZONES.clear();
   }

   private record Zone(UUID owner, ServerLevel level, Vec3 center, ArtPrinciple concept, boolean amplify, long until) {
      boolean contains(LivingEntity entity) {
         return entity.level() == this.level && entity.distanceToSqr(this.center) <= 1024.0 && this.until > this.level.getGameTime();
      }
   }
}
