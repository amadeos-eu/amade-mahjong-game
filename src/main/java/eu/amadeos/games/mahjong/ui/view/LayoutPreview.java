package eu.amadeos.games.mahjong.ui.view;

import eu.amadeos.games.mahjong.domain.Layout;
import eu.amadeos.games.mahjong.domain.Place;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** A small picture of a layout for the new-game dialog: blank tiles, higher layers a little darker. */
public final class LayoutPreview {
    private LayoutPreview() {
    }

    public static void paint(Graphics2D g, Layout layout, Rectangle2D area, Color back, boolean dark) {
        double r = Math.min(area.getWidth(), area.getHeight()) * 0.06;
        g.setPaint(new GradientPaint(0, (float) area.getY(), dark ? BoardView.NIGHT_TOP : BoardView.CLOTH_TOP,
                0, (float) area.getMaxY(), dark ? BoardView.NIGHT_BOTTOM : BoardView.CLOTH_BOTTOM));
        g.fill(new RoundRectangle2D.Double(area.getX(), area.getY(), area.getWidth(), area.getHeight(), r, r));
        BoardGeometry geo = new BoardGeometry(layout, area.getWidth(), area.getHeight());
        double w = geo.tileWidth(), h = geo.tileHeight(), d = geo.depth(), tr = Math.max(1, w * 0.12);
        for (int i : layout.paintOrder()) {
            Place p = layout.place(i);
            Rectangle2D f = geo.face(i);
            double x = area.getX() + f.getX(), y = area.getY() + f.getY();
            g.setColor(back.darker());
            g.fill(new RoundRectangle2D.Double(x + d, y + d, w, h, tr, tr));
            g.setColor(TilePainter.IVORY_EDGE);
            g.fill(new RoundRectangle2D.Double(x + d * 0.4, y + d * 0.4, w, h, tr, tr));
            int shade = 250 - p.layer() * 9;
            g.setColor(new Color(shade, shade - 4, shade - 16));
            g.fill(new RoundRectangle2D.Double(x, y, w, h, tr, tr));
            g.setColor(new Color(0xB8, 0xAD, 0x92));
            g.setStroke(new BasicStroke(0.6f));
            g.draw(new RoundRectangle2D.Double(x, y, w, h, tr, tr));
        }
    }
}
