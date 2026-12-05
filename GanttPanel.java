package ui;

import model.GanttSlice;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/** Draws the Gantt chart. Each time unit is UNIT pixels wide; put it inside a JScrollPane. */
public class GanttPanel extends JPanel {
    private static final int UNIT = 40;
    private static final int PAD = 24;
    private static final int BAR_Y = 20;
    private static final int BAR_H = 56;

    private static final Color[] PALETTE = {
            new Color(239, 154, 154), new Color(144, 202, 249), new Color(165, 214, 167),
            new Color(255, 224, 130), new Color(206, 147, 216), new Color(128, 222, 234),
            new Color(255, 171, 145), new Color(197, 225, 165), new Color(244, 143, 177),
            new Color(159, 168, 218)
    };
    private static final Color IDLE_COLOR = new Color(224, 224, 224);

    private List<GanttSlice> slices;
    private int revealTime = Integer.MAX_VALUE; // only draw the chart up to this time (for the animation)

    public GanttPanel() {
        setBackground(Color.WHITE);
        clear();
    }

    /** Color used for a process everywhere in the UI (Gantt chart and result table). */
    public static Color colorFor(String processId) {
        if (GanttSlice.IDLE.equals(processId)) {
            return IDLE_COLOR;
        }
        try {
            int index = Integer.parseInt(processId.substring(1)) - 1;
            if (index < PALETTE.length) {
                return PALETTE[index];
            }
            // More processes than palette colors: spread hues using the golden ratio.
            return Color.getHSBColor((index * 0.618034f) % 1f, 0.35f, 0.97f);
        } catch (RuntimeException e) {
            return IDLE_COLOR;
        }
    }

    public void setResult(List<GanttSlice> slices) {
        this.slices = slices;
        this.revealTime = Integer.MAX_VALUE;
        int total = slices.isEmpty() ? 0 : slices.get(slices.size() - 1).getEnd();
        setPreferredSize(new Dimension(PAD * 2 + total * UNIT, 110));
        revalidate();
        repaint();
    }

    /** Total length of the schedule in time units. */
    public int getTotalTime() {
        return (slices == null || slices.isEmpty()) ? 0 : slices.get(slices.size() - 1).getEnd();
    }

    /** Draws only the part of the chart before the given time and scrolls to follow it. */
    public void setReveal(int time) {
        this.revealTime = time;
        repaint();
        scrollRectToVisible(new java.awt.Rectangle(PAD + time * UNIT - 60, 0, 160, getHeight()));
    }

    public void clear() {
        this.slices = null;
        setPreferredSize(new Dimension(0, 110));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (slices == null) {
            g2.setColor(new Color(150, 150, 150));
            g2.setFont(new Font("SansSerif", Font.ITALIC, 14));
            g2.drawString("Run a simulation to see the Gantt chart here.", PAD, BAR_Y + 34);
            g2.dispose();
            return;
        }

        Font labelFont = new Font("SansSerif", Font.BOLD, 15);
        Font timeFont = new Font("SansSerif", Font.PLAIN, 12);

        for (int i = 0; i < slices.size(); i++) {
            GanttSlice s = slices.get(i);
            if (s.getStart() >= revealTime) {
                break;
            }
            int shownEnd = Math.min(s.getEnd(), revealTime);
            int x = PAD + s.getStart() * UNIT;
            int w = (shownEnd - s.getStart()) * UNIT;

            g2.setColor(colorFor(s.getProcessId()));
            g2.fillRoundRect(x, BAR_Y, w, BAR_H, 10, 10);
            g2.setColor(new Color(90, 90, 110));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(x, BAR_Y, w, BAR_H, 10, 10);

            g2.setFont(labelFont);
            g2.setColor(s.isIdle() ? new Color(120, 120, 120) : new Color(40, 40, 60));
            FontMetrics fm = g2.getFontMetrics();
            String label = s.getProcessId();
            if (w >= fm.stringWidth(label) + 8) {
                g2.drawString(label, x + (w - fm.stringWidth(label)) / 2,
                        BAR_Y + (BAR_H + fm.getAscent() - fm.getDescent()) / 2);
            }

            drawTime(g2, timeFont, s.getStart(), x);
            boolean finished = shownEnd == s.getEnd();
            boolean lastShown = i == slices.size() - 1 || slices.get(i + 1).getStart() >= revealTime;
            if (finished && lastShown) {
                drawTime(g2, timeFont, s.getEnd(), x + w);
            }
        }
        g2.dispose();
    }

    private void drawTime(Graphics2D g2, Font font, int time, int x) {
        g2.setFont(font);
        g2.setColor(new Color(60, 60, 80));
        FontMetrics fm = g2.getFontMetrics();
        String t = String.valueOf(time);
        g2.drawString(t, x - fm.stringWidth(t) / 2, BAR_Y + BAR_H + 20);
    }
}
