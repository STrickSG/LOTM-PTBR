package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtZones;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

public class CalamityOfKnowledgeAbility extends Ability {
   public static final String ID = "calamity_of_knowledge_ability";
   public static final double RADIUS = 24.0;
   public static final float SANITY = 0.35F;
   public static final int MADNESS = 600;
   public static final float FAILURE = 0.4F;
   public static final int DEBRIS = 3;

   public CalamityOfKnowledgeAbility(String id) {
      super(id, 120.0F);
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
      return 8000.0F;
   }

   private static boolean loose(BlockState state) {
      return state.is(BlockTags.LEAVES)
         || state.is(BlockTags.FLOWERS)
         || state.is(BlockTags.REPLACEABLE)
         || state.getBlock() instanceof FallingBlock
         || state.is(BlockTags.IMPERMEABLE);
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
         return;
      }

      List<LivingEntity> targets = AbilityUtil.getNearbyEntities(player, serverLevel, player.position(), 24.0);
      boolean grief = BeyonderData.isGriefingEnabled(player);
      int sequence = BeyonderData.getSequence(player);
      int struck = 0;

      for (LivingEntity target : targets) {
         if (!AbilityUtil.mayDamage(player, target)) {
            continue;
         }
         struck++;
         ((SanityComponent)target.getData(ModAttachments.SANITY_COMPONENT))
            .decreaseSanityWithSequenceDifference(0.35F, target, sequence, BeyonderData.getSequence(target));
         ArtZones.daze(target, 0.4F, 600);
         target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 600, 1), player);
         target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0), player);
         WhiteTowerFx.on(target, 109, 60, 0.0F, 1.0F);
         if (target instanceof ServerPlayer victim) {
            AbilityUtil.sendActionBar(victim, Component.translatable("ability.lotmcraft.calamity_of_knowledge.victim").withColor(11149858));
         }

         if (!grief) {
            continue;
         }
         for (BlockPos pos : BlockPos.betweenClosed(target.blockPosition().offset(-3, -1, -3), target.blockPosition().offset(3, 3, 3))) {
            BlockState state = serverLevel.getBlockState(pos);
            if (!state.isAir() && state.getDestroySpeed(serverLevel, pos) >= 0.0F && loose(state)) {
               serverLevel.destroyBlock(pos, false, player);
            }
         }
      }

      WhiteTowerFx.at(serverLevel, player.position(), 109, 40, 24.0F, 0.0F);
      serverLevel.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F, 0.5F);
      AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.calamity_of_knowledge.cast", new Object[]{struck}).withColor(9219583));
   }
}
