package de.jakob.lotm.block.custom;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.MausoleumState;
import de.jakob.lotm.block.entity.MausoleumAnchorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class MausoleumAnchorBlock extends Block implements EntityBlock {
   public MausoleumAnchorBlock(Properties properties) {
      super(properties);
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new MausoleumAnchorBlockEntity(pos, state);
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
      if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
         bind(serverPlayer, serverLevel, pos);
      }

      return InteractionResult.SUCCESS;
   }

   private static void bind(ServerPlayer player, ServerLevel level, BlockPos pos) {
      if (!AuthoritySupport.atCrown(player)) {
         player.sendSystemMessage(Component.translatable("lotm.black_emperor.mausoleum_anchor.only_crowned").withStyle(ChatFormatting.RED));
      } else if (level.getBlockEntity(pos) instanceof MausoleumAnchorBlockEntity anchor) {
         if (!level.canSeeSky(pos.above()) && level.getMaxLocalRawBrightness(pos.above()) <= 0) {
            long previous = MausoleumState.anchor(player);
            if (previous != 0L
               && previous != pos.asLong()
               && level.getBlockEntity(BlockPos.of(previous)) instanceof MausoleumAnchorBlockEntity old
               && old.isBoundTo(player)) {
               old.clearOwner();
            }

            anchor.setOwner(player.getUUID());
            MausoleumState.bind(player, pos, level);
            player.sendSystemMessage(Component.translatable("lotm.black_emperor.mausoleum_anchor.anchored").withStyle(ChatFormatting.DARK_PURPLE));
            level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.6F);
         } else {
            player.sendSystemMessage(Component.translatable("lotm.black_emperor.mausoleum_anchor.needs_darkness").withStyle(ChatFormatting.RED));
         }
      }
   }
}
