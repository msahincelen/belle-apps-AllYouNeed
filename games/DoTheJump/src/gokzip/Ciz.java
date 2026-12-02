package gokzip;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/**
 * Çizim katmanı. Oyun her şeyi oyuncunun gördüğü (mantıksal) koordinatlarda çizer.
 * Telefon yana çevrildiğinde bu sınıf her parçayı (resim, dikdörtgen, yazı) ekrana
 * doğrudan döndürülmüş olarak çizer; tüm ekranı her karede döndürmek gerekmez.
 * Resimler drawRegion dönüşümüyle (cihazın kendi hızlı çizimi), yazılar ise bir kez
 * saydam resme çevrilip önbellekten çizilir.
 */
final class Ciz {

    private Graphics g;
    /** 0 döndürme yok, 1 saat yönünde 90° (telefon sola çevrili), 2 saat yönünün tersine 90°. */
    private int don;
    /** Mantıksal genişlik ve yükseklik. */
    private int W, H;
    private Font font;
    private int renk;

    void baglan(Graphics g, int don, int w, int h) {
        this.g = g;
        this.don = don;
        W = w;
        H = h;
        font = Font.getDefaultFont();
        renk = 0;
        g.setFont(font);
        g.setColor(0);
    }

    boolean donuk() {
        return don != 0;
    }

    // ------------------------------------------------------------ durum
    void setColor(int c) {
        renk = c & 0xffffff;
        g.setColor(c);
    }

    void setColor(int r, int gr, int b) {
        setColor((r << 16) | (gr << 8) | b);
    }

    void setFont(Font f) {
        font = f;
        if (don == 0) g.setFont(f);
    }

    // dikdörtgen dönüşümü: sonuç px, py, pw, ph alanlarına yazılır
    private int px, py, pw, ph;

    private void kutuCevir(int x, int y, int w, int h) {
        if (don == 1) {
            px = H - y - h;
            py = x;
        } else {
            px = y;
            py = W - x - w;
        }
        pw = h;
        ph = w;
    }

    void setClip(int x, int y, int w, int h) {
        if (don == 0) {
            g.setClip(x, y, w, h);
            return;
        }
        kutuCevir(x, y, w, h);
        g.setClip(px, py, pw, ph);
    }

    // ------------------------------------------------------------ şekiller
    void fillRect(int x, int y, int w, int h) {
        if (don == 0) {
            g.fillRect(x, y, w, h);
            return;
        }
        kutuCevir(x, y, w, h);
        g.fillRect(px, py, pw, ph);
    }

    void fillRoundRect(int x, int y, int w, int h, int aw, int ah) {
        if (don == 0) {
            g.fillRoundRect(x, y, w, h, aw, ah);
            return;
        }
        kutuCevir(x, y, w, h);
        g.fillRoundRect(px, py, pw, ph, ah, aw);
    }

    void drawRoundRect(int x, int y, int w, int h, int aw, int ah) {
        if (don == 0) {
            g.drawRoundRect(x, y, w, h, aw, ah);
            return;
        }
        // çerçeve (w+1) x (h+1) piksel kaplar
        kutuCevir(x, y, w + 1, h + 1);
        g.drawRoundRect(px, py, pw - 1, ph - 1, ah, aw);
    }

    void fillArc(int x, int y, int w, int h, int bas, int aci) {
        if (don == 0) {
            g.fillArc(x, y, w, h, bas, aci);
            return;
        }
        kutuCevir(x, y, w, h);
        g.fillArc(px, py, pw, ph, don == 1 ? bas - 90 : bas + 90, aci);
    }

    // ------------------------------------------------------------ resimler
    void drawImage(Image im, int x, int y, int anchor) {
        if (don == 0) {
            g.drawImage(im, x, y, anchor);
            return;
        }
        drawRegion(im, 0, 0, im.getWidth(), im.getHeight(), Sprite.TRANS_NONE, x, y, anchor);
    }

    void drawRegion(Image im, int sx, int sy, int w, int h, int tr, int x, int y, int anchor) {
        if (don == 0) {
            if (tr == Sprite.TRANS_NONE) g.drawRegion(im, sx, sy, w, h, tr, x, y, anchor);
            else g.drawImage(donmusResim(im, sx, sy, w, h, tr), x, y, anchor);
            return;
        }
        boolean yanlama = tr == Sprite.TRANS_ROT90 || tr == Sprite.TRANS_ROT270
                || tr == Sprite.TRANS_MIRROR_ROT90 || tr == Sprite.TRANS_MIRROR_ROT270;
        int dw = yanlama ? h : w, dh = yanlama ? w : h;
        int lx = x, ly = y;
        if ((anchor & Graphics.HCENTER) != 0) lx -= dw / 2;
        else if ((anchor & Graphics.RIGHT) != 0) lx -= dw;
        if ((anchor & Graphics.VCENTER) != 0) ly -= dh / 2;
        else if ((anchor & Graphics.BOTTOM) != 0) ly -= dh;
        kutuCevir(lx, ly, dw, dh);
        int ctr = BIRLESIK[don][tr];
        if (ctr == Sprite.TRANS_NONE) g.drawRegion(im, sx, sy, w, h, ctr, px, py, Graphics.TOP | Graphics.LEFT);
        else g.drawImage(donmusResim(im, sx, sy, w, h, ctr), px, py, Graphics.TOP | Graphics.LEFT);
    }

    /*
     * Dönüşümlü çizim (drawRegion + döndürme/ayna) telefonda her çağrıda resmi yeniden
     * döndürür ve yavaştır. Her (resim, bölge, dönüşüm) bir kez dönüştürülüp saklanır;
     * sonraki karelerde hazır resim düz kopyalanır. Doğrudan eşlemeli önbellek:
     * çakışan yeni giriş eskisinin yerine geçer.
     */
    private static final int DN = 512;
    private static final Image[] dK = new Image[DN], dS = new Image[DN];
    private static final int[] dA = new int[DN], dB = new int[DN], dW = new int[DN], dH = new int[DN], dT = new int[DN];

    private static Image donmusResim(Image im, int sx, int sy, int w, int h, int tr) {
        int i = (System.identityHashCode(im) * 31 + sx * 7919 + sy * 104729 + w * 31 + h * 17 + tr * 1031) & (DN - 1);
        if (dK[i] == im && dA[i] == sx && dB[i] == sy && dW[i] == w && dH[i] == h && dT[i] == tr) return dS[i];
        Image r;
        try {
            r = Image.createImage(im, sx, sy, w, h, tr);
        } catch (Throwable t) {
            return im; // olmazsa (çok nadir) dönüşümsüz çiz
        }
        dK[i] = im;
        dS[i] = r;
        dA[i] = sx;
        dB[i] = sy;
        dW[i] = w;
        dH[i] = h;
        dT[i] = tr;
        return r;
    }

    /** Fiziksel ekran boyutunda hazırlanmış bir resmi dönüşümsüz çizer. */
    void hamResim(Image im) {
        g.drawImage(im, 0, 0, Graphics.TOP | Graphics.LEFT);
    }

    // ------------------------------------------------------------ yazı
    /*
     * Yazı tipiyle çizim telefonda yavaştır. Her yazı (renk ve yazı tipiyle birlikte)
     * bir kez saydam resme çevrilir, sonraki karelerde hazır resim basılır.
     * Konturlu yazı da (4 yönde gölge + dolgu, eskiden 6 çizim) tek resim olur.
     */
    void drawString(String s, int x, int y, int anchor) {
        if (s.length() == 0) return;
        if (rakamli(s)) {
            parcali(s, x, y, anchor, renk, -1);
            return;
        }
        Image im = yaziResmi(s, font, renk, -1);
        if (im == null) {
            if (don == 0) g.drawString(s, x, y, anchor);
            return;
        }
        resimYerlestir(im, im.getWidth(), im.getHeight(), 0, x, y, anchor);
    }

    /** Konturlu yazı: dolgu rengi renk, çevresinde 1 piksellik kontur. */
    void kenarliYazi(String s, int x, int y, int anchor, int renk, int kontur) {
        if (s.length() == 0) return;
        if (rakamli(s)) {
            parcali(s, x, y, anchor, renk, kontur);
            return;
        }
        Image im = yaziResmi(s, font, renk, kontur);
        if (im == null) {
            setColor(kontur);
            g.drawString(s, x - 1, y, anchor);
            g.drawString(s, x + 1, y, anchor);
            g.drawString(s, x, y + 2, anchor);
            setColor(renk);
            g.drawString(s, x, y, anchor);
            return;
        }
        // resim yazının 1 piksel solundan ve üstünden başlar
        resimYerlestir(im, im.getWidth() - 2, im.getHeight() - 3, 1, x, y, anchor);
    }

    private static boolean rakamli(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }

    /**
     * Sayı içeren yazı (skor, yükseklik) sık değişir; her değişimde yeni resim üretmemek
     * için rakamlar tek tek, aradaki yazılar parça parça önbellekten çizilir.
     */
    private void parcali(String s, int x, int y, int anchor, int renk, int kontur) {
        Font f = font;
        int n = s.length();
        int toplam = f.stringWidth(s);
        int lx = x;
        if ((anchor & Graphics.HCENTER) != 0) lx -= toplam / 2;
        else if ((anchor & Graphics.RIGHT) != 0) lx -= toplam;
        int dikey = anchor & (Graphics.TOP | Graphics.BOTTOM | Graphics.VCENTER | Graphics.BASELINE);
        if (dikey == 0) dikey = Graphics.TOP;
        int i = 0;
        while (i < n) {
            int j = i + 1;
            boolean rakam = s.charAt(i) >= '0' && s.charAt(i) <= '9';
            if (!rakam) while (j < n && !(s.charAt(j) >= '0' && s.charAt(j) <= '9')) j++;
            String p = s.substring(i, j);
            int pw = f.stringWidth(p);
            if (p.trim().length() > 0) {
                Image im = yaziResmi(p, f, renk, kontur);
                if (im != null) {
                    if (kontur < 0) resimYerlestir(im, pw, im.getHeight(), 0, lx, y, Graphics.LEFT | dikey);
                    else resimYerlestir(im, im.getWidth() - 2, im.getHeight() - 3, 1, lx, y, Graphics.LEFT | dikey);
                }
            }
            lx += pw;
            i = j;
        }
    }

    /** Yazı kutusu (w x h) hizalamasına göre resmi yerleştirir; pay: resmin kutu dışındaki sol/üst kenarı. */
    private void resimYerlestir(Image im, int w, int h, int pay, int x, int y, int anchor) {
        int lx = x, ly = y;
        if ((anchor & Graphics.HCENTER) != 0) lx -= w / 2;
        else if ((anchor & Graphics.RIGHT) != 0) lx -= w;
        if ((anchor & Graphics.BASELINE) != 0) ly -= font.getBaselinePosition();
        else if ((anchor & Graphics.VCENTER) != 0) ly -= h / 2;
        else if ((anchor & Graphics.BOTTOM) != 0) ly -= h;
        drawRegion(im, 0, 0, im.getWidth(), im.getHeight(), Sprite.TRANS_NONE, lx - pay, ly - pay, Graphics.TOP | Graphics.LEFT);
    }

    // yazı önbelleği (en az kullanılan silinir)
    private static final int ON = 128;
    private static final String[] oS = new String[ON];
    private static final Font[] oF = new Font[ON];
    private static final int[] oR = new int[ON], oK = new int[ON], oZ = new int[ON];
    private static final Image[] oI = new Image[ON];
    private static int saat;
    private static Image calisma;
    private static int[] pik = new int[0], cik = new int[0];

    private static Image yaziResmi(String s, Font f, int renk, int kontur) {
        saat++;
        int bos = -1, eski = -1;
        for (int i = 0; i < ON; i++) {
            if (oS[i] == null) {
                if (bos < 0) bos = i;
                continue;
            }
            if (oR[i] == renk && oK[i] == kontur && oF[i] == f && oS[i].equals(s)) {
                oZ[i] = saat;
                return oI[i];
            }
            if (eski < 0 || oZ[i] < oZ[eski]) eski = i;
        }
        int yer = bos >= 0 ? bos : eski;
        Image im = yaziUret(s, f, renk, kontur);
        oS[yer] = s;
        oF[yer] = f;
        oR[yer] = renk;
        oK[yer] = kontur;
        oI[yer] = im;
        oZ[yer] = saat;
        return im;
    }

    /** Yazıyı siyah zemine beyaz çizer; parlaklık saydamlık olur (kenar yumuşatma korunur). */
    private static Image yaziUret(String s, Font f, int renk, int kontur) {
        try {
            int w = f.stringWidth(s), h = f.getHeight();
            if (w <= 0 || h <= 0) return null;
            if (calisma == null || calisma.getWidth() < w || calisma.getHeight() < h)
                calisma = Image.createImage(Math.max(w, calisma == null ? 0 : calisma.getWidth()),
                        Math.max(h, calisma == null ? 0 : calisma.getHeight()));
            Graphics c = calisma.getGraphics();
            c.setColor(0);
            c.fillRect(0, 0, w, h);
            c.setColor(0xffffff);
            c.setFont(f);
            c.drawString(s, 0, 0, Graphics.TOP | Graphics.LEFT);
            if (pik.length < w * h) pik = new int[w * h];
            calisma.getRGB(pik, 0, w, 0, 0, w, h);
            if (kontur < 0) {
                int n = w * h;
                int[] o = new int[n];
                for (int i = 0; i < n; i++) o[i] = (((pik[i] >> 8) & 0xff) << 24) | renk;
                return Image.createRGBImage(o, w, h, true);
            }
            // konturlu: resim (w+2) x (h+3), dolgu (1,1)'de; kontur kaymaları Kaynak.yazi ile aynı
            int W2 = w + 2, H2 = h + 3, n2 = W2 * H2;
            if (cik.length < n2) cik = new int[n2];
            int[] dx = {-1, 1, 0, 0, 1}, dy = {0, 0, -1, 2, 1};
            int kr = (kontur >> 16) & 255, kg = (kontur >> 8) & 255, kb = kontur & 255;
            int rr = (renk >> 16) & 255, rg = (renk >> 8) & 255, rb = renk & 255;
            for (int yy = 0; yy < H2; yy++) {
                for (int xx = 0; xx < W2; xx++) {
                    int fa = maske(xx - 1, yy - 1, w, h);
                    int oa = 0;
                    for (int k = 0; k < 5; k++) {
                        int m = maske(xx - 1 - dx[k], yy - 1 - dy[k], w, h);
                        if (m > oa) oa = m;
                    }
                    int ob = oa * (255 - fa) / 255;
                    int a = fa + ob;
                    int px = 0;
                    if (a > 0) {
                        int r = (rr * fa + kr * ob) / a, gg = (rg * fa + kg * ob) / a, b = (rb * fa + kb * ob) / a;
                        px = (a << 24) | (r << 16) | (gg << 8) | b;
                    }
                    cik[yy * W2 + xx] = px;
                }
            }
            int[] o = new int[n2];
            System.arraycopy(cik, 0, o, 0, n2);
            return Image.createRGBImage(o, W2, H2, true);
        } catch (Throwable t) {
            return null;
        }
    }

    private static int maske(int x, int y, int w, int h) {
        if (x < 0 || y < 0 || x >= w || y >= h) return 0;
        return (pik[y * w + x] >> 8) & 0xff;
    }

    static void onbellekTemizle() {
        for (int i = 0; i < ON; i++) {
            oS[i] = null;
            oI[i] = null;
            oF[i] = null;
        }
    }

    // ------------------------------------------------------------ dönüşüm tablosu
    /** BIRLESIK[don][t]: önce resmin kendi dönüşümü t, sonra ekran döndürmesi. */
    private static final int[][] BIRLESIK = new int[3][8];

    static {
        // her dönüşümün 2x2 matrisi (y aşağı): x' = a x + b y, y' = c x + d y
        int[] t = {Sprite.TRANS_NONE, Sprite.TRANS_ROT90, Sprite.TRANS_ROT180, Sprite.TRANS_ROT270,
                Sprite.TRANS_MIRROR, Sprite.TRANS_MIRROR_ROT90, Sprite.TRANS_MIRROR_ROT180, Sprite.TRANS_MIRROR_ROT270};
        int[][] m = {
                {1, 0, 0, 1}, {0, -1, 1, 0}, {-1, 0, 0, -1}, {0, 1, -1, 0},
                {-1, 0, 0, 1}, {0, -1, -1, 0}, {1, 0, 0, -1}, {0, 1, 1, 0}};
        int[][] ekran = {m[0], m[1], m[3]}; // don 0, 1 (ROT90), 2 (ROT270)
        for (int d = 0; d < 3; d++) {
            for (int i = 0; i < 8; i++) {
                int[] e = ekran[d], a = m[i];
                int r0 = e[0] * a[0] + e[1] * a[2], r1 = e[0] * a[1] + e[1] * a[3];
                int r2 = e[2] * a[0] + e[3] * a[2], r3 = e[2] * a[1] + e[3] * a[3];
                for (int j = 0; j < 8; j++) {
                    if (m[j][0] == r0 && m[j][1] == r1 && m[j][2] == r2 && m[j][3] == r3) {
                        BIRLESIK[d][t[i]] = t[j];
                        break;
                    }
                }
            }
        }
    }
}
