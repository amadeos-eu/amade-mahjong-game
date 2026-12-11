package eu.amadeos.games.mahjong.ui.view;

import eu.amadeos.games.mahjong.domain.Board;
import eu.amadeos.games.mahjong.domain.Layout;
import eu.amadeos.games.mahjong.domain.Place;

import java.awt.Dimension;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.OptionalInt;

/**
 * Where the tiles of a layout lie on a table of a given size: the tiles grow until the layout fills the
 * table. Every layer is drawn {@link #depth()} up and to the left of the one below, so the stack looks like
 * it is seen from the lower right. Tested without a window.
 */
public final class BoardGeometry {
    /** Tile height to width. */
    public static final double ASPECT = 4.0 / 3.0;
    /** Space around the layout, in tile widths. */
    private static final double MARGIN = 0.6;
    /** Thickness of a tile, and the shift of a layer, in tile widths. */
    private static final double DEPTH = 1 / 6.5;

    private final Layout layout;
    private final double tileWidth;
    private final double originX;
    private final double originY;

    /** The geometry for a table of {@code width} x {@code height} pixels. */
    public BoardGeometry(Layout layout, double width, double height) {
        this.layout = layout;
        double[] e = extent(layout);
        double across = e[2] - e[0] + 2 * MARGIN;
        double down = e[3] - e[1] + 2 * MARGIN;
        tileWidth = Math.max(8, Math.min(width / across, height / down));
        originX = (width - (e[2] - e[0]) * tileWidth) / 2 - e[0] * tileWidth;
        originY = (height - (e[3] - e[1]) * tileWidth) / 2 - e[1] * tileWidth;
    }

    /**
     * The bounds of all tiles with their edges, for tiles one unit wide and the origin at 0: left, top,
     * right, bottom.
     */
    private static double[] extent(Layout layout) {
        double d = DEPTH;
        double[] e = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (Place p : layout.places()) {
            double x = p.column() / 2.0 - p.layer() * d, y = p.row() / 2.0 * ASPECT - p.layer() * d;
            e[0] = Math.min(e[0], x);
            e[1] = Math.min(e[1], y);
            e[2] = Math.max(e[2], x + 1 + d);
            e[3] = Math.max(e[3], y + ASPECT + d);
        }
        return e;
    }

    /** The table size at which tiles are {@code tileWidth} wide: the view's preferred size. */
    public static Dimension sizeFor(Layout layout, double tileWidth) {
        double[] e = extent(layout);
        return new Dimension((int) Math.ceil((e[2] - e[0] + 2 * MARGIN) * tileWidth),
                (int) Math.ceil((e[3] - e[1] + 2 * MARGIN) * tileWidth));
    }

    public Layout layout() {
        return layout;
    }

    public double tileWidth() {
        return tileWidth;
    }

    public double tileHeight() {
        return tileWidth * ASPECT;
    }

    /** How far each layer is shifted up and left, and how thick a tile looks. */
    public double depth() {
        return tileWidth * DEPTH;
    }

    /** The top face of the tile at a place. */
    public Rectangle2D face(int index) {
        Place p = layout.place(index);
        double d = depth();
        return new Rectangle2D.Double(originX + p.column() * tileWidth / 2 - p.layer() * d,
                originY + p.row() * tileHeight() / 2 - p.layer() * d, tileWidth, tileHeight());
    }

    // --8<-- [start:hit]
    /** The tile under a point: of the tiles still there whose face holds the point, the one painted last. */
    public OptionalInt hit(Board board, Point2D point) {
        int[] order = layout.paintOrder();
        for (int k = order.length - 1; k >= 0; k--) {
            int i = order[k];
            if (board.present(i) && face(i).contains(point)) return OptionalInt.of(i);
        }
        return OptionalInt.empty();
    }
    // --8<-- [end:hit]
}
