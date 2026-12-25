package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class LeverageAbility extends SelectableAbility {
   public static final String ID = "leverage_ability";
   public static final String MARK = "lotmcraft_leverage_until";
   public static final String MARKER = "lotmcraft_leverage_by";
   public static final int RANGE = 32;
   public static final int RADIUS = 12;
   public static final int MARK_TICKS = 200;
   public static final int MAX_FALLING = 1500;

   public LeverageAbility(String id) {
      super(id, 15.0F);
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
      return 180.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.leverage.block", "ability.lotmcraft.leverage.entity"};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         if (selectedAbility == 0) {
            pry(serverLevel, player);
         } else {
            mark(serverLevel, player);
         }
      }
   }

   private static boolean movable(ServerLevel level, BlockPos pos, BlockState state) {
      return !state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F && !state.hasBlockEntity() && state.getFluidState().isEmpty();
   }

   private static void pry(ServerLevel level, ServerPlayer player) {
      if (!BeyonderData.isGriefingEnabled(player)) {
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.leverage.no_griefing").withStyle(ChatFormatting.GRAY));
      } else {
         BlockPos origin = AbilityUtil.getTargetBlock(player, 32);
         BlockState pried = level.getBlockState(origin);
         if (!movable(level, origin, pried)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.leverage.no_block").withStyle(ChatFormatting.GRAY));
         } else {
            level.destroyBlock(origin, true, player);
            Set<BlockPos> supported = new HashSet<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();

            for (int dx = -12; dx <= 12; dx++) {
               for (int dy = 0; dy <= 12; dy++) {
                  for (int dz = -12; dz <= 12; dz++) {
                     boolean edge = Math.abs(dx) == 12 || Math.abs(dz) == 12 || dy == 0;
                     if (edge) {
                        BlockPos pos = origin.offset(dx, dy, dz);
                        if ((dy != 0 || !pos.equals(origin)) && !level.getBlockState(pos).isAir() && supported.add(pos)) {
                           queue.add(pos);
                        }
                     }
                  }
               }
            }

            while (!queue.isEmpty()) {
               BlockPos pos = queue.poll();

               for (Direction direction : Direction.values()) {
                  BlockPos next = pos.relative(direction);
                  if (next.getY() >= origin.getY()
                     && next.getY() <= origin.getY() + 12
                     && Math.abs(next.getX() - origin.getX()) <= 12
                     && Math.abs(next.getZ() - origin.getZ()) <= 12
                     && !supported.contains(next)
                     && !level.getBlockState(next).isAir()) {
                     supported.add(next);
                     queue.add(next);
                  }
               }
            }

            List<BlockPos> falling = new ArrayList<>();

            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-12, 1, -12), origin.offset(12, 12, 12))) {
               if (falling.size() >= 1500) {
                  break;
               }

               if (!supported.contains(pos)) {
                  BlockState state = level.getBlockState(pos);
                  if (movable(level, pos, state)) {
                     falling.add(pos.immutable());
                  }
               }
            }

            falling.sort((a, b) -> Integer.compare(a.getY(), b.getY()));

            for (BlockPos pos : falling) {
               FallingBlockEntity.fall(level, pos, level.getBlockState(pos));
            }

            WhiteTowerFx.at(level, new Vec3(origin.getX() + 0.5, origin.getY() + 1.02, origin.getZ() + 0.5), 99, 40, 12.0F);
            level.playSound(null, origin, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.8F, 0.5F);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.leverage.collapsed", new Object[]{falling.size()}).withColor(9219583));
         }
      }
   }

   private static void mark(ServerLevel level, ServerPlayer player) {
      LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F);
      if (target == null) {
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.deduction.no_target").withStyle(ChatFormatting.GRAY));
      } else {
         target.getPersistentData().putLong("lotmcraft_leverage_until", level.getGameTime() + 200L);
         target.getPersistentData().putUUID("lotmcraft_leverage_by", player.getUUID());
         target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
         WhiteTowerFx.onFor(player, target, 100, 200, 0.0F);
         level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0F, 0.6F);
         AbilityUtil.sendActionBar(
            player, Component.translatable("ability.lotmcraft.leverage.marked", new Object[]{target.getDisplayName(), 10}).withColor(9219583)
         );
      }
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity target = event.getEntity();
      if (target.level().isClientSide || target.getPersistentData().getLong("lotmcraft_leverage_until") <= target.level().getGameTime()) return;
      if (!(event.getSource().getEntity() instanceof LivingEntity attacker)
         || !target.getPersistentData().hasUUID("lotmcraft_leverage_by")
         || !attacker.getUUID().equals(target.getPersistentData().getUUID("lotmcraft_leverage_by"))) return;
      event.setAmount(event.getAmount() * 2.0F);
      event.addReductionModifier(Reduction.ARMOR, (container, reduction) -> 0.0F);
      event.addReductionModifier(Reduction.ENCHANTMENTS, (container, reduction) -> 0.0F);
      event.addReductionModifier(Reduction.MOB_EFFECTS, (container, reduction) -> 0.0F);
      if (target.level() instanceof ServerLevel level) {
         WhiteTowerFx.flare(level, WhiteTowerFx.chest(target), 0.7F, 1);
      }
   }
}
