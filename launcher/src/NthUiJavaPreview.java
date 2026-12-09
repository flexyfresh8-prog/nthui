import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Standalone Java2D preview renderer for the NTH Client visual system. */
public final class NthUiJavaPreview {
    private static final int W = 1280;
    private static final int H = 720;
    private static final Color TEXT = new Color(247, 238, 242);
    private static final Color MUTED = new Color(185, 170, 179);
    private static final Color HOT = new Color(232, 74, 88);
    private static final Color CRIMSON = new Color(181, 31, 58);
    private static final Color PANEL = new Color(26, 20, 30, 235);
    private static final Color PANEL_SOFT = new Color(35, 24, 35, 235);
    private static final Color LINE = new Color(76, 41, 56);

    public static void main(String[] args) throws Exception {
        String output = args.length == 0 ? "Q:\\NTHClient\\artifacts\\nth-ui-java-preview.png" : args[0];
        BufferedImage image = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        draw(g);
        g.dispose();
        File file = new File(output);
        file.getParentFile().mkdirs();
        ImageIO.write(image, "png", file);
        System.out.println("Rendered Java2D preview: " + file.getAbsolutePath());
    }

    private static void draw(Graphics2D g) {
        GradientPaint bg = new GradientPaint(0, 0, new Color(11, 10, 15), W, H, new Color(33, 11, 22));
        g.setPaint(bg);
        g.fillRect(0, 0, W, H);
        g.setPaint(new RadialGradientPaint(new Point(W - 80, 40), 480f,
                new float[]{0f, 1f}, new Color[]{new Color(181, 31, 58, 105), new Color(20, 7, 15, 0)}));
        g.fillRect(0, 0, W, H);
        for (int i = 0; i < 54; i++) {
            int x = Math.floorMod(i * 173 + 41, W);
            int y = Math.floorMod(i * 67 + 29, H);
            int size = 2 + i % 3;
            g.setColor(new Color(232, 74, 88, 35 + i % 4 * 8));
            g.fillRect(x, y, size, size);
        }

        int left = 90, top = 62, right = 1190;
        text(g, "NTH", left, top + 10, 34, HOT, true);
        text(g, "CLIENT", left + 73, top + 10, 34, TEXT, true);
        text(g, "1.21.1  /  FABRIC", right - 162, top + 10, 13, MUTED, false);
        g.setColor(LINE); g.fillRect(left, top + 45, right - left, 1);

        String[] tabs = {"OVERVIEW", "MODULES", "NEURAL ARENA", "REPLAY STUDIO"};
        int[] widths = {138, 126, 166, 160};
        int x = left;
        for (int i = 0; i < tabs.length; i++) {
            text(g, tabs[i], x + 12, top + 83, 14, i == 0 ? HOT : MUTED, true);
            if (i == 0) { g.setColor(HOT); g.fillRect(x + 12, top + 100, x + widths[i] - 12, 3); }
            x += widths[i] + 12;
        }

        int mainTop = top + 132;
        panel(g, left, mainTop, 710, 388, PANEL);
        panel(g, left + 732, mainTop, 368, 388, PANEL_SOFT);
        text(g, "COMBAT CONTROL ROOM", left + 30, mainTop + 38, 21, TEXT, true);
        text(g, "A measured PvP workspace for legitimate play and private research.", left + 30, mainTop + 64, 13, MUTED, false);

        tile(g, left + 30, mainTop + 96, 198, "FPS", "60+", "Iris Xe preset", TEXT);
        tile(g, left + 244, mainTop + 96, 198, "COOLDOWN", "READY", "attack timing", HOT);
        tile(g, left + 458, mainTop + 96, 222, "SESSION", "0:00", "no match active", TEXT);
        text(g, "LIVE READOUT", left + 30, mainTop + 222, 12, MUTED, true);
        g.setColor(LINE); g.fillRect(left + 30, mainTop + 239, left + 680, 1);
        String[] rows = {
                "Keystrokes     W  A  S  D     |     CPS 0.0",
                "Spacing        —             |     Reach —",
                "Combat log     No private match recorded",
                "Performance   Iris Xe / balanced preset"
        };
        for (int i = 0; i < rows.length; i++) text(g, rows[i], left + 30, mainTop + 274 + i * 30, 14, i == 2 ? MUTED : TEXT, false);
        g.setColor(new Color(50, 23, 36)); g.fillRect(left + 30, mainTop + 350, 680, 5);
        g.setColor(CRIMSON); g.fillRect(left + 30, mainTop + 350, 430, 5);

        text(g, "SESSION", left + 762, mainTop + 39, 13, MUTED, true);
        metric(g, left + 762, mainTop + 78, "STATUS", "STANDBY", HOT);
        metric(g, left + 762, mainTop + 122, "INFERENCE", "— ms", TEXT);
        metric(g, left + 762, mainTop + 166, "ARENA", "PRIVATE", TEXT);
        metric(g, left + 762, mainTop + 210, "CHECKPOINT", "SPEED", TEXT);
        g.setColor(LINE); g.fillRect(left + 762, mainTop + 250, left + 1052, 1);
        text(g, "LEGIT MODE", left + 762, mainTop + 286, 14, HOT, true);
        text(g, "Automation disabled in public play", left + 762, mainTop + 312, 12, MUTED, false);

        button(g, left + 305, top + 554, 178, 36, "OPEN ARENA", HOT);
        button(g, left + 495, top + 554, 178, 36, "REPLAY STUDIO", new Color(104, 48, 68));
        button(g, left + 685, top + 554, 100, 36, "CLOSE", new Color(66, 42, 53));
        text(g, "Ready for a private practice session", left, top + 624, 13, MUTED, false);
        text(g, "RIGHT SHIFT  open menu", right - 170, top + 624, 12, MUTED, false);
    }

    private static void tile(Graphics2D g, int x, int y, int w, String label, String value, String detail, Color valueColor) {
        g.setColor(new Color(45, 24, 36, 210));
        g.fill(new RoundRectangle2D.Double(x, y, w, 78, 12, 12));
        text(g, label, x + 15, y + 22, 12, MUTED, true);
        text(g, value, x + 15, y + 49, 24, valueColor, true);
        text(g, detail, x + 15, y + 68, 11, MUTED, false);
    }

    private static void metric(Graphics2D g, int x, int y, String label, String value, Color valueColor) {
        text(g, label, x, y, 12, MUTED, true);
        text(g, value, x + 180, y, 13, valueColor, true);
    }

    private static void button(Graphics2D g, int x, int y, int w, int h, String label, Color color) {
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 225));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g.setColor(new Color(255, 255, 255, 28));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        text(g, label, x + 18, y + 23, 12, TEXT, true);
    }

    private static void panel(Graphics2D g, int x, int y, int w, int h, Color color) {
        g.setColor(color); g.fill(new RoundRectangle2D.Double(x, y, w, h, 16, 16));
        g.setColor(LINE); g.draw(new RoundRectangle2D.Double(x, y, w, h, 16, 16));
    }

    private static void text(Graphics2D g, String value, int x, int baseline, int size, Color color, boolean bold) {
        g.setFont(new Font("Dialog", bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(color);
        g.drawString(value, x, baseline);
    }
}
