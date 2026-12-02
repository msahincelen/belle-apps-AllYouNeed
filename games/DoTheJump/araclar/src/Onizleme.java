import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** res/ içindeki PNG'leri tek bir önizleme tablosunda toplar (geliştirme amaçlı). */
public class Onizleme {
    public static void main(String[] a) throws Exception {
        File dir = new File(a[0]);
        File[] fs = dir.listFiles();
        java.util.Arrays.sort(fs);
        int W = 1000, x = 10, y = 10, satirH = 0;
        BufferedImage out = new BufferedImage(W, 1400, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        for (int yy = 0; yy < 1400; yy += 10)
            for (int xx = 0; xx < W; xx += 10) {
                g.setColor(((xx + yy) / 10) % 2 == 0 ? new Color(0x8899aa) : new Color(0x778899));
                g.fillRect(xx, yy, 10, 10);
            }
        g.setColor(Color.black);
        int maxY = 0;
        for (File f : fs) {
            if (!f.getName().endsWith(".png")) continue;
            BufferedImage b = ImageIO.read(f);
            if (x + b.getWidth() > W - 10) { x = 10; y += satirH + 22; satirH = 0; }
            g.drawImage(b, x, y + 14, null);
            g.setColor(Color.yellow);
            g.drawString(f.getName(), x, y + 11);
            x += Math.max(b.getWidth(), 90) + 12;
            satirH = Math.max(satirH, b.getHeight());
            maxY = y + satirH + 30;
        }
        ImageIO.write(out.getSubimage(0, 0, W, Math.min(1400, maxY)), "png", new File(a[1]));
    }
}
