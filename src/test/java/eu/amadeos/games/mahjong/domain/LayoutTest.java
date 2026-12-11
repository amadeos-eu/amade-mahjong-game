package eu.amadeos.games.mahjong.domain;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutTest {
    @Test
    void everyLayoutLoadsWithAFullSetOrHalfOfOne() {
        for (String id : Layout.IDS) {
            Layout layout = Layout.load(id);
            assertEquals(id.equals("teahouse") ? 72 : 144, layout.size(), id);
            assertEquals(id, layout.id());
        }
    }

    @Test
    void levelsAndSizes() {
        Layout pyramid = Layout.load("pyramid");
        assertEquals(Layout.Level.EASY, pyramid.level());
        assertEquals(20, pyramid.columns());
        assertEquals(12, pyramid.rows());
        assertEquals(6, pyramid.layers());
        assertEquals(Layout.Level.HARD, Layout.load("fortress").level());
    }

    @Test
    void rowsAreFullTilesAndShiftedLayersHalfTiles() {
        Layout l = Layout.parse("t", "layer 0\n###\n###\nlayer 1 1 1\n##\n");
        assertEquals(new Place(0, 0, 0), l.place(0));
        assertEquals(new Place(2, 0, 0), l.place(1));
        assertEquals(new Place(0, 2, 0), l.place(3));
        assertEquals(new Place(1, 1, 1), l.place(6));
        assertEquals(new Place(3, 1, 1), l.place(7));
        assertThrows(IllegalArgumentException.class, () -> Layout.parse("odd", "layer 0\n###\n"));
    }

    @Test
    void aTileMustLieOnTheLayerBelow() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Layout.parse("floating", "layer 0\n#.#\n#.#\nlayer 1\n.#\n.#\n"));
        assertTrue(e.getMessage().contains("does not lie"), e.getMessage());
        // Half a tile over the edge is not allowed either.
        assertThrows(IllegalArgumentException.class,
                () -> Layout.parse("edge", "layer 0\n##\n##\nlayer 1 1\n.#\n.#\n"));
    }

    @Test
    void neighboursAreFound() {
        Layout l = Layout.parse("t", "layer 0\n###\nlayer 1 1\n#.\n");
        // Tiles 0, 1, 2 in a row; tile 3 lies across 0 and 1.
        assertArrayEquals(new int[]{}, l.left[0]);
        assertArrayEquals(new int[]{1}, l.right[0]);
        assertArrayEquals(new int[]{0}, l.left[1]);
        assertArrayEquals(new int[]{3}, l.above[0]);
        assertArrayEquals(new int[]{3}, l.above[1]);
        assertArrayEquals(new int[]{}, l.above[2]);
        assertEquals(l.segment[0], l.segment[2]);
    }

    @Test
    void thePaintOrderGoesUpTheLayers() {
        for (String id : Layout.IDS) {
            Layout l = Layout.load(id);
            int[] order = l.paintOrder();
            Set<Integer> seen = new HashSet<>();
            for (int k = 0; k < order.length; k++) {
                seen.add(order[k]);
                if (k > 0) assertTrue(l.place(order[k - 1]).layer() <= l.place(order[k]).layer(), id);
            }
            assertEquals(l.size(), seen.size(), id);
        }
    }
}
