package de.jakob.lotm.dimension.forsaken_land.isle.court;

import de.jakob.lotm.dimension.forsaken_land.isle.IsleGeometry;

public record CourtFrame(int centerX, int centerZ, int quarter) {

    public static final int INNER = 256;
    public static final int LENGTH = 240;
    public static final int WIDTH = 160;
    public static final int BASE_Y = 56;
    public static final int TILE = 48;

    public static final int THRONE_FLOOR = 102;

    public static CourtFrame around(int x, int z, int quarter) {
        int a = INNER + LENGTH / 2;
        int[] d = direction(quarter);
        return new CourtFrame(x - d[0] * a, z - d[1] * a, quarter);
    }

    public static int[] direction(int quarter) {
        return switch (Math.floorMod(quarter, 4)) {
            case 0 -> new int[]{1, 0};
            case 1 -> new int[]{0, 1};
            case 2 -> new int[]{-1, 0};
            default -> new int[]{0, -1};
        };
    }

    public float yaw(boolean outward) {
        int[] d = direction(quarter);
        int dx = outward ? d[0] : -d[0], dz = outward ? d[1] : -d[1];
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public boolean inThroneDoor(double x, double y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int cx = courtX(bx, bz), cz = courtZ(bx, bz);
        return cx >= 4 && cx <= 6 && cz >= 76 && cz <= 83 && y >= THRONE_FLOOR && y < THRONE_FLOOR + 8;
    }

    public static CourtFrame of(IsleGeometry geo) {
        return new CourtFrame(geo.centerX(), geo.centerZ(), geo.quarter());
    }

    public int courtX(int x, int z) {
        int dx = x - centerX, dz = z - centerZ;
        int along = switch (quarter) {
            case 0 -> dx;
            case 1 -> dz;
            case 2 -> -dx;
            default -> -dz;
        };
        return along - INNER;
    }

    public int courtZ(int x, int z) {
        int dx = x - centerX, dz = z - centerZ;
        int across = switch (quarter) {
            case 0 -> dz;
            case 1 -> -dx;
            case 2 -> -dz;
            default -> dx;
        };
        return across + WIDTH / 2;
    }

    public int worldX(int courtX, int courtZ) {
        int a = INNER + courtX, b = courtZ - WIDTH / 2;
        return centerX + switch (quarter) {
            case 0 -> a;
            case 1 -> -b;
            case 2 -> -a;
            default -> b;
        };
    }

    public int worldZ(int courtX, int courtZ) {
        int a = INNER + courtX, b = courtZ - WIDTH / 2;
        return centerZ + switch (quarter) {
            case 0 -> b;
            case 1 -> a;
            case 2 -> -b;
            default -> -a;
        };
    }

    public double distance(double x, double z) {
        int cx = courtX((int) Math.floor(x), (int) Math.floor(z)), cz = courtZ((int) Math.floor(x), (int) Math.floor(z));
        double dx = cx < 0 ? -cx : cx >= LENGTH ? cx - LENGTH + 1 : 0;
        double dz = cz < 0 ? -cz : cz >= WIDTH ? cz - WIDTH + 1 : 0;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
