import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * DoTheJump grafik üreticisi (masaüstü Java). Tüm sprite'lar burada kodla çizilir,
 * res/ klasörüne PNG olarak yazılır ve JAR'a eklenir.
 */
public class AssetGen {

    static File out;

    public static void main(String[] a) throws Exception {
        out = new File(a.length > 0 ? a[0] : "res");
        out.mkdirs();
        oyuncu();
        oyuncuDon();
        platformlar();
        yay();
        trambolin();
        roket();
        kalkan();
        yildiz();
        dusman1();
        dusman2();
        bulutlar();
        tepe();
        gokCisimleri();
        panel();
        oklar();
        durdurBtn();
        butonlar();
        logo("logo.png", 62, 300, 100);
        logo("logo_k.png", 30, 136, 50);
        rakamlar("rakam.png", 34);
        rakamlar("rakam_k.png", 22);
        ikon();
        System.out.println("Varliklar uretildi: " + out.getAbsolutePath());
    }

    // ------------------------------------------------------------ yardımcılar
    static BufferedImage img(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    static Graphics2D g(BufferedImage b) {
        Graphics2D g = b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return g;
    }

    static void yaz(BufferedImage b, String ad) throws Exception {
        ImageIO.write(b, "png", new File(out, ad));
    }

    static Color c(int rgb) { return new Color(rgb); }
    static Color c(int rgb, int a) { return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, a); }

    static void dolgu(Graphics2D g, Shape s, int ust, int alt, Rectangle2D r) {
        g.setPaint(new GradientPaint((float) r.getX(), (float) r.getY(), c(ust),
                (float) r.getX(), (float) (r.getY() + r.getHeight()), c(alt)));
        g.fill(s);
    }

    static void cizgi(Graphics2D g, Shape s, int renk, float kal) {
        g.setStroke(new BasicStroke(kal, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(c(renk));
        g.draw(s);
    }

    // ------------------------------------------------------------ oyuncu: Pıtı
    static final int OF = 56; // kare boyutu

    /** poz: 0 normal, 1 çömelme, 2 uçuş (yukarı bakış). Sağa bakar. */
    static void pitiCiz(Graphics2D g, int poz) {
        double cx = 28, cy = 30;
        double bw = 38, bh = 36;
        if (poz == 1) { bw = 44; bh = 29; cy = 34; }
        // ayaklar
        g.setColor(c(0x5a2a10));
        if (poz == 1) {
            g.fill(new Ellipse2D.Double(cx - 17, cy + bh / 2 - 6, 14, 9));
            g.fill(new Ellipse2D.Double(cx + 4, cy + bh / 2 - 6, 14, 9));
        } else if (poz == 2) {
            g.fill(new Ellipse2D.Double(cx - 13, cy + bh / 2 - 2, 10, 11));
            g.fill(new Ellipse2D.Double(cx + 3, cy + bh / 2 - 2, 10, 11));
        } else {
            g.fill(new Ellipse2D.Double(cx - 15, cy + bh / 2 - 4, 13, 10));
            g.fill(new Ellipse2D.Double(cx + 4, cy + bh / 2 - 4, 13, 10));
        }
        // filiz (kafadaki yaprak)
        double tx = cx - 2, ty = cy - bh / 2 + 2;
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(c(0x2f7d1e));
        g.draw(new QuadCurve2D.Double(tx, ty, tx - 1, ty - 6, tx + 2, ty - 9));
        Path2D yap = new Path2D.Double();
        yap.moveTo(tx + 2, ty - 9);
        yap.curveTo(tx + 6, ty - 17, tx + 15, ty - 15, tx + 16, ty - 12);
        yap.curveTo(tx + 12, ty - 6, tx + 6, ty - 6, tx + 2, ty - 9);
        yap.closePath();
        g.setPaint(new GradientPaint((float) tx, (float) (ty - 16), c(0x9be15d), (float) tx, (float) (ty - 5), c(0x3c9a2a)));
        g.fill(yap);
        cizgi(g, yap, 0x22601a, 1.4f);
        // gövde
        Ellipse2D govde = new Ellipse2D.Double(cx - bw / 2, cy - bh / 2, bw, bh);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - 7, cy - 9), (float) (bw * 0.75),
                new float[]{0f, 0.55f, 1f}, new Color[]{c(0xffd27a), c(0xff9a2e), c(0xe0631a)}));
        g.fill(govde);
        // karın
        g.setColor(c(0xffe3a8, 200));
        g.fill(new Ellipse2D.Double(cx - bw * 0.28, cy + bh * 0.02, bw * 0.56, bh * 0.38));
        cizgi(g, govde, 0x8a3a0e, 2.2f);
        // gözler
        double gy = cy - bh * 0.16, gx = cx + 3;
        double er = poz == 1 ? 6.2 : 7;
        double ey = poz == 1 ? er * 0.8 : er;
        for (int i = 0; i < 2; i++) {
            double ex = gx + (i == 0 ? -8 : 7);
            Ellipse2D goz = new Ellipse2D.Double(ex - er, gy - ey, er * 2, ey * 2);
            g.setColor(Color.white);
            g.fill(goz);
            cizgi(g, goz, 0x5a2a10, 1.4f);
            double pxo = poz == 2 ? 1 : 2.6, pyo = poz == 2 ? -3 : 0.5;
            g.setColor(c(0x1d1d2b));
            g.fill(new Ellipse2D.Double(ex + pxo - 3.3, gy + pyo - 3.6, 6.6, 7.2));
            g.setColor(Color.white);
            g.fill(new Ellipse2D.Double(ex + pxo - 1.6, gy + pyo - 3, 2.4, 2.4));
        }
        // ağız
        g.setColor(c(0x6b1d0c));
        if (poz == 2) {
            g.fill(new Ellipse2D.Double(cx + 2, cy + 5, 7, 7));
        } else {
            Path2D m = new Path2D.Double();
            m.moveTo(cx - 3, cy + 5);
            m.quadTo(cx + 4, cy + (poz == 1 ? 10 : 12), cx + 11, cy + 4);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(m);
        }
        // yanaklar
        g.setColor(c(0xff6f6f, 110));
        g.fill(new Ellipse2D.Double(cx + 10, cy + 1, 7, 4.5));
        g.fill(new Ellipse2D.Double(cx - 11, cy + 1, 7, 4.5));
    }

    static void oyuncu() throws Exception {
        BufferedImage b = img(OF * 3, OF);
        for (int i = 0; i < 3; i++) {
            Graphics2D g = g(b);
            g.translate(i * OF, 0);
            pitiCiz(g, i);
            g.dispose();
        }
        yaz(b, "oyuncu.png");
    }

    static void oyuncuDon() throws Exception {
        BufferedImage tek = img(OF, OF);
        Graphics2D t = g(tek);
        pitiCiz(t, 0);
        t.dispose();
        BufferedImage b = img(OF * 8, OF);
        for (int i = 0; i < 8; i++) {
            Graphics2D g = g(b);
            g.translate(i * OF, 0);
            g.setClip(0, 0, OF, OF);
            g.rotate(Math.toRadians(i * 45), OF / 2.0, OF / 2.0 + 2);
            g.drawImage(tek, 0, 0, null);
            g.dispose();
        }
        yaz(b, "oyuncu_don.png");
    }

    // ------------------------------------------------------------ platformlar
    static final int PW = 64, PH = 18;

    static void platformCiz(Graphics2D g, int tip) {
        RoundRectangle2D r = new RoundRectangle2D.Double(1, 2, PW - 2, PH - 4, 14, 14);
        Rectangle2D bb = r.getBounds2D();
        switch (tip) {
            case 0: { // sağlam: çimen
                dolgu(g, r, 0x8be04e, 0x3f9a26, bb);
                g.setColor(c(0xc8f59a, 200));
                g.fill(new RoundRectangle2D.Double(5, 4, PW - 10, 4, 4, 4));
                g.setColor(c(0x2c7a18, 160));
                for (int i = 8; i < PW - 6; i += 9) g.fill(new Ellipse2D.Double(i, 10, 3, 3));
                cizgi(g, r, 0x23601a, 2f);
                break;
            }
            case 1: { // yatay hareketli: buz mavisi
                dolgu(g, r, 0x7fd3ff, 0x2b7fd6, bb);
                g.setColor(c(0xe0f6ff, 210));
                g.fill(new RoundRectangle2D.Double(5, 4, PW - 10, 4, 4, 4));
                g.setColor(c(0x15508f));
                Path2D o = new Path2D.Double();
                o.moveTo(10, 10); o.lineTo(16, 6.5); o.lineTo(16, 13.5); o.closePath();
                o.moveTo(PW - 10, 10); o.lineTo(PW - 16, 6.5); o.lineTo(PW - 16, 13.5); o.closePath();
                g.fill(o);
                cizgi(g, r, 0x154a86, 2f);
                break;
            }
            case 2: { // dikey hareketli: mor
                dolgu(g, r, 0xd9a3ff, 0x8a3fd6, bb);
                g.setColor(c(0xf3e3ff, 210));
                g.fill(new RoundRectangle2D.Double(5, 4, PW - 10, 4, 4, 4));
                g.setColor(c(0x4f1d86));
                Path2D o = new Path2D.Double();
                o.moveTo(PW / 2.0 - 12, 7); o.lineTo(PW / 2.0 - 8, 3.5); o.lineTo(PW / 2.0 - 4, 7); o.closePath();
                o.moveTo(PW / 2.0 + 4, 11); o.lineTo(PW / 2.0 + 8, 14.5); o.lineTo(PW / 2.0 + 12, 11); o.closePath();
                g.fill(o);
                cizgi(g, r, 0x4f1d86, 2f);
                break;
            }
            case 3: { // tek kullanımlık bulut
                Area a = new Area();
                a.add(new Area(new RoundRectangle2D.Double(3, 6, PW - 6, PH - 7, 10, 10)));
                for (int i = 0; i < 5; i++) a.add(new Area(new Ellipse2D.Double(4 + i * 11.5, 1.5, 14, 12)));
                g.setPaint(new GradientPaint(0, 0, Color.white, 0, PH, c(0xcfdcef)));
                g.fill(a);
                cizgi(g, a, 0x8ea3c4, 1.8f);
                break;
            }
            case 4: { // kırık tahta
                kirikParca(g, 0, 0, PW, true, true);
                break;
            }
        }
    }

    static void kirikParca(Graphics2D g, double x0, double kesL, double kesR, boolean solUc, boolean sagUc) {
        RoundRectangle2D r = new RoundRectangle2D.Double(1, 3, PW - 2, PH - 6, 6, 6);
        Shape eski = g.getClip();
        g.clip(new Rectangle2D.Double(kesL, 0, kesR - kesL, PH));
        g.setPaint(new GradientPaint(0, 3, c(0xc58a4f), 0, PH - 3, c(0x7a4a22)));
        g.fill(r);
        g.setColor(c(0x5a3415, 170));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new Line2D.Double(4, 8, PW - 4, 8));
        g.draw(new Line2D.Double(6, 11.5, PW - 8, 11.5));
        // çatlak
        Path2D ct = new Path2D.Double();
        ct.moveTo(PW / 2.0 - 2, 3); ct.lineTo(PW / 2.0 + 3, 7); ct.lineTo(PW / 2.0 - 3, 10); ct.lineTo(PW / 2.0 + 2, PH - 3);
        g.setColor(c(0x2e1806));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(ct);
        cizgi(g, r, 0x4a2a10, 1.8f);
        g.setClip(eski);
    }

    static void platformlar() throws Exception {
        // 5 tip + 3 kırılma karesi; dikey şerit
        BufferedImage b = img(PW, PH * 8);
        for (int i = 0; i < 5; i++) {
            Graphics2D g = g(b);
            g.translate(0, i * PH);
            g.setClip(0, 0, PW, PH);
            platformCiz(g, i);
            g.dispose();
        }
        for (int f = 0; f < 3; f++) {
            double aci = 10 + f * 14, ayr = 2 + f * 4, dus = f * 2.5;
            for (int yarim = 0; yarim < 2; yarim++) {
                Graphics2D g = g(b);
                g.translate(0, (5 + f) * PH);
                g.setClip(0, 0, PW, PH);
                double px = yarim == 0 ? PW / 2.0 - ayr : PW / 2.0 + ayr;
                g.translate(yarim == 0 ? -ayr : ayr, dus);
                g.rotate(Math.toRadians(yarim == 0 ? -aci : aci) * 0.35, px, PH / 2.0);
                if (yarim == 0) kirikParca(g, 0, 0, PW / 2.0, true, false);
                else kirikParca(g, 0, PW / 2.0, PW, false, true);
                g.dispose();
            }
        }
        yaz(b, "platform.png");
    }

    // ------------------------------------------------------------ eşyalar
    static void yay() throws Exception {
        int w = 26, h = 30;
        BufferedImage b = img(w * 2, h);
        for (int f = 0; f < 2; f++) {
            Graphics2D g = g(b);
            g.translate(f * w, 0);
            double yuk = f == 0 ? 12 : 26;
            double alt = h - 1;
            // yay telleri
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(c(0x8c96a8));
            int sar = 4;
            Path2D p = new Path2D.Double();
            p.moveTo(5, alt - 2);
            for (int i = 1; i <= sar; i++) {
                double y = alt - 2 - (yuk - 6) * i / sar;
                p.lineTo(i % 2 == 1 ? w - 5 : 5, y);
            }
            g.draw(p);
            g.setColor(c(0xdfe6f2));
            g.setStroke(new BasicStroke(1f));
            g.draw(p);
            // taban ve başlık
            RoundRectangle2D taban = new RoundRectangle2D.Double(2, alt - 4, w - 4, 4, 2, 2);
            g.setColor(c(0x5b6375));
            g.fill(taban);
            RoundRectangle2D bas = new RoundRectangle2D.Double(1, alt - yuk, w - 2, 6, 4, 4);
            g.setPaint(new GradientPaint(0, (float) (alt - yuk), c(0xff6b6b), 0, (float) (alt - yuk + 6), c(0xc22a2a)));
            g.fill(bas);
            cizgi(g, bas, 0x7a1414, 1.2f);
            g.dispose();
        }
        yaz(b, "yay.png");
    }

    static void trambolin() throws Exception {
        int w = 52, h = 22;
        BufferedImage b = img(w, h * 2);
        for (int f = 0; f < 2; f++) {
            Graphics2D g = g(b);
            g.translate(0, f * h);
            double cuk = f == 0 ? 0 : 5;
            g.setColor(c(0x3d3d4f));
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(7, 9, 4, h - 2));
            g.draw(new Line2D.Double(w - 7, 9, w - 4, h - 2));
            Path2D zar = new Path2D.Double();
            zar.moveTo(3, 7);
            zar.quadTo(w / 2.0, 7 + cuk * 2, w - 3, 7);
            zar.lineTo(w - 3, 11);
            zar.quadTo(w / 2.0, 11 + cuk * 2, 3, 11);
            zar.closePath();
            g.setPaint(new GradientPaint(0, 6, c(0x4fd1c5), 0, 14, c(0x1f8a80)));
            g.fill(zar);
            cizgi(g, zar, 0x0f4f4a, 1.4f);
            g.setColor(c(0xffd34d));
            g.fill(new Ellipse2D.Double(1, 5, 7, 7));
            g.fill(new Ellipse2D.Double(w - 8, 5, 7, 7));
            g.dispose();
        }
        yaz(b, "trambolin.png");
    }

    static void roket() throws Exception {
        int w = 28, h = 42;
        BufferedImage b = img(w, h);
        Graphics2D g = g(b);
        // kanatçıklar
        Path2D k = new Path2D.Double();
        k.moveTo(5, 26); k.lineTo(0.5, 38); k.lineTo(8, 34); k.closePath();
        k.moveTo(w - 5, 26); k.lineTo(w - 0.5, 38); k.lineTo(w - 8, 34); k.closePath();
        g.setColor(c(0xd93636));
        g.fill(k);
        cizgi(g, k, 0x6e1010, 1.2f);
        // gövde
        Path2D gv = new Path2D.Double();
        gv.moveTo(w / 2.0, 1);
        gv.curveTo(w - 3, 9, w - 4, 26, w - 6, 36);
        gv.lineTo(6, 36);
        gv.curveTo(4, 26, 3, 9, w / 2.0, 1);
        gv.closePath();
        g.setPaint(new GradientPaint(4, 0, c(0xffffff), w - 4, 0, c(0xa9b4c6)));
        g.fill(gv);
        // burun
        Shape eski = g.getClip();
        g.clip(new Rectangle2D.Double(0, 0, w, 11));
        g.setColor(c(0xe84545));
        g.fill(gv);
        g.setClip(eski);
        cizgi(g, gv, 0x3b4252, 1.5f);
        // pencere
        Ellipse2D pen = new Ellipse2D.Double(w / 2.0 - 5, 15, 10, 10);
        g.setPaint(new GradientPaint(0, 15, c(0x9fe7ff), 0, 25, c(0x2176c9)));
        g.fill(pen);
        cizgi(g, pen, 0x3b4252, 1.5f);
        // meme
        g.setColor(c(0x50586a));
        g.fill(new RoundRectangle2D.Double(8, 35, w - 16, 6, 3, 3));
        g.dispose();
        yaz(b, "roket.png");
    }

    static void kalkan() throws Exception {
        // eşya simgesi (32) + oyuncu baloncuğu (70)
        BufferedImage b = img(32, 32);
        Graphics2D g = g(b);
        Ellipse2D e = new Ellipse2D.Double(2, 2, 28, 28);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(11, 10), 20,
                new float[]{0f, 0.6f, 1f}, new Color[]{c(0xffffff, 230), c(0x7fe0ff, 170), c(0x2f8fe0, 220)}));
        g.fill(e);
        cizgi(g, e, 0x1e5fa8, 1.6f);
        // kalkan amblemi
        Path2D k = new Path2D.Double();
        k.moveTo(16, 8); k.lineTo(23, 11); k.curveTo(23, 18, 20, 22, 16, 25); k.curveTo(12, 22, 9, 18, 9, 11); k.closePath();
        g.setColor(c(0xffffff, 235));
        g.fill(k);
        cizgi(g, k, 0x1e5fa8, 1.3f);
        g.dispose();
        yaz(b, "kalkan.png");

        int s = 72;
        BufferedImage bb = img(s, s);
        g = g(bb);
        Ellipse2D bal = new Ellipse2D.Double(3, 3, s - 6, s - 6);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(s / 2.0, s / 2.0), s / 2f,
                new float[]{0f, 0.72f, 0.92f, 1f}, new Color[]{c(0x9fe7ff, 0), c(0x9fe7ff, 40), c(0x6fc8ff, 130), c(0x3a8fe0, 190)}));
        g.fill(bal);
        g.setColor(c(0xffffff, 190));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(12, 12, s - 24, s - 24, 105, 55, Arc2D.OPEN));
        g.dispose();
        yaz(bb, "balon.png");
    }

    static void yildiz() throws Exception {
        int s = 24;
        BufferedImage b = img(s * 2, s);
        for (int f = 0; f < 2; f++) {
            Graphics2D g = g(b);
            g.translate(f * s, 0);
            double R = f == 0 ? 11 : 9.5, r = R * 0.45;
            Path2D p = new Path2D.Double();
            for (int i = 0; i < 10; i++) {
                double a = -Math.PI / 2 + i * Math.PI / 5;
                double rr = i % 2 == 0 ? R : r;
                double x = s / 2.0 + Math.cos(a) * rr, y = s / 2.0 + 1 + Math.sin(a) * rr;
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.closePath();
            g.setPaint(new GradientPaint(0, 2, c(0xfff7a8), 0, s, c(0xf5a300)));
            g.fill(p);
            cizgi(g, p, 0xa35f00, 1.5f);
            g.setColor(c(0xffffff, 220));
            g.fill(new Ellipse2D.Double(s / 2.0 - 4, s / 2.0 - 3, 3, 3));
            g.dispose();
        }
        yaz(b, "yildiz.png");
    }

    // ------------------------------------------------------------ düşmanlar
    static void dusman1() throws Exception { // Pofuk: mor, dikenli yumak
        int w = 58, h = 46;
        BufferedImage b = img(w * 2, h);
        for (int f = 0; f < 2; f++) {
            Graphics2D g = g(b);
            g.translate(f * w, 0);
            double cx = w / 2.0, cy = h / 2.0 + 2;
            double rx = f == 0 ? 22 : 23, ry = f == 0 ? 17 : 16;
            Path2D d = new Path2D.Double();
            int n = 14;
            for (int i = 0; i <= n * 2; i++) {
                double a = Math.PI * i / n;
                double k = i % 2 == 0 ? 1.18 : 0.96;
                double x = cx + Math.cos(a) * rx * k, y = cy + Math.sin(a) * ry * k;
                if (i == 0) d.moveTo(x, y); else d.lineTo(x, y);
            }
            d.closePath();
            g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - 6, cy - 7), 30,
                    new float[]{0f, 1f}, new Color[]{c(0xd38cff), c(0x6a1fb0)}));
            g.fill(d);
            cizgi(g, d, 0x3a0d66, 1.8f);
            // tek büyük göz
            Ellipse2D goz = new Ellipse2D.Double(cx - 9, cy - 11, 18, f == 0 ? 16 : 6);
            g.setColor(Color.white);
            g.fill(goz);
            cizgi(g, goz, 0x3a0d66, 1.4f);
            if (f == 0) {
                g.setColor(c(0xd41b4f));
                g.fill(new Ellipse2D.Double(cx - 4.5, cy - 6, 9, 9));
                g.setColor(c(0x111111));
                g.fill(new Ellipse2D.Double(cx - 2, cy - 3.5, 4, 4));
            }
            // dişler
            Path2D m = new Path2D.Double();
            m.moveTo(cx - 10, cy + 7); m.lineTo(cx + 10, cy + 7); m.lineTo(cx + 7, cy + 12); m.lineTo(cx - 7, cy + 12); m.closePath();
            g.setColor(c(0x2a0640));
            g.fill(m);
            g.setColor(Color.white);
            for (int i = 0; i < 4; i++) {
                Path2D t = new Path2D.Double();
                double x = cx - 9 + i * 5;
                t.moveTo(x, cy + 7); t.lineTo(x + 4, cy + 7); t.lineTo(x + 2, cy + 10); t.closePath();
                g.fill(t);
            }
            g.dispose();
        }
        yaz(b, "dusman1.png");
    }

    static void dusman2() throws Exception { // Vızvız: yeşil uçan böcek
        int w = 56, h = 42;
        BufferedImage b = img(w * 2, h);
        for (int f = 0; f < 2; f++) {
            Graphics2D g = g(b);
            g.translate(f * w, 0);
            double cx = w / 2.0, cy = h / 2.0 + 5;
            // kanatlar
            for (int s = -1; s <= 1; s += 2) {
                double ang = f == 0 ? -30 : 15;
                AffineTransform at = g.getTransform();
                g.rotate(Math.toRadians(ang * s), cx + s * 6, cy - 8);
                Ellipse2D k = new Ellipse2D.Double(cx + s * 6 - (s < 0 ? 22 : 0), cy - 18, 22, 13);
                g.setColor(c(0xe8f8ff, 170));
                g.fill(k);
                cizgi(g, k, 0x6c8fa8, 1.2f);
                g.setTransform(at);
            }
            Ellipse2D gv = new Ellipse2D.Double(cx - 17, cy - 11, 34, 24);
            g.setPaint(new GradientPaint(0, (float) (cy - 11), c(0xb8f04a), 0, (float) (cy + 13), c(0x4c9a12)));
            g.fill(gv);
            // çizgiler
            Shape eski = g.getClip();
            g.clip(gv);
            g.setColor(c(0x2f6a08, 200));
            for (int i = 0; i < 3; i++) g.fill(new Rectangle2D.Double(cx - 12 + i * 9, cy - 12, 3.5, 26));
            g.setClip(eski);
            cizgi(g, gv, 0x24500a, 1.8f);
            // gözler
            for (int s = -1; s <= 1; s += 2) {
                Ellipse2D e = new Ellipse2D.Double(cx + s * 7 - 5, cy - 9, 10, 11);
                g.setColor(Color.white);
                g.fill(e);
                cizgi(g, e, 0x24500a, 1.2f);
                g.setColor(c(0xc8102e));
                g.fill(new Ellipse2D.Double(cx + s * 7 - 2.5, cy - 5.5, 5, 6));
            }
            // kaşlar (kızgın)
            g.setColor(c(0x1a3a05));
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(cx - 12, cy - 12, cx - 3, cy - 9));
            g.draw(new Line2D.Double(cx + 12, cy - 12, cx + 3, cy - 9));
            // iğne
            Path2D ig = new Path2D.Double();
            ig.moveTo(cx - 3, cy + 12); ig.lineTo(cx, cy + 19); ig.lineTo(cx + 3, cy + 12); ig.closePath();
            g.setColor(c(0x333333));
            g.fill(ig);
            g.dispose();
        }
        yaz(b, "dusman2.png");
    }

    // ------------------------------------------------------------ arka plan
    static void bulut(String ad, int w, int h, long tohum) throws Exception {
        BufferedImage b = img(w, h);
        Graphics2D g = g(b);
        java.util.Random r = new java.util.Random(tohum);
        Area a = new Area(new RoundRectangle2D.Double(w * 0.08, h * 0.45, w * 0.84, h * 0.5, h * 0.5, h * 0.5));
        int n = 4 + r.nextInt(2);
        for (int i = 0; i < n; i++) {
            double cw = w * (0.28 + r.nextDouble() * 0.18);
            double x = w * 0.08 + (w * 0.84 - cw) * i / (n - 1);
            double ch = cw * (0.8 + r.nextDouble() * 0.3);
            double y = h * 0.95 - ch - r.nextDouble() * h * 0.1;
            if (y < 1) y = 1;
            a.add(new Area(new Ellipse2D.Double(x, y, cw, Math.min(ch, h * 0.95 - y))));
        }
        g.setPaint(new GradientPaint(0, 0, c(0xffffff, 235), 0, h, c(0xdbe9f7, 215)));
        g.fill(a);
        g.dispose();
        yaz(b, ad);
    }

    static void bulutlar() throws Exception {
        bulut("bulut1.png", 130, 54, 7);
        bulut("bulut2.png", 92, 40, 21);
        bulut("bulut3.png", 170, 64, 5);
    }

    static void tepe() throws Exception {
        int w = 640, h = 130;
        BufferedImage b = img(w, h);
        Graphics2D g = g(b);
        // uzak tepeler
        Path2D p = new Path2D.Double();
        p.moveTo(0, h);
        for (int x = 0; x <= w; x += 8) p.lineTo(x, 46 + Math.sin(x * 0.012) * 16 + Math.sin(x * 0.031 + 1) * 7);
        p.lineTo(w, h);
        p.closePath();
        g.setPaint(new GradientPaint(0, 30, c(0x9fd88a), 0, h, c(0x5fae5a)));
        g.fill(p);
        // yakın tepeler
        Path2D q = new Path2D.Double();
        q.moveTo(0, h);
        for (int x = 0; x <= w; x += 8) q.lineTo(x, 78 + Math.sin(x * 0.019 + 2) * 12 + Math.sin(x * 0.047) * 5);
        q.lineTo(w, h);
        q.closePath();
        g.setPaint(new GradientPaint(0, 60, c(0x6cc24a), 0, h, c(0x2f7d2a)));
        g.fill(q);
        // çiçekler / çalılar
        java.util.Random r = new java.util.Random(3);
        for (int i = 0; i < 40; i++) {
            double x = r.nextDouble() * w;
            double y = 90 + r.nextDouble() * 34;
            int[] renk = {0xffffff, 0xffe066, 0xff8fb1};
            g.setColor(c(renk[r.nextInt(3)], 220));
            g.fill(new Ellipse2D.Double(x, y, 3.5, 3.5));
        }
        g.dispose();
        yaz(b, "tepe.png");
    }

    static void gokCisimleri() throws Exception {
        // ay
        int s = 64;
        BufferedImage b = img(s, s);
        Graphics2D g = g(b);
        Ellipse2D ay = new Ellipse2D.Double(4, 4, s - 8, s - 8);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(24, 22), 40, new float[]{0f, 1f},
                new Color[]{c(0xfffbe6), c(0xd8cfa8)}));
        g.fill(ay);
        g.setColor(c(0xbfb48a, 180));
        g.fill(new Ellipse2D.Double(18, 30, 12, 10));
        g.fill(new Ellipse2D.Double(36, 18, 8, 8));
        g.fill(new Ellipse2D.Double(34, 40, 9, 7));
        g.dispose();
        yaz(b, "ay.png");
        // halkalı gezegen
        int w = 110, h = 76;
        b = img(w, h);
        g = g(b);
        Ellipse2D gz = new Ellipse2D.Double(w / 2.0 - 26, h / 2.0 - 26, 52, 52);
        Ellipse2D halka = new Ellipse2D.Double(4, h / 2.0 - 12, w - 8, 24);
        AffineTransform at = AffineTransform.getRotateInstance(Math.toRadians(-14), w / 2.0, h / 2.0);
        Shape hs = at.createTransformedShape(halka);
        // arka halka
        g.setStroke(new BasicStroke(5f));
        g.setColor(c(0xf2c27a, 200));
        Shape eski = g.getClip();
        g.setClip(new Rectangle2D.Double(0, 0, w, h / 2.0));
        g.draw(hs);
        g.setClip(eski);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(w / 2.0 - 10, h / 2.0 - 12), 40, new float[]{0f, 1f},
                new Color[]{c(0xffb36b), c(0xb4462a)}));
        g.fill(gz);
        g.setColor(c(0x8a2f1c, 120));
        g.fill(new Rectangle2D.Double(w / 2.0 - 26, h / 2.0 - 4, 52, 5));
        g.setColor(c(0xf2c27a, 230));
        g.setClip(new Rectangle2D.Double(0, h / 2.0 - 2, w, h));
        g.draw(hs);
        g.dispose();
        yaz(b, "gezegen.png");
    }

    // ------------------------------------------------------------ arayüz
    static void panel() throws Exception {
        int w = 140, h = 480;
        BufferedImage b = img(w, h);
        Graphics2D g = g(b);
        g.setPaint(new GradientPaint(0, 0, c(0x1c2a4a), 0, h, c(0x0c1328)));
        g.fillRect(0, 0, w, h);
        // ince desen
        g.setColor(c(0xffffff, 12));
        for (int y = -w; y < h; y += 14) g.draw(new Line2D.Double(0, y, w, y + w));
        // iç kenar parlaklığı (oyun alanı tarafı = sağ)
        g.setPaint(new GradientPaint(w - 10, 0, c(0x000000, 0), w, 0, c(0x000000, 140)));
        g.fillRect(w - 10, 0, 10, h);
        g.setColor(c(0x5f7bbf, 160));
        g.fillRect(w - 2, 0, 2, h);
        g.dispose();
        yaz(b, "panel.png");
    }

    static void oklar() throws Exception {
        int s = 112;
        BufferedImage b = img(s * 2, s);
        for (int f = 0; f < 2; f++) {
            Graphics2D g = g(b);
            g.translate(f * s, 0);
            Ellipse2D d = new Ellipse2D.Double(6, 6, s - 12, s - 12);
            if (f == 0) {
                g.setPaint(new GradientPaint(0, 6, c(0x34507f), 0, s, c(0x1a2a4d)));
            } else {
                g.setPaint(new GradientPaint(0, 6, c(0xffc94d), 0, s, c(0xf08a1c)));
            }
            g.fill(d);
            cizgi(g, d, f == 0 ? 0x6f8fd6 : 0xfff0b0, 3f);
            // sola bakan ok
            Path2D o = new Path2D.Double();
            double m = s / 2.0;
            o.moveTo(m - 24, m);
            o.lineTo(m + 6, m - 26);
            o.lineTo(m + 6, m - 11);
            o.lineTo(m + 24, m - 11);
            o.lineTo(m + 24, m + 11);
            o.lineTo(m + 6, m + 11);
            o.lineTo(m + 6, m + 26);
            o.closePath();
            g.setColor(f == 0 ? c(0xdfe8ff) : c(0x5a2a00));
            g.fill(o);
            g.dispose();
        }
        yaz(b, "ok.png");
    }

    static void durdurBtn() throws Exception {
        int s = 52;
        BufferedImage b = img(s, s);
        Graphics2D g = g(b);
        RoundRectangle2D r = new RoundRectangle2D.Double(3, 3, s - 6, s - 6, 16, 16);
        g.setPaint(new GradientPaint(0, 0, c(0x3c5a92), 0, s, c(0x1d2d52)));
        g.fill(r);
        cizgi(g, r, 0x7f9be0, 2.2f);
        g.setColor(c(0xeef3ff));
        g.fill(new RoundRectangle2D.Double(17, 15, 6, 22, 3, 3));
        g.fill(new RoundRectangle2D.Double(29, 15, 6, 22, 3, 3));
        g.dispose();
        yaz(b, "durdur.png");
    }

    static void butonlar() throws Exception {
        int w = 300, h = 48;
        BufferedImage b = img(w, h * 2);
        for (int f = 0; f < 2; f++) {
            Graphics2D g = g(b);
            g.translate(0, f * h);
            RoundRectangle2D r = new RoundRectangle2D.Double(2, 2, w - 4, h - 5, 22, 22);
            // gölge
            g.setColor(c(0x000000, 70));
            g.fill(new RoundRectangle2D.Double(2, 5, w - 4, h - 5, 22, 22));
            if (f == 0) {
                g.setPaint(new GradientPaint(0, 2, c(0xffffff), 0, h, c(0xd6e4f5)));
            } else {
                g.setPaint(new GradientPaint(0, 2, c(0xffd65c), 0, h, c(0xf58f1f)));
            }
            g.fill(r);
            g.setColor(c(0xffffff, f == 0 ? 160 : 120));
            g.fill(new RoundRectangle2D.Double(10, 5, w - 20, h * 0.32, 14, 14));
            cizgi(g, r, f == 0 ? 0x6b84a8 : 0xa8520a, 2.2f);
            g.dispose();
        }
        yaz(b, "buton.png");
    }

    static Font font(int boyut) {
        String[] adlar = {"Segoe UI Black", "Arial Black", "Arial"};
        for (int i = 0; i < adlar.length; i++) {
            Font f = new Font(adlar[i], Font.BOLD, boyut);
            if (f.getFamily().equals(adlar[i])) return f;
        }
        return new Font(Font.SANS_SERIF, Font.BOLD, boyut);
    }

    static void logo(String ad, int boyut, int w, int h) throws Exception {
        BufferedImage b = img(w, h);
        Graphics2D g = g(b);
        Font f = font(boyut);
        String s = "DoTheJump";
        java.awt.font.GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), s);
        Shape sh = gv.getOutline();
        Rectangle2D bb = sh.getBounds2D();
        double sk = Math.min((w - boyut * 0.35) / bb.getWidth(), (h - boyut * 0.3) / bb.getHeight());
        AffineTransform at = new AffineTransform();
        at.translate(w / 2.0, h / 2.0);
        at.rotate(Math.toRadians(-4));
        at.scale(sk, sk);
        at.translate(-bb.getCenterX(), -bb.getCenterY());
        Shape t = at.createTransformedShape(sh);
        Rectangle2D tb = t.getBounds2D();
        float kal = boyut * 0.22f;
        // gölge
        g.translate(0, boyut * 0.07);
        g.setColor(c(0x0b1530, 150));
        g.setStroke(new BasicStroke(kal, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(t);
        g.fill(t);
        g.translate(0, -boyut * 0.07);
        // dış kontur
        g.setColor(c(0x1b2b57));
        g.draw(t);
        g.setStroke(new BasicStroke(kal * 0.45f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Color.white);
        g.draw(t);
        // dolgu
        g.setPaint(new GradientPaint(0, (float) tb.getY(), c(0xffe45c), 0, (float) tb.getMaxY(), c(0xff7a1a)));
        g.fill(t);
        // parlama
        Shape eski = g.getClip();
        g.clip(t);
        g.setColor(c(0xffffff, 90));
        g.fill(new Rectangle2D.Double(0, tb.getY(), w, tb.getHeight() * 0.38));
        g.setClip(eski);
        g.dispose();
        yaz(b, ad);
    }

    /** 0-9 rakamları, sabit genişlikli şerit; beyaz dolgu koyu kontur. */
    static void rakamlar(String ad, int yuk) throws Exception {
        int gw = (int) Math.round(yuk * 0.68);
        BufferedImage b = img(gw * 10, yuk);
        Font f = font((int) Math.round(yuk * 0.95));
        for (int i = 0; i < 10; i++) {
            Graphics2D g = g(b);
            g.translate(i * gw, 0);
            java.awt.font.GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), String.valueOf(i));
            Shape sh = gv.getOutline();
            Rectangle2D bb = sh.getBounds2D();
            double sk = (yuk * 0.80) / bb.getHeight();
            AffineTransform at = new AffineTransform();
            at.translate(gw / 2.0, yuk / 2.0);
            at.scale(sk, sk);
            at.translate(-bb.getCenterX(), -bb.getCenterY());
            Shape t = at.createTransformedShape(sh);
            g.setStroke(new BasicStroke(yuk * 0.14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(c(0x14204a));
            g.draw(t);
            g.setPaint(new GradientPaint(0, 2, c(0xffffff), 0, yuk, c(0xcfe0ff)));
            g.fill(t);
            g.dispose();
        }
        yaz(b, ad);
    }

    static void ikon() throws Exception {
        int s = 64;
        BufferedImage b = img(s, s);
        Graphics2D g = g(b);
        RoundRectangle2D r = new RoundRectangle2D.Double(1, 1, s - 2, s - 2, 18, 18);
        g.setPaint(new GradientPaint(0, 0, c(0x4fb3f0), 0, s, c(0xbfe9ff)));
        g.fill(r);
        Shape eski = g.getClip();
        g.clip(r);
        g.setPaint(new GradientPaint(0, 46, c(0x6cc24a), 0, s, c(0x2f7d2a)));
        g.fill(new Ellipse2D.Double(-10, 50, s + 20, 30));
        AffineTransform at = g.getTransform();
        g.translate(6, 3);
        g.scale(0.92, 0.92);
        pitiCiz(g, 2);
        g.setTransform(at);
        g.setClip(eski);
        cizgi(g, r, 0x1e5fa8, 2f);
        g.dispose();
        yaz(b, "ikon.png");
    }
}
