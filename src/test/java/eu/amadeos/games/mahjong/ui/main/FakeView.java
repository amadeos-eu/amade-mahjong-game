package eu.amadeos.games.mahjong.ui.main;

import eu.amadeos.games.mahjong.domain.Board;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Records what the presenter shows; answers the dialogs as told. */
final class FakeView implements MahjongView {
    Board board;
    int selected = -1;
    int[] hint;
    int tilesLeft;
    int openPairs;
    long number;
    String layout;
    int seconds;
    boolean canUndo;
    boolean canRedo;
    boolean highlightFree;
    boolean numbers;
    boolean ticking;
    final List<Integer> shaken = new ArrayList<>();
    int celebrated = -1;
    final List<Integer> wayOutOffers = new ArrayList<>();
    Optional<NewGame> newGameAnswer = Optional.empty();
    Optional<String> nameAnswer = Optional.empty();
    final List<String> askedNames = new ArrayList<>();
    String scoresShown;
    int scoresHighlight = -2;

    @Override
    public void showBoard(Board b, int selected, int[] hint) {
        this.board = b;
        this.selected = selected;
        this.hint = hint;
    }

    @Override
    public void showStatus(int tilesLeft, int openPairs, long number, String layout) {
        this.tilesLeft = tilesLeft;
        this.openPairs = openPairs;
        this.number = number;
        this.layout = layout;
    }

    @Override
    public void showTime(int seconds) {
        this.seconds = seconds;
    }

    @Override
    public void showUndo(boolean canUndo, boolean canRedo) {
        this.canUndo = canUndo;
        this.canRedo = canRedo;
    }

    @Override
    public void showOptions(boolean highlightFree, boolean numbers) {
        this.highlightFree = highlightFree;
        this.numbers = numbers;
    }

    @Override
    public void shake(int index) {
        shaken.add(index);
    }

    @Override
    public void setTicking(boolean ticking) {
        this.ticking = ticking;
    }

    @Override
    public void celebrate(int seconds) {
        celebrated = seconds;
    }

    @Override
    public void offerWayOut(int tilesLeft) {
        wayOutOffers.add(tilesLeft);
    }

    @Override
    public Optional<NewGame> askNewGame(String layout, long number) {
        return newGameAnswer;
    }

    @Override
    public Optional<String> askName(String message) {
        askedNames.add(message);
        return nameAnswer;
    }

    @Override
    public void showScores(String layout, int highlight) {
        scoresShown = layout;
        scoresHighlight = highlight;
    }

    @Override
    public void showAbout() {
    }
}
