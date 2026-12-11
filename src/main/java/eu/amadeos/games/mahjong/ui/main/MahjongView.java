package eu.amadeos.games.mahjong.ui.main;

import eu.amadeos.games.mahjong.domain.Board;

import java.util.Optional;

// --8<-- [start:view]
/** What {@link MahjongPresenter} needs from the window; tests replace it. */
public interface MahjongView {
    /** What the player may do when no pair is left. */
    enum WayOut { UNDO, RESTART, SHUFFLE, NEW_GAME, NONE }

    /** A layout and a game number from the new-game dialog. */
    record NewGame(String layout, long number) {
    }

    /**
     * Shows the table after a change, with the selected tile (-1 for none) and the hinted pair (null for
     * none). Tiles that went off fly away, tiles that came back (undo) fade in. The view only reads the board.
     */
    void showBoard(Board board, int selected, int[] hint);

    /** Status line: tiles left, open pairs, the game number and the layout's id. */
    void showStatus(int tilesLeft, int openPairs, long number, String layout);

    void showTime(int seconds);

    void showUndo(boolean canUndo, boolean canRedo);

    void showOptions(boolean highlightFree, boolean numbers);

    /** A blocked tile was clicked: it shakes briefly. */
    void shake(int index);

    /** Starts or stops the timer that calls {@link MahjongPresenter#tick()}. */
    void setTicking(boolean ticking);

    /** The table is clear. */
    void celebrate(int seconds);

    /**
     * No pair can go off: the window asks what to do, a moment later so the last pair is seen leaving, and
     * answers with {@link MahjongPresenter#wayOut}.
     */
    void offerWayOut(int tilesLeft);

    /** The new-game dialog, with the current layout and game number; empty if cancelled. */
    Optional<NewGame> askNewGame(String layout, long number);

    /** Asks for the player's name after a best time; empty if cancelled. */
    Optional<String> askName(String message);

    /** Shows the best times, the table of {@code layout} first; {@code highlight} -1 for no new entry. */
    void showScores(String layout, int highlight);

    void showAbout();
}
// --8<-- [end:view]
