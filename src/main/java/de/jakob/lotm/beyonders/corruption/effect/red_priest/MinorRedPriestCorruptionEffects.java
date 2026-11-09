package de.jakob.lotm.beyonders.corruption.effect.red_priest;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public class MinorRedPriestCorruptionEffects implements CorruptionEffectProvider {

    private static final String DRY_SECONDS_KEY = "lotm_pyromania_dry_seconds";
    private static final int LIMIT_SECONDS = 600;
    private static final double RANGE = 24;

    @Override public String getPathway() { return "red_priest"; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        int dry = player.getPersistentData().getInt(DRY_SECONDS_KEY) + 1;
        if (seesFire(player)) dry = 0;
        player.getPersistentData().putInt(DRY_SECONDS_KEY, Math.min(dry, LIMIT_SECONDS + 1));
    }
    @Override
    public float sanityCapReduction(ServerPlayer player, CorruptionTier tier) {return player.getPersistentData().getInt(DRY_SECONDS_KEY) >= LIMIT_SECONDS ? 0.10f : 0f;}
    private static boolean seesFire(ServerPlayer player) {
        if (player.isOnFire()) return true;
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE), entity -> entity != player && entity.isOnFire())) {
            Vec3 toEntity = e.getEyePosition().subtract(eye).normalize();
            if (toEntity.dot(look) > 0.5 && player.hasLineOfSight(e)) return true;
        }
        // fan of rays through the view cone
        for (int yaw = -30; yaw <= 30; yaw += 15) {
            for (int pitch = -20; pitch <= 20; pitch += 20) {
                Vec3 dir = Vec3.directionFromRotation(player.getXRot() + pitch, player.getYRot() + yaw);
                for (double d = 1; d <= RANGE; d += 1) {
                    BlockPos pos = BlockPos.containing(eye.add(dir.scale(d)));
                    BlockState state = level.getBlockState(pos);
                    if (isBurning(state)) return true;
                    if (state.isSolidRender(level, pos)) break;
                }
            }
        }
        return false;
    }

    private static boolean isBurning(BlockState state) {
        if (state.is(BlockTags.FIRE)) return true;
        if (state.is(BlockTags.CAMPFIRES) && state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)) return true;
        return state.getFluidState().is(FluidTags.LAVA);
    }
}