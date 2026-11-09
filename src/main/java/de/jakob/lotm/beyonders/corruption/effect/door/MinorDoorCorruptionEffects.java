package de.jakob.lotm.beyonders.corruption.effect.door;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

// Claustrophobia: a roof within 2 blocks of your head pulses Darkness and the odd bout of Nausea
public class MinorDoorCorruptionEffects implements CorruptionEffectProvider {

    @Override public String getPathway() { return "door"; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        Level level = player.level();
        BlockPos feet = player.blockPosition();
        boolean enclosed = isSolidAbove(level, feet.above(2)) || isSolidAbove(level, feet.above(3));
        if (!enclosed) return;
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 5*20, 5, false, false));
        if (player.getRandom().nextInt(4) == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20*20, 0, false, false));
        }
    }

    private static boolean isSolidAbove(Level level, BlockPos pos) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, Direction.DOWN);
    }
}