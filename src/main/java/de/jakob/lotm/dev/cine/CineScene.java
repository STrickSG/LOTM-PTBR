package de.jakob.lotm.dev.cine;

import java.util.ArrayList;
import java.util.List;

public class CineScene {
    public String name = "scene";
    public int width = 1920;
    public int height = 1080;
    public int fps = 60;
    public int preroll = 40;
    public int duration = 60;
    public int settle = 40;
    public int cooldown = 20;
    public int crf = 14;
    public String preset = "medium";
    public boolean silent = true;
    public boolean throttle = true;
    public boolean gui;
    /** keep screens (story dialogue) open instead of closing every screen each tick */
    public boolean screens;
    /** with gui: only these HUD layers are drawn (e.g. "minecraft:boss_overlay"); null = all */
    public List<String> hud;
    public int guiScale = 0;
    public int renderDistance = 20;
    /** Iris shader pack on (true) or off (false) for this take; null = leave as it is */
    public Boolean shaders;

    public boolean quit;
    public Scan scan;
    public World world = new World();
    public Caster caster = new Caster();
    public List<Actor> actors = new ArrayList<>();
    public List<Event> events = new ArrayList<>();
    public Cam camera = new Cam();

    public static class Scan {
        public double[] center = {0, 0};
        public int radius = 1024;
        public int step = 32;
    }

    public static class World {
        /** dimension to stage the scene in (e.g. "lotmcraft:spirit_world"); null = the overworld */
        public String dimension;
        public Long time;
        public String weather;
        public String biome;
        public double[] origin;
        public double[] searchFrom;
        public float heading;
        public boolean griefing;
        public int flat;
        public String surface;
        /** centre the scene on the nearest generated structure of this id (origin = box centre, bottom y) */
        public String structure;
    }

    public static class Caster {
        public String pathway;
        public int sequence = 1;
        public double[] pos = {0, 0, 0};
        public float yaw;
        public float pitch;
        public boolean fly;
        public boolean hidden;
        public boolean snap = true;
        /** texture for the caster's skin during this scene (e.g. "lotmcraft:textures/entity/npc/victorian_3.png") */
        public String skin;
    }

    public static class Actor {
        public String id;
        public String type;
        public double[] pos = {0, 0, 0};
        public float yaw;
        public boolean noai = true;
        public boolean snap = true;
        public String pathway;
        public int sequence = 5;
        public String skin;
        public boolean hostile;
        public String nbt;
    }

    public static class Event {
        public int t;
        public String who;
        public String cast;
        public int sub = -1;
        public Float yaw;
        public Float pitch;
        public double[] aim;
        public String aimAt;
        public String command;
        public double[] move;
        public boolean snap = true;
        public double[] vel;
        public boolean swing;
        public String target;
        public int hold;
        /** client side: open the story dialogue panel with these pages */
        public Dialogue dialogue;
        /** client side: story cutscene letterbox bars on (true) or off (false) */
        public Boolean letterbox;
        /** client side: close the open screen */
        public boolean closeScreen;
        public double[] at;
        public String reenact;
        public String art;
        public Integer pressure;
        public List<String> bar;
        public Integer advance;
        public String interact;
        public String key;
        public double[] mouse;
        public int over;
        public String button;
        public boolean click;
        public double scroll;
    }

    public static class Dialogue {
        public String speaker = "";
        public List<String> lines = new ArrayList<>();
        /** non-empty: the last line asks a story choice with these answers */
        public List<String> options = new ArrayList<>();
    }

    public static class Cam {
        public List<Key> keys = new ArrayList<>();
        public String ease = "smooth";
        public float shake;
        public double[] focus;
    }

    public static class Key {
        public double t;
        public double[] pos;
        public double[] look;
        public Double fov;
        public float roll;
    }

    public record Pose(double x, double y, double z, double lx, double ly, double lz, double fov, float roll) {}

    public Pose evalCamera(double t) {
        List<Key> keys = camera.keys;
        if (keys.isEmpty()) return new Pose(0, 3, -8, 0, 1, 0, 70, 0);
        if (keys.size() == 1) return pose(keys.get(0));

        double t0 = keys.get(0).t;
        double t1 = keys.get(keys.size() - 1).t;
        double s = Math.max(0, Math.min(1, (t - t0) / (t1 - t0)));
        s = switch (camera.ease == null ? "smooth" : camera.ease) {
            case "linear" -> s;
            case "in" -> s * s;
            case "out" -> 1 - (1 - s) * (1 - s);
            default -> s * s * (3 - 2 * s);
        };
        double te = t0 + s * (t1 - t0);

        int i = 0;
        while (i < keys.size() - 2 && te > keys.get(i + 1).t) i++;
        Key a = keys.get(i);
        Key b = keys.get(i + 1);
        Key p = keys.get(Math.max(0, i - 1));
        Key n = keys.get(Math.min(keys.size() - 1, i + 2));
        double u = (te - a.t) / Math.max(1e-6, b.t - a.t);

        double[] pos = spline(p.pos, a.pos, b.pos, n.pos, u);
        double[] look = spline(p.look, a.look, b.look, n.look, u);
        double fov = fov(a) + (fov(b) - fov(a)) * u;
        float roll = (float) (a.roll + (b.roll - a.roll) * u);
        return new Pose(pos[0], pos[1], pos[2], look[0], look[1], look[2], fov, roll);
    }

    private static double fov(Key k) {
        return k.fov == null ? 70 : k.fov;
    }

    private static Pose pose(Key k) {
        return new Pose(k.pos[0], k.pos[1], k.pos[2], k.look[0], k.look[1], k.look[2], fov(k), k.roll);
    }

    private static double[] spline(double[] p0, double[] p1, double[] p2, double[] p3, double u) {
        double[] out = new double[3];
        double u2 = u * u, u3 = u2 * u;
        for (int c = 0; c < 3; c++) {
            out[c] = 0.5 * ((2 * p1[c]) + (-p0[c] + p2[c]) * u
                    + (2 * p0[c] - 5 * p1[c] + 4 * p2[c] - p3[c]) * u2
                    + (-p0[c] + 3 * p1[c] - 3 * p2[c] + p3[c]) * u3);
        }
        return out;
    }
}
