package de.jakob.lotm.dimension.forsaken_land.isle.court;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.io.DataInputStream;
import java.io.InputStream;

public final class CourtGround {

    private CourtGround() {}

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String RESOURCE = "/data/lotmcraft/forsaken_isle/giant_kings_court_ground.bin";

    private static final int width, depth, marginBack, marginSide;
    private static final byte[] heights;
    private static final boolean[] inside;

    static {
        int w = 0, d = 0, mb = 0, ms = 0;
        byte[] h = new byte[0];
        boolean[] in = new boolean[0];
        try (InputStream raw = CourtGround.class.getResourceAsStream(RESOURCE)) {
            if (raw == null) throw new IllegalStateException("missing " + RESOURCE);
            DataInputStream data = new DataInputStream(raw);
            byte[] magic = new byte[4];
            data.readFully(magic);
            w = data.readShort();
            d = data.readShort();
            mb = data.readShort();
            ms = data.readShort();
            int length = data.readShort(), across = data.readShort();
            if (length != CourtFrame.LENGTH || across != CourtFrame.WIDTH) {
                throw new IllegalStateException("ground map is " + length + "x" + across);
            }
            h = new byte[w * d];
            data.readFully(h);
            byte[] flags = new byte[w * d];
            data.readFully(flags);
            in = new boolean[w * d];
            for (int i = 0; i < flags.length; i++) in[i] = flags[i] != 0;
        } catch (Exception e) {
            LOGGER.error("Giant King's Court: could not read its ground map, the court will stand on untouched terrain", e);
            w = d = 0;
        }
        width = w;
        depth = d;
        marginBack = mb;
        marginSide = ms;
        heights = h;
        inside = in;
    }

    private static int index(int courtX, int courtZ) {
        int i = courtX + marginBack, j = courtZ + marginSide;
        if (i < 0 || j < 0 || i >= width || j >= depth) return -1;
        return i * depth + j;
    }

    public static int top(int courtX, int courtZ) {
        int i = index(courtX, courtZ);
        return i < 0 ? 0 : heights[i] & 0xFF;
    }

    public static boolean inside(int courtX, int courtZ) {
        int i = index(courtX, courtZ);
        return i >= 0 && inside[i];
    }

    public static boolean near(int courtX, int courtZ, int reach) {
        for (int dx = -reach; dx <= reach; dx += reach) {
            for (int dz = -reach; dz <= reach; dz += reach) {
                if (inside(courtX + dx, courtZ + dz)) return true;
            }
        }
        return false;
    }
}
