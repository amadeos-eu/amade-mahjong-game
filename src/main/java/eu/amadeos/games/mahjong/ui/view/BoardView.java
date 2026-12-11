package eu.amadeos.games.mahjong.ui.view;

import eu.amadeos.commons.swing.AmadeUI;
import eu.amadeos.commons.theme.DesktopTheme;
import eu.amadeos.gameengine.anim.Easing;
import eu.amadeos.gameengine.anim.Tween;
import eu.amadeos.gameengine.swing.Animator;
import eu.amadeos.games.mahjong.domain.Board;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;

/**
 * The table. It shows a {@link Board} and animates every change on its own: tiles that went off fly up
 * towards each other and fade, tiles that came back or changed face (undo, shuffle, a new deal) fade in.
 * Tiles are drawn from cached pictures, one per face, made at the size and resolution of the screen.
 *
 * <p>Gestures: a click on a tile; with the keyboard, the arrow keys move a frame between the free tiles and
 * Space or Enter picks the framed tile.
 */
public final class BoardView extends JComponent {
    /** What the window does with a picked tile. */
    public interface Listener {
        void click(int index);
    }

    /** Light table: green cloth. */
    static final Color CLOTH_TOP = new Color(0x3C, 0x7D, 0x62), CLOTH_BOTTOM = new Color(0x2A, 0x5E, 0x49);
    /** Dark table: slate. */
    static final Color NIGHT_TOP = new Color(0x1B, 0x2B, 0x33), NIGHT_BOTTOM = new Color(0x10, 0x18, 0x1F);
    static final Color HINT = new Color(0xFF, 0xC4, 0x1E);
    static final long LEAVE = Tween.millis(320);
    static final long ARRIVE = Tween.millis(260);
    static final long SHAKE = Tween.millis(320);
    static final long CELEBRATION = Tween.millis(1600);
    static final long STAGGER = Tween.millis(1200);

    /** A tile that went off: it rises towards {@code to} while it shrinks and fades. */
    private record Departure(int face, Rectangle2D from, Point2D to, Tween tween) {
    }

    private final Listener listener;
    private final double baseTileWidth;
    private final Animator animator = new Animator(this::frame);
    private final Map<Integer, BufferedImage> sprites = new HashMap<>();
    private String spriteKey = "";
    private BufferedImage cloth;
    private boolean clothDark;
    private BoardGeometry geometry;
    private Board board;
    private int selected = -1;
    private int[] hint;
    private boolean highlightFree;
    private boolean numbers = true;
    private int focus = -1;
    private boolean keyboard;
    private final List<Departure> departures = new ArrayList<>();
    private final Map<Integer, Tween> arrivals = new HashMap<>();
    private int shaking = -1;
    private Tween shake;
    private Tween celebration;
    private String banner;

    /** {@code baseTileWidth} sets the preferred size; the tiles grow and shrink with the window. */
    public BoardView(double baseTileWidth, Listener listener) {
        this.baseTileWidth = baseTileWidth;
        this.listener = listener;
        setName("board");
        setOpaque(true);
        setFocusable(true);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (!SwingUtilities.isLeftMouseButton(e) || board == null) return;
                keyboard = false;
                if (celebration != null) {
                    stopCelebration();
                    return;
                }
                tileAt(e.getPoint()).ifPresent(listener::click);
            }
        });
        key("LEFT", -1, 0);
        key("RIGHT", 1, 0);
        key("UP", 0, -1);
        key("DOWN", 0, 1);
        for (String k : new String[]{"SPACE", "ENTER"}) {
            getInputMap().put(KeyStroke.getKeyStroke(k), "pick");
        }
        getActionMap().put("pick", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (board != null && focus >= 0 && board.present(focus)) listener.click(focus);
            }
        });
    }

    private void key(String stroke, int dx, int dy) {
        getInputMap().put(KeyStroke.getKeyStroke(stroke), stroke);
        getActionMap().put(stroke, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                moveFocus(dx, dy);
            }
        });
    }

    // ---- what is shown ---------------------------------------------------------------------------

    // --8<-- [start:show]
    /** Shows a new state; the tiles that left, came back or changed face are animated. */
    public void showBoard(Board newBoard, int newSelected, int[] newHint) {
        long now = System.nanoTime();
        boolean sameLayout = board != null && board.layout() == newBoard.layout();
        if (!sameLayout) {
            geometry = null;
            departures.clear();
            arrivals.clear();
        }
        List<Integer> leaving = new ArrayList<>();
        List<Integer> coming = new ArrayList<>();
        for (int i = 0; i < newBoard.size(); i++) {
            boolean was = sameLayout && board.present(i);
            boolean is = newBoard.present(i);
            if (was && !is) leaving.add(i);
            else if (is && (!was || board.face(i) != newBoard.face(i))) coming.add(i);
        }
        if (!leaving.isEmpty() && geometry() != null) {
            double cx = 0, cy = 0;
            for (int i : leaving) {
                cx += geometry.face(i).getCenterX();
                cy += geometry.face(i).getCenterY();
            }
            Point2D to = new Point2D.Double(cx / leaving.size(), cy / leaving.size() - geometry.tileHeight() * 0.8);
            for (int i : leaving) {
                departures.add(new Departure(board.face(i), geometry.face(i), to, new Tween(now, LEAVE, Easing.EASE_IN_OUT)));
            }
        }
        // Many tiles at once (a deal, a shuffle) arrive one after another, from the bottom up.
        int[] order = newBoard.layout().paintOrder();
        int k = 0;
        long step = coming.size() > 2 ? Math.max(1, Tween.millis(500) / coming.size()) : 0;
        for (int i : order) {
            if (coming.contains(i)) arrivals.put(i, new Tween(now + step * k++, ARRIVE, Easing.EASE_OUT));
        }
        if (!sameLayout || newBoard.left() == newBoard.size() && newBoard.pairsTaken() == 0) {
            celebration = null;
            banner = null;
        }
        board = newBoard;
        selected = newSelected;
        hint = newHint;
        if (focus >= 0 && !board.present(focus)) focus = -1;
        if (!departures.isEmpty() || !arrivals.isEmpty()) animator.start();
        repaint();
    }
    // --8<-- [end:show]

    public void setOptions(boolean highlightFree, boolean numbers) {
        this.highlightFree = highlightFree;
        if (this.numbers != numbers) sprites.clear();
        this.numbers = numbers;
        repaint();
    }

    /** A blocked tile was clicked. */
    public void shake(int index) {
        shaking = index;
        shake = new Tween(System.nanoTime(), SHAKE, Easing.LINEAR);
        animator.start();
    }

    /** The table is clear: every tile rises from its place and spirals away, then {@code text} stays. */
    public void celebrate(String text) {
        celebration = new Tween(System.nanoTime(), CELEBRATION, Easing.LINEAR);
        banner = text;
        departures.clear();
        animator.start();
    }

    private void stopCelebration() {
        celebration = null;
        repaint();
    }

    public boolean celebrating() {
        return celebration != null;
    }

    public boolean animating() {
        return animator.running();
    }

    /** One animation frame: forgets what has finished; true while something still moves. */
    private boolean frame(long now) {
        departures.removeIf(d -> d.tween().done(now));
        arrivals.values().removeIf(t -> t.done(now));
        if (shake != null && shake.done(now)) {
            shake = null;
            shaking = -1;
        }
        repaint();
        return !departures.isEmpty() || !arrivals.isEmpty() || shake != null
                || celebration != null && !celebration.done(now - stagger());
    }

    // ---- mouse and keyboard ----------------------------------------------------------------------

    /** The tile under a point, for the mouse and for tests. */
    public OptionalInt tileAt(Point2D point) {
        BoardGeometry g = geometry();
        return g == null || board == null ? OptionalInt.empty() : g.hit(board, point);
    }

    /** Where a tile's face is drawn now (for tests). */
    public Rectangle2D faceOf(int index) {
        return geometry().face(index);
    }

    /** Moves the keyboard frame to the nearest free tile in a direction. */
    private void moveFocus(int dx, int dy) {
        if (board == null || geometry() == null) return;
        keyboard = true;
        if (focus < 0 || !board.present(focus)) {
            for (int i : board.layout().paintOrder()) {
                if (board.free(i)) {
                    focus = i;
                    break;
                }
            }
            repaint();
            return;
        }
        Rectangle2D from = geometry.face(focus);
        int best = -1;
        double bestScore = Double.MAX_VALUE;
        for (int i = 0; i < board.size(); i++) {
            if (i == focus || !board.free(i)) continue;
            Rectangle2D r = geometry.face(i);
            double ddx = r.getCenterX() - from.getCenterX(), ddy = r.getCenterY() - from.getCenterY();
            double along = ddx * dx + ddy * dy;
            if (along <= 1) continue;
            double across = Math.abs(ddx * dy) + Math.abs(ddy * dx);
            double score = along + 2 * across;
            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }
        if (best >= 0) focus = best;
        repaint();
    }

    // ---- painting --------------------------------------------------------------------------------

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet() || board == null) return super.getPreferredSize();
        return BoardGeometry.sizeFor(board.layout(), baseTileWidth);
    }

    private BoardGeometry geometry() {
        if (board == null || getWidth() <= 0 || getHeight() <= 0) return null;
        if (geometry == null || geometry.layout() != board.layout() || geometrySize.width != getWidth()
                || geometrySize.height != getHeight()) {
            geometry = new BoardGeometry(board.layout(), getWidth(), getHeight());
            geometrySize = new Dimension(getWidth(), getHeight());
        }
        return geometry;
    }

    private Dimension geometrySize = new Dimension();

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        DesktopTheme theme = AmadeUI.theme();
        paintCloth(g, theme);
        BoardGeometry geo = geometry();
        if (geo != null) {
            long now = System.nanoTime();
            double scale = g.getTransform().getScaleX();
            prepareSprites(geo, theme, scale);
            if (celebration != null) paintCelebration(g, geo, now, scale);
            else paintTiles(g, geo, theme, now, scale);
            if (banner != null && (celebration == null || celebration.done(now - stagger()))) paintBanner(g, banner);
        }
        g.dispose();
    }

    private void paintCloth(Graphics2D g, DesktopTheme theme) {
        int w = getWidth(), h = getHeight();
        boolean dark = theme.isDark();
        if (cloth == null || cloth.getWidth() != w || cloth.getHeight() != h || clothDark != dark) {
            clothDark = dark;
            cloth = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
            Graphics2D c = cloth.createGraphics();
            c.setPaint(new GradientPaint(0, 0, dark ? NIGHT_TOP : CLOTH_TOP, 0, h, dark ? NIGHT_BOTTOM : CLOTH_BOTTOM));
            c.fillRect(0, 0, w, h);
            // A faint weave.
            Random random = new Random(7);
            for (int i = 0; i < w * h / 60; i++) {
                c.setColor(new Color(255, 255, 255, random.nextInt(7)));
                c.fillRect(random.nextInt(Math.max(1, w)), random.nextInt(Math.max(1, h)), 1, 1);
            }
            c.dispose();
        }
        g.drawImage(cloth, 0, 0, null);
    }

    // --8<-- [start:sprites]
    /** One picture per face, made again when the tile size, the theme or the screen scale changes. */
    private void prepareSprites(BoardGeometry geo, DesktopTheme theme, double scale) {
        String key = geo.tileWidth() + "/" + scale + "/" + numbers + "/" + theme.activeTitleBg().getRGB();
        if (!key.equals(spriteKey)) {
            sprites.clear();
            spriteKey = key;
        }
    }

    private BufferedImage sprite(int face, BoardGeometry geo, DesktopTheme theme, double scale) {
        return sprites.computeIfAbsent(face, f -> {
            double w = geo.tileWidth(), h = geo.tileHeight(), d = geo.depth();
            BufferedImage img = new BufferedImage((int) Math.ceil((w + d + 4) * scale),
                    (int) Math.ceil((h + d + 5) * scale), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.scale(scale, scale);
            TilePainter.paintTile(g, 0, 0, w, h, d, f, numbers, theme.activeTitleBg());
            g.dispose();
            return img;
        });
    }

    /** Draws a cached tile picture 1:1 on the screen, its face's corner at (x, y). */
    private static void blit(Graphics2D g, BufferedImage img, double x, double y, double scale) {
        Graphics2D c = (Graphics2D) g.create();
        c.translate(x, y);
        c.scale(1 / scale, 1 / scale);
        c.drawImage(img, 0, 0, null);
        c.dispose();
    }
    // --8<-- [end:sprites]

    // --8<-- [start:paint]
    /** Resting tiles from the bottom layer up with their marks, then the tiles on their way out. */
    private void paintTiles(Graphics2D g, BoardGeometry geo, DesktopTheme theme, long now, double scale) {
        double w = geo.tileWidth(), r = TilePainter.radius(w);
        for (int i : board.layout().paintOrder()) {
            if (!board.present(i)) continue;
            Rectangle2D f = geo.face(i);
            double x = f.getX(), y = f.getY();
            if (i == shaking && shake != null) x += Math.sin(shake.at(now) * Math.PI * 6) * w * 0.06 * (1 - shake.at(now));
            Tween arrival = arrivals.get(i);
            Graphics2D t = g;
            if (arrival != null) {
                double a = arrival.at(now);
                if (a <= 0) continue;
                t = (Graphics2D) g.create();
                t.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) a));
                y -= (1 - a) * geo.depth() * 2;
            }
            blit(t, sprite(board.face(i), geo, theme, scale), x, y, scale);
            RoundRectangle2D face = new RoundRectangle2D.Double(x, y, w, geo.tileHeight(), r, r);
            if (i == selected) {
                Color s = theme.selectionBackground();
                t.setColor(new Color(s.getRed(), s.getGreen(), s.getBlue(), 80));
                t.fill(face);
                t.setColor(s);
                t.setStroke(new BasicStroke((float) Math.max(2, w / 18)));
                t.draw(face);
            } else if (hint != null && (i == hint[0] || i == hint[1])) {
                t.setColor(new Color(0xFF, 0xD2, 0x4A, 70));
                t.fill(face);
                t.setColor(HINT);
                t.setStroke(new BasicStroke((float) Math.max(2, w / 18)));
                t.draw(face);
            } else if (highlightFree && !board.free(i)) {
                t.setColor(new Color(0x20, 0x26, 0x30, 95));
                t.fill(face);
            }
            if (i == focus && keyboard && hasFocus()) {
                t.setColor(theme.selectionBackground());
                t.setStroke(new BasicStroke((float) Math.max(1.5, w / 26), BasicStroke.CAP_BUTT,
                        BasicStroke.JOIN_ROUND, 1, new float[]{4, 3}, 0));
                t.draw(new RoundRectangle2D.Double(x - 3, y - 3, w + 6, geo.tileHeight() + 6, r, r));
            }
            if (t != g) t.dispose();
        }
        for (Departure d : departures) {
            double a = d.tween().at(now);
            if (a >= 1) continue;
            double size = 1 - 0.35 * a;
            double cx = Tween.lerp(d.from().getCenterX(), d.to().getX(), a);
            double cy = Tween.lerp(d.from().getCenterY(), d.to().getY(), a);
            Graphics2D t = (Graphics2D) g.create();
            t.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - a)));
            t.translate(cx, cy);
            t.scale(size, size);
            blit(t, sprite(d.face(), geo, theme, scale), -w / 2, -geo.tileHeight() / 2, scale);
            t.dispose();
        }
    }
    // --8<-- [end:paint]

    /** The last tile of the celebration starts this much after the first. */
    private static long stagger() {
        return STAGGER;
    }

    // --8<-- [start:celebration]
    /**
     * Every tile of the layout rises from its place, the top ones first, and flies outwards on a spiral
     * around the middle of the table while it turns and fades.
     */
    private void paintCelebration(Graphics2D g, BoardGeometry geo, long now, double scale) {
        DesktopTheme theme = AmadeUI.theme();
        int[] order = board.layout().paintOrder();
        double cx = getWidth() / 2.0, cy = getHeight() / 2.0;
        double each = STAGGER / (double) Math.max(1, order.length);
        for (int k = order.length - 1; k >= 0; k--) {
            int i = order[k];
            long start = (long) ((order.length - 1 - k) * each);
            double t = celebration.at(now - start);
            if (t >= 1) continue;
            Rectangle2D f = geo.face(i);
            double dx = f.getCenterX() - cx, dy = f.getCenterY() - cy;
            double angle = t * Math.PI * 1.5;
            double grow = 1 + t * t * 3;
            double x = cx + (dx * Math.cos(angle) - dy * Math.sin(angle)) * grow;
            double y = cy + (dx * Math.sin(angle) + dy * Math.cos(angle)) * grow - Math.sin(t * Math.PI) * geo.tileHeight();
            Graphics2D c = (Graphics2D) g.create();
            c.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, 2 * (1 - t))));
            c.translate(x, y);
            c.rotate(angle * 0.6);
            blit(c, sprite(board.face(i), geo, theme, scale), -f.getWidth() / 2, -f.getHeight() / 2, scale);
            c.dispose();
        }
    }
    // --8<-- [end:celebration]

    private void paintBanner(Graphics2D g, String text) {
        g.setFont(getFont().deriveFont(Font.BOLD, getFont().getSize2D() * 1.6f));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + fm.getHeight() * 2;
        int h = fm.getHeight() * 2;
        double x = (getWidth() - w) / 2.0, y = (getHeight() - h) / 2.0;
        g.setColor(new Color(0, 0, 0, 130));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
        g.setColor(Color.WHITE);
        g.drawString(text, (float) (x + fm.getHeight()), (float) (y + (h - fm.getHeight()) / 2.0 + fm.getAscent()));
    }

    // ---- for tests -------------------------------------------------------------------------------

    int focus() {
        return focus;
    }

    Board board() {
        return board;
    }
}
