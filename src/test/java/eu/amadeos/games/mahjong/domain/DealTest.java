package eu.amadeos.games.mahjong.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DealTest {
    private static int[] faces(Board b) {
        int[] f = new int[b.size()];
        for (int i = 0; i < f.length; i++) f[i] = b.face(i);
        return f;
    }

    /** Takes the pairs off in the reverse order of laying; every step must be allowed. */
    private static void clearsBackwards(Board board, List<int[]> laid, String what) {
        Board b = board.copy();
        for (int k = laid.size() - 1; k >= 0; k--) {
            int[] p = laid.get(k);
            assertTrue(b.remove(p[0], p[1]), what + ": pair " + k + " could not go");
        }
        assertTrue(b.won(), what);
    }

    // --8<-- [start:test]
    @Test
    void everyDealCanBeCleared() {
        for (String id : Layout.IDS) {
            Layout layout = Layout.load(id);
            for (long number = 1; number <= 25; number++) {
                List<int[]> laid = new ArrayList<>();
                Board board = Deal.deal(layout, number, laid);
                assertEquals(layout.size() / 2, laid.size());
                clearsBackwards(board, laid, id + " #" + number);
            }
        }
    }
    // --8<-- [end:test]

    @Test
    void theSameNumberGivesTheSameDeal() {
        Layout temple = Layout.load("temple");
        assertArrayEquals(faces(Deal.deal(temple, 4711)), faces(Deal.deal(temple, 4711)));
        assertFalse(java.util.Arrays.equals(faces(Deal.deal(temple, 4711)), faces(Deal.deal(temple, 4712))));
    }

    @Test
    void aDealUsesTheWholeSet() {
        Board b = Deal.deal(Layout.load("fortress"), 9);
        Map<Integer, Integer> count = new HashMap<>();
        for (int f : faces(b)) count.merge(f, 1, Integer::sum);
        assertEquals(42, count.size());
        assertEquals(4, count.get(0));
        assertEquals(1, count.get(41));
        assertTrue(b.openPairs().size() > 0, "a fresh deal has a move");
    }

    @Test
    void aShuffleKeepsTheTilesAndCanBeCleared() {
        Layout layout = Layout.load("butterfly");
        Random random = new Random(5);
        for (long number = 1; number <= 10; number++) {
            Board b = Deal.deal(layout, number);
            // Play some pairs away, always the first open one.
            for (int k = 0; k < 20 && !b.openPairs().isEmpty(); k++) {
                int[] p = b.openPairs().getFirst();
                b.remove(p[0], p[1]);
            }
            List<int[]> laid = new ArrayList<>();
            Board s = Deal.shuffle(b, random, laid);
            assertEquals(b.left(), s.left());
            assertEquals(b.pairsTaken(), s.pairsTaken());
            Map<Integer, Integer> before = new HashMap<>(), after = new HashMap<>();
            for (int i = 0; i < b.size(); i++) {
                assertEquals(b.present(i), s.present(i));
                if (b.present(i)) {
                    before.merge(b.face(i), 1, Integer::sum);
                    after.merge(s.face(i), 1, Integer::sum);
                } else {
                    assertEquals(b.face(i), s.face(i), "taken tiles keep their face");
                }
            }
            assertEquals(before, after);
            assertEquals(b.left() / 2, laid.size(), "the shuffle was built backwards, not mixed at random");
            clearsBackwards(s, laid, "shuffle of #" + number);
            assertNotEquals(0, s.openPairs().size());
        }
    }
}
