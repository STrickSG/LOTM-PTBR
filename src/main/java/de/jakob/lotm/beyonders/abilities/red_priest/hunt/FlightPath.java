package de.jakob.lotm.beyonders.abilities.red_priest.hunt;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public final class FlightPath {

    private static final int MAX_EXPANSIONS = 3000;
    private static final int[][] DIRS;

    static {
        List<int[]> dirs = new ArrayList<>();
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (x != 0 || y != 0 || z != 0) dirs.add(new int[]{x, y, z});
        }
        DIRS = dirs.toArray(new int[0][]);
    }

    private record Node(long pos, double f) {
    }

    private FlightPath() {
    }

    public static boolean clear(Level level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    private static boolean open(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    @Nullable
    public static List<Vec3> find(Level level, Vec3 from, Vec3 to) {
        BlockPos start = BlockPos.containing(from), goal = BlockPos.containing(to);
        if (!open(level, goal)) goal = goal.above();
        if (!open(level, start) || !open(level, goal)) return null;

        long goalKey = goal.asLong();
        PriorityQueue<Node> queue = new PriorityQueue<>((a, b) -> Double.compare(a.f(), b.f()));
        Map<Long, Double> cost = new HashMap<>();
        Map<Long, Long> parent = new HashMap<>();
        cost.put(start.asLong(), 0.0);
        queue.add(new Node(start.asLong(), Math.sqrt(start.distSqr(goal))));

        int expansions = 0;
        while (!queue.isEmpty() && expansions++ < MAX_EXPANSIONS) {
            Node node = queue.poll();
            if (node.pos() == goalKey) return straighten(level, rebuild(parent, goalKey, start.asLong()), from, to);
            BlockPos at = BlockPos.of(node.pos());
            double base = cost.get(node.pos());
            for (int[] d : DIRS) {
                BlockPos next = at.offset(d[0], d[1], d[2]);
                if (!open(level, next)) continue;
                if ((d[0] != 0 && d[2] != 0) && !open(level, at.offset(d[0], 0, 0)) && !open(level, at.offset(0, 0, d[2]))) continue;
                double step = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
                double g = base + step;
                Double known = cost.get(next.asLong());
                if (known != null && known <= g) continue;
                cost.put(next.asLong(), g);
                parent.put(next.asLong(), node.pos());
                queue.add(new Node(next.asLong(), g + Math.sqrt(next.distSqr(goal))));
            }
        }
        return null;
    }

    private static List<Vec3> rebuild(Map<Long, Long> parent, long goal, long start) {
        List<Vec3> points = new ArrayList<>();
        long at = goal;
        while (at != start) {
            points.add(BlockPos.of(at).getCenter());
            Long up = parent.get(at);
            if (up == null) break;
            at = up;
        }
        Collections.reverse(points);
        return points;
    }

    private static List<Vec3> straighten(Level level, List<Vec3> points, Vec3 from, Vec3 to) {
        List<Vec3> out = new ArrayList<>();
        Vec3 anchor = from;
        int i = 0;
        while (i < points.size()) {
            int far = i;
            for (int j = points.size() - 1; j > i; j--) {
                if (clear(level, anchor, points.get(j))) {
                    far = j;
                    break;
                }
            }
            anchor = points.get(far);
            out.add(anchor);
            i = far + 1;
        }
        out.add(to);
        return out;
    }
}
