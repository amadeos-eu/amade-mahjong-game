package eu.amadeos.games.mahjong.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/**
 * Deals that can always be cleared. A deal is built backwards: the empty places are filled two at a time,
 * and both tiles of a pair must be free at the moment they are laid. Taking the pairs off in the reverse
 * order then clears the table, so at least one way through exists.
 *
 * <p>The danger is a dead end while filling: a place between two tiles of its row is never free, so it
 * could never be filled. That is why a row grows only at its ends: a place may be filled if its segment
 * (the places joined side by side) is still empty, or if it lies next to a tile already there.
 */
public final class Deal {
    /** Attempts with the row rule before it is dropped; dropping it only matters for odd shuffles. */
    private static final int ATTEMPTS = 200;

    private Deal() {
    }

    // --8<-- [start:deal]
    /** The deal with game number {@code number}: the same number always gives the same table. */
    public static Board deal(Layout layout, long number) {
        return deal(layout, number, new ArrayList<>());
    }

    /** The deal, and in {@code laid} the pairs in the order they were laid (for tests). */
    static Board deal(Layout layout, long number, List<int[]> laid) {
        Random random = new Random(number);
        boolean[] all = new boolean[layout.size()];
        Arrays.fill(all, true);
        for (int attempt = 0; ; attempt++) {
            laid.clear();
            List<int[]> pairs = Tiles.pairs(layout.size(), random);
            int[] faces = fill(layout, all, pairs, random, attempt < ATTEMPTS, laid);
            if (faces != null) return Board.of(layout, faces);
        }
    }

    /**
     * Fills the places in {@code places} with the face pairs, each pair free when it is laid. Returns the
     * faces by place, or null if this attempt ran into a dead end.
     */
    static int[] fill(Layout layout, boolean[] places, List<int[]> pairs, Random random, boolean rowRule,
                      List<int[]> laid) {
        int n = layout.size();
        int[] faces = new int[n];
        Board board = new Board(layout, faces, new boolean[n]);
        boolean[] filled = board.presentArray();
        for (int[] pair : pairs) {
            int[] got = place(layout, places, board, filled, random, rowRule);
            if (got == null) return null;
            laid.add(got);
            faces[got[0]] = pair[0];
            faces[got[1]] = pair[1];
        }
        return faces;
    }

    /** Lays two tiles so that both are free afterwards; null if no two places allow it. */
    private static int[] place(Layout layout, boolean[] places, Board board, boolean[] laid, Random random,
                               boolean rowRule) {
        List<Integer> first = open(layout, places, laid, rowRule);
        Collections.shuffle(first, random);
        for (int a : first) {
            laid[a] = true;
            if (board.free(a)) {
                List<Integer> second = open(layout, places, laid, rowRule);
                Collections.shuffle(second, random);
                for (int b : second) {
                    laid[b] = true;
                    if (board.free(a) && board.free(b)) return new int[]{a, b};
                    laid[b] = false;
                }
            }
            laid[a] = false;
        }
        return null;
    }
    // --8<-- [end:deal]

    /** The places that may be filled now: empty, lying on filled places, and (with the row rule) no gap. */
    private static List<Integer> open(Layout layout, boolean[] places, boolean[] laid, boolean rowRule) {
        List<Integer> open = new ArrayList<>();
        boolean[] segmentStarted = new boolean[laid.length];
        for (int i = 0; i < laid.length; i++) if (laid[i]) segmentStarted[layout.segment[i]] = true;
        for (int i = 0; i < laid.length; i++) {
            if (!places[i] || laid[i] || !supported(layout, laid, i)) continue;
            if (rowRule && segmentStarted[layout.segment[i]] && !any(laid, layout.left[i]) && !any(laid, layout.right[i])) {
                continue;
            }
            open.add(i);
        }
        return open;
    }

    private static boolean supported(Layout layout, boolean[] laid, int i) {
        if (layout.place(i).layer() == 0) return true;
        for (int[] cell : layout.below[i]) if (!any(laid, cell)) return false;
        return true;
    }

    private static boolean any(boolean[] laid, int[] places) {
        for (int p : places) if (laid[p]) return true;
        return false;
    }

    // --8<-- [start:shuffle]
    /**
     * The tiles still on the table, laid again in a new order that can be cleared. The same tiles stay
     * taken; the faces left are paired up (same face, or flower with flower, season with season) and dealt
     * backwards onto the places left, like a new game.
     */
    public static Board shuffle(Board board, Random random) {
        return shuffle(board, random, new ArrayList<>());
    }

    /** The shuffle, and in {@code laid} the pairs in the order they were laid (for tests). */
    static Board shuffle(Board board, Random random, List<int[]> laid) {
        Layout layout = board.layout();
        boolean[] places = board.presentArray().clone();
        Map<Integer, List<Integer>> groups = new TreeMap<>();
        for (int i = 0; i < board.size(); i++) {
            if (places[i]) groups.computeIfAbsent(Tiles.group(board.face(i)), g -> new ArrayList<>()).add(board.face(i));
        }
        List<int[]> pairs = new ArrayList<>();
        for (List<Integer> faces : groups.values()) {
            for (int k = 0; k + 1 < faces.size(); k += 2) pairs.add(new int[]{faces.get(k), faces.get(k + 1)});
        }
        for (int attempt = 0; attempt < 2 * ATTEMPTS; attempt++) {
            Collections.shuffle(pairs, random);
            laid.clear();
            int[] faces = fill(layout, places, pairs, random, attempt < ATTEMPTS, laid);
            if (faces != null) {
                for (int i = 0; i < faces.length; i++) if (!places[i]) faces[i] = board.face(i);
                return board.withFaces(faces);
            }
        }
        // Not seen in practice: keep the tiles, mixed at random.
        laid.clear();
        List<Integer> faces = new ArrayList<>();
        for (int[] p : pairs) {
            faces.add(p[0]);
            faces.add(p[1]);
        }
        Collections.shuffle(faces, random);
        int[] mixed = board.faceArray().clone();
        int k = 0;
        for (int i = 0; i < mixed.length; i++) if (places[i]) mixed[i] = faces.get(k++);
        return board.withFaces(mixed);
    }
    // --8<-- [end:shuffle]
}
