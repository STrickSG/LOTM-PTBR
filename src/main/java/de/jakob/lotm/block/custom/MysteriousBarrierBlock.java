package de.jakob.lotm.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class MysteriousBarrierBlock extends Block {
   public MysteriousBarrierBlock(Properties properties) {
      super(properties);
   }

   protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
      return adjacent.is(this) || super.skipRendering(state, adjacent, direction);
   }

   protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
      return 1.0F;
   }

   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
      if (random.nextInt(24) == 0) {
         level.addParticle(
            ParticleTypes.PORTAL,
            pos.getX() + random.nextDouble(),
            pos.getY() + random.nextDouble(),
            pos.getZ() + random.nextDouble(),
            (random.nextDouble() - 0.5) * 0.4,
            -0.2,
            (random.nextDouble() - 0.5) * 0.4
         );
      }
   }
}
