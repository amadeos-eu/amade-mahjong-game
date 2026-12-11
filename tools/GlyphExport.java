import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/**
 * Writes the outlines of the Chinese characters on the tiles to {@code glyphs.txt}, so the game needs no CJK
 * font on the computer. Run once by hand with the Noto Serif CJK font (SIL Open Font License 1.1):
 *
 * <pre>java tools/GlyphExport.java NotoSerifJP-Bold.otf src/main/resources/eu/amadeos/games/mahjong/glyphs.txt</pre>
 *
 * One line per character: the character, then path commands in a 1000 x 1000 em box with y down and the
 * baseline at 880 (M x y, L x y, Q x y x y, C x y x y x y, Z).
 */
public final class GlyphExport {
    static final String CHARS = "一二三四五六七八九萬東南西北中發";

    public static void main(String[] args) throws Exception {
        Font font = Font.createFont(Font.TRUETYPE_FONT, new File(args[0])).deriveFont(1000f);
        FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
        try (PrintWriter out = new PrintWriter(new File(args[1]), StandardCharsets.UTF_8)) {
            out.println("# Outlines of the tile characters from Noto Serif CJK JP Bold (c) Adobe,");
            out.println("# SIL Open Font License 1.1 (see licenses/OFL-noto-serif-cjk.txt). Made by tools/GlyphExport.java.");
            for (char c : CHARS.toCharArray()) {
                var shape = font.createGlyphVector(frc, String.valueOf(c)).getOutline(0, 880);
                StringBuilder line = new StringBuilder().append(c);
                double[] p = new double[6];
                for (PathIterator it = shape.getPathIterator(null); !it.isDone(); it.next()) {
                    int type = it.currentSegment(p);
                    int n = switch (type) {
                        case PathIterator.SEG_MOVETO -> { line.append(" M"); yield 2; }
                        case PathIterator.SEG_LINETO -> { line.append(" L"); yield 2; }
                        case PathIterator.SEG_QUADTO -> { line.append(" Q"); yield 4; }
                        case PathIterator.SEG_CUBICTO -> { line.append(" C"); yield 6; }
                        default -> { line.append(" Z"); yield 0; }
                    };
                    for (int i = 0; i < n; i++) line.append(' ').append(Math.round(p[i]));
                }
                out.println(line);
            }
        }
    }
}
