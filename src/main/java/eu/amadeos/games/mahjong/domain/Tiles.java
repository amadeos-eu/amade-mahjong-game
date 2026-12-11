package eu.amadeos.games.mahjong.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The 42 faces of the tile set as numbers: 0-8 dots 1-9, 9-17 bamboo 1-9, 18-26 characters 1-9, 27-30 the
 * winds east, south, west and north, 31-33 the red, green and white dragon, 34-37 the four flowers and
 * 38-41 the four seasons. The full set has each of the first 34 faces four times and every flower and season
 * once: 144 tiles.
 */
public final class Tiles {
    public static final int FACES = 42;
    public static final int FULL_SET = 144;
    public static final int FIRST_WIND = 27;
    public static final int FIRST_DRAGON = 31;
    public static final int FIRST_FLOWER = 34;
    public static final int FIRST_SEASON = 38;

    public enum Suit { DOTS, BAMBOO, CHARACTERS, WINDS, DRAGONS, FLOWERS, SEASONS }

    private Tiles() {
    }

    public static Suit suit(int face) {
        if (face < 9) return Suit.DOTS;
        if (face < 18) return Suit.BAMBOO;
        if (face < FIRST_WIND) return Suit.CHARACTERS;
        if (face < FIRST_DRAGON) return Suit.WINDS;
        if (face < FIRST_FLOWER) return Suit.DRAGONS;
        if (face < FIRST_SEASON) return Suit.FLOWERS;
        return Suit.SEASONS;
    }

    /** 1-9 for the three suits, 1-4 for winds, flowers and seasons, 1-3 for dragons. */
    public static int rank(int face) {
        return switch (suit(face)) {
            case DOTS, BAMBOO, CHARACTERS -> face % 9 + 1;
            case WINDS -> face - FIRST_WIND + 1;
            case DRAGONS -> face - FIRST_DRAGON + 1;
            case FLOWERS -> face - FIRST_FLOWER + 1;
            case SEASONS -> face - FIRST_SEASON + 1;
        };
    }

    // --8<-- [start:matches]
    /** Two tiles go off together if they show the same face, or are both flowers, or both seasons. */
    public static boolean matches(int a, int b) {
        return group(a) == group(b);
    }

    /** Faces that match each other share a group: the face itself, or the first flower or season. */
    public static int group(int face) {
        return switch (suit(face)) {
            case FLOWERS -> FIRST_FLOWER;
            case SEASONS -> FIRST_SEASON;
            default -> face;
        };
    }
    // --8<-- [end:matches]

    /**
     * The faces for a deal of {@code tiles} tiles, as matching pairs in random order. 144 tiles are the full
     * set; a smaller layout gets every face of randomly chosen kinds four times (flowers and seasons only in
     * the full set).
     */
    public static List<int[]> pairs(int tiles, Random random) {
        if (tiles % 2 != 0) throw new IllegalArgumentException("odd number of tiles: " + tiles);
        List<int[]> pairs = new ArrayList<>();
        if (tiles == FULL_SET) {
            for (int face = 0; face < FIRST_FLOWER; face++) {
                pairs.add(new int[]{face, face});
                pairs.add(new int[]{face, face});
            }
            for (int first : new int[]{FIRST_FLOWER, FIRST_SEASON}) {
                pairs.add(new int[]{first, first + 1});
                pairs.add(new int[]{first + 2, first + 3});
            }
        } else {
            if (tiles > FULL_SET) throw new IllegalArgumentException("more tiles than a set has: " + tiles);
            List<Integer> kinds = new ArrayList<>();
            for (int face = 0; face < FIRST_FLOWER; face++) kinds.add(face);
            Collections.shuffle(kinds, random);
            for (int i = 0; i < tiles / 2; i++) {
                int face = kinds.get(i / 2);
                pairs.add(new int[]{face, face});
            }
        }
        Collections.shuffle(pairs, random);
        return pairs;
    }
}
