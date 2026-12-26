package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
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
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class UnravelAbility extends Ability {
   public static final String ID = "unravel_ability";
   public static final int RANGE = 32;
   public static final String EXPOSED = "lotmcraft_unraveled_until";
   public static final int EXPOSED_TICKS = 200;
   public static final float VULNERABILITY = 1.3F;

   public UnravelAbility(String id) {
      super(id, 12.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 300.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F);
         if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.deduction.no_target").withStyle(ChatFormatting.GRAY));
         } else {
            Component removed = null;
            if (target.getAbsorptionAmount() > 0.0F) {
               target.setAbsorptionAmount(0.0F);
               removed = Component.translatable("ability.lotmcraft.unravel.shield");
            } else {
               MobEffectInstance buff = target.getActiveEffects()
                  .stream()
                  .filter(instance -> ((MobEffect)instance.getEffect().value()).getCategory() == MobEffectCategory.BENEFICIAL)
                  .max(Comparator.comparingInt(MobEffectInstance::getAmplifier).thenComparingInt(MobEffectInstance::getDuration))
                  .orElse(null);
               if (buff != null) {
                  target.removeEffect(buff.getEffect());
                  removed = ((MobEffect)buff.getEffect().value()).getDisplayName();
               }
            }

            target.getPersistentData().putLong("lotmcraft_unraveled_until", serverLevel.getGameTime() + 200L);
            WhiteTowerFx.on(target, 103, 40, removed != null ? 1.0F : 0.0F);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0F, 1.2F);
            AbilityUtil.sendActionBar(
               player,
               removed == null
                  ? Component.translatable("ability.lotmcraft.unravel.nothing", new Object[]{target.getDisplayName(), 10}).withStyle(ChatFormatting.GRAY)
                  : Component.translatable("ability.lotmcraft.unravel.removed", new Object[]{removed, target.getDisplayName(), 10}).withColor(9219583)
            );
            if (BeyonderData.isBeyonder(target)) {
               Ability strongest = CognizingAbility.abilities(target).stream().min(Comparator.comparingInt(Ability::lowestSequenceUsable)).orElse(null);
               player.sendSystemMessage(
                  Component.translatable("ability.lotmcraft.unravel.counter", new Object[]{strongest == null ? Component.literal("-") : strongest.getName()})
                     .withColor(9219583)
               );
            }
         }
      }
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide && target.getPersistentData().getLong("lotmcraft_unraveled_until") > target.level().getGameTime()) {
         event.setAmount(event.getAmount() * 1.3F);
      }
   }
}
