package ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JWindow;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import util.AppInfo;
import util.IconFactory;

public class Splash extends JWindow {

    private JProgressBar bar;

    public Splash() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.ACCENT, 3),
                BorderFactory.createEmptyBorder(20, 30, 20, 30)));

        Image scaled = IconFactory.loadLogo().getScaledInstance(128, 128, Image.SCALE_SMOOTH);
        JLabel logo = new JLabel(new ImageIcon(scaled), SwingConstants.CENTER);

        JLabel name = new JLabel(AppInfo.NAME, SwingConstants.CENTER);
        name.setFont(new Font("Segoe UI", Font.BOLD, 30));
        name.setForeground(Theme.ACCENT);

        JLabel tagline = new JLabel("Now showing...", SwingConstants.CENTER);
        tagline.setFont(Theme.NORMAL);
        tagline.setForeground(Theme.TEXT);

        JPanel textBox = new JPanel(new BorderLayout());
        textBox.setOpaque(false);
        textBox.add(name, BorderLayout.CENTER);
        textBox.add(tagline, BorderLayout.SOUTH);

        bar = new JProgressBar(0, 100);
        bar.setForeground(Theme.ACCENT);
        bar.setBackground(Theme.TRACK);
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(200, 8));

        panel.add(logo, BorderLayout.NORTH);
        panel.add(textBox, BorderLayout.CENTER);
        panel.add(bar, BorderLayout.SOUTH);
        setContentPane(panel);
        pack();
        setLocationRelativeTo(null);
    }

    public void showThen(Runnable onDone) {
        setVisible(true);
        Timer timer = new Timer(25, null);
        timer.addActionListener(e -> {
            bar.setValue(bar.getValue() + 3);
            if (bar.getValue() >= 100) {
                timer.stop();
                dispose();
                onDone.run();
            }
        });
        timer.start();
    }
}