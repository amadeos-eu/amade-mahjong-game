package eu.amadeos.games.mahjong.domain;

/**
 * Where a tile lies: column and row in half tiles, so a tile covers columns {@code column} and
 * {@code column + 1} and rows {@code row} and {@code row + 1}; layer 0 is the table.
 */
public record Place(int column, int row, int layer) {
    /** True if the two tiles would cover a common spot, seen from above. */
    public boolean overlaps(Place other) {
        return Math.abs(other.column - column) < 2 && Math.abs(other.row - row) < 2;
    }
}
