package de.jakob.lotm.util.helper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;

import java.util.Collection;

public final class BorderSlots {

    private BorderSlots() {
    }

    public static boolean fits(ServerLevel level, int x, int z, int radius) {
        WorldBorder border = level.getWorldBorder();
        return border.isWithinBounds(x - radius, z - radius) && border.isWithinBounds(x + radius, z + radius);
    }

    public static BlockPos free(ServerLevel level, int y, int spacing, int radius, Collection<BlockPos> taken) {
        WorldBorder border = level.getWorldBorder();
        int margin = radius + 16;
        int minX = (int) Math.ceil(border.getMinX()) + margin;
        int maxX = (int) Math.floor(border.getMaxX()) - margin;
        int minZ = (int) Math.ceil(border.getMinZ()) + margin;
        int maxZ = (int) Math.floor(border.getMaxZ()) - margin;
        if (maxX < minX || maxZ < minZ) return null;
        long distance = (long) spacing * spacing;
        for (int z = maxZ; z >= minZ; z -= spacing) {
            for (int x = maxX; x >= minX; x -= spacing) {
                boolean clear = true;
                for (BlockPos pos : taken) {
                    long dx = pos.getX() - x;
                    long dz = pos.getZ() - z;
                    if (dx * dx + dz * dz < distance) {
                        clear = false;
                        break;
                    }
                }
                if (clear) return new BlockPos(x, y, z);
            }
        }
        return null;
    }
}
