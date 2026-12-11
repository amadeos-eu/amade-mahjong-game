package eu.amadeos.games.mahjong.domain;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * The shape of a game: where the tiles lie, read from a small text file (see {@code layouts/README.md}).
 * It also knows, for every place, which places lie on it, beside it and under it, so the rules can ask
 * quickly whether a tile is free.
 */
public final class Layout {
    /** The layouts that come with the game, in the order of the new-game dialog. */
    public static final List<String> IDS = List.of("temple", "pyramid", "butterfly", "bridge", "fortress", "teahouse");

    public enum Level { EASY, MEDIUM, HARD, CLASSIC, QUICK }

    private final String id;
    private final Level level;
    private final List<Place> places;
    final int[][] above;
    final int[][] left;
    final int[][] right;
    /** For each of the four half cells under a tile, the places of the layer below that cover it. */
    final int[][][] below;
    /** Places joined side by side form a segment; a deal fills a segment without gaps. */
    final int[] segment;
    /** The paint order: by layer, then row, then column, so tiles in front cover the edges behind them. */
    private final int[] order;

    private Layout(String id, Level level, List<Place> places) {
        this.id = id;
        this.level = level;
        this.places = List.copyOf(places);
        int n = places.size();
        above = new int[n][];
        left = new int[n][];
        right = new int[n][];
        below = new int[n][4][];
        for (int i = 0; i < n; i++) {
            Place p = places.get(i);
            List<Integer> a = new ArrayList<>(), l = new ArrayList<>(), r = new ArrayList<>();
            List<List<Integer>> cells = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            for (int j = 0; j < n; j++) {
                if (j == i) continue;
                Place o = places.get(j);
                if (o.layer() == p.layer() + 1 && p.overlaps(o)) a.add(j);
                if (o.layer() == p.layer() && Math.abs(o.row() - p.row()) < 2) {
                    if (o.column() == p.column() - 2) l.add(j);
                    if (o.column() == p.column() + 2) r.add(j);
                    if (p.overlaps(o)) throw new IllegalArgumentException(id + ": two tiles at " + p + " and " + o);
                }
                if (o.layer() == p.layer() - 1) {
                    for (int k = 0; k < 4; k++) {
                        int dc = p.column() + k % 2 - o.column();
                        int dr = p.row() + k / 2 - o.row();
                        if (dc >= 0 && dc < 2 && dr >= 0 && dr < 2) cells.get(k).add(j);
                    }
                }
            }
            above[i] = ints(a);
            left[i] = ints(l);
            right[i] = ints(r);
            for (int k = 0; k < 4; k++) {
                below[i][k] = ints(cells.get(k));
                if (p.layer() > 0 && below[i][k].length == 0) {
                    throw new IllegalArgumentException(id + ": tile at " + p + " does not lie on the layer below");
                }
            }
        }
        segment = new int[n];
        Arrays.fill(segment, -1);
        for (int i = 0; i < n; i++) {
            if (segment[i] >= 0) continue;
            Deque<Integer> todo = new ArrayDeque<>(List.of(i));
            segment[i] = i;
            while (!todo.isEmpty()) {
                int k = todo.pop();
                for (int[] side : new int[][]{left[k], right[k]}) {
                    for (int j : side) {
                        if (segment[j] < 0) {
                            segment[j] = i;
                            todo.push(j);
                        }
                    }
                }
            }
        }
        Integer[] sorted = new Integer[n];
        for (int i = 0; i < n; i++) sorted[i] = i;
        Arrays.sort(sorted, (x, y) -> {
            Place a = places.get(x), b = places.get(y);
            if (a.layer() != b.layer()) return Integer.compare(a.layer(), b.layer());
            if (a.row() != b.row()) return Integer.compare(a.row(), b.row());
            return Integer.compare(a.column(), b.column());
        });
        order = new int[n];
        for (int i = 0; i < n; i++) order[i] = sorted[i];
    }

    private static int[] ints(List<Integer> list) {
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    // --8<-- [start:parse]
    /**
     * Reads a layout: {@code level NAME}, then {@code layer Z [DC DR]} followed by rows of {@code #} (a tile)
     * and {@code .} (none). DC and DR shift the layer by half tiles. Lines starting with {@code #} and a space,
     * and empty lines, are comments.
     */
    public static Layout parse(String id, String text) {
        List<Place> places = new ArrayList<>();
        Level level = Level.MEDIUM;
        int layer = -1, dc = 0, dr = 0, row = 0;
        for (String raw : text.split("\n")) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("# ")) continue;
            String[] words = line.split("\\s+");
            if (words[0].equals("level")) {
                level = Level.valueOf(words[1].toUpperCase(Locale.ROOT));
            } else if (words[0].equals("layer")) {
                layer = Integer.parseInt(words[1]);
                dc = words.length > 2 ? Integer.parseInt(words[2]) : 0;
                dr = words.length > 3 ? Integer.parseInt(words[3]) : 0;
                row = 0;
            } else {
                if (layer < 0) throw new IllegalArgumentException(id + ": row before the first layer");
                for (int c = 0; c < line.length(); c++) {
                    if (line.charAt(c) == '#') places.add(new Place(2 * c + dc, 2 * row + dr, layer));
                }
                row++;
            }
        }
        if (places.isEmpty() || places.size() % 2 != 0) {
            throw new IllegalArgumentException(id + ": needs an even number of tiles, has " + places.size());
        }
        return new Layout(id, level, places);
    }
    // --8<-- [end:parse]

    /** One of {@link #IDS}, from the game's resources. */
    public static Layout load(String id) {
        try (InputStream in = Layout.class.getResourceAsStream("/eu/amadeos/games/mahjong/layouts/" + id + ".txt")) {
            if (in == null) throw new IllegalArgumentException("no layout " + id);
            return parse(id, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String id() {
        return id;
    }

    public Level level() {
        return level;
    }

    public int size() {
        return places.size();
    }

    public Place place(int index) {
        return places.get(index);
    }

    public List<Place> places() {
        return places;
    }

    /** Tile indices from the bottom layer up, back to front: the order to paint them. */
    public int[] paintOrder() {
        return order.clone();
    }

    /** Columns in half tiles, from 0 to the right edge of the rightmost tile. */
    public int columns() {
        return places.stream().mapToInt(p -> p.column() + 2).max().orElse(0);
    }

    public int rows() {
        return places.stream().mapToInt(p -> p.row() + 2).max().orElse(0);
    }

    public int layers() {
        return places.stream().mapToInt(p -> p.layer() + 1).max().orElse(0);
    }

    /** The places directly on top of a place (unmodifiable view for tests and the view). */
    public List<Integer> above(int index) {
        return Collections.unmodifiableList(Arrays.stream(above[index]).boxed().toList());
    }
}
