package de.jakob.lotm.util.helper;

import de.jakob.lotm.network.packets.toClient.ParticleBatchPacket;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Collects several particles of the same type and sends them in a single packet per player,
 * instead of one packet per particle (which is what a loop of level.sendParticles does).
 * The result on the client is the same: each player only gets the particles within 32 blocks, like in Minecraft.
 */
public final class ParticleBatch {
    private static final double RANGE = 32.0;
    private final ServerLevel level;
    private final ParticleOptions particle;
    private double[] data = new double[7 * 16];
    private int[] counts = new int[16];
    private int size = 0;

    public ParticleBatch(ServerLevel level, ParticleOptions particle) {
        this.level = level;
        this.particle = particle;
    }

    /** Same arguments as level.sendParticles after the particle type. */
    public void add(double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        if (size == counts.length) {
            counts = Arrays.copyOf(counts, size * 2);
            data = Arrays.copyOf(data, size * 2 * 7);
        }
        int i = size * 7;
        data[i] = x; data[i + 1] = y; data[i + 2] = z; data[i + 3] = dx; data[i + 4] = dy; data[i + 5] = dz; data[i + 6] = speed;
        counts[size++] = count;
    }

    public void send() {
        if (level == null || size == 0) return;
        for (ServerPlayer player : level.players()) {
            // the 1.14.1 ParticleBatchPacket has one count and speed per packet (positions relative to an origin),
            // so the entries in range are grouped by (count, speed): one packet per group
            Map<Long, List<Integer>> groups = null;
            for (int e = 0; e < size; e++) {
                int i = e * 7;
                if (!player.blockPosition().closerToCenterThan(new Vec3(data[i], data[i + 1], data[i + 2]), RANGE)) continue;
                if (groups == null) groups = new LinkedHashMap<>();
                long key = ((long) counts[e] << 32) | (Float.floatToIntBits((float) data[i + 6]) & 0xFFFFFFFFL);
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(e);
            }
            if (groups == null) continue;
            for (List<Integer> group : groups.values()) {
                int first = group.get(0) * 7;
                double ox = data[first], oy = data[first + 1], oz = data[first + 2];
                float[] points = new float[group.size() * 6];
                int p = 0;
                for (int e : group) {
                    int i = e * 7;
                    points[p++] = (float) (data[i] - ox);
                    points[p++] = (float) (data[i + 1] - oy);
                    points[p++] = (float) (data[i + 2] - oz);
                    points[p++] = (float) data[i + 3];
                    points[p++] = (float) data[i + 4];
                    points[p++] = (float) data[i + 5];
                }
                player.connection.send(new ParticleBatchPacket(particle, counts[group.get(0)], (float) data[first + 6], ox, oy, oz, points));
            }
        }
        size = 0;
    }
}
