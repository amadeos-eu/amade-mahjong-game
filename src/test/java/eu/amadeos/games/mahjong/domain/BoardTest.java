package eu.amadeos.games.mahjong.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardTest {
    /** A row of five (0-4), and tile 5 across 1 and 2. */
    private static final Layout ROW = Layout.parse("row", "layer 0\n#####\nlayer 1 3\n#\n");

    @Test
    void aTileIsFreeWithNothingOnItAndOneSideOpen() {
        Board b = Board.of(ROW, 1, 2, 3, 4, 1, 9);
        assertTrue(b.free(0), "left end");
        assertFalse(b.free(1), "under the top tile");
        assertFalse(b.free(2), "under the top tile");
        assertFalse(b.free(3), "tiles on both sides");
        assertTrue(b.free(4), "right end");
        assertTrue(b.free(5), "on top");
    }

    @Test
    void takingAPairOpensTheTilesBeside() {
        Layout row = Layout.parse("row", "layer 0\n####\n");
        Board b = Board.of(row, 1, 2, 2, 1);
        assertFalse(b.free(1));
        assertFalse(b.canRemove(1, 2), "both blocked");
        assertTrue(b.remove(0, 3));
        assertTrue(b.free(1));
        assertTrue(b.free(2));
        assertTrue(b.remove(1, 2));
        assertTrue(b.won());
        assertEquals(2, b.pairsTaken());
    }

    @Test
    void onlyMatchingFreeTilesGo() {
        Board b = Board.of(ROW, 7, 2, 3, 8, 8, 2);
        assertFalse(b.remove(0, 4), "no match");
        assertFalse(b.remove(1, 5), "1 is covered");
        assertFalse(b.remove(3, 4), "3 is blocked on both sides");
        assertFalse(b.remove(0, 0), "the same tile twice");
        Board c = Board.of(ROW, 7, 2, 3, 8, 5, 7);
        assertTrue(c.remove(0, 5));
        assertEquals(4, c.left());
    }

    @Test
    void openPairsListsEveryPairThatCouldGo() {
        // Free: 0, 4 and the top tile 5; 1 and 2 match but are covered.
        Board b = Board.of(ROW, 5, 1, 1, 6, 5, 9);
        assertEquals(1, b.openPairs().size());
        assertArrayEquals(new int[]{0, 4}, b.openPairs().getFirst());
        Layout apart = Layout.parse("apart", "layer 0\n#.#.#.#\n");
        Board c = Board.of(apart, 34, 37, 35, 38);
        assertEquals(3, c.openPairs().size(), "any two flowers match");
    }

    @Test
    void aCopyIsIndependent() {
        Layout row = Layout.parse("row", "layer 0\n##\n");
        Board b = Board.of(row, 4, 4);
        Board c = b.copy();
        b.remove(0, 1);
        assertEquals(2, c.left());
        assertEquals(0, b.left());
        assertEquals(0, c.pairsTaken());
    }
}
