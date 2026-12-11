package eu.amadeos.games.mahjong.ui.view;

import eu.amadeos.games.mahjong.domain.Board;
import eu.amadeos.games.mahjong.domain.Layout;
import org.junit.jupiter.api.Test;

import java.awt.Dimension;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardGeometryTest {
    /** Three tiles in a row (0-2) and tile 3 across 0 and 1. */
    private static final Layout STACK = Layout.parse("stack", "layer 0\n###\nlayer 1 1\n#\n");

    @Test
    void theTopTileIsHitWhereItCoversTheOthers() {
        BoardGeometry g = new BoardGeometry(STACK, 400, 300);
        Board b = Board.of(STACK, 1, 2, 3, 3);
        Rectangle2D top = g.face(3);
        Point2D middle = new Point2D.Double(top.getCenterX(), top.getCenterY());
        assertEquals(OptionalInt.of(3), g.hit(b, middle));
        assertTrue(b.remove(2, 3));
        // The top tile lies up and left by the depth, so its middle is over tile 0.
        assertEquals(OptionalInt.of(0), g.hit(b, middle));
        assertEquals(OptionalInt.empty(), g.hit(b, new Point2D.Double(1, 1)));
    }

    @Test
    void higherLayersLieUpAndLeft() {
        BoardGeometry g = new BoardGeometry(STACK, 400, 300);
        Rectangle2D left = g.face(0), top = g.face(3);
        assertEquals(left.getX() + g.tileWidth() / 2 - g.depth(), top.getX(), 1e-9);
        assertEquals(left.getY() - g.depth(), top.getY(), 1e-9);
        assertEquals(g.tileWidth() * BoardGeometry.ASPECT, g.tileHeight(), 1e-9);
    }

    @Test
    void everyLayoutFitsAndIsCentred() {
        for (String id : Layout.IDS) {
            Layout layout = Layout.load(id);
            for (int[] size : new int[][]{{900, 700}, {1600, 600}, {500, 900}}) {
                BoardGeometry g = new BoardGeometry(layout, size[0], size[1]);
                double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = 0, maxY = 0;
                for (int i = 0; i < layout.size(); i++) {
                    Rectangle2D f = g.face(i);
                    minX = Math.min(minX, f.getX());
                    minY = Math.min(minY, f.getY());
                    maxX = Math.max(maxX, f.getMaxX() + g.depth());
                    maxY = Math.max(maxY, f.getMaxY() + g.depth());
                }
                assertTrue(minX > 0 && minY > 0 && maxX < size[0] && maxY < size[1], id + " fits " + size[0] + "x" + size[1]);
                assertEquals(size[0] - maxX, minX, 1, id + " centred across");
                assertEquals(size[1] - maxY, minY, 1, id + " centred down");
            }
        }
    }

    @Test
    void thePreferredSizeGivesTheBaseTileWidth() {
        Layout temple = Layout.load("temple");
        Dimension d = BoardGeometry.sizeFor(temple, 52);
        assertEquals(52, new BoardGeometry(temple, d.width, d.height).tileWidth(), 0.5);
    }
}
