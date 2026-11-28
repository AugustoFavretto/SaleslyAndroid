import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Rebuilds launcher and Play Store art from the owner-supplied Salesly logo. */
public class GenerateIcons {
    private static final Color DARK = new Color(7, 13, 22);
    private static final Color GLOW = new Color(12, 48, 35);
    private static final int[] DENSITIES = {48, 72, 96, 144, 192};
    private static final String[] BUCKETS = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};

    public static void main(String[] args) throws Exception {
        BufferedImage source = ImageIO.read(new File("design/salesly-logo-source.png"));
        BufferedImage mark = isolateMark(source);
        write(iconForeground(mark, 432, false), "app/src/main/res/drawable-nodpi/ic_launcher_foreground.png");
        write(iconForeground(mark, 432, true), "app/src/main/res/drawable-nodpi/ic_launcher_monochrome.png");
        write(background(432, false), "app/src/main/res/drawable-nodpi/ic_launcher_background.png");
        for (int i = 0; i < DENSITIES.length; i++) {
            int size = DENSITIES[i];
            String dir = "app/src/main/res/mipmap-" + BUCKETS[i] + "/";
            write(legacyIcon(mark, size, false), dir + "ic_launcher.png");
            write(legacyIcon(mark, size, true), dir + "ic_launcher_round.png");
        }
        write(legacyIcon(mark, 512, false), "publishing/play-icon-512.png");
        write(featureGraphic(mark), "publishing/feature-graphic-1024x500.png");
    }

    private static BufferedImage isolateMark(BufferedImage source) {
        int w = source.getWidth(), h = source.getHeight();
        BufferedImage mask = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int minX = w, minY = h, maxX = 0, maxY = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = source.getRGB(x, y);
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                int score = g - Math.max(r, b);
                int alpha = Math.max(0, Math.min(255, (score - 55) * 255 / 35));
                if (alpha > 0) {
                    mask.setRGB(x, y, alpha << 24 | rgb & 0xffffff);
                    if (alpha > 64) {
                        minX = Math.min(minX, x); minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                    }
                }
            }
        }
        if (minX >= maxX || minY >= maxY) throw new IllegalStateException("Salesly mark not found");
        return mask.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private static BufferedImage background(int size, boolean circle) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(image);
        if (circle) g.setClip(new Ellipse2D.Double(0, 0, size, size));
        g.setColor(DARK);
        g.fillRect(0, 0, size, size);
        g.setPaint(new RadialGradientPaint(size / 2f, size / 2f, size * .55f,
                new float[]{0f, 1f}, new Color[]{GLOW, DARK}));
        g.fillRect(0, 0, size, size);
        g.dispose();
        return image;
    }

    private static BufferedImage iconForeground(BufferedImage mark, int size, boolean monochrome) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        drawCenteredMark(image, mark, .59, monochrome);
        return image;
    }

    private static BufferedImage legacyIcon(BufferedImage mark, int size, boolean circle) {
        BufferedImage image = background(size, circle);
        drawCenteredMark(image, mark, .59, false);
        return image;
    }

    private static void drawCenteredMark(BufferedImage target, BufferedImage mark,
                                         double heightRatio, boolean monochrome) {
        int height = (int) Math.round(target.getHeight() * heightRatio);
        int width = (int) Math.round(height * (double) mark.getWidth() / mark.getHeight());
        int x = (target.getWidth() - width) / 2, y = (target.getHeight() - height) / 2;
        Graphics2D g = graphics(target);
        if (monochrome) {
            BufferedImage white = new BufferedImage(mark.getWidth(), mark.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int row = 0; row < mark.getHeight(); row++) {
                for (int col = 0; col < mark.getWidth(); col++) {
                    white.setRGB(col, row, (mark.getRGB(col, row) & 0xff000000) | 0xffffff);
                }
            }
            g.drawImage(white, x, y, width, height, null);
        } else {
            g.drawImage(mark, x, y, width, height, null);
        }
        g.dispose();
    }

    private static BufferedImage featureGraphic(BufferedImage mark) {
        BufferedImage image = background(1024, false);
        BufferedImage feature = new BufferedImage(1024, 500, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = graphics(feature);
        g.drawImage(image, 0, 0, 1024, 500, null);
        BufferedImage markBox = new BufferedImage(360, 360, BufferedImage.TYPE_INT_ARGB);
        drawCenteredMark(markBox, mark, .72, false);
        g.drawImage(markBox, 64, 70, null);
        g.setFont(new Font("SansSerif", Font.BOLD, 112));
        g.setColor(Color.WHITE);
        g.drawString("Salesly", 410, 288);
        g.dispose();
        return feature;
    }

    private static Graphics2D graphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    private static void write(BufferedImage image, String path) throws IOException {
        File file = new File(path);
        file.getParentFile().mkdirs();
        if (!ImageIO.write(image, "png", file)) throw new IOException("Unable to write " + path);
        System.out.println(path);
    }
}
