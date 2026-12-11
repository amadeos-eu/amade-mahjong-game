package eu.amadeos.games.mahjong.ui.main;

import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.commons.i18n.Mnemonics;
import eu.amadeos.commons.swing.AmadeUI;
import eu.amadeos.commons.theme.DesktopTheme;
import eu.amadeos.games.mahjong.domain.Layout;
import eu.amadeos.games.mahjong.ui.view.LayoutPreview;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import javax.swing.WindowConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.random.RandomGenerator;

/** Choose a layout and a game number; shows the best time of the chosen layout. */
final class NewGameDialog extends JDialog {
    private final Map<String, JToggleButton> buttons = new LinkedHashMap<>();
    private final JSpinner number;
    private final JLabel best = new JLabel();
    private final Function<String, String> bestTime;
    private final Messages msg;
    private String layout;
    private MahjongView.NewGame result;

    NewGameDialog(JFrame owner, Messages msg, String current, long currentNumber, Function<String, String> bestTime,
                  int tileWidth) {
        super(owner, Mnemonics.strip(msg.get("dialog.new.title")), true);
        this.msg = msg;
        this.bestTime = bestTime;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, tileWidth / 4));
        root.setBorder(BorderFactory.createEmptyBorder(tileWidth / 4, tileWidth / 3, tileWidth / 4, tileWidth / 3));
        JLabel head = new JLabel(msg.get("dialog.new.choose"));
        head.setFont(head.getFont().deriveFont(Font.BOLD, head.getFont().getSize2D() * 1.15f));
        root.add(head, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 3, tileWidth / 5, tileWidth / 5));
        ButtonGroup group = new ButtonGroup();
        for (String id : Layout.IDS) {
            Layout l = Layout.load(id);
            JToggleButton b = new LayoutButton(l, msg.get("layout." + id),
                    msg.get("level." + l.level().name().toLowerCase(java.util.Locale.ROOT)) + " · "
                            + msg.format("dialog.new.tiles", l.size()));
            b.setName("layout-" + id);
            b.setPreferredSize(new Dimension(tileWidth * 4, tileWidth * 3));
            b.addActionListener(e -> select(id));
            group.add(b);
            grid.add(b);
            buttons.put(id, b);
        }
        root.add(grid, BorderLayout.CENTER);

        number = new JSpinner(new SpinnerNumberModel(currentNumber, 1L, (long) MahjongPresenter.NUMBERS, 1L));
        number.setName("number");
        ((JSpinner.DefaultEditor) number.getEditor()).getTextField().setColumns(6);
        JButton random = Mnemonics.apply(new JButton(), msg.get("dialog.new.random"));
        random.setName("random");
        random.addActionListener(e -> number.setValue(1L + RandomGenerator.getDefault().nextInt(MahjongPresenter.NUMBERS)));
        JPanel options = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JLabel numberLabel = Mnemonics.apply(new JLabel(), msg.get("dialog.new.number"));
        numberLabel.setLabelFor(((JSpinner.DefaultEditor) number.getEditor()).getTextField());
        options.add(numberLabel);
        options.add(number);
        options.add(random);
        options.add(javax.swing.Box.createHorizontalStrut(tileWidth / 3));
        best.setForeground(AmadeUI.theme().textInactive());
        options.add(best);

        JButton cancel = new JButton(javax.swing.UIManager.getString("OptionPane.cancelButtonText"));
        cancel.addActionListener(e -> dispose());
        JButton play = Mnemonics.apply(new JButton(), msg.get("dialog.new.play"));
        play.setName("play");
        play.addActionListener(e -> {
            result = new MahjongView.NewGame(layout, ((Number) number.getValue()).longValue());
            dispose();
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(cancel);
        actions.add(play);
        JPanel south = new JPanel(new BorderLayout());
        south.add(options, BorderLayout.WEST);
        south.add(actions, BorderLayout.EAST);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(play);
        select(Layout.IDS.contains(current) ? current : Layout.IDS.getFirst());
        pack();
        setLocationRelativeTo(owner);
    }


    private void select(String id) {
        layout = id;
        buttons.get(id).setSelected(true);
        String time = bestTime.apply(id);
        best.setText(time == null ? " " : msg.format("dialog.new.best", time));
        repaint();
    }

    /** Shows the dialog and waits; empty if cancelled. */
    Optional<MahjongView.NewGame> ask() {
        setVisible(true);
        return Optional.ofNullable(result);
    }

    // ---- for tests -------------------------------------------------------------------------------

    void choose(String id, long n) {
        buttons.get(id).doClick();
        number.setValue(n);
    }

    String chosenLayout() {
        return layout;
    }

    /** A layout as a button: its picture, its name and below it the level and the number of tiles. */
    private static final class LayoutButton extends JToggleButton {
        private final Layout layout;
        private final String name;
        private final String detail;

        LayoutButton(Layout layout, String name, String detail) {
            this.layout = layout;
            this.name = name;
            this.detail = detail;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(true);
            getAccessibleContext().setAccessibleName(name);
            setToolTipText(name + " · " + detail);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            DesktopTheme theme = AmadeUI.theme();
            int w = getWidth(), h = getHeight();
            Color accent = theme.selectionBackground();
            g.setColor(isSelected() ? new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 50)
                    : theme.isDark() ? new Color(255, 255, 255, 12) : new Color(0, 0, 0, 10));
            g.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 14, 14));
            if (isSelected() || hasFocus()) {
                g.setColor(accent);
                g.setStroke(new BasicStroke(isSelected() ? 2.2f : 1f));
                g.draw(new RoundRectangle2D.Double(1, 1, w - 3, h - 3, 14, 14));
            }
            Font font = getFont();
            int line = g.getFontMetrics(font).getHeight();
            LayoutPreview.paint(g, layout, new Rectangle2D.Double(10, 8, w - 20, h - 16 - 2.2 * line),
                    theme.activeTitleBg(), theme.isDark());
            g.setFont(font.deriveFont(Font.BOLD));
            g.setColor(theme.textActive());
            g.drawString(name, 12, (float) (h - 1.3 * line));
            g.setFont(font);
            g.setColor(theme.textInactive());
            g.drawString(detail, 12, h - 0.4f * line);
            g.dispose();
        }
    }
}
