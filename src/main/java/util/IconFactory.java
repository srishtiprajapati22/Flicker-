package util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;

public class IconFactory {

    public static Image loadLogo() {
        try {
            URL url = IconFactory.class.getResource("/logo.png");
            if (url != null) {
                return ImageIO.read(url);
            }
        } catch (IOException e) {
            
        }
        return drawFallback(256);
    }

    private static Image drawFallback(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xB5483A));
        g.fillRoundRect(0, 0, size, size, size / 4, size / 4);
        g.setColor(new Color(0x3B3631));
        g.fillRoundRect(size / 5, size / 5, size * 3 / 5, size * 3 / 5, size / 8, size / 8);
        g.setColor(new Color(0xF5F0E6));
        int[] xs = {size * 2 / 5, size * 2 / 5, size * 7 / 10};
        int[] ys = {size * 3 / 10, size * 7 / 10, size / 2};
        g.fillPolygon(xs, ys, 3);
        g.dispose();
        return img;
    }
}