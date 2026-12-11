package eu.amadeos.games.mahjong.ui.view;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * The Chinese characters on the tiles as outlines, read from {@code glyphs.txt} (made from a free font by
 * {@code tools/GlyphExport.java}), so the game needs no CJK font on the computer.
 */
final class Glyphs {
    private static final Map<Character, Path2D> SHAPES = load();

    private Glyphs() {
    }

    // --8<-- [start:load]
    private static Map<Character, Path2D> load() {
        Map<Character, Path2D> shapes = new HashMap<>();
        try (InputStream in = Glyphs.class.getResourceAsStream("/eu/amadeos/games/mahjong/glyphs.txt");
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] t = line.split(" ");
                Path2D path = new Path2D.Float(Path2D.WIND_NON_ZERO);
                for (int i = 1; i < t.length; ) {
                    switch (t[i++]) {
                        case "M" -> path.moveTo(num(t[i++]), num(t[i++]));
                        case "L" -> path.lineTo(num(t[i++]), num(t[i++]));
                        case "Q" -> path.quadTo(num(t[i++]), num(t[i++]), num(t[i++]), num(t[i++]));
                        case "C" -> path.curveTo(num(t[i++]), num(t[i++]), num(t[i++]), num(t[i++]),
                                num(t[i++]), num(t[i++]));
                        case "Z" -> path.closePath();
                        default -> throw new IllegalStateException("bad glyph line: " + line);
                    }
                }
                shapes.put(t[0].charAt(0), path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return shapes;
    }
    // --8<-- [end:load]

    private static float num(String s) {
        return Float.parseFloat(s);
    }

    static boolean has(char c) {
        return SHAPES.containsKey(c);
    }

    /** The character's outline, {@code size} units high (the em box), its ink centred on (cx, cy). */
    static Shape shape(char c, double cx, double cy, double size) {
        Path2D path = SHAPES.get(c);
        if (path == null) throw new IllegalArgumentException("no glyph for " + c);
        double scale = size / 1000;
        Rectangle2D ink = path.getBounds2D();
        AffineTransform at = AffineTransform.getTranslateInstance(cx - ink.getCenterX() * scale, cy - ink.getCenterY() * scale);
        at.scale(scale, scale);
        return at.createTransformedShape(path);
    }

    static void fill(Graphics2D g, char c, double cx, double cy, double size, Color color) {
        g.setColor(color);
        g.fill(shape(c, cx, cy, size));
    }
}
