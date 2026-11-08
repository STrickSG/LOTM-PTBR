package de.jakob.lotm.util.helper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AbyssTeleportUtil {
    public static final int ABYSS_ENTRY_Y = 100;

    private AbyssTeleportUtil() {}

    public static Vec3 findSpotAbove(ServerLevel level, Entity entity, double x, int startY, double z) {
        loadAround(level, x, z);
        int minY = Math.max(startY, level.getMinBuildHeight());
        int maxY = level.getMaxBuildHeight() - (int) Math.ceil(entity.getBbHeight()) - 1;
        for (int y = minY; y <= maxY; y++) {
            if (isClear(level, entity, x, y, z)) return new Vec3(x, y, z);
        }
        return null;
    }

    public static Vec3 findSurfaceSpot(ServerLevel level, Entity entity, double x, double z) {
        loadAround(level, x, z);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return findSpotAbove(level, entity, x, top, z);
    }

    public static Vec3 findSpotNear(ServerLevel level, Entity entity, Vec3 center) {
        loadAround(level, center.x, center.z);
        for (double radius : new double[]{1.5, 2.5}) {
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                double x = center.x + Math.cos(angle) * radius;
                double z = center.z + Math.sin(angle) * radius;
                if (isClear(level, entity, x, center.y, z)) return new Vec3(x, center.y, z);
            }
        }
        return isClear(level, entity, center.x, center.y, center.z) ? center : null;
    }

    private static void loadAround(ServerLevel level, double x, double z) {
        int cx = Mth.floor(x) >> 4, cz = Mth.floor(z) >> 4;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.getChunk(cx + dx, cz + dz);
    }

    private static boolean isClear(ServerLevel level, Entity entity, double x, double y, double z) {
        AABB box = entity.getBoundingBox().move(x - entity.getX(), y - entity.getY(), z - entity.getZ());
        int minX = Mth.floor(box.minX + 1.0E-5), maxX = Mth.floor(box.maxX - 1.0E-5);
        int minY = Mth.floor(box.minY + 1.0E-5), maxY = Mth.floor(box.maxY - 1.0E-5);
        int minZ = Mth.floor(box.minZ + 1.0E-5), maxZ = Mth.floor(box.maxZ - 1.0E-5);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int bx = minX; bx <= maxX; bx++) {
            for (int bz = minZ; bz <= maxZ; bz++) {
                for (int by = minY; by <= maxY; by++) {
                    pos.set(bx, by, bz);
                    if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return false;
                }
            }
        }
        return true;
    }
}