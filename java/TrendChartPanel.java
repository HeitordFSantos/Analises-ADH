import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** Painel que desenha um grafico de linha simples (ate 3 pontos: 1991/2000/2010). */
public class TrendChartPanel extends JPanel {

    private static final int[] YEARS = {1991, 2000, 2010};
    private static final Color LINE_COLOR = new Color(0x2a, 0x78, 0xd6);
    private static final Color GRID_COLOR = new Color(0xe1, 0xe0, 0xd9);
    private static final Color AXIS_COLOR = new Color(0xc3, 0xc2, 0xb7);
    private static final Color TEXT_MUTED = new Color(0x89, 0x87, 0x81);
    private static final Color TEXT_PRIMARY = new Color(0x0b, 0x0b, 0x0b);

    private String title = "";
    private String unit = "";
    private final List<Double> values = new ArrayList<>();
    private final List<Integer> years = new ArrayList<>();

    public void showEmpty() {
        title = "";
        unit = "";
        values.clear();
        years.clear();
        repaint();
    }

    public void setSeries(String title, String unit, Double v1991, Double v2000, Double v2010) {
        this.title = title;
        this.unit = unit;
        values.clear();
        years.clear();
        if (v1991 != null) { years.add(YEARS[0]); values.add(v1991); }
        if (v2000 != null) { years.add(YEARS[1]); values.add(v2000); }
        if (v2010 != null) { years.add(YEARS[2]); values.add(v2010); }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, getWidth(), getHeight());

        if (title.isEmpty()) {
            g2.setColor(TEXT_MUTED);
            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            String msg = "Selecione um indicador na tabela";
            int w = g2.getFontMetrics().stringWidth(msg);
            g2.drawString(msg, (getWidth() - w) / 2, getHeight() / 2);
            return;
        }

        int padL = 60, padR = 30, padT = 44, padB = 40;
        int plotW = getWidth() - padL - padR;
        int plotH = getHeight() - padT - padB;
        if (plotW <= 0 || plotH <= 0) return;

        g2.setColor(TEXT_PRIMARY);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        g2.drawString(title, padL, 20);
        g2.setColor(TEXT_MUTED);
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g2.drawString(unit, padL, 36);

        if (values.isEmpty()) {
            g2.setColor(TEXT_MUTED);
            g2.drawString("Sem dados disponiveis para este indicador.", padL, padT + plotH / 2);
            return;
        }

        double min = values.get(0), max = values.get(0);
        for (double v : values) { min = Math.min(min, v); max = Math.max(max, v); }
        double span = (max - min);
        if (span == 0) span = Math.abs(max) > 0 ? Math.abs(max) : 1;
        double lo = min - span * 0.15;
        double hi = max + span * 0.15;

        // gridlines + y labels
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        int steps = 4;
        for (int i = 0; i <= steps; i++) {
            double v = lo + (hi - lo) * i / steps;
            int y = padT + plotH - (int) ((v - lo) / (hi - lo) * plotH);
            g2.setColor(GRID_COLOR);
            g2.draw(new Line2D.Double(padL, y, padL + plotW, y));
            g2.setColor(TEXT_MUTED);
            String lbl = String.format("%.1f", v);
            int lw = g2.getFontMetrics().stringWidth(lbl);
            g2.drawString(lbl, padL - lw - 8, y + 4);
        }

        // x axis (all reference years, even if this indicator lacks data for some)
        g2.setColor(AXIS_COLOR);
        g2.draw(new Line2D.Double(padL, padT + plotH, padL + plotW, padT + plotH));
        g2.setColor(TEXT_MUTED);
        for (int i = 0; i < YEARS.length; i++) {
            int x = padL + (int) (plotW * i / (double) (YEARS.length - 1));
            String lbl = String.valueOf(YEARS[i]);
            int lw = g2.getFontMetrics().stringWidth(lbl);
            g2.drawString(lbl, x - lw / 2, padT + plotH + 18);
        }

        // line + markers, positioned by actual year index among the 3 reference years
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(LINE_COLOR);
        Integer prevX = null, prevY = null;
        for (int i = 0; i < years.size(); i++) {
            int yearIdx = indexOfYear(years.get(i));
            int x = padL + (int) (plotW * yearIdx / (double) (YEARS.length - 1));
            int y = padT + plotH - (int) ((values.get(i) - lo) / (hi - lo) * plotH);
            if (prevX != null) {
                g2.draw(new Line2D.Double(prevX, prevY, x, y));
            }
            prevX = x;
            prevY = y;
        }
        for (int i = 0; i < years.size(); i++) {
            int yearIdx = indexOfYear(years.get(i));
            int x = padL + (int) (plotW * yearIdx / (double) (YEARS.length - 1));
            int y = padT + plotH - (int) ((values.get(i) - lo) / (hi - lo) * plotH);
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(x - 6, y - 6, 12, 12));
            g2.setColor(LINE_COLOR);
            g2.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            g2.setColor(TEXT_PRIMARY);
            String vlbl = String.format("%.1f", values.get(i));
            int lw = g2.getFontMetrics().stringWidth(vlbl);
            g2.drawString(vlbl, x - lw / 2, y - 10);
        }
    }

    private int indexOfYear(int year) {
        for (int i = 0; i < YEARS.length; i++) if (YEARS[i] == year) return i;
        return 0;
    }
}
