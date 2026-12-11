package eu.amadeos.games.mahjong.ui.main;

import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.score.HighScores;
import eu.amadeos.gameengine.score.PlayerName;
import eu.amadeos.gameengine.score.Ranking;
import eu.amadeos.gameengine.score.Score;
import eu.amadeos.gameengine.time.GameClock;
import eu.amadeos.games.mahjong.bootstrap.MahjongModule;
import eu.amadeos.games.mahjong.domain.Board;
import eu.amadeos.games.mahjong.domain.Layout;
import eu.amadeos.games.mahjong.repository.MahjongSettings;
import eu.amadeos.games.mahjong.ui.view.BoardView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Locale;
import java.util.SplittableRandom;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** The real window with the real presenter: the mouse reaches the presenter and its answers are shown. */
class MahjongWindowTest {
    @TempDir
    Path dir;

    private MahjongWindow window;
    private MahjongPresenter presenter;
    private HighScores scores;

    @BeforeEach
    void open() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
        scores = new HighScores(dir.resolve("scores"), Ranking.LOWER_WINS);
        Messages msg = Messages.load(MahjongModule.class, MahjongModule.MESSAGES, Locale.ENGLISH);
        onEdt(() -> {
            window = new MahjongWindow(msg, scores, new PlayerName(dir, "tester"));
            presenter = new MahjongPresenter(window, msg, new MahjongSettings(dir.resolve("m.properties")),
                    scores, new SplittableRandom(3), new GameClock());
            window.bind(presenter);
            presenter.start();
            window.setVisible(true);
        });
    }

    @AfterEach
    void close() throws Exception {
        if (window != null) onEdt(window::dispose);
    }

    private static void onEdt(Runnable code) throws Exception {
        try {
            SwingUtilities.invokeAndWait(code);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) throw error;
            throw (Exception) e.getCause();
        }
    }

    private void click(int tile) throws Exception {
        onEdt(() -> {
            BoardView board = window.board();
            Rectangle2D face = board.faceOf(tile);
            int x = (int) face.getCenterX(), y = (int) face.getCenterY();
            for (int id : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED}) {
                int mask = id == MouseEvent.MOUSE_RELEASED ? 0 : InputEvent.BUTTON1_DOWN_MASK;
                board.dispatchEvent(new MouseEvent(board, id, System.currentTimeMillis(), mask, x, y, 1, false,
                        MouseEvent.BUTTON1));
            }
        });
    }

    private void waitFor(BooleanSupplier condition) throws Exception {
        long deadline = System.currentTimeMillis() + 5000;
        boolean[] done = {false};
        while (!done[0] && System.currentTimeMillis() < deadline) {
            Thread.sleep(30);
            onEdt(() -> done[0] = condition.getAsBoolean());
        }
    }

    @Test
    void clickingAMatchingPairTakesItOff() throws Exception {
        int[][] pair = new int[1][];
        onEdt(() -> pair[0] = presenter.board().openPairs().getFirst());
        click(pair[0][0]);
        click(pair[0][1]);
        onEdt(() -> {
            assertFalse(presenter.board().present(pair[0][0]));
            assertEquals("142 tiles left", window.tilesLabel().getText());
            assertTrue(window.undoItem().isEnabled());
            assertTrue(window.board().animating(), "the pair flies off");
            assertTrue(window.getTitle().endsWith("Temple"));
        });
    }

    @Test
    void theKeyboardPicksFreeTiles() throws Exception {
        // A full best-times table, so no name is asked for (that dialog would wait for a person).
        for (int i = 0; i < HighScores.SIZE; i++) scores.add("row", new Score("Pro", 0, Instant.EPOCH));
        onEdt(() -> presenter.play(Board.of(Layout.parse("row", "layer 0\n#.#\n"), 4, 4), 1));
        onEdt(() -> {
            BoardView board = window.board();
            Object right = board.getInputMap().get(KeyStroke.getKeyStroke("RIGHT"));
            Object pick = board.getInputMap().get(KeyStroke.getKeyStroke("SPACE"));
            ActionEvent e = new ActionEvent(board, ActionEvent.ACTION_PERFORMED, "");
            board.getActionMap().get(right).actionPerformed(e); // frame on the first free tile
            board.getActionMap().get(pick).actionPerformed(e);
            board.getActionMap().get(right).actionPerformed(e);
            board.getActionMap().get(pick).actionPerformed(e);
            assertTrue(presenter.board().won());
            assertTrue(board.celebrating());
        });
    }

    @Test
    void aStuckTableAsksForAWayOut() throws Exception {
        onEdt(() -> {
            window.wayOutAnswer = MahjongView.WayOut.NEW_GAME;
            presenter.play(Board.of(Layout.parse("row", "layer 0\n####\n"), 1, 5, 5, 2), 77);
        });
        waitFor(() -> presenter.number() != 77);
        onEdt(() -> {
            assertTrue(presenter.number() != 77, "a new game was dealt");
            assertEquals(4, presenter.board().left(), "on the same layout");
        });
    }
}
