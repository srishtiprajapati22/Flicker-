package ui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

public class SeekBar extends JComponent {

    public interface SeekListener {
        void onSeek(double fraction);   // 0.0 = start, 1.0 = end
    }

    private static final int PAD = 8;

    private double fraction = 0;
    private boolean dragging = false;
    private SeekListener listener;

    public SeekBar() {
        setPreferredSize(new Dimension(200, 24));
        setOpaque(false);
        setToolTipText("Seek");

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                moveKnob(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragging) {
                    moveKnob(e);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragging) {
                    moveKnob(e);
                    dragging = false;
                    if (listener != null) {
                        listener.onSeek(fraction);   // jump only when the mouse is released
                    }
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private void moveKnob(MouseEvent e) {
        fraction = fractionAt(e.getX());
        repaint();
    }

    public double fractionAt(int x) {
        double f = (double) (x - PAD) / (getWidth() - 2 * PAD);
        if (f < 0) f = 0;
        if (f > 1) f = 1;
        return f;
    }

    public void setSeekListener(SeekListener listener) {
        this.listener = listener;
    }

    public boolean isDragging() {
        return dragging;
    }

    public void setFraction(double f) {
        if (f < 0) f = 0;
        if (f > 1) f = 1;
        fraction = f;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int h = getHeight();
        int trackW = getWidth() - 2 * PAD;
        int trackY = h / 2 - 3;
        int fillW = (int) (trackW * fraction);

        g2.setColor(Theme.TRACK);
        g2.fillRoundRect(PAD, trackY, trackW, 6, 6, 6);
      
        g2.setColor(Theme.ACCENT);
        g2.fillRoundRect(PAD, trackY, fillW, 6, 6, 6);
        
        int kx = PAD + fillW;
        g2.setColor(Theme.ACCENT);
        g2.fillOval(kx - 8, h / 2 - 8, 16, 16);
        g2.setColor(Theme.BACKGROUND);
        g2.fillOval(kx - 3, h / 2 - 3, 6, 6);

        g2.dispose();
    }
}