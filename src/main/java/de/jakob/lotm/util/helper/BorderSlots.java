package de.jakob.lotm.util.helper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;

import java.util.Collection;

public final class BorderSlots {

    private BorderSlots() {
    }

    public static boolean fits(ServerLevel level, int x, int z, int radius) {
        WorldBorder border = level.getWorldBorder();
        return border.isWithinBounds(x - radius, z - radius) && border.isWithinBounds(x + radius, z + radius);
    }

    /**
     * Finds the free grid slot closest to (originX, originZ), searching outward in square rings of {@code spacing}.
     * The origin is clamped into the world border, so a small border still works, while the default border keeps every slot
     * near the origin instead of at the world edge (around 30M blocks), where float precision breaks movement and rendering.
     */
    public static BlockPos free(ServerLevel level, int y, int spacing, int radius, Collection<BlockPos> taken, int originX, int originZ) {
        WorldBorder border = level.getWorldBorder();
        int margin = radius + 16;
        int minX = (int) Math.ceil(border.getMinX()) + margin;
        int maxX = (int) Math.floor(border.getMaxX()) - margin;
        int minZ = (int) Math.ceil(border.getMinZ()) + margin;
        int maxZ = (int) Math.floor(border.getMaxZ()) - margin;
        if (maxX < minX || maxZ < minZ) return null;
        int startX = Mth.clamp(originX, minX, maxX);
        int startZ = Mth.clamp(originZ, minZ, maxZ);
        long distance = (long) spacing * spacing;
        long maxRing = Math.max((long) maxX - minX, (long) maxZ - minZ) / spacing + 1;
        for (long ring = 0; ring <= maxRing; ring++) {
            boolean anyInside = false;
            for (long i = -ring; i <= ring; i++) {
                for (long j = -ring; j <= ring; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
                    long x = startX + i * spacing;
                    long z = startZ + j * spacing;
                    if (x < minX || x > maxX || z < minZ || z > maxZ) continue;
                    anyInside = true;
                    if (isClear((int) x, (int) z, distance, taken)) return new BlockPos((int) x, y, (int) z);
                }
            }
            if (!anyInside && ring > 0) return null;
        }
        return null;
    }

    private static boolean isClear(int x, int z, long distance, Collection<BlockPos> taken) {
        for (BlockPos pos : taken) {
            long dx = pos.getX() - x;
            long dz = pos.getZ() - z;
            if (dx * dx + dz * dz < distance) return false;
        }
        return true;
    }
}
