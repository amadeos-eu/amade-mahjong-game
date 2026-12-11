package eu.amadeos.games.mahjong.domain;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TilesTest {
    @Test
    void suitsAndRanks() {
        assertEquals(Tiles.Suit.DOTS, Tiles.suit(0));
        assertEquals(9, Tiles.rank(8));
        assertEquals(Tiles.Suit.BAMBOO, Tiles.suit(9));
        assertEquals(1, Tiles.rank(9));
        assertEquals(Tiles.Suit.CHARACTERS, Tiles.suit(26));
        assertEquals(Tiles.Suit.WINDS, Tiles.suit(30));
        assertEquals(4, Tiles.rank(30));
        assertEquals(Tiles.Suit.DRAGONS, Tiles.suit(33));
        assertEquals(3, Tiles.rank(33));
        assertEquals(Tiles.Suit.FLOWERS, Tiles.suit(34));
        assertEquals(Tiles.Suit.SEASONS, Tiles.suit(41));
        assertEquals(4, Tiles.rank(41));
    }

    @Test
    void sameFacesMatchAndFlowersAndSeasonsAmongThemselves() {
        assertTrue(Tiles.matches(5, 5));
        assertFalse(Tiles.matches(5, 6));
        assertTrue(Tiles.matches(34, 37));
        assertTrue(Tiles.matches(38, 40));
        assertFalse(Tiles.matches(37, 38));
        assertFalse(Tiles.matches(33, 34));
    }

    @Test
    void theFullSetHas144Tiles() {
        List<int[]> pairs = Tiles.pairs(144, new Random(1));
        assertEquals(72, pairs.size());
        Map<Integer, Integer> count = new HashMap<>();
        for (int[] p : pairs) {
            assertTrue(Tiles.matches(p[0], p[1]));
            count.merge(p[0], 1, Integer::sum);
            count.merge(p[1], 1, Integer::sum);
        }
        for (int face = 0; face < Tiles.FIRST_FLOWER; face++) assertEquals(4, count.get(face), "face " + face);
        for (int face = Tiles.FIRST_FLOWER; face < Tiles.FACES; face++) assertEquals(1, count.get(face), "face " + face);
    }

    @Test
    void aSmallerLayoutGetsWholeKindsWithoutFlowers() {
        List<int[]> pairs = Tiles.pairs(72, new Random(2));
        Map<Integer, Integer> count = new HashMap<>();
        for (int[] p : pairs) count.merge(p[0], 2, Integer::sum);
        assertEquals(18, count.size());
        count.forEach((face, n) -> {
            assertEquals(4, n);
            assertTrue(face < Tiles.FIRST_FLOWER);
        });
        assertThrows(IllegalArgumentException.class, () -> Tiles.pairs(7, new Random()));
    }
}
