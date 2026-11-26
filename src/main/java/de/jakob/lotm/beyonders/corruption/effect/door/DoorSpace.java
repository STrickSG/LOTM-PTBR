package de.jakob.lotm.beyonders.corruption.effect.door;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class DoorSpace {
    private DoorSpace() {}

    static boolean isStandable(Level level, BlockPos feet) {
        if (!level.isLoaded(feet)) return false;
        return level.isEmptyBlock(feet)
                && level.isEmptyBlock(feet.above())
                && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                && level.getFluidState(feet.below()).isEmpty();
    }
    @Nullable
    static Vec3 nearbySpot(Level level, Vec3 origin, RandomSource random, double minDist, double maxDist) {
        for (int i = 0; i < 12; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = minDist + random.nextDouble() * (maxDist - minDist);
            int x = (int) Math.floor(origin.x + Math.cos(angle) * dist);
            int z = (int) Math.floor(origin.z + Math.sin(angle) * dist);
            for (int y = (int) origin.y + 4; y >= (int) origin.y - 6; y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (isStandable(level, p)) return new Vec3(x + 0.5, y, z + 0.5);
            }
        }
        return null;
    }
    static Vec3 safeSpot(ServerLevel dest, Entity e) {
        if (dest.dimension() == Level.END) return Vec3.atBottomCenterOf(ServerLevel.END_SPAWN_POINT);
        boolean nether = dest.dimension() == Level.NETHER;
        BlockPos base = nether ? BlockPos.containing(e.getX() / 8, 64, e.getZ() / 8) : dest.getSharedSpawnPos();
        RandomSource r = e.getRandom();
        int top = nether ? 120 : dest.getMaxBuildHeight() - 3;
        for (int i = 0; i < 24; i++) {
            int x = base.getX() + r.nextInt(33) - 16;
            int z = base.getZ() + r.nextInt(33) - 16;
            for (int y = top; y > dest.getMinBuildHeight() + 1; y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (isStandable(dest, p)) return new Vec3(x + 0.5, y, z + 0.5);
            }
        }
        return Vec3.atBottomCenterOf(base);
    }
}
