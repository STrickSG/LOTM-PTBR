package de.jakob.lotm.story.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.jakob.lotm.story.npc.StoryNpcEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public record StorySnap(Mode mode, int up, int down, int radius) {

    public enum Mode { AUTO, OUT, NONE }

    public static final StorySnap AUTO = new StorySnap(Mode.AUTO, 6, 8, 1);
    public static final StorySnap OUT = new StorySnap(Mode.OUT, 6, 0, 1);
    public static final StorySnap NONE = new StorySnap(Mode.NONE, 0, 0, 0);

    public static @Nullable StorySnap parse(@Nullable JsonElement el) {
        if (el == null || el.isJsonNull()) return null;
        if (el.isJsonPrimitive()) {
            if (el.getAsJsonPrimitive().isBoolean()) return el.getAsBoolean() ? AUTO : NONE;
            return named(el.getAsString());
        }
        if (!el.isJsonObject()) throw new JsonParseException("\"snap\" must be a string, boolean or object");
        JsonObject o = el.getAsJsonObject();
        StorySnap base = named(StoryJson.getString(o, "mode", "auto"));
        if (base.mode == Mode.NONE) return NONE;
        return new StorySnap(base.mode, Math.max(0, StoryJson.getInt(o, "up", base.up)),
                Math.max(0, StoryJson.getInt(o, "down", base.down)), Math.max(0, Math.min(3, StoryJson.getInt(o, "radius", base.radius))));
    }

    private static StorySnap named(String s) {
        return switch (s.toLowerCase(java.util.Locale.ROOT)) {
            case "auto", "on", "true" -> AUTO;
            case "out", "embedded", "up" -> OUT;
            case "none", "off", "false", "exact" -> NONE;
            default -> throw new JsonParseException("Unknown snap mode '" + s + "' (auto, out, none)");
        };
    }

    public static StorySnap defaultFor(Entity entity) {
        if (!(entity instanceof LivingEntity)) return NONE;
        if (entity instanceof StoryNpcEntity npc) return npc.isSitting() ? OUT : AUTO;
        return OUT;
    }

    public @Nullable Vec3 settle(Level level, EntityDimensions dims, double x, double y, double z) {
        if (mode == Mode.NONE) return null;
        List<int[]> offsets = new ArrayList<>();
        for (int ox = -radius; ox <= radius; ox++) {
            for (int oz = -radius; oz <= radius; oz++) offsets.add(new int[]{ox, oz});
        }
        offsets.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        for (int[] o : offsets) {
            Vec3 r = column(level, dims, x + o[0], y, z + o[1]);
            if (r != null) return r.distanceToSqr(x, y, z) < 1.0E-6 ? null : r;
        }
        return null;
    }

    private @Nullable Vec3 column(Level level, EntityDimensions dims, double x, double y, double z) {
        double cy = y;
        if (!free(level, dims, x, cy, z)) {
            cy = Double.NaN;
            for (int k = 1; k <= up * 4; k++) {
                double t = y + k * 0.25;
                if (free(level, dims, x, t, z)) {
                    cy = t;
                    break;
                }
            }
            if (Double.isNaN(cy)) return null;
        }
        if (mode == Mode.AUTO) {
            double reach = (cy - y) + down;
            if (reach > 0) {
                AABB box = dims.makeBoundingBox(x, cy, z).deflate(1.0E-3);
                double d = Shapes.collide(Direction.Axis.Y, box, level.getBlockCollisions(null, box.expandTowards(0, -reach, 0)), -reach);
                if (d > -reach + 1.0E-6) cy += d;
                else if (cy <= y) return null;
            }
        }
        return new Vec3(x, cy, z);
    }

    private static boolean free(Level level, EntityDimensions dims, double x, double y, double z) {
        return level.noCollision(dims.makeBoundingBox(x, y, z).deflate(1.0E-3));
    }
}