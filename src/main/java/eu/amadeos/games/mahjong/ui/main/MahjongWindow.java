package eu.amadeos.games.mahjong.ui.main;

import com.google.inject.Inject;
import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.commons.i18n.Mnemonics;
import eu.amadeos.commons.swing.AmadeUI;
import eu.amadeos.commons.swing.EdtExecutor;
import eu.amadeos.gameengine.score.HighScores;
import eu.amadeos.gameengine.score.PlayerName;
import eu.amadeos.gameengine.score.Score;
import eu.amadeos.gameengine.swing.GameMenus;
import eu.amadeos.gameengine.swing.GameTexts;
import eu.amadeos.gameengine.swing.HighScoreDialog;
import eu.amadeos.games.mahjong.bootstrap.AmadeMahjongApplication;
import eu.amadeos.games.mahjong.domain.Board;
import eu.amadeos.games.mahjong.domain.Layout;
import eu.amadeos.games.mahjong.ui.view.BoardView;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Optional;

/**
 * The game window: the table, a status line and the menu. It only shows what {@link MahjongPresenter}
 * tells it and passes menu commands and clicks on tiles on.
 */
public final class MahjongWindow extends JFrame implements MahjongView {
    /** How often the clock is redrawn while a game runs. */
    private static final int TICK = 250;
    /** Pause before the no-moves question, so the last pair is seen leaving. */
    private static final int WAY_OUT_DELAY = 450;

    private final Messages msg;
    private final GameMenus menus = new GameMenus(GameTexts.load());
    private final HighScores scores;
    private final PlayerName playerName;
    private final BoardView board;
    private final JLabel tilesLabel = new JLabel();
    private final JLabel pairsLabel = new JLabel();
    private final JLabel timeLabel = new JLabel();
    private final JLabel gameLabel = new JLabel();
    private final JMenuItem undoItem;
    private final JMenuItem redoItem;
    private final JCheckBoxMenuItem highlightItem;
    private final JCheckBoxMenuItem numbersItem;
    private final Timer ticker;
    private MahjongPresenter presenter;
    /** Answers the no-moves question in tests instead of a dialog; null in the game. */
    WayOut wayOutAnswer;

    @Inject
    public MahjongWindow(Messages msg, HighScores scores, PlayerName playerName) {
        super(msg.get("window.title"));
        EdtExecutor.requireEdt();
        this.msg = msg;
        this.scores = scores;
        this.playerName = playerName;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        java.net.URL icon = getClass().getResource("/icons/amade-mahjong-game.png");
        if (icon != null) setIconImage(new ImageIcon(icon).getImage());

        board = new BoardView(tileWidth(), index -> presenter.click(index));
        tilesLabel.setName("tiles");
        pairsLabel.setName("pairs");
        timeLabel.setName("time");
        gameLabel.setName("game");
        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 2));
        status.setBorder(AmadeUI.sunken());
        status.add(tilesLabel);
        status.add(pairsLabel);
        status.add(timeLabel);
        status.add(gameLabel);
        JPanel content = new JPanel(new BorderLayout());
        content.add(board, BorderLayout.CENTER);
        content.add(status, BorderLayout.SOUTH);
        setContentPane(content);

        undoItem = menus.undo(() -> presenter.undo());
        redoItem = menus.redo(() -> presenter.redo());
        highlightItem = check("menu.view.free", "view-free", on -> presenter.setHighlightFree(on));
        numbersItem = check("menu.view.numbers", "view-numbers", on -> presenter.setNumbers(on));
        setJMenuBar(menuBar());

        ticker = new Timer(TICK, e -> presenter.tick());
        // The first layout gives the window its size; the tiles then grow and shrink with it.
        board.showBoard(eu.amadeos.games.mahjong.domain.Deal.deal(Layout.load(Layout.IDS.getFirst()), 1), -1, null);
        pack();
        setMinimumSize(new java.awt.Dimension(getWidth() / 2, getHeight() / 2));
    }

    /** Connects the window with the presenter; call once before {@link MahjongPresenter#start()}. */
    public void bind(MahjongPresenter presenter) {
        this.presenter = presenter;
    }

    /** About 4.4 times the text size, so the tiles grow with the font on large screens. */
    static int tileWidth() {
        java.awt.Font font = UIManager.getFont("Label.font");
        int size = font == null ? 12 : font.getSize();
        return Math.max(44, Math.round(size * 4.4f));
    }

    private JCheckBoxMenuItem check(String key, String name, java.util.function.Consumer<Boolean> action) {
        JCheckBoxMenuItem item = Mnemonics.apply(new JCheckBoxMenuItem(), msg.get(key));
        item.setName(name);
        item.addActionListener(e -> action.accept(item.isSelected()));
        return item;
    }

    private JMenuItem item(String key, String name, KeyStroke accelerator, Runnable action) {
        JMenuItem item = Mnemonics.apply(new JMenuItem(), msg.get(key));
        item.setName(name);
        if (accelerator != null) item.setAccelerator(accelerator);
        item.addActionListener(e -> action.run());
        return item;
    }

    private JMenuBar menuBar() {
        JMenu game = menus.game();
        game.add(menus.newGame(() -> presenter.newGame()));
        game.add(item("menu.game.restart", "game-restart", null, () -> presenter.restart()));
        game.add(item("menu.game.layout", "game-layout",
                KeyStroke.getKeyStroke(KeyEvent.VK_L, java.awt.event.InputEvent.CTRL_DOWN_MASK), () -> presenter.chooseGame()));
        game.addSeparator();
        game.add(undoItem);
        game.add(redoItem);
        game.add(item("menu.game.hint", "game-hint", KeyStroke.getKeyStroke(KeyEvent.VK_H, 0), () -> presenter.hint()));
        game.add(item("menu.game.shuffle", "game-shuffle", null, () -> presenter.shuffle()));
        game.addSeparator();
        game.add(menus.highScores(() -> presenter.showScores()));
        game.addSeparator();
        game.add(menus.exit(this::dispose));
        JMenu view = Mnemonics.apply(new JMenu(), msg.get("menu.view"));
        view.setName("menu-view");
        view.add(highlightItem);
        view.add(numbersItem);
        JMenu help = menus.help();
        help.add(menus.about(msg.get("window.title"), () -> presenter.showAbout()));
        JMenuBar bar = new JMenuBar();
        bar.add(game);
        bar.add(view);
        bar.add(help);
        return bar;
    }

    private String time(int seconds) {
        return msg.format("status.time", seconds / 60, String.format("%02d", seconds % 60));
    }

    // ---- MahjongView -----------------------------------------------------------------------------

    @Override
    public void showBoard(Board b, int selected, int[] hint) {
        board.showBoard(b, selected, hint);
    }

    @Override
    public void showStatus(int tilesLeft, int openPairs, long number, String layout) {
        tilesLabel.setText(msg.format("status.tiles", tilesLeft));
        pairsLabel.setText(msg.format("status.pairs", openPairs));
        String name = msg.get("layout." + layout);
        gameLabel.setText(msg.format("status.game", number, name));
        setTitle(msg.get("window.title") + " – " + name);
    }

    @Override
    public void showTime(int seconds) {
        timeLabel.setText(time(seconds));
    }

    @Override
    public void showUndo(boolean canUndo, boolean canRedo) {
        undoItem.setEnabled(canUndo);
        redoItem.setEnabled(canRedo);
    }

    @Override
    public void showOptions(boolean highlightFree, boolean numbers) {
        highlightItem.setSelected(highlightFree);
        numbersItem.setSelected(numbers);
        board.setOptions(highlightFree, numbers);
    }

    @Override
    public void shake(int index) {
        board.shake(index);
    }

    @Override
    public void setTicking(boolean ticking) {
        if (ticking) ticker.start();
        else ticker.stop();
    }

    @Override
    public void celebrate(int seconds) {
        board.celebrate(msg.format("banner.won", time(seconds)));
    }

    // --8<-- [start:way-out]
    @Override
    public void offerWayOut(int tilesLeft) {
        Timer later = new Timer(WAY_OUT_DELAY, e -> presenter.wayOut(askWayOut(tilesLeft)));
        later.setRepeats(false);
        later.start();
    }

    private WayOut askWayOut(int tilesLeft) {
        if (wayOutAnswer != null) return wayOutAnswer;
        WayOut[] choices = {WayOut.UNDO, WayOut.RESTART, WayOut.SHUFFLE, WayOut.NEW_GAME};
        Object[] labels = new Object[choices.length];
        for (int i = 0; i < choices.length; i++) {
            labels[i] = Mnemonics.strip(msg.get("dialog.stuck." + choices[i].name().toLowerCase(java.util.Locale.ROOT)));
        }
        int width = tileWidth() * 7;
        int answer = JOptionPane.showOptionDialog(this,
                "<html><body style='width: " + width + "px'>" + msg.format("dialog.stuck.text", tilesLeft) + "</body></html>",
                msg.get("dialog.stuck.title"), JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                labels, labels[2]);
        return answer < 0 ? WayOut.NONE : choices[answer];
    }
    // --8<-- [end:way-out]

    @Override
    public Optional<NewGame> askNewGame(String layout, long number) {
        return new NewGameDialog(this, msg, layout, number, this::bestTime, tileWidth()).ask();
    }

    /** The best time of a layout as text, or null if there is none yet. */
    private String bestTime(String layout) {
        List<Score> list = scores.list(layout);
        return list.isEmpty() ? null : time((int) list.getFirst().value());
    }

    @Override
    public Optional<String> askName(String message) {
        return HighScoreDialog.askName(this, message, playerName);
    }

    @Override
    public void showScores(String layout, int highlight) {
        List<HighScoreDialog.Table> tables = Layout.IDS.stream()
                .map(id -> new HighScoreDialog.Table(id, msg.get("layout." + id))).toList();
        HighScoreDialog.show(this, scores, tables, seconds -> time((int) seconds), layout, highlight);
    }

    @Override
    public void showAbout() {
        int width = tileWidth() * 6;
        JOptionPane.showMessageDialog(this,
                "<html><body style='width: " + width + "px'><center><h2>"
                        + msg.get("window.title") + " " + AmadeMahjongApplication.version() + "</h2>"
                        + "<p>" + msg.get("dialog.about.text") + "</p><br>"
                        + "<p>" + msg.format("dialog.about.rules", MahjongPresenter.HINT_PENALTY,
                        MahjongPresenter.SHUFFLE_PENALTY) + "</p><br>"
                        + "<small>amade-mahjong-game &bull; &copy; 2026 datazuul.com &bull; EUPL-1.2<br>"
                        + msg.get("dialog.about.font") + "</small>"
                        + "</center></html>",
                Mnemonics.strip(menus.texts().format("menu.help.about", msg.get("window.title"))),
                JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void dispose() {
        ticker.stop();
        super.dispose();
    }

    // ---- for tests -------------------------------------------------------------------------------

    BoardView board() {
        return board;
    }

    JLabel tilesLabel() {
        return tilesLabel;
    }

    JLabel pairsLabel() {
        return pairsLabel;
    }

    JMenuItem undoItem() {
        return undoItem;
    }
}
