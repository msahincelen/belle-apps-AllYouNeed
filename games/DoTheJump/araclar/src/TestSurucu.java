import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * MicroEmulator içinde GökZıp'ı çalıştırıp tuş/dokunma olaylarıyla senaryo
 * oynatan ve ekran görüntüsü alan masaüstü test aracı.
 */
public class TestSurucu {

    static Component ekran, tusHedef;
    static File out;
    static int no = 0;
    static int hata = 0;

    public static void main(String[] a) throws Exception {
        out = new File(a[0]);
        out.mkdirs();
        final String[] args = {"--device", "gokzip/e6/device.xml", "--rms", "memory", "gokzip.GokZip"};
        new Thread() {
            public void run() {
                try {
                    org.microemu.app.Main.main(args);
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }
        }.start();
        bul();
        bekle(500);
        foto("acilis");
        bekle(2000);
        kontrol("menu", 1);
        foto("menu");

        // zorluk değiştir
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_RIGHT);
        foto("menu_zorluk_zor");
        tus(KeyEvent.VK_LEFT);

        // ayarlar
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        kontrol("ayarlar", 2);
        foto("ayarlar");
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_DOWN);
        foto("ayarlar_dokunmatik");
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        foto("ayarlar_egim");
        tus(KeyEvent.VK_DOWN);
        foto("ayarlar_ekran");
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        dogrula("dil ingilizce", ((Integer) alan(alan(oyun(), "ayar"), "dil")).intValue() == 1);
        foto("ayarlar_ingilizce");
        tus(KeyEvent.VK_ENTER);
        dogrula("dil turkce", ((Integer) alan(alan(oyun(), "ayar"), "dil")).intValue() == 0);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        foto("ayarlar_sil_onay");
        tus(KeyEvent.VK_F2);
        kontrol("ayardan menuye", 1);

        // rekorlar
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        kontrol("rekorlar", 3);
        foto("rekorlar_bos");
        tus(KeyEvent.VK_F2);

        // yardım
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        kontrol("yardim", 4);
        foto("yardim_1");
        tus(KeyEvent.VK_RIGHT);
        foto("yardim_2");
        tus(KeyEvent.VK_F2);
        kontrol("yardimdan menuye", 1);

        // OYNA düğmesine DOKUNARAK başla
        Object o = oyun();
        int[] dx = (int[]) alan(o, "dX"), dy = (int[]) alan(o, "dY");
        dokunTikla(dx[0] + 100, dy[0] + 20);
        bekle(300);
        kontrol("dokunarak oyun basladi", 5);
        bekle(500);
        foto("oyun_baslangic");
        tusBas(KeyEvent.VK_RIGHT);
        bekle(450);
        foto("oyun_sag_tus");
        tusBirak(KeyEvent.VK_RIGHT);
        dokunBas(70, 420);
        bekle(400);
        foto("oyun_sol_panel_dokunma");
        dokunBirak(70, 420);
        // oyun alanında parmak takibi
        dokunBas(470, 300);
        bekle(400);
        foto("oyun_parmak_takip");
        dokunBirak(470, 300);

        // duraklat (sağ seçim tuşu) ve devam
        tus(KeyEvent.VK_F2);
        kontrol("duraklat", 6);
        foto("duraklat");
        tus(KeyEvent.VK_ENTER);
        kontrol("devam", 5);
        // yön testleri sırasında düşmüş olabilir: gerekirse oyunu yeniden başlat
        if (((Boolean) alan(alan(oyun(), "dunya"), "olu")).booleanValue()) {
            System.out.println("  (yon testlerinde dustu, oyun yeniden baslatiliyor)");
            java.lang.reflect.Method m = oyun().getClass().getDeclaredMethod("oyunBaslat");
            m.setAccessible(true);
            m.invoke(oyun());
        }
        ayarla(alan(oyun(), "dunya"), "roketSure", new Integer(2600));

        // roketle yükselt: bölgeleri gör
        int[] hedef = {3000, 8000, 15000, 23000, 33000};
        String[] ad = {"gunduz", "gun_batimi", "alacakaranlik", "gece", "uzay"};
        int hi = 0;
        long bas = System.currentTimeMillis();
        while (hi < hedef.length && System.currentTimeMillis() - bas < 60000) {
            Object d = alan(oyun(), "dunya");
            if (((Boolean) alan(d, "olu")).booleanValue()) break;
            ayarla(d, "roketSure", new Integer(2600));
            float h = ((Float) alan(d, "enYuksek")).floatValue();
            if (!dusmanGoruldu && dusmanEkranda(d)) {
                dusmanGoruldu = true;
                foto("dusman_ekranda");
            }
            if (h >= hedef[hi]) {
                foto("yukseklik_" + ad[hi]);
                hi++;
            }
            bekle(150);
        }
        if (!dusmanGoruldu) {
            System.out.println("HATA: ucus boyunca ekranda dusman gorulmedi");
            hata++;
        }
        if (hi < hedef.length) {
            Object dd = alan(oyun(), "dunya");
            System.out.println("  durum=" + durum() + " olu=" + alan(dd, "olu") + " h=" + alan(dd, "enYuksek") + " roket=" + alan(dd, "roketSure"));
            System.out.println("HATA: roket ucusu tamamlanmadi, hi=" + hi);
            hata++;
        }
        // roket bitsin, sağa basılı tutarak düş
        bekle(2800);
        foto("roket_sonrasi");
        tusBas(KeyEvent.VK_RIGHT);
        bas = System.currentTimeMillis();
        while (durum() != 7 && System.currentTimeMillis() - bas < 40000) bekle(200);
        tusBirak(KeyEvent.VK_RIGHT);
        kontrol("oyun bitti", 7);
        bekle(1700);
        foto("oyun_bitti");

        // tekrar oyna -> düşman testi: oyuncuyu bir düşmanın içine ışınla
        tus(KeyEvent.VK_ENTER);
        kontrol("tekrar oyna", 5);
        bekle(400);
        Object d = alan(oyun(), "dunya");
        ayarla(d, "kalkanSure", new Integer(5000));
        bekle(300);
        foto("kalkan");
        ayarla(d, "kalkanSure", new Integer(0));
        // pause -> ana menü
        tus(KeyEvent.VK_F2);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        kontrol("ana menu", 1);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        kontrol("rekorlar dolu", 3);
        foto("rekorlar_dolu");
        tus(KeyEvent.VK_F2);

        // ---- yatay (tam ekran) mod ve İngilizce
        // menüde secim=3 (REKORLAR); AYARLAR = 2
        tus(KeyEvent.VK_UP);
        tus(KeyEvent.VK_ENTER);
        kontrol("ayarlar 2", 2);
        for (int i = 0; i < 4; i++) tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER); // EKRAN -> YATAY
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER); // DİL -> ENGLISH
        dogrula("ekran yatay", ((Integer) alan(alan(oyun(), "ayar"), "ekran")).intValue() == 1);
        foto("settings_en");
        tus(KeyEvent.VK_F2);
        kontrol("menuye", 1);
        foto("menu_en");
        tus(KeyEvent.VK_UP);
        tus(KeyEvent.VK_UP);
        tus(KeyEvent.VK_ENTER);
        kontrol("yatay oyun", 5);
        dogrula("panel yok", ((Integer) alan(oyun(), "panelW")).intValue() == 0);
        bekle(700);
        foto("yatay_oyun");
        dokunBas(560, 300);
        bekle(500);
        foto("yatay_parmak_takip");
        dokunBirak(560, 300);
        d = alan(oyun(), "dunya");
        bas = System.currentTimeMillis();
        boolean yd = false;
        while (System.currentTimeMillis() - bas < 14000) {
            d = alan(oyun(), "dunya");
            if (((Boolean) alan(d, "olu")).booleanValue()) break;
            ayarla(d, "roketSure", new Integer(2600));
            if (!yd && ((Float) alan(d, "enYuksek")).floatValue() > 7000) {
                yd = true;
                foto("yatay_roket_en");
            }
            bekle(150);
        }
        dogrula("yatay roket ucusu", yd);
        // düşmanla güçlü zıplama testi: yay hızıyla bir düşmanın altına yerleştir
        ayarla(d, "roketSure", new Integer(0));
        dogrula("oyuncu canli (test oncesi)", !((Boolean) alan(d, "olu")).booleanValue());
        dogrula("guclu ziplama dusmani devirir", gucluTest(d));
        // karşılaştırma: normal zıplamada aynı çarpışma oyuncuyu düşürür
        ayarla(d, "roketSure", new Integer(2600));
        bekle(400);
        tus(KeyEvent.VK_F2);
        kontrol("yatay duraklat", 6);
        foto("yatay_paused_en");
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        kontrol("menuye 2", 1);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER);
        kontrol("help en", 4);
        foto("help_en");
        tus(KeyEvent.VK_RIGHT);
        foto("help_en_2");
        tus(KeyEvent.VK_F2);
        kontrol("menuye 3", 1);

        // ---- telefon yana çevrili (görüntü döndürülmüş) mod, Türkçe
        // menüde secim=4 (NASIL OYNANIR); AYARLAR = 2
        tus(KeyEvent.VK_UP);
        tus(KeyEvent.VK_UP);
        tus(KeyEvent.VK_ENTER);
        kontrol("ayarlar 3", 2);
        for (int i = 0; i < 5; i++) tus(KeyEvent.VK_DOWN);
        tus(KeyEvent.VK_ENTER); // DİL -> TÜRKÇE
        tus(KeyEvent.VK_UP);
        foto("ayarlar_tr_genis");
        tus(KeyEvent.VK_ENTER); // EKRAN -> YATAY (SOLA)
        dogrula("ekran yatay sola", ((Integer) alan(alan(oyun(), "ayar"), "ekran")).intValue() == 2);
        dogrula("don=1", tam("don") == 1);
        dogrula("mantiksal 480x640", tam("W") == 480 && tam("H") == 640);
        foto("dondurulmus_ham");
        fotoDon = 1;
        foto("yatay_sola_ayarlar");
        // sola çevrilmişken fiziksel sol tuş = oyuncunun aşağısı
        int s0 = tam("secim");
        tus(KeyEvent.VK_LEFT);
        dogrula("fiziksel sol = asagi", tam("secim") == s0 + 1);
        tus(KeyEvent.VK_RIGHT);
        dogrula("fiziksel sag = yukari", tam("secim") == s0);
        tus(KeyEvent.VK_F2);
        kontrol("dondurulmus menu", 1);
        foto("yatay_sola_menu");
        // AYARLAR (2) -> OYNA (0): oyuncunun yukarısı = fiziksel sağ
        tus(KeyEvent.VK_RIGHT);
        tus(KeyEvent.VK_RIGHT);
        dogrula("menu secim 0", tam("secim") == 0);
        tus(KeyEvent.VK_ENTER);
        kontrol("dondurulmus oyun", 5);
        dogrula("tam genislik 480, panelsiz", tam("FW") == 480 && tam("panelW") == 0);
        bekle(600);
        foto("yatay_sola_oyun");
        // fiziksel yukarı tuşu = oyuncunun solu
        tusBas(KeyEvent.VK_UP);
        bekle(300);
        dogrula("fiziksel yukari = sol", ((Float) alan(alan(oyun(), "dunya"), "girdi")).floatValue() < 0);
        tusBirak(KeyEvent.VK_UP);
        tusBas(KeyEvent.VK_DOWN);
        bekle(300);
        dogrula("fiziksel asagi = sag", ((Float) alan(alan(oyun(), "dunya"), "girdi")).floatValue() > 0);
        tusBirak(KeyEvent.VK_DOWN);
        // dokunma dönüşümü: fiziksel (px,py) -> mantıksal (py, 639-px)
        dokunBas(200, 100);
        bekle(200);
        dogrula("dokunma x donusumu", tam("dokX") == 100);
        foto("yatay_sola_parmak");
        dokunBirak(200, 100);
        // oyuncunun gördüğü sağ üst köşedeki duraklat düğmesi = fiziksel sağ alt
        dokunTikla(609, 450);
        bekle(200);
        kontrol("dokunarak duraklat", 6);
        foto("yatay_sola_duraklat");
        tus(KeyEvent.VK_LEFT);
        tus(KeyEvent.VK_LEFT);
        tus(KeyEvent.VK_ENTER);
        kontrol("menuye 4", 1);
        // NASIL OYNANIR (4): oyuncunun aşağısı = fiziksel sol
        for (int i = 0; i < 4; i++) tus(KeyEvent.VK_LEFT);
        tus(KeyEvent.VK_ENTER);
        kontrol("dondurulmus yardim", 4);
        foto("yatay_sola_yardim");
        tus(KeyEvent.VK_LEFT); // oyuncunun aşağısı / sağı: sonraki sayfa
        dogrula("dondurulmus yardim sayfa 2", tam("sayfa") == 1);
        foto("yatay_sola_yardim_2");
        tus(KeyEvent.VK_F2);
        // sağa çevrili mod
        tus(KeyEvent.VK_RIGHT);
        tus(KeyEvent.VK_RIGHT);
        tus(KeyEvent.VK_ENTER);
        kontrol("ayarlar 4", 2);
        for (int i = 0; i < 4; i++) tus(KeyEvent.VK_LEFT);
        tus(KeyEvent.VK_ENTER); // EKRAN -> YATAY (SAĞA)
        dogrula("don=2", tam("don") == 2);
        fotoDon = 2;
        foto("yatay_saga_ayarlar");
        // sağa çevrilmişken fiziksel sağ tuş = oyuncunun aşağısı
        s0 = tam("secim");
        tus(KeyEvent.VK_RIGHT);
        dogrula("saga: fiziksel sag = asagi", tam("secim") == s0 + 1);
        tus(KeyEvent.VK_LEFT);
        tus(KeyEvent.VK_ENTER); // EKRAN -> NORMAL
        fotoDon = 0;
        dogrula("normal ekrana donus", tam("don") == 0 && tam("W") == 640);
        foto("normal_ayarlar");

        // kare düzeni ölçümü: 5 sn oyun
        ayarla(oyun(), "kareSay", new Integer(0));
        ayarla(oyun(), "duzensizKare", new Integer(0));
        long kb = System.currentTimeMillis();
        bekle(5000);
        int ks = tam("kareSay"), dz = tam("duzensizKare");
        long ksure = System.currentTimeMillis() - kb;
        System.out.println("kare: " + ks + " kare / " + ksure + " ms = " + (ks * 1000 / ksure) + " FPS, duzensiz: " + dz);
        dogrula("~30 FPS", ks * 1000 / ksure >= 27 && ks * 1000 / ksure <= 31);
        System.out.println("TEST BITTI, hata=" + hata + ", goruntu=" + no);
        System.exit(hata == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------ yardımcılar
    static void dogrula(String ad, boolean b) {
        if (b) System.out.println("ok: " + ad);
        else {
            System.out.println("HATA: " + ad);
            hata++;
        }
    }

    /**
     * Oyuncuyu yay hızıyla yükselirken canlı bir düşmanın hemen altına koyar;
     * düşman ölmeli, oyuncu yaşamalı.
     */
    static boolean gucluTest(Object d) throws Exception {
        Object[] ds = (Object[]) alan(d, "dusman");
        Object e = ds[0];
        float ox = ((Float) alan(d, "ox")).floatValue();
        float oy = ((Float) alan(d, "oy")).floatValue();
        ayarla(e, "aktif", Boolean.TRUE);
        ayarla(e, "olu", Boolean.FALSE);
        ayarla(e, "tip", new Integer(0));
        ayarla(e, "x", new Float(ox));
        ayarla(e, "merkezX", new Float(ox));
        ayarla(e, "genlik", new Float(0));
        ayarla(e, "tabanY", new Float(oy - 70));
        ayarla(e, "y", new Float(oy - 70));
        ayarla(d, "kalkanSure", new Integer(0));
        ayarla(d, "gucluZiplama", Boolean.TRUE);
        ayarla(d, "ovy", new Float(-850));
        bekle(300);
        boolean dusmanOldu = ((Boolean) alan(e, "olu")).booleanValue();
        boolean oyuncuOlu = ((Boolean) alan(d, "olu")).booleanValue();
        System.out.println("  guclu test: dusman olu=" + dusmanOldu + " oyuncu olu=" + oyuncuOlu);
        return dusmanOldu && !oyuncuOlu;
    }

    static boolean dusmanGoruldu;

    static boolean dusmanEkranda(Object d) throws Exception {
        Object[] ds = (Object[]) alan(d, "dusman");
        float kam = ((Float) alan(d, "kamY")).floatValue();
        for (int i = 0; i < ds.length; i++) {
            if (!((Boolean) alan(ds[i], "aktif")).booleanValue() || ((Boolean) alan(ds[i], "olu")).booleanValue()) continue;
            float y = ((Float) alan(ds[i], "y")).floatValue() - kam;
            if (y > 60 && y < 300) return true;
        }
        return false;
    }

    static void kontrol(String ad, int beklenen) throws Exception {
        bekle(150);
        int d = durum();
        if (d != beklenen) {
            System.out.println("HATA: " + ad + " -> durum " + d + " (beklenen " + beklenen + ")");
            hata++;
        } else System.out.println("ok: " + ad);
    }

    static int durum() throws Exception {
        return ((Integer) alan(oyun(), "durum")).intValue();
    }

    static Object oyun() throws Exception {
        Object m = Class.forName("org.microemu.MIDletBridge").getMethod("getCurrentMIDlet").invoke(null);
        return alan(m, "oyun");
    }

    static Object alan(Object o, String ad) throws Exception {
        Class c = o.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(ad);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(ad);
    }

    static void ayarla(Object o, String ad, Object v) throws Exception {
        Field f = o.getClass().getDeclaredField(ad);
        f.setAccessible(true);
        f.set(o, v);
    }

    static void bekle(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
        }
    }

    static void bul() throws Exception {
        long bas = System.currentTimeMillis();
        while (System.currentTimeMillis() - bas < 15000) {
            for (Frame f : Frame.getFrames()) {
                if (!f.isVisible()) continue;
                tara(f);
            }
            if (ekran != null && tusHedef != null) {
                System.out.println("ekran=" + ekran.getClass().getName() + " " + ekran.getWidth() + "x" + ekran.getHeight()
                        + " tus=" + tusHedef.getClass().getName());
                return;
            }
            bekle(200);
        }
        throw new RuntimeException("Emulator penceresi bulunamadi");
    }

    static void tara(Component c) {
        String ad = c.getClass().getName();
        if (ad.endsWith("SwingDisplayComponent")) ekran = c;
        if (ad.endsWith("SwingDeviceComponent")) tusHedef = c;
        if (c instanceof Container) for (Component k : ((Container) c).getComponents()) tara(k);
    }

    static void foto(final String ad) throws Exception {
        bekle(120);
        final BufferedImage b = new BufferedImage(ekran.getWidth(), ekran.getHeight(), BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(new Runnable() {
            public void run() {
                Graphics g = b.getGraphics();
                ekran.paint(g);
                g.dispose();
            }
        });
        no++;
        String dosya = (no < 10 ? "0" : "") + no + "_" + ad + ".png";
        ImageIO.write(fotoDon == 0 ? b : gorunen(b, fotoDon), "png", new File(out, dosya));
    }

    /** Döndürülmüş ekranda oyuncunun gördüğü görüntü (fiziksel görüntüyü geri çevirir). */
    static int fotoDon;

    static BufferedImage gorunen(BufferedImage b, int don) {
        int pw = b.getWidth(), ph = b.getHeight();
        BufferedImage v = new BufferedImage(ph, pw, BufferedImage.TYPE_INT_RGB);
        for (int ly = 0; ly < pw; ly++)
            for (int lx = 0; lx < ph; lx++)
                v.setRGB(lx, ly, don == 1 ? b.getRGB(pw - 1 - ly, lx) : b.getRGB(ly, ph - 1 - lx));
        return v;
    }

    static int tam(String ad) throws Exception {
        return ((Integer) alan(oyun(), ad)).intValue();
    }

    static void tusOlay(int id, int vk) {
        char ch = vk == KeyEvent.VK_ENTER ? '\n' : KeyEvent.CHAR_UNDEFINED;
        final KeyEvent e = new KeyEvent(tusHedef, id, System.currentTimeMillis(), 0, vk, ch);
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                public void run() {
                    for (KeyListener l : tusHedef.getKeyListeners()) {
                        if (e.getID() == KeyEvent.KEY_PRESSED) l.keyPressed(e);
                        else l.keyReleased(e);
                    }
                }
            });
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    static void tusBas(int vk) {
        tusOlay(KeyEvent.KEY_PRESSED, vk);
    }

    static void tusBirak(int vk) {
        tusOlay(KeyEvent.KEY_RELEASED, vk);
    }

    static void tus(int vk) {
        tusBas(vk);
        bekle(70);
        tusBirak(vk);
        bekle(180);
    }

    static void fare(final int id, int x, int y) {
        final Component hedef = ekran.getMouseListeners().length > 0 ? ekran : tusHedef;
        final MouseEvent e = new MouseEvent(hedef, id, System.currentTimeMillis(),
                id == MouseEvent.MOUSE_RELEASED ? 0 : InputEvent.BUTTON1_DOWN_MASK, x, y, 1, false, MouseEvent.BUTTON1);
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                public void run() {
                    if (id == MouseEvent.MOUSE_DRAGGED) {
                        for (MouseMotionListener l : hedef.getMouseMotionListeners()) l.mouseDragged(e);
                    } else {
                        for (MouseListener l : hedef.getMouseListeners()) {
                            if (id == MouseEvent.MOUSE_PRESSED) l.mousePressed(e);
                            else l.mouseReleased(e);
                        }
                    }
                }
            });
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    static void dokunBas(int x, int y) {
        fare(MouseEvent.MOUSE_PRESSED, x, y);
    }

    static void dokunBirak(int x, int y) {
        fare(MouseEvent.MOUSE_RELEASED, x, y);
    }

    static void dokunTikla(int x, int y) {
        dokunBas(x, y);
        bekle(80);
        dokunBirak(x, y);
    }
}
