package eu.amadeos.games.mahjong.ui.view;

import eu.amadeos.games.mahjong.domain.Tiles;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws the tiles in code, sharp at any size: the body (an ivory face on a layer in the back colour, with
 * a soft shadow) and the 42 faces. A face is designed in a box of 48 x 64 units and scaled to the tile.
 * Dots, bamboo, flowers and seasons are own drawings; the characters come from {@link Glyphs}.
 */
public final class TilePainter {
    /** The face's design box. */
    static final double FACE_W = 48, FACE_H = 64;

    static final Color IVORY = new Color(0xF7, 0xF2, 0xE4);
    static final Color IVORY_EDGE = new Color(0xE2, 0xD9, 0xC2);
    static final Color OUTLINE = new Color(0xC9, 0xBE, 0xA4);
    static final Color INK = new Color(0x1E, 0x2A, 0x3A);
    static final Color RED = new Color(0xC2, 0x2E, 0x2E);
    static final Color GREEN = new Color(0x1F, 0x7A, 0x4A);
    static final Color LEAF = new Color(0x3F, 0x9E, 0x5E);
    static final Color BLUE = new Color(0x22, 0x55, 0x9E);
    static final Color GOLD = new Color(0xE0, 0xA8, 0x2E);

    private static final char[] NUMERALS = "一二三四五六七八九".toCharArray();
    private static final char[] WINDS = "東南西北".toCharArray();
    private static final String[] WIND_LETTERS = {"E", "S", "W", "N"};
    private static final String[] DRAGON_LETTERS = {"R", "G", "Wh"};

    private TilePainter() {
    }

    /** Corner radius of a tile of width {@code w}. */
    static double radius(double w) {
        return w * 0.19;
    }

    // --8<-- [start:tile]
    /**
     * A whole tile: shadow, the back layer and the ivory layer showing to the lower right by {@code depth},
     * then the face at (x, y), {@code w} x {@code h}.
     */
    public static void paintTile(Graphics2D g, double x, double y, double w, double h, double depth, int face,
                                 boolean numbers, Color back) {
        double r = radius(w);
        g.setColor(new Color(0, 0, 0, 55));
        g.fill(new RoundRectangle2D.Double(x + depth + 2, y + depth + 3, w, h, r, r));
        g.setColor(back.darker());
        g.fill(new RoundRectangle2D.Double(x + depth, y + depth, w, h, r, r));
        g.setColor(back);
        g.fill(new RoundRectangle2D.Double(x + depth * 0.55, y + depth * 0.55, w, h, r, r));
        g.setColor(IVORY_EDGE);
        g.fill(new RoundRectangle2D.Double(x + depth * 0.3, y + depth * 0.3, w, h, r, r));
        RoundRectangle2D top = new RoundRectangle2D.Double(x, y, w, h, r, r);
        g.setPaint(new GradientPaint((float) x, (float) y, Color.WHITE, (float) (x + w), (float) (y + h), IVORY));
        g.fill(top);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke((float) Math.max(0.6, w / 55)));
        g.draw(top);
        Graphics2D f = (Graphics2D) g.create();
        f.translate(x, y);
        f.scale(w / FACE_W, h / FACE_H);
        if (numbers) {
            corner(f, face);
            if (face < Tiles.FIRST_FLOWER) {
                // Make room for the corner mark.
                f.translate(5, 6);
                f.scale(0.84, 0.86);
            }
        }
        paintFace(f, face);
        f.dispose();
    }
    // --8<-- [end:tile]

    /** The face alone, in the 48 x 64 design box. */
    public static void paintFace(Graphics2D g, int face) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int rank = Tiles.rank(face);
        switch (Tiles.suit(face)) {
            case DOTS -> dots(g, rank);
            case BAMBOO -> bamboo(g, rank);
            case CHARACTERS -> {
                Glyphs.fill(g, NUMERALS[rank - 1], 24, 19, 21, INK);
                Glyphs.fill(g, '萬', 24, 45, 24, RED);
            }
            case WINDS -> Glyphs.fill(g, WINDS[rank - 1], 24, 33, 32, INK);
            case DRAGONS -> dragon(g, rank);
            case FLOWERS -> flower(g, rank - 1);
            case SEASONS -> season(g, rank - 1);
        }
    }

    /** The small number or letter in the upper left corner that helps to tell the tiles apart. */
    private static void corner(Graphics2D g, int face) {
        String text;
        Color color;
        switch (Tiles.suit(face)) {
            case DOTS -> { text = String.valueOf(Tiles.rank(face)); color = BLUE; }
            case BAMBOO -> { text = String.valueOf(Tiles.rank(face)); color = GREEN; }
            case CHARACTERS -> { text = String.valueOf(Tiles.rank(face)); color = RED; }
            case WINDS -> { text = WIND_LETTERS[Tiles.rank(face) - 1]; color = INK; }
            case DRAGONS -> {
                text = DRAGON_LETTERS[Tiles.rank(face) - 1];
                color = new Color[]{RED, GREEN, BLUE}[Tiles.rank(face) - 1];
            }
            default -> {
                return; // flowers and seasons carry their number on the right anyway
            }
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g.setColor(color);
        g.drawString(text, 3.5f, 11f);
    }

    private static void ring(Graphics2D g, double cx, double cy, double r, Color c) {
        g.setColor(c);
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(IVORY);
        g.setStroke(new BasicStroke((float) (r * 0.18)));
        g.draw(new Ellipse2D.Double(cx - r * 0.62, cy - r * 0.62, r * 1.24, r * 1.24));
        g.fill(new Ellipse2D.Double(cx - r * 0.2, cy - r * 0.2, r * 0.4, r * 0.4));
    }

    private static void dots(Graphics2D g, int n) {
        double[][] p = switch (n) {
            case 1 -> new double[][]{{24, 32}};
            case 2 -> new double[][]{{24, 18}, {24, 46}};
            case 3 -> new double[][]{{13, 14}, {24, 32}, {35, 50}};
            case 4 -> new double[][]{{14, 20}, {34, 20}, {14, 44}, {34, 44}};
            case 5 -> new double[][]{{13, 15}, {35, 15}, {24, 32}, {13, 49}, {35, 49}};
            case 6 -> new double[][]{{15, 14}, {33, 14}, {15, 32}, {33, 32}, {15, 50}, {33, 50}};
            case 7 -> new double[][]{{11, 11}, {24, 17}, {37, 23}, {15, 37}, {33, 37}, {15, 52}, {33, 52}};
            case 8 -> new double[][]{{15, 10}, {33, 10}, {15, 24}, {33, 24}, {15, 38}, {33, 38}, {15, 52}, {33, 52}};
            default -> new double[][]{{11, 14}, {24, 14}, {37, 14}, {11, 32}, {24, 32}, {37, 32}, {11, 50}, {24, 50}, {37, 50}};
        };
        double r = switch (n) {
            case 1 -> 15;
            case 2 -> 10;
            case 3, 4 -> 8.5;
            case 5, 6 -> 7.5;
            default -> 6.2;
        };
        Color[] colors = {BLUE, GREEN, RED};
        for (int i = 0; i < p.length; i++) {
            Color c = n == 1 || n == 5 && i == 2 ? RED : n == 7 && i < 3 ? GREEN : colors[(i + n) % 3];
            ring(g, p[i][0], p[i][1], r, c);
        }
    }

    private static void stick(Graphics2D g, double cx, double cy, double h, Color c) {
        double w = 5.2;
        g.setColor(c);
        g.fill(new RoundRectangle2D.Double(cx - w / 2, cy - h / 2, w, h, 4, 4));
        g.setColor(c.darker());
        g.fill(new Rectangle2D.Double(cx - w / 2 - 0.6, cy - 0.9, w + 1.2, 1.8));
        g.setColor(new Color(255, 255, 255, 90));
        g.fill(new Rectangle2D.Double(cx - 1, cy - h / 2 + 2, 1.2, h - 4));
    }

    private static void bamboo(Graphics2D g, int n) {
        if (n == 1) {
            // One tall stalk with leaves.
            g.setColor(GREEN);
            for (int i = 0; i < 4; i++) g.fill(new RoundRectangle2D.Double(21, 8 + i * 12.5, 6, 11.5, 4, 4));
            g.setColor(GREEN.darker());
            for (int i = 1; i < 4; i++) g.fill(new Rectangle2D.Double(20, 7.5 + i * 12.5, 8, 1.6));
            g.setColor(LEAF);
            g.fill(leaf(27, 22, 15, -0.5));
            g.fill(leaf(21, 34, 14, Math.PI + 0.45));
            g.setColor(RED);
            g.fill(leaf(27, 44, 11, -0.2));
            return;
        }
        double[][] p = switch (n) {
            case 2 -> new double[][]{{24, 19}, {24, 45}};
            case 3 -> new double[][]{{24, 19}, {15, 45}, {33, 45}};
            case 4 -> new double[][]{{15, 19}, {33, 19}, {15, 45}, {33, 45}};
            case 5 -> new double[][]{{13, 19}, {35, 19}, {24, 32}, {13, 45}, {35, 45}};
            case 6 -> new double[][]{{12, 19}, {24, 19}, {36, 19}, {12, 45}, {24, 45}, {36, 45}};
            case 7 -> new double[][]{{24, 11}, {12, 32}, {24, 32}, {36, 32}, {12, 52}, {24, 52}, {36, 52}};
            case 8 -> new double[][]{{9, 19}, {19, 19}, {29, 19}, {39, 19}, {9, 45}, {19, 45}, {29, 45}, {39, 45}};
            default -> new double[][]{{12, 12}, {24, 12}, {36, 12}, {12, 32}, {24, 32}, {36, 32}, {12, 52}, {24, 52}, {36, 52}};
        };
        double h = n >= 7 ? 13 : 15;
        for (int i = 0; i < p.length; i++) {
            Color c = n == 5 && i == 2 || n == 7 && i == 0 || n == 9 && i % 3 == 1 ? RED
                    : n == 8 && (i == 1 || i == 6) ? BLUE : GREEN;
            stick(g, p[i][0], p[i][1], h, c);
        }
    }

    static Shape leaf(double x, double y, double len, double angle) {
        Path2D s = new Path2D.Double();
        s.moveTo(0, 0);
        s.quadTo(len * 0.5, -len * 0.35, len, 0);
        s.quadTo(len * 0.5, len * 0.35, 0, 0);
        AffineTransform at = AffineTransform.getTranslateInstance(x, y);
        at.rotate(angle);
        return at.createTransformedShape(s);
    }

    private static void dragon(Graphics2D g, int rank) {
        if (rank == 1) {
            Glyphs.fill(g, '中', 24, 33, 34, RED);
        } else if (rank == 2) {
            Glyphs.fill(g, '發', 24, 33, 32, GREEN);
        } else {
            g.setStroke(new BasicStroke(2.4f));
            g.setColor(BLUE);
            g.draw(new RoundRectangle2D.Double(9, 10, 30, 44, 5, 5));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(new RoundRectangle2D.Double(13.5, 14.5, 21, 35, 3, 3));
        }
    }

    private static void number(Graphics2D g, int k, Color color) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g.setColor(color);
        g.drawString(String.valueOf(k + 1), 38, 12);
    }

    /** Plum, orchid, chrysanthemum and poppy. */
    private static void flower(Graphics2D g, int k) {
        Color[] petal = {new Color(0xE8, 0x7E, 0xA4), new Color(0x9B, 0x6B, 0xC8),
                new Color(0xE9, 0xB2, 0x2C), new Color(0xE0, 0x5A, 0x3A)};
        int petals = new int[]{5, 3, 14, 6}[k];
        double len = new double[]{9, 13, 11, 10}[k];
        double cx = 24, cy = 27;
        g.setColor(GREEN);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Double(cx, cy + 6, cx - 4, cy + 18, cx + 2, 56));
        g.fill(leaf(cx - 2, 46, 11, Math.PI + 0.5));
        g.setColor(petal[k]);
        for (int i = 0; i < petals; i++) {
            double a = 2 * Math.PI * i / petals - Math.PI / 2;
            if (k == 1 || k == 2) {
                g.fill(leaf(cx, cy, len, a));
            } else {
                double px = cx + Math.cos(a) * len * 0.55, py = cy + Math.sin(a) * len * 0.55;
                g.fill(new Ellipse2D.Double(px - len * 0.48, py - len * 0.48, len * 0.96, len * 0.96));
            }
        }
        g.setColor(k == 2 ? new Color(0xB5, 0x6A, 0x10) : GOLD);
        g.fill(new Ellipse2D.Double(cx - 3, cy - 3, 6, 6));
        number(g, k, RED);
    }

    /** A sprout, the sun, a falling leaf and a snow crystal. */
    private static void season(Graphics2D g, int k) {
        double cx = 24, cy = 30;
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (k) {
            case 0 -> {
                g.setColor(new Color(0x8A, 0x5A, 0x2B));
                g.fill(new Ellipse2D.Double(12, 44, 24, 8));
                g.setColor(LEAF);
                g.draw(new Line2D.Double(cx, 46, cx, 24));
                g.fill(leaf(cx, 30, 13, -0.6));
                g.fill(leaf(cx, 26, 12, Math.PI + 0.6));
            }
            case 1 -> {
                g.setColor(GOLD);
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * i / 6;
                    g.draw(new Line2D.Double(cx + Math.cos(a) * 11, cy + Math.sin(a) * 11,
                            cx + Math.cos(a) * 17, cy + Math.sin(a) * 17));
                }
                g.setColor(new Color(0xE8, 0x7A, 0x1E));
                g.fill(new Ellipse2D.Double(cx - 8.5, cy - 8.5, 17, 17));
            }
            case 2 -> {
                g.setColor(new Color(0xC8, 0x52, 0x1E));
                for (int i = 0; i < 5; i++) g.fill(leaf(cx, cy + 4, 15, -Math.PI / 2 + (i - 2) * 0.62));
                g.setColor(new Color(0x7A, 0x34, 0x10));
                g.draw(new Line2D.Double(cx, cy + 4, cx + 2, cy + 18));
            }
            default -> {
                g.setColor(BLUE);
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI * i / 3;
                    g.draw(new Line2D.Double(cx, cy, cx + Math.cos(a) * 15, cy + Math.sin(a) * 15));
                    double mx = cx + Math.cos(a) * 9, my = cy + Math.sin(a) * 9;
                    g.draw(new Line2D.Double(mx, my, mx + Math.cos(a + 0.8) * 5, my + Math.sin(a + 0.8) * 5));
                    g.draw(new Line2D.Double(mx, my, mx + Math.cos(a - 0.8) * 5, my + Math.sin(a - 0.8) * 5));
                }
            }
        }
        number(g, k, BLUE);
    }
}
