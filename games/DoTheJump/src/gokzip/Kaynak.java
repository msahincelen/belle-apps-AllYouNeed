package gokzip;

import java.util.Vector;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/** Görseller, yazı tipleri ve ortak çizim yardımcıları. */
final class Kaynak {

    static Image oyuncu, oyuncuDon, platform, yay, trambolin, roket, kalkan, balon, yildiz,
            dusman1, dusman2, bulut1, bulut2, bulut3, tepe, ay, gezegen, panel, ok, durdur,
            buton, logo, logoK, rakam, rakamK;

    static final Font F_BUYUK = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD, Font.SIZE_LARGE);
    static final Font F_ORTA = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD, Font.SIZE_MEDIUM);
    static final Font F_KUCUK = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN, Font.SIZE_SMALL);
    static final Font F_KUCUK_K = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD, Font.SIZE_SMALL);

    static final int TL = Graphics.TOP | Graphics.LEFT;
    static final int TH = Graphics.TOP | Graphics.HCENTER;

    static void logoYukle() {
        logo = resim("logo.png");
    }

    /** Görselleri yükler; ilerleme 0..1 arası parca/toplam olarak geri bildirilir. */
    static void yukle(Oyun ilerleme) {
        String[] adlar = {"oyuncu", "oyuncu_don", "platform", "yay", "trambolin", "roket", "kalkan",
                "balon", "yildiz", "dusman1", "dusman2", "bulut1", "bulut2", "bulut3", "tepe", "ay",
                "gezegen", "panel", "ok", "durdur", "buton", "logo_k", "rakam", "rakam_k"};
        Image[] r = new Image[adlar.length];
        for (int i = 0; i < adlar.length; i++) {
            r[i] = resim(adlar[i] + ".png");
            if (ilerleme != null) ilerleme.yuklemeIlerle((i + 1) * 100 / adlar.length);
        }
        int i = 0;
        oyuncu = r[i++]; oyuncuDon = r[i++]; platform = r[i++]; yay = r[i++]; trambolin = r[i++];
        roket = r[i++]; kalkan = r[i++]; balon = r[i++]; yildiz = r[i++]; dusman1 = r[i++];
        dusman2 = r[i++]; bulut1 = r[i++]; bulut2 = r[i++]; bulut3 = r[i++]; tepe = r[i++];
        ay = r[i++]; gezegen = r[i++]; panel = r[i++]; ok = r[i++]; durdur = r[i++];
        buton = r[i++]; logoK = r[i++]; rakam = r[i++]; rakamK = r[i];
    }

    private static Image resim(String ad) {
        try {
            return Image.createImage("/" + ad);
        } catch (Throwable t) {
            return null;
        }
    }

    // ------------------------------------------------------------ yazı
    /** Konturlu yazı (okunaklı olsun diye 4 yönde koyu gölge). */
    static void yazi(Ciz g, String s, int x, int y, int anchor, int renk, int kontur) {
        g.kenarliYazi(s, x, y, anchor, renk, kontur);
    }

    /** Görsel rakam yazı tipiyle sayı çizer. hiza: -1 sol, 0 orta, 1 sağ */
    static void sayi(Ciz g, int n, int x, int y, int hiza, boolean kucuk) {
        Image im = kucuk ? rakamK : rakam;
        String s = String.valueOf(n);
        if (im == null) {
            g.setFont(kucuk ? F_ORTA : F_BUYUK);
            int a = hiza < 0 ? Graphics.LEFT : (hiza > 0 ? Graphics.RIGHT : Graphics.HCENTER);
            yazi(g, s, x, y, Graphics.TOP | a, 0xffffff, 0x14204a);
            return;
        }
        int gw = im.getWidth() / 10, h = im.getHeight();
        int adim = gw - (kucuk ? 2 : 3);
        int top = adim * (s.length() - 1) + gw;
        int bx = hiza < 0 ? x : (hiza > 0 ? x - top : x - top / 2);
        for (int i = 0; i < s.length(); i++) {
            int d = s.charAt(i) - '0';
            g.drawRegion(im, d * gw, 0, gw, h, Sprite.TRANS_NONE, bx + i * adim, y, TL);
        }
    }

    static int sayiYuk(boolean kucuk) {
        Image im = kucuk ? rakamK : rakam;
        return im == null ? (kucuk ? F_ORTA : F_BUYUK).getHeight() : im.getHeight();
    }

    /** Metni verilen genişliğe sığacak satırlara böler. */
    static Vector sar(String metin, Font f, int gen) {
        Vector v = new Vector();
        int bas = 0;
        int n = metin.length();
        while (bas < n) {
            int son = bas, iyi = -1;
            while (son <= n) {
                if (son == n || metin.charAt(son) == ' ') {
                    if (f.stringWidth(metin.substring(bas, son)) <= gen) iyi = son;
                    else break;
                }
                son++;
            }
            if (iyi <= bas) { // tek kelime sığmıyor: harf harf kes
                iyi = bas + 1;
                while (iyi < n && f.stringWidth(metin.substring(bas, iyi + 1)) <= gen) iyi++;
            }
            v.addElement(metin.substring(bas, iyi));
            bas = iyi;
            while (bas < n && metin.charAt(bas) == ' ') bas++;
        }
        return v;
    }

    // ------------------------------------------------------------ kutular
    /** Yuvarlatılmış, dikey renk geçişli, kenarlı panel. */
    static void kutu(Ciz g, int x, int y, int w, int h, int ust, int alt, int kenar) {
        g.setColor(0x0b1530);
        g.fillRoundRect(x + 2, y + 4, w, h, 24, 24);
        g.setColor(alt);
        g.fillRoundRect(x, y, w, h, 24, 24);
        g.setColor(ust);
        g.fillRoundRect(x, y, w, Math.min(h, 26), 24, 24);
        int bas = y + 12, son = y + h - 12;
        for (int yy = bas; yy < son; yy += 6) {
            g.setColor(karistir(ust, alt, (float) (yy - y) / h));
            g.fillRect(x, yy, w, Math.min(6, son - yy));
        }
        g.setColor(kenar);
        g.drawRoundRect(x, y, w - 1, h - 1, 24, 24);
        g.drawRoundRect(x + 1, y + 1, w - 3, h - 3, 22, 22);
    }

    static final int BTN_W = 300, BTN_H = 48;

    static int btnW() {
        return buton == null ? BTN_W : buton.getWidth();
    }

    static int btnH() {
        return buton == null ? BTN_H : buton.getHeight() / 2;
    }

    /** Menü düğmesi; secili ise turuncu. */
    static void dugme(Ciz g, String s, int x, int y, boolean secili) {
        int w = btnW(), h = btnH();
        if (buton != null) {
            g.drawRegion(buton, 0, secili ? h : 0, w, h, Sprite.TRANS_NONE, x, y, TL);
        } else {
            kutu(g, x, y, w, h - 4, secili ? 0xffd65c : 0xffffff, secili ? 0xf58f1f : 0xd6e4f5, 0x6b84a8);
        }
        g.setFont(F_ORTA);
        int ty = y + (h - 4 - F_ORTA.getHeight()) / 2 + 1;
        g.setColor(secili ? 0x5a2a00 : 0x1b2b57);
        g.drawString(s, x + w / 2, ty, TH);
    }

    static int karistir(int a, int b, float t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        int ra = (a >> 16) & 255, ga = (a >> 8) & 255, ba = a & 255;
        int rb = (b >> 16) & 255, gb = (b >> 8) & 255, bb = b & 255;
        return ((int) (ra + (rb - ra) * t) << 16) | ((int) (ga + (gb - ga) * t) << 8) | (int) (ba + (bb - ba) * t);
    }

    private Kaynak() {
    }
}
