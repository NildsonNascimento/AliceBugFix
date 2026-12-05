package nildo.alicefix;

import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.*;

/**
 * Vector icons drawn with Java2D. Unicode symbols (♥ ⚔ ⚙ ✔ ...) are not in the Segoe UI / Consolas fonts
 * Java uses on Windows, so they showed up as empty squares or nothing at all; these shapes always render.
 * Every shape is designed on a 16 x 16 grid and scaled.
 */
public final class Glyphs {
    private Glyphs() {}

    public static Icon icon(String name, int size, Color color) {
        return new Icon() {
            @Override public void paintIcon(Component c, Graphics g, int x, int y) { paint((Graphics2D) g, name, x, y, size, color); }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    public static void paint(Graphics2D g0, String name, float x, float y, float size, Color color) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        g.scale(size / 16.0, size / 16.0);
        g.setColor(color);
        BasicStroke line = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        g.setStroke(line);
        switch (name) {
            case "heart" -> g.fill(heart());
            case "spade" -> spade(g);
            case "club" -> club(g);
            case "diamond" -> g.fill(poly(8, 1, 14, 8, 8, 15, 2, 8));
            case "swords" -> {
                g.draw(new Line2D.Float(3, 3, 13, 13));
                g.draw(new Line2D.Float(13, 3, 3, 13));
                g.draw(new Line2D.Float(2, 10, 6, 14));
                g.draw(new Line2D.Float(14, 10, 10, 14));
            }
            case "sparkle" -> {
                g.fill(star(8, 8, 7.5, 2.2, 4));
                g.fill(star(13, 3, 2.6, 0.8, 4));
            }
            case "burst" -> g.fill(star(8, 8, 7.5, 3.4, 8));
            case "arrow" -> {
                Path2D p = new Path2D.Float();
                p.moveTo(2, 13); p.curveTo(4, 5, 8, 4, 13, 4);
                g.draw(p);
                g.fill(poly(15, 4, 10, 1, 10, 7));
            }
            case "teeth" -> {
                g.fill(new RoundRectangle2D.Float(1.5f, 3, 13, 5, 3, 3));
                for (int i = 0; i < 4; i++) g.fill(poly(2.5f + i * 3, 8, 5.5f + i * 3, 8, 4 + i * 3, 13));
            }
            case "anchor" -> {
                g.draw(new Ellipse2D.Float(6, 1, 4, 4));
                g.draw(new Line2D.Float(8, 5, 8, 15));
                g.draw(new Line2D.Float(5, 7, 11, 7));
                g.draw(new Arc2D.Float(2, 5, 12, 10, 180, 180, Arc2D.OPEN));
            }
            case "pencil" -> {
                g.fill(poly(11, 2, 14, 5, 6, 13, 3, 10));
                g.fill(poly(3, 11, 5, 13, 1.5f, 14.5f));
            }
            case "gear" -> {
                Area a = new Area(star(8, 8, 7.6, 5.4, 8));
                a.add(new Area(new Ellipse2D.Float(2, 2, 12, 12)));
                a.subtract(new Area(new Ellipse2D.Float(5.5f, 5.5f, 5, 5)));
                g.fill(a);
            }
            case "list" -> {
                for (int i = 0; i < 3; i++) {
                    g.fill(new Ellipse2D.Float(1, 2.2f + i * 5, 2.6f, 2.6f));
                    g.draw(new Line2D.Float(6, 3.5f + i * 5, 15, 3.5f + i * 5));
                }
            }
            case "keyboard" -> {
                g.setStroke(new BasicStroke(1.3f));
                g.draw(new RoundRectangle2D.Float(1, 3.5f, 14, 9, 3, 3));
                for (int r = 0; r < 2; r++) for (int c = 0; c < 4; c++) g.fill(new Rectangle2D.Float(3 + c * 2.8f, 5.5f + r * 2.4f, 1.6f, 1.4f));
                g.fill(new Rectangle2D.Float(5, 10.3f, 6, 1.2f));
            }
            case "question" -> {
                g.draw(new Ellipse2D.Float(1, 1, 14, 14));
                Path2D p = new Path2D.Float();
                p.moveTo(5.8, 6); p.curveTo(5.8, 3, 10.4, 3, 10.4, 6); p.curveTo(10.4, 8, 8, 8, 8, 10);
                g.draw(p);
                g.fill(new Ellipse2D.Float(7.1f, 11.4f, 1.8f, 1.8f));
            }
            case "check" -> {
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(poly(2.5f, 8.5f, 6.5f, 12.5f, 13.5f, 3.5f, -1));
            }
            case "cross" -> {
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Float(3.5f, 3.5f, 12.5f, 12.5f));
                g.draw(new Line2D.Float(12.5f, 3.5f, 3.5f, 12.5f));
            }
            case "warn" -> {
                g.fill(poly(8, 1, 15.5f, 14.5f, 0.5f, 14.5f));
                g.setColor(new Color(0x140C10));
                g.fill(new RoundRectangle2D.Float(7.1f, 5, 1.8f, 5.5f, 1.5f, 1.5f));
                g.fill(new Ellipse2D.Float(7.1f, 11.4f, 1.8f, 1.8f));
            }
            case "dot" -> g.fill(new Ellipse2D.Float(4, 4, 8, 8));
            default -> g.fill(new Ellipse2D.Float(5, 5, 6, 6));
        }
        g.dispose();
    }

    private static Shape heart() {
        Path2D p = new Path2D.Float();
        p.moveTo(8, 14.5);
        p.curveTo(3, 11, 0.5, 8, 0.8, 5);
        p.curveTo(1.1, 1.8, 5.8, 0.8, 8, 4.2);
        p.curveTo(10.2, 0.8, 14.9, 1.8, 15.2, 5);
        p.curveTo(15.5, 8, 13, 11, 8, 14.5);
        p.closePath();
        return p;
    }

    private static void spade(Graphics2D g) {
        AffineTransform t = AffineTransform.getRotateInstance(Math.PI, 8, 7.5);
        Shape h = t.createTransformedShape(AffineTransform.getScaleInstance(1, 0.85).createTransformedShape(heart()));
        g.fill(AffineTransform.getTranslateInstance(0, -1.2).createTransformedShape(h));
        g.fill(poly(8, 8, 11, 15, 5, 15));
    }

    private static void club(Graphics2D g) {
        g.fill(new Ellipse2D.Float(5, 0.8f, 6, 6));
        g.fill(new Ellipse2D.Float(1.2f, 5.6f, 6, 6));
        g.fill(new Ellipse2D.Float(8.8f, 5.6f, 6, 6));
        g.fill(poly(8, 6, 10.6f, 15, 5.4f, 15));
    }

    /** Polygon from x,y pairs; a trailing -1 makes it an open polyline. */
    private static Path2D poly(float... xy) {
        Path2D p = new Path2D.Float();
        int n = xy.length / 2 * 2;
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < n; i += 2) p.lineTo(xy[i], xy[i + 1]);
        if (xy.length % 2 == 0) p.closePath();
        return p;
    }

    private static Path2D star(double cx, double cy, double ro, double ri, int points) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < points * 2; i++) {
            double r = i % 2 == 0 ? ro : ri, a = -Math.PI / 2 + i * Math.PI / points;
            double px = cx + Math.cos(a) * r, py = cy + Math.sin(a) * r;
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.closePath();
        return p;
    }
}
