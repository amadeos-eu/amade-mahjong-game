package eu.amadeos.games.mahjong.ui.main;

import com.google.inject.Inject;
import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.score.HighScores;
import eu.amadeos.gameengine.score.Score;
import eu.amadeos.gameengine.time.GameClock;
import eu.amadeos.gameengine.undo.History;
import eu.amadeos.games.mahjong.domain.Board;
import eu.amadeos.games.mahjong.domain.Deal;
import eu.amadeos.games.mahjong.domain.Layout;
import eu.amadeos.games.mahjong.repository.MahjongSettings;

import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Runs the game, without Swing: dealing by game number, picking tiles, hints, shuffling, undo and redo, the
 * clock with its penalties, and the best times. All methods run on the event dispatch thread.
 */
public final class MahjongPresenter {
    /** Seconds a hint adds to the time. */
    public static final int HINT_PENALTY = 15;
    /** Seconds a shuffle adds to the time. */
    public static final int SHUFFLE_PENALTY = 60;
    /** Game numbers run from 1 to this. */
    public static final int NUMBERS = 99_999;

    private final MahjongView view;
    private final Messages msg;
    private final MahjongSettings settings;
    private final HighScores scores;
    private final RandomGenerator random;
    private final GameClock clock;
    private final Supplier<Instant> now;
    private final History<Board> history = new History<>();
    private Layout layout;
    private long number;
    private Board board;
    private int selected = -1;
    private int[] hint;
    private int hintIndex;
    private int penalty;
    /** The cleared game was celebrated and recorded. */
    private boolean over;
    /** The player was told that no pair is left, until the table changes. */
    private boolean offered;

    @Inject
    public MahjongPresenter(MahjongView view, Messages msg, MahjongSettings settings, HighScores scores,
                            RandomGenerator random, GameClock clock) {
        this(view, msg, settings, scores, random, clock, Instant::now);
    }

    MahjongPresenter(MahjongView view, Messages msg, MahjongSettings settings, HighScores scores,
                     RandomGenerator random, GameClock clock, Supplier<Instant> now) {
        this.view = view;
        this.msg = msg;
        this.settings = settings;
        this.scores = scores;
        this.random = random;
        this.clock = clock;
        this.now = now;
    }

    /** Deals the first game on the layout played last. */
    public void start() {
        view.showOptions(settings.highlightFree(), settings.numbers());
        layout = Layout.load(settings.layout());
        newGame();
    }

    /** A new random game number on the same layout. */
    public void newGame() {
        play(layout, 1 + random.nextInt(NUMBERS));
    }

    /** The same deal again from the start. */
    public void restart() {
        play(layout, number);
    }

    /** The new-game dialog: another layout, or a game number of one's choice. */
    public void chooseGame() {
        view.askNewGame(layout.id(), number).ifPresent(choice -> {
            settings.setLayout(choice.layout());
            play(Layout.load(choice.layout()), choice.number());
        });
    }

    // --8<-- [start:click]
    /**
     * A click on a tile: a blocked tile shakes; the first free tile is selected, a second one that matches
     * takes both off, one that does not becomes the new selection; a click on the selected tile drops it.
     */
    public void click(int index) {
        if (board.won() || !board.present(index)) return;
        if (!board.free(index)) {
            view.shake(index);
            return;
        }
        if (selected == index) {
            selected = -1;
        } else if (selected >= 0 && board.canRemove(selected, index)) {
            Board before = board.copy();
            board.remove(selected, index);
            history.record(before);
            selected = -1;
            clock.start();
            view.setTicking(true);
            changed();
        } else {
            selected = index;
        }
        refresh();
    }
    // --8<-- [end:click]

    /** Shows a pair that can go off; pressed again, the next one. Every hint costs time. */
    public void hint() {
        if (board.won()) return;
        List<int[]> pairs = board.openPairs();
        if (pairs.isEmpty()) {
            offered = false;
            refresh();
            return;
        }
        hint = pairs.get(hintIndex++ % pairs.size());
        penalty += HINT_PENALTY;
        refresh();
    }

    /** Lays the tiles left in a new order that can be cleared; costs time, can be undone. */
    public void shuffle() {
        if (board.won()) return;
        Board before = board.copy();
        board = Deal.shuffle(board, new Random(random.nextLong()));
        history.record(before);
        penalty += SHUFFLE_PENALTY;
        selected = -1;
        changed();
        refresh();
    }

    // --8<-- [start:undo]
    public void undo() {
        if (board.won()) return;
        history.undo(board.copy()).ifPresent(previous -> board = previous);
        selected = -1;
        changed();
        refresh();
    }

    public void redo() {
        if (board.won()) return;
        history.redo(board.copy()).ifPresent(next -> board = next);
        selected = -1;
        changed();
        refresh();
    }
    // --8<-- [end:undo]

    /** The answer to {@link MahjongView#offerWayOut}. */
    public void wayOut(MahjongView.WayOut choice) {
        switch (choice) {
            case UNDO -> undo();
            case RESTART -> restart();
            case SHUFFLE -> shuffle();
            case NEW_GAME -> newGame();
            case NONE -> {
            }
        }
    }

    public void setHighlightFree(boolean on) {
        settings.setHighlightFree(on);
        view.showOptions(on, settings.numbers());
    }

    public void setNumbers(boolean on) {
        settings.setNumbers(on);
        view.showOptions(settings.highlightFree(), on);
    }

    /** Called by the view's timer while a game runs. */
    public void tick() {
        view.showTime(seconds());
    }

    public void showScores() {
        view.showScores(layout.id(), -1);
    }

    public void showAbout() {
        view.showAbout();
    }

    /** The time on the clock plus the penalties for hints and shuffles. */
    public int seconds() {
        return clock.seconds() + penalty;
    }

    private void play(Layout newLayout, long newNumber) {
        layout = newLayout;
        number = newNumber;
        board = Deal.deal(layout, number);
        history.clear();
        clock.reset();
        penalty = 0;
        over = false;
        selected = -1;
        changed();
        view.setTicking(false);
        refresh();
    }

    /** The table changed: the hint and the no-moves note are out of date. */
    private void changed() {
        hint = null;
        hintIndex = 0;
        offered = false;
    }

    // --8<-- [start:refresh]
    /** Shows the table and the counters; celebrates a cleared table and offers a way out of a stuck one. */
    private void refresh() {
        int open = board.openPairs().size();
        view.showBoard(board, selected, hint);
        view.showStatus(board.left(), open, number, layout.id());
        view.showUndo(history.canUndo(), history.canRedo());
        boolean justWon = board.won() && !over;
        if (justWon) {
            over = true;
            clock.stop();
            history.clear();
            view.setTicking(false);
            view.showUndo(false, false);
        }
        view.showTime(seconds());
        if (justWon) {
            view.celebrate(seconds());
            recordWin(seconds());
        } else if (!board.won() && open == 0 && !offered) {
            offered = true;
            view.offerWayOut(board.left());
        }
    }
    // --8<-- [end:refresh]

    private void recordWin(int seconds) {
        if (!scores.qualifies(layout.id(), seconds)) return;
        view.askName(msg.format("scores.won", msg.get("layout." + layout.id()), seconds)).ifPresent(name -> {
            int place = scores.add(layout.id(), new Score(name, seconds, now.get()));
            view.showScores(layout.id(), place);
        });
    }

    // ---- for tests -------------------------------------------------------------------------------

    Board board() {
        return board;
    }

    long number() {
        return number;
    }

    int selected() {
        return selected;
    }

    /** Puts a prepared board on the table, as if it had just been dealt. */
    void play(Board prepared, long newNumber) {
        play(prepared.layout(), newNumber);
        board = prepared;
        refresh();
    }
}
