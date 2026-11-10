import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;

public class OozeAtlasGen {
    static final int C = 64;

    public static void main(String[] args) throws Exception {
        BufferedImage img = new BufferedImage(C * 8, C, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        softDisc(img, 0, true);
        softDisc(img, 6, false);

        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        {
            Path2D.Double p = new Path2D.Double();
            p.moveTo(C + 33, 6);
            p.curveTo(C + 20, 12, C + 22, 28, C + 34, 30);
            p.curveTo(C + 46, 32, C + 46, 18, C + 36, 18);
            p.curveTo(C + 28, 18, C + 26, 30, C + 32, 40);
            p.curveTo(C + 36, 48, C + 34, 56, C + 26, 56);
            p.curveTo(C + 20, 56, C + 20, 48, C + 26, 48);
            g.draw(p);
        }

        {
            g.draw(new Line2D.Double(2 * C + 32, 6, 2 * C + 32, 40));
            g.draw(new Ellipse2D.Double(2 * C + 26, 10, 12, 12));
            Path2D.Double bar = new Path2D.Double();
            bar.moveTo(2 * C + 14, 34);
            bar.curveTo(2 * C + 24, 24, 2 * C + 40, 24, 2 * C + 50, 34);
            g.draw(bar);
            g.draw(new Ellipse2D.Double(2 * C + 27, 42, 10, 10));
            g.fill(new Ellipse2D.Double(2 * C + 30, 56, 4, 4));
        }

        {
            Path2D.Double p = new Path2D.Double();
            p.moveTo(3 * C + 40, 8);
            p.curveTo(3 * C + 18, 6, 3 * C + 18, 28, 3 * C + 34, 32);
            p.curveTo(3 * C + 52, 38, 3 * C + 44, 58, 3 * C + 22, 56);
            g.draw(p);
            g.draw(new Line2D.Double(3 * C + 44, 6, 3 * C + 24, 58));
        }

        {
            int o = 4 * C;
            Path2D.Double bowl = new Path2D.Double();
            bowl.moveTo(o + 14, 8);
            bowl.curveTo(o + 14, 30, o + 24, 32, o + 32, 32);
            bowl.curveTo(o + 40, 32, o + 50, 30, o + 50, 8);
            g.draw(bowl);
            g.draw(new Line2D.Double(o + 32, 4, o + 32, 36));
            g.draw(new Line2D.Double(o + 32, 36, o + 32, 60));
            g.draw(new Line2D.Double(o + 12, 52, o + 52, 40));
            g.draw(new Line2D.Double(o + 12, 40, o + 52, 52));
        }

        for (int y = 0; y < C; y++) {
            for (int x = 0; x < C; x++) {
                double dx = (x - 31.5) / 30.0, dy = (y - 31.5) / 5.0;
                double a = Math.max(0, 1 - Math.sqrt(dx * dx * 0.2 + dy * dy));
                img.setRGB(5 * C + x, y, ((int) (a * a * 255) << 24) | 0xFFFFFF);
            }
        }

        for (int y = 0; y < C; y++) {
            for (int x = 0; x < C; x++) {
                double u = (x + 0.5) / C;
                double a = Math.sin(Math.PI * u);
                img.setRGB(7 * C + x, y, ((int) (a * a * 255) << 24) | 0xFFFFFF);
            }
        }
        g.dispose();

        Path out = Paths.get("src/main/resources/assets/lotmcraft/textures/effect/darkness_ooze.png");
        Files.createDirectories(out.getParent());
        ImageIO.write(img, "png", out.toFile());
        System.out.println("wrote " + out);
    }

    static void softDisc(BufferedImage img, int cell, boolean crisp) {
        for (int y = 0; y < C; y++) {
            for (int x = 0; x < C; x++) {
                double d = Math.hypot(x - 31.5, y - 31.5) / 31.5;
                double a = crisp ? Math.min(1, Math.max(0, (1 - d) / 0.12)) : Math.max(0, 1 - d);
                if (!crisp) a = a * a * (3 - 2 * a);
                img.setRGB(cell * C + x, y, ((int) (a * 255) << 24) | 0xFFFFFF);
            }
        }
    }
}
