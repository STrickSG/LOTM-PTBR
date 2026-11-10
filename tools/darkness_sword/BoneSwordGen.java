import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;

public class BoneSwordGen {
    static final int TEX = 128;
    static final double PX = TEX / 16.0;

    record Box(String name, double[] from, double[] to, String mat, double ox, double oy) {}

    static final List<Box> BOXES = new ArrayList<>();

    static void box(String n, double x0, double y0, double z0, double x1, double y1, double z1, String mat, double ox, double oy) {
        BOXES.add(new Box(n, new double[]{x0, y0, z0}, new double[]{x1, y1, z1}, mat, ox, oy));
    }

    static void defineModel() {
        box("pommel", 6.6, -3.0, 6.6, 9.4, -1.0, 9.4, "bone", 0.0, 0.0);
        box("pommel_cap", 6.9, -3.6, 6.9, 9.1, -3.0, 9.1, "brass", 0.0, 0.0);

        box("grip_low", 7.0, -1.0, 7.0, 9.0, 2.2, 9.0, "bone", 2.0, 0.5);
        box("grip_band", 6.75, 2.2, 6.75, 9.25, 3.0, 9.25, "brass", 2.0, 1.0);
        box("grip_high", 7.0, 3.0, 7.0, 9.0, 5.6, 9.0, "bone", 5.0, 0.5);

        box("guard_core", 5.2, 5.6, 6.2, 10.8, 6.4, 9.8, "bone", 8.0, 0.5);
        box("guard_rim_x", 4.6, 5.7, 6.8, 11.4, 6.3, 9.2, "brass", 4.0, 0.0);
        box("guard_rim_z", 5.8, 5.7, 5.6, 10.2, 6.3, 10.4, "brass", 4.0, 2.0);

        box("habaki", 6.6, 6.4, 7.4, 9.4, 7.4, 8.6, "brass", 1.0, 2.5);

        box("blade_1", 6.4, 7.4, 7.5, 9.8, 12.4, 8.5, "bone", 10.0, 0.5);
        box("blade_2", 6.6, 12.4, 7.55, 9.9, 17.4, 8.45, "bone", 12.5, 0.5);
        box("blade_3", 6.9, 17.4, 7.6, 10.0, 22.4, 8.4, "bone", 10.0, 3.5);
        box("blade_4", 7.3, 22.4, 7.65, 10.0, 26.4, 8.35, "bone", 12.5, 3.5);
        box("blade_tip", 8.1, 26.4, 7.75, 10.0, 28.6, 8.25, "bone", 14.5, 0.5);
    }

    static BufferedImage paintTexture() {
        BufferedImage img = new BufferedImage(TEX, TEX, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(1234);

        int bw = (int) (16 * PX), bh = (int) (8 * PX);
        for (int y = 0; y < bh; y++) {
            for (int x = 0; x < bw; x++) {
                double streak = Math.sin(x * 0.9 + Math.sin(y * 0.07) * 2.0) * 0.5 + 0.5;
                double blot = Math.sin(x * 0.11) * Math.cos(y * 0.13) * 0.5 + 0.5;
                double n = (r.nextDouble() - 0.5) * 0.10;
                double t = 0.55 * streak * 0.25 + blot * 0.35 + n;
                int br = clamp(228 - (int) (t * 50));
                int bg = clamp(216 - (int) (t * 56));
                int bb = clamp(188 - (int) (t * 70));
                img.setRGB(x, y, argb(255, br, bg, bb));
            }
        }

        for (int i = 0; i < 25; i++) {
            int x = r.nextInt(bw), y = r.nextInt(bh);
            img.setRGB(x, y, argb(255, 170, 152, 120));
        }

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(new Color(64, 46, 34));
        for (int col = 1; col < 8; col += 3) {
            double cx = col * 16 + 8;
            Path2D.Double p = new Path2D.Double();
            p.moveTo(cx, 1);
            for (int seg = 0; seg < 6; seg++) {
                double y0 = seg * 10 + 1, y1 = y0 + 10;
                double sway = (seg % 2 == 0 ? 3.5 : -3.5);
                p.curveTo(cx + sway, y0 + 3, cx - sway, y0 + 7, cx, y1);
            }
            g.setStroke(new BasicStroke(0.9f));
            g.draw(p);

            for (int seg = 0; seg < 6; seg++) {
                double y = seg * 10 + 5;
                double side = seg % 2 == 0 ? 1 : -1;
                g.fill(new Ellipse2D.Double(cx + side * 4 - 1, y - 1, 2, 2));
                g.setStroke(new BasicStroke(1f));
                g.draw(new Line2D.Double(cx, y, cx + side * 4, y - 1));
            }
        }
        g.dispose();

        int x0 = 0, y0 = (int) (8 * PX), w = (int) (8 * PX), h = (int) (4 * PX);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double gr = Math.sin((x + y * 0.3) * 0.5) * 0.5 + 0.5;
                double n = (r.nextDouble() - 0.5) * 0.12;
                int br = clamp(176 + (int) ((gr - 0.5) * 40 + n * 60));
                int bg = clamp(138 + (int) ((gr - 0.5) * 34 + n * 50));
                int bb = clamp(70 + (int) ((gr - 0.5) * 20 + n * 30));
                img.setRGB(x0 + x, y0 + y, argb(255, br, bg, bb));
            }
        }

        for (int ry = 0; ry < 4; ry++) {
            for (int rx = 0; rx < 8; rx++) {
                int px = rx * 8 + 4, py = y0 + ry * 8 + 4;
                img.setRGB(px, py, argb(255, 110, 82, 38));
                img.setRGB(px + 1, py, argb(255, 110, 82, 38));
            }
        }
        return img;
    }

    static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
    static int argb(int a, int r, int g, int b) { return (a << 24) | (r << 16) | (g << 8) | b; }

    static final String[] FACES = {"north", "south", "east", "west", "up", "down"};

    static double[] uvRect(Box b, String face) {
        double sx = b.to[0] - b.from[0], sy = b.to[1] - b.from[1], sz = b.to[2] - b.from[2];
        double w, h;
        switch (face) {
            case "north", "south" -> { w = sx; h = sy; }
            case "east", "west" -> { w = sz; h = sy; }
            default -> { w = sx; h = sz; }
        }

        double ru = 0, rv = b.mat.equals("bone") ? 0 : 8;
        double rw = b.mat.equals("bone") ? 16 : 8;
        double rh = b.mat.equals("bone") ? 8 : 4;

        double ww = Math.min(w, rw), hh = Math.min(h, rh);
        double u0 = ru + Math.min(b.ox, rw - ww);
        double v0 = rv + Math.min(b.oy, rh - hh);

        int fi = Arrays.asList(FACES).indexOf(face);
        u0 = ru + (u0 - ru + fi * 1.3) % Math.max(0.01, rw - ww + 0.0001);
        return new double[]{u0, v0, u0 + ww, v0 + hh};
    }

    static String modelJson() {
        StringBuilder s = new StringBuilder();
        s.append("{\n  \"gui_light\": \"front\",\n  \"ambientocclusion\": false,\n");
        s.append("  \"textures\": {\n    \"0\": \"lotmcraft:item/bone_sword_of_darkness\",\n");
        s.append("    \"particle\": \"lotmcraft:item/bone_sword_of_darkness\"\n  },\n  \"elements\": [\n");
        for (int i = 0; i < BOXES.size(); i++) {
            Box b = BOXES.get(i);
            s.append("    {\n      \"name\": \"").append(b.name).append("\",\n");
            s.append(String.format(Locale.ROOT, "      \"from\": [%s, %s, %s],\n", f(b.from[0]), f(b.from[1]), f(b.from[2])));
            s.append(String.format(Locale.ROOT, "      \"to\": [%s, %s, %s],\n", f(b.to[0]), f(b.to[1]), f(b.to[2])));
            s.append("      \"faces\": {\n");
            for (int k = 0; k < FACES.length; k++) {
                double[] uv = uvRect(b, FACES[k]);
                s.append(String.format(Locale.ROOT, "        \"%s\": {\"uv\": [%s, %s, %s, %s], \"texture\": \"#0\"}%s\n",
                        FACES[k], f(uv[0]), f(uv[1]), f(uv[2]), f(uv[3]), k < FACES.length - 1 ? "," : ""));
            }
            s.append("      }\n    }").append(i < BOXES.size() - 1 ? ",\n" : "\n");
        }
        s.append("  ],\n  \"display\": {\n");
        s.append("    \"thirdperson_righthand\": {\"rotation\": [0, -90, 55], \"translation\": [0, 3, 1], \"scale\": [0.85, 0.85, 0.85]},\n");
        s.append("    \"thirdperson_lefthand\": {\"rotation\": [0, 90, -55], \"translation\": [0, 3, 1], \"scale\": [0.85, 0.85, 0.85]},\n");
        s.append("    \"firstperson_righthand\": {\"rotation\": [0, -90, 25], \"translation\": [1.5, 2, 0], \"scale\": [0.75, 0.75, 0.75]},\n");
        s.append("    \"firstperson_lefthand\": {\"rotation\": [0, 90, -25], \"translation\": [1.5, 2, 0], \"scale\": [0.75, 0.75, 0.75]},\n");
        s.append("    \"gui\": {\"rotation\": [0, 0, 45], \"translation\": [0, 0, 0], \"scale\": [0.55, 0.55, 0.55]},\n");
        s.append("    \"ground\": {\"translation\": [0, 2, 0], \"scale\": [0.5, 0.5, 0.5]},\n");
        s.append("    \"fixed\": {\"rotation\": [0, 0, 45], \"scale\": [0.55, 0.55, 0.55]}\n");
        s.append("  }\n}\n");
        return s.toString();
    }

    static String f(double d) {
        String t = String.format(Locale.ROOT, "%.3f", d);
        t = t.replaceAll("0+$", "").replaceAll("\\.$", "");
        return t;
    }

    static void render(BufferedImage tex, Path out, double yawDeg, double pitchDeg, int size) throws IOException {
        int W = size, H = size;
        double scale = size / 38.0;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        double[] zbuf = new double[W * H];
        Arrays.fill(zbuf, -1e9);

        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int v = 34 + (int) (22.0 * y / H);
            img.setRGB(x, y, argb(255, v, v, v + 4));
        }
        double yaw = Math.toRadians(yawDeg), pit = Math.toRadians(pitchDeg);
        for (Box b : BOXES) {
            for (String face : FACES) {
                double[][] q = quad(b, face);
                double[] o = q[0], eu = q[1], ev = q[2];
                double[] n = normal(face);
                double[] uv = uvRect(b, face);
                double lit = shade(face, n, yaw, pit);

                double[] po = proj(o, yaw, pit, scale, W, H);
                double[] pu = proj(add(o, eu), yaw, pit, scale, W, H);
                double[] pv = proj(add(o, ev), yaw, pit, scale, W, H);
                double[] a = {pu[0] - po[0], pu[1] - po[1]};
                double[] c = {pv[0] - po[0], pv[1] - po[1]};
                double det = a[0] * c[1] - a[1] * c[0];
                if (Math.abs(det) < 1e-6) continue;
                double minx = Math.min(po[0], Math.min(pu[0], Math.min(pv[0], pu[0] + pv[0] - po[0])));
                double maxx = Math.max(po[0], Math.max(pu[0], Math.max(pv[0], pu[0] + pv[0] - po[0])));
                double miny = Math.min(po[1], Math.min(pu[1], Math.min(pv[1], pu[1] + pv[1] - po[1])));
                double maxy = Math.max(po[1], Math.max(pu[1], Math.max(pv[1], pu[1] + pv[1] - po[1])));
                for (int y = (int) Math.floor(miny); y <= (int) Math.ceil(maxy); y++) {
                    for (int x = (int) Math.floor(minx); x <= (int) Math.ceil(maxx); x++) {
                        if (x < 0 || y < 0 || x >= W || y >= H) continue;
                        double dx = x + 0.5 - po[0], dy = y + 0.5 - po[1];
                        double s = (dx * c[1] - dy * c[0]) / det;
                        double t = (a[0] * dy - a[1] * dx) / det;
                        if (s < 0 || s > 1 || t < 0 || t > 1) continue;
                        double[] p3 = {o[0] + eu[0] * s + ev[0] * t, o[1] + eu[1] * s + ev[1] * t, o[2] + eu[2] * s + ev[2] * t};
                        double depth = depth(p3, yaw, pit);
                        if (depth <= zbuf[y * W + x]) continue;
                        double tu = (uv[0] + (uv[2] - uv[0]) * s) * PX;
                        double tv = (uv[1] + (uv[3] - uv[1]) * t) * PX;
                        int tx = Math.max(0, Math.min(TEX - 1, (int) tu));
                        int ty = Math.max(0, Math.min(TEX - 1, (int) tv));
                        int px = tex.getRGB(tx, ty);
                        int rr = clamp((int) (((px >> 16) & 255) * lit));
                        int gg = clamp((int) (((px >> 8) & 255) * lit));
                        int bb = clamp((int) ((px & 255) * lit));
                        zbuf[y * W + x] = depth;
                        img.setRGB(x, y, argb(255, rr, gg, bb));
                    }
                }
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }

    static double[] add(double[] a, double[] b) { return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]}; }

    static double[][] quad(Box b, String face) {
        double x0 = b.from[0], y0 = b.from[1], z0 = b.from[2], x1 = b.to[0], y1 = b.to[1], z1 = b.to[2];
        return switch (face) {
            case "north" -> new double[][]{{x1, y1, z0}, {x0 - x1, 0, 0}, {0, y0 - y1, 0}};
            case "south" -> new double[][]{{x0, y1, z1}, {x1 - x0, 0, 0}, {0, y0 - y1, 0}};
            case "east" -> new double[][]{{x1, y1, z1}, {0, 0, z0 - z1}, {0, y0 - y1, 0}};
            case "west" -> new double[][]{{x0, y1, z0}, {0, 0, z1 - z0}, {0, y0 - y1, 0}};
            case "up" -> new double[][]{{x0, y1, z0}, {x1 - x0, 0, 0}, {0, 0, z1 - z0}};
            default -> new double[][]{{x0, y0, z1}, {x1 - x0, 0, 0}, {0, 0, z0 - z1}};
        };
    }

    static double[] normal(String face) {
        return switch (face) {
            case "north" -> new double[]{0, 0, -1};
            case "south" -> new double[]{0, 0, 1};
            case "east" -> new double[]{1, 0, 0};
            case "west" -> new double[]{-1, 0, 0};
            case "up" -> new double[]{0, 1, 0};
            default -> new double[]{0, -1, 0};
        };
    }

    static double[] rot(double[] p, double yaw, double pit) {
        double x = p[0] - 8, y = p[1] - 13, z = p[2] - 8;
        double x1 = x * Math.cos(yaw) + z * Math.sin(yaw);
        double z1 = -x * Math.sin(yaw) + z * Math.cos(yaw);
        double y2 = y * Math.cos(pit) - z1 * Math.sin(pit);
        double z2 = y * Math.sin(pit) + z1 * Math.cos(pit);
        return new double[]{x1, y2, z2};
    }

    static double[] proj(double[] p, double yaw, double pit, double scale, int W, int H) {
        double[] r = rot(p, yaw, pit);
        return new double[]{W / 2.0 + r[0] * scale, H / 2.0 - r[1] * scale};
    }

    static double depth(double[] p, double yaw, double pit) { return rot(p, yaw, pit)[2]; }

    static double shade(String face, double[] n, double yaw, double pit) {
        double[] r = rot(new double[]{n[0] + 8, n[1] + 13, n[2] + 8}, yaw, pit);
        double[] l = {-0.35, 0.65, 0.68};
        double d = r[0] * l[0] + r[1] * l[1] + r[2] * l[2];
        return Math.max(0.35, 0.55 + 0.5 * d);
    }

    public static void main(String[] args) throws Exception {
        defineModel();
        BufferedImage tex = paintTexture();
        Path texOut = Paths.get("src/main/resources/assets/lotmcraft/textures/item/bone_sword_of_darkness.png");
        Path modelOut = Paths.get("src/main/resources/assets/lotmcraft/models/item/bone_sword_of_darkness.json");
        Files.createDirectories(texOut.getParent());
        Files.createDirectories(modelOut.getParent());
        ImageIO.write(tex, "png", texOut.toFile());
        Files.writeString(modelOut, modelJson());
        int tris = BOXES.size() * 12;
        System.out.println("elements=" + BOXES.size() + " triangles=" + tris + " vertices=" + (BOXES.size() * 8) + " (budget 200 tris)");
        if (args.length > 0) {
            Path dir = Paths.get(args[0]);
            Files.createDirectories(dir);
            render(tex, dir.resolve("bone_sword_front.png"), 20, 8, 900);
            render(tex, dir.resolve("bone_sword_side.png"), 70, 8, 900);
            render(tex, dir.resolve("bone_sword_back.png"), 200, 8, 900);
            ImageIO.write(tex, "png", dir.resolve("bone_sword_atlas.png").toFile());
        }
    }
}
