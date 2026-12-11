package eu.amadeos.games.mahjong.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A game on the table: the layout, the face of every place and which tiles are still there. Without any
 * user interface; {@link #copy()} for undo.
 */
public final class Board {
    private final Layout layout;
    private final int[] faces;
    private final boolean[] present;
    private int pairsTaken;

    Board(Layout layout, int[] faces, boolean[] present) {
        if (faces.length != layout.size() || present.length != layout.size()) {
            throw new IllegalArgumentException("faces and places differ");
        }
        this.layout = layout;
        this.faces = faces;
        this.present = present;
    }

    /** A full table with the given faces, one per place of the layout (for tests and saved games). */
    public static Board of(Layout layout, int... faces) {
        boolean[] present = new boolean[layout.size()];
        Arrays.fill(present, true);
        return new Board(layout, faces.clone(), present);
    }

    public Layout layout() {
        return layout;
    }

    public int size() {
        return faces.length;
    }

    public int face(int index) {
        return faces[index];
    }

    public boolean present(int index) {
        return present[index];
    }

    public int left() {
        int n = 0;
        for (boolean p : present) if (p) n++;
        return n;
    }

    public boolean won() {
        return left() == 0;
    }

    /** Pairs taken off since the deal; undo restores the count with the tiles. */
    public int pairsTaken() {
        return pairsTaken;
    }

    // --8<-- [start:free]
    /** A tile is free if no tile lies on it and its left or its right side is open. */
    public boolean free(int index) {
        if (!present[index]) return false;
        return !any(layout.above[index]) && !(any(layout.left[index]) && any(layout.right[index]));
    }

    private boolean any(int[] places) {
        for (int p : places) if (present[p]) return true;
        return false;
    }
    // --8<-- [end:free]

    /** True if the two tiles may go off together: both free, different places, matching faces. */
    public boolean canRemove(int a, int b) {
        return a != b && free(a) && free(b) && Tiles.matches(faces[a], faces[b]);
    }

    /** Takes the pair off if it may go; false otherwise. */
    public boolean remove(int a, int b) {
        if (!canRemove(a, b)) return false;
        present[a] = false;
        present[b] = false;
        pairsTaken++;
        return true;
    }

    /** Every pair that could go off now, each as two place indices, lower first. */
    public List<int[]> openPairs() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < faces.length; i++) if (free(i)) free.add(i);
        List<int[]> pairs = new ArrayList<>();
        for (int a = 0; a < free.size(); a++) {
            for (int b = a + 1; b < free.size(); b++) {
                if (Tiles.matches(faces[free.get(a)], faces[free.get(b)])) pairs.add(new int[]{free.get(a), free.get(b)});
            }
        }
        return pairs;
    }

    public Board copy() {
        Board c = new Board(layout, faces.clone(), present.clone());
        c.pairsTaken = pairsTaken;
        return c;
    }

    // ---- for the deal ----------------------------------------------------------------------------

    boolean[] presentArray() {
        return present;
    }

    int[] faceArray() {
        return faces;
    }

    /** A board with new faces on the tiles still there, the same tiles taken. */
    Board withFaces(int[] newFaces) {
        Board c = new Board(layout, newFaces, present.clone());
        c.pairsTaken = pairsTaken;
        return c;
    }
}
