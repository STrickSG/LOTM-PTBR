package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.events.custom.TargetEntityEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class MisleadingAbility extends Ability {
   public static final String ID = "misleading_ability";
   public static final String KEY = "lotmcraft_misled_until";
   public static final String CHARGES = "lotmcraft_misled_charges";
   public static final int RANGE = 32;
   public static final int DURATION = 1200;
   public static final int MIN_SEQUENCE = 4;

   public MisleadingAbility(String id) {
      super(id, 20.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 150.0F;
   }

   public static int charges(int sequence) {
      return switch (sequence) {
         case 0 -> 20;
         case 1 -> 15;
         case 2 -> 10;
         default -> 5;
      };
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F);
         if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.deduction.no_target").withStyle(ChatFormatting.GRAY));
         } else if (BeyonderData.isBeyonder(target) && BeyonderData.getSequence(target) < 4) {
            AbilityUtil.sendActionBar(
               player, Component.translatable("ability.lotmcraft.misleading.too_strong", new Object[]{target.getDisplayName()}).withStyle(ChatFormatting.GRAY)
            );
         } else {
            target.getPersistentData().putLong("lotmcraft_misled_until", serverLevel.getGameTime() + 1200L);
            target.getPersistentData().putInt("lotmcraft_misled_charges", charges(BeyonderData.getSequence(player)));
            WhiteTowerFx.on(target, 102, 40);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.8F, 1.2F);
            AbilityUtil.sendActionBar(
               player, Component.translatable("ability.lotmcraft.misleading.cast", new Object[]{target.getDisplayName()}).withColor(9219583)
            );
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onTarget(TargetEntityEvent event) {
      LivingEntity source = event.getSourceEntity();
      LivingEntity original = event.getTargetEntity();
      if (source == null || original == null || !(source.level() instanceof ServerLevel level)) return;
      if (source.getPersistentData().getLong("lotmcraft_misled_until") <= level.getGameTime() || source.getPersistentData().getInt("lotmcraft_misled_charges") <= 0) return;
      LivingEntity redirect = AbilityUtil.getNearbyEntities(source, level, original.position(), event.getRadius())
         .stream()
         .filter(other -> other != original && other != source)
         .min(Comparator.comparingDouble(other -> other.distanceToSqr(original)))
         .orElse(null);
      if (redirect == null) return;
      int charges = source.getPersistentData().getInt("lotmcraft_misled_charges") - 1;
      source.getPersistentData().putInt("lotmcraft_misled_charges", charges);
      if (charges <= 0) {
         source.getPersistentData().remove("lotmcraft_misled_until");
      }

      event.setTargetEntity(redirect);
      WhiteTowerFx.path(level, WhiteTowerFx.chest(original), WhiteTowerFx.chest(redirect), 102, 26, 1.0F);
      AbilityUtil.sendActionBar(source, Component.translatable("ability.lotmcraft.misleading.misled").withStyle(ChatFormatting.GRAY));
   }
}
