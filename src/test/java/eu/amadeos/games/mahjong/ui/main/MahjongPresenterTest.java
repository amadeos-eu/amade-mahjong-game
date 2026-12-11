package eu.amadeos.games.mahjong.ui.main;

import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.score.HighScores;
import eu.amadeos.gameengine.score.Ranking;
import eu.amadeos.gameengine.time.GameClock;
import eu.amadeos.games.mahjong.bootstrap.MahjongModule;
import eu.amadeos.games.mahjong.domain.Board;
import eu.amadeos.games.mahjong.domain.Layout;
import eu.amadeos.games.mahjong.repository.MahjongSettings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MahjongPresenterTest {
    /** Four tiles in a row: 0 and 3 are free, 1 and 2 are blocked until a neighbour goes. */
    private static final Layout ROW = Layout.parse("row", "layer 0\n####\n");

    @TempDir
    Path dir;

    private final FakeView view = new FakeView();
    private final AtomicLong nanos = new AtomicLong();
    private MahjongSettings settings;
    private HighScores scores;
    private MahjongPresenter presenter;

    @BeforeEach
    void setUp() {
        settings = new MahjongSettings(dir.resolve("m.properties"));
        scores = new HighScores(dir.resolve("scores"), Ranking.LOWER_WINS);
        Messages msg = Messages.load(MahjongModule.class, MahjongModule.MESSAGES, Locale.ENGLISH);
        presenter = new MahjongPresenter(view, msg, settings, scores, new SplittableRandom(1),
                new GameClock(nanos::get), () -> Instant.EPOCH);
        presenter.start();
    }

    private int[] firstOpenPair() {
        return presenter.board().openPairs().getFirst();
    }

    @Test
    void startsOnTheSavedLayoutWithAFullTable() {
        assertEquals("temple", view.layout);
        assertEquals(144, view.tilesLeft);
        assertTrue(view.openPairs > 0);
        assertTrue(view.numbers);
        assertFalse(view.canUndo);
        assertFalse(view.ticking, "the clock waits for the first pair");
    }

    @Test
    void twoMatchingFreeTilesGoOff() {
        int[] pair = firstOpenPair();
        presenter.click(pair[0]);
        assertEquals(pair[0], view.selected);
        presenter.click(pair[1]);
        assertEquals(-1, view.selected);
        assertEquals(142, view.tilesLeft);
        assertFalse(presenter.board().present(pair[0]));
        assertTrue(view.canUndo);
        assertTrue(view.ticking);
    }

    @Test
    void aBlockedTileShakesAndASecondClickDropsTheSelection() {
        Board b = presenter.board();
        int blocked = -1;
        for (int i = 0; i < b.size() && blocked < 0; i++) if (!b.free(i)) blocked = i;
        presenter.click(blocked);
        assertEquals(List.of(blocked), view.shaken);
        assertEquals(-1, view.selected);
        int free = firstOpenPair()[0];
        presenter.click(free);
        presenter.click(free);
        assertEquals(-1, view.selected);
    }

    @Test
    void aTileThatDoesNotMatchBecomesTheNewSelection() {
        presenter.play(Board.of(ROW, 1, 2, 2, 3), 7);
        presenter.click(0);
        presenter.click(3);
        assertEquals(3, view.selected);
        assertEquals(4, view.tilesLeft);
    }

    @Test
    void undoAndRedoBringThePairBackAndTakeItAgain() {
        int[] pair = firstOpenPair();
        presenter.click(pair[0]);
        presenter.click(pair[1]);
        presenter.undo();
        assertEquals(144, view.tilesLeft);
        assertTrue(view.canRedo);
        presenter.redo();
        assertEquals(142, view.tilesLeft);
    }

    @Test
    void hintsShowOpenPairsInTurnAndCostTime() {
        presenter.hint();
        int[] first = view.hint;
        assertNotNull(first);
        assertTrue(presenter.board().canRemove(first[0], first[1]));
        assertEquals(MahjongPresenter.HINT_PENALTY, view.seconds);
        presenter.hint();
        if (presenter.board().openPairs().size() > 1) assertFalse(java.util.Arrays.equals(first, view.hint));
        assertEquals(2 * MahjongPresenter.HINT_PENALTY, view.seconds);
        presenter.click(view.hint[0]);
        presenter.click(view.hint[1]);
        assertNull(view.hint, "a move clears the hint");
    }

    @Test
    void shufflingCostsTimeAndCanBeUndone() {
        int[] before = new int[144];
        for (int i = 0; i < 144; i++) before[i] = presenter.board().face(i);
        presenter.shuffle();
        assertEquals(MahjongPresenter.SHUFFLE_PENALTY, view.seconds);
        assertEquals(144, view.tilesLeft);
        assertTrue(view.canUndo);
        presenter.undo();
        int[] after = new int[144];
        for (int i = 0; i < 144; i++) after[i] = presenter.board().face(i);
        assertArrayEquals(before, after);
    }

    @Test
    void restartDealsTheSameGameAgain() {
        long number = view.number;
        int face = presenter.board().face(0);
        int[] pair = firstOpenPair();
        presenter.click(pair[0]);
        presenter.click(pair[1]);
        presenter.restart();
        assertEquals(number, view.number);
        assertEquals(144, view.tilesLeft);
        assertEquals(face, presenter.board().face(0));
        assertFalse(view.canUndo);
    }

    @Test
    void theNewGameDialogChoosesLayoutAndNumber() {
        view.newGameAnswer = Optional.of(new MahjongView.NewGame("teahouse", 42));
        presenter.chooseGame();
        assertEquals("teahouse", view.layout);
        assertEquals(42, view.number);
        assertEquals(72, view.tilesLeft);
        assertEquals("teahouse", settings.layout());
    }

    @Test
    void aStuckTableOffersAWayOutOnce() {
        // 0 and 3 do not match; 1 and 2 match but are blocked.
        presenter.play(Board.of(ROW, 1, 5, 5, 2), 3);
        assertEquals(List.of(4), view.wayOutOffers);
        presenter.click(0);
        assertEquals(1, view.wayOutOffers.size(), "asked only once for the same table");
        presenter.wayOut(MahjongView.WayOut.SHUFFLE);
        assertEquals(MahjongPresenter.SHUFFLE_PENALTY, view.seconds);
        assertTrue(view.openPairs > 0 || view.wayOutOffers.size() == 2);
    }

    @Test
    void aClearedTableIsCelebratedAndTheBestTimeKept() {
        view.nameAnswer = Optional.of("Ralf");
        presenter.play(Board.of(ROW, 1, 2, 2, 1), 11);
        presenter.click(0);
        presenter.click(3);
        nanos.addAndGet(41_500_000_000L); // a started second counts: 42
        presenter.click(1);
        presenter.click(2);
        assertEquals(42, view.celebrated);
        assertFalse(view.ticking);
        assertEquals(1, view.askedNames.size());
        // The test layout has no name in the texts; the real ones do.
        assertEquals("You cleared \"!layout.row!\" in 42 seconds.", view.askedNames.getFirst());
        assertEquals("row", view.scoresShown);
        assertEquals(0, view.scoresHighlight);
        assertEquals(42, scores.list("row").getFirst().value());
    }

    @Test
    void viewOptionsAreSaved() {
        presenter.setHighlightFree(true);
        presenter.setNumbers(false);
        assertTrue(view.highlightFree);
        assertFalse(view.numbers);
        assertTrue(settings.highlightFree());
        assertFalse(settings.numbers());
    }
}
