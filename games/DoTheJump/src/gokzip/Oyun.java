package gokzip;

import java.util.Vector;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.GameCanvas;
import javax.microedition.lcdui.game.Sprite;

/**
 * Ana tuval: oyun döngüsü, ekran durumları (menü, ayarlar, rekorlar, yardım,
 * oyun, duraklatma, oyun sonu), tuş ve dokunmatik girişi.
 * Tüm giriş olayları bir kuyruğa yazılır ve oyun iş parçacığında işlenir.
 */
final class Oyun extends GameCanvas implements Runnable {

    private static final int ACILIS = 0, MENU = 1, AYARLAR = 2, REKORLAR = 3, YARDIM = 4,
            OYUN = 5, DURAK = 6, BITTI = 7;

    // soyut eylemler
    private static final int YOK = 0, SOL = 1, SAG = 2, YUKARI = 3, ASAGI = 4, ATES = 5,
            SOL_YZ = 6, SAG_YZ = 7, GERI = 8, DURAKLAT = 9;

    // olay tipleri
    private static final int O_TUS = 1, O_TUS_BIRAK = 2, O_TUS_TEKRAR = 3,
            O_DOKUN = 4, O_SURUKLE = 5, O_BIRAK = 6, O_GIZLENDI = 7;

    private final GokZip midlet;
    private final Ayar ayar = new Ayar();
    private final Ses ses = new Ses();

    private volatile boolean calisiyor;
    private volatile boolean gorunur = true;
    private int durum = ACILIS;
    private int W, H, FW, fx, panelW;
    /**
     * Döndürme: 0 yok, 1 telefon sola çevrildi (görüntü saat yönünde 90° döner),
     * 2 telefon sağa çevrildi (saat yönünün tersine 90°). W ve H her zaman
     * oyuncunun gördüğü (mantıksal) boyutlardır; PW, PH ekranın fiziksel boyutları.
     */
    private int don, PW, PH;
    private final Ciz ciz = new Ciz();
    private Dunya dunya;
    private int zaman;

    // eğim
    private EgimKaynagi egim;
    private boolean egimDenendi;

    // açılış
    private int yuklemeYuzde;

    // giriş durumu
    private boolean tusSol, tusSag, dokun;
    private int dokX, dokBolge;      // -1 sol panel, 0 oyun alanı, 1 sağ panel, 2 durdur düğmesi
    private boolean solBasili, sagBasili;

    // listeler
    private int secim, basili = -1;
    private final int[] dX = new int[8], dY = new int[8];
    private int dN;
    private boolean silOnay;
    private int sayfa, sekme;
    // rekor/yardım ekranındaki dokunma alanları
    private int geriX, geriY, sekmeY, sekmeX0, sekmeW, okSolX, okSagX, okY;

    // oyun sonu
    private Image donmus, cizimTamponu, solArka, sagArka;
    private int[] pikseller;
    private int bittiSure, bittiSkor, bittiMetre, bittiSira, bittiYildiz, bittiEzilen;
    private boolean yeniRekor;

    // olay kuyruğu
    private final int[] kTip = new int[64], kA = new int[64], kB = new int[64];
    private int kBas, kSon;

    Oyun(GokZip midlet) {
        super(false);
        this.midlet = midlet;
        setFullScreenMode(true);
    }

    // ================================================================ yaşam döngüsü
    void baslat() {
        calisiyor = true;
        Thread t = new Thread(this);
        t.setPriority(Thread.MAX_PRIORITY - 1); // çizim, arka plan işlerinden önce gelsin
        t.start();
    }

    void durdur() {
        calisiyor = false;
        ses.bitir();
        if (egim != null) egim.kapat();
    }

    void arkaPlanaGit() {
        ses.etkin(false);
        olayEkle(O_GIZLENDI, 0, 0);
    }

    void onPlanaGel() {
        gorunur = true;
        ses.etkin(true);
    }

    protected void hideNotify() {
        gorunur = false;
        ses.etkin(false);
        olayEkle(O_GIZLENDI, 0, 0);
    }

    protected void showNotify() {
        setFullScreenMode(true);
        gorunur = true;
        ses.etkin(true);
    }

    protected void sizeChanged(int w, int h) {
        yerlesim();
    }

    private void yerlesim() {
        PW = getWidth();
        PH = getHeight();
        don = (ayar.ekran >= 2 && PW > PH) ? ayar.ekran - 1 : 0;
        if (don != 0) {
            W = PH;
            H = PW;
        } else {
            W = PW;
            H = PH;
        }
        if (W > H * 11 / 10 && ayar.ekran == 0) {
            FW = Math.min(W - 240, H * 3 / 4);
            if (FW < H / 2) FW = W - 160;
            panelW = (W - FW) / 2;
        } else {
            FW = W;
            panelW = 0;
        }
        fx = panelW;
    }

    /** Kare başına fizik adımı: her kare aynı mesafeyi ilerler, hareket sarsılmaz. */
    private static final int KARE_ADIM = 2;
    private static final int KARE_MS = Dunya.ADIM_MS * KARE_ADIM;
    /** Ölçüm (test için): çizilen kare ve 2'den farklı adım atılan kare sayısı. */
    private int kareSay, duzensizKare;

    public void run() {
        yerlesim();
        acilis();
        long son = System.currentTimeMillis();
        int birikim = 0;
        while (calisiyor) {
            long simdi = System.currentTimeMillis();
            int fark = (int) (simdi - son);
            son = simdi;
            if (!gorunur) {
                olaylariIsle();
                uyu(120);
                birikim = 0;
                continue;
            }
            if (fark > 100) fark = 100; // telefon bir an takılırsa oyun ileri fırlamasın
            if (fark < 0) fark = 0;
            olaylariIsle();
            birikim += fark;
            if (birikim >= KARE_MS) {
                // normalde tam 2 adım; telefon geride kaldıysa yetişmek için birkaç adım daha
                int adim = 0;
                while (birikim >= Dunya.ADIM_MS) {
                    guncelle();
                    birikim -= Dunya.ADIM_MS;
                    adim++;
                }
                kareSay++;
                if (adim != KARE_ADIM) duzensizKare++;
                try {
                    Ciz g = cizimBasla();
                    ciz(g);
                    cizimBitir();
                } catch (Throwable t) {
                    // tek kare hatası döngüyü durdurmasın
                }
            }
            // bir sonraki kareye kadar bekle (sabit ~30 FPS)
            int gecen = (int) (System.currentTimeMillis() - simdi);
            int bekle = KARE_MS - birikim - gecen;
            uyu(bekle < 1 ? 1 : bekle);
        }
    }

    /** Ekrana çizim katmanını bağlar; telefon çevriliyse her parça döndürülerek çizilir. */
    private Ciz cizimBasla() {
        ciz.baglan(getGraphics(), don, W, H);
        return ciz;
    }

    private void cizimBitir() {
        flushGraphics();
    }

    /** Fiziksel dokunma noktasını oyuncunun gördüğü koordinata çevirir. */
    private int mx(int x, int y) {
        return don == 1 ? y : (don == 2 ? PH - 1 - y : x);
    }

    private int my(int x, int y) {
        return don == 1 ? PW - 1 - x : (don == 2 ? x : y);
    }

    /** Yön tuşunu, telefonun çevrildiği yöne göre oyuncunun gördüğü yöne çevirir. */
    private int yonCevir(int e) {
        if (don == 1) { // fiziksel yukarı tuşu oyuncunun soluna bakar
            switch (e) {
                case YUKARI: return SOL;
                case ASAGI: return SAG;
                case SAG: return YUKARI;
                case SOL: return ASAGI;
            }
        } else if (don == 2) { // fiziksel yukarı tuşu oyuncunun sağına bakar
            switch (e) {
                case YUKARI: return SAG;
                case ASAGI: return SOL;
                case SOL: return YUKARI;
                case SAG: return ASAGI;
            }
        }
        return e;
    }

    private static String T(String tr, String en) {
        return Metin.t(tr, en);
    }

    private static void uyu(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            // devam
        }
    }

    private void acilis() {
        long bas = System.currentTimeMillis();
        Kaynak.logoYukle();
        yuklemeIlerle(0);
        ayar.yukle();
        Metin.dil = ayar.dil;
        ses.sesAcik(ayar.ses);
        ses.muzikAcik(ayar.muzik);
        ses.baslat();
        Kaynak.yukle(this);
        while (System.currentTimeMillis() - bas < 1200) {
            yuklemeIlerle(100);
            uyu(30);
        }
        durum = MENU;
        secim = 0;
    }

    /** Kaynak yüklemesi sırasında açılış ekranını günceller. */
    void yuklemeIlerle(int yuzde) {
        yuklemeYuzde = yuzde;
        try {
            yerlesim();
            Ciz g = cizimBasla();
            g.setClip(0, 0, W, H);
            for (int y = 0; y < H; y += 16) {
                g.setColor(Kaynak.karistir(0x1c3f7a, 0x4aa8ea, (float) y / H));
                g.fillRect(0, y, W, 16);
            }
            int ly = H / 2 - 70;
            if (Kaynak.logo != null) g.drawImage(Kaynak.logo, W / 2, ly, Kaynak.TH);
            int bw = Math.min(280, W - 80), bx = (W - bw) / 2, by = H / 2 + 60;
            g.setColor(0x0b1530);
            g.fillRoundRect(bx - 3, by - 3, bw + 6, 18, 14, 14);
            g.setColor(0xffb02e);
            g.fillRoundRect(bx, by, bw * yuzde / 100, 12, 10, 10);
            g.setFont(Kaynak.F_KUCUK);
            Kaynak.yazi(g, Metin.t("Yükleniyor...", "Loading..."), W / 2, by + 22, Kaynak.TH, 0xffffff, 0x0b1530);
            cizimBitir();
        } catch (Throwable t) {
            // yok say
        }
    }

    // ================================================================ olaylar
    private synchronized void olayEkle(int tip, int a, int b) {
        int s = (kSon + 1) & 63;
        if (s == kBas) return; // kuyruk dolu
        kTip[kSon] = tip;
        kA[kSon] = a;
        kB[kSon] = b;
        kSon = s;
    }

    private void olaylariIsle() {
        while (true) {
            int tip, a, b;
            synchronized (this) {
                if (kBas == kSon) return;
                tip = kTip[kBas];
                a = kA[kBas];
                b = kB[kBas];
                kBas = (kBas + 1) & 63;
            }
            if (durum == ACILIS) continue;
            switch (tip) {
                case O_TUS:
                    tusBas(eylem(a), false);
                    break;
                case O_TUS_TEKRAR:
                    tusBas(eylem(a), true);
                    break;
                case O_TUS_BIRAK: {
                    int e = eylem(a);
                    if (e == SOL) tusSol = false;
                    else if (e == SAG) tusSag = false;
                    break;
                }
                case O_DOKUN:
                    dokunBas(a, b);
                    break;
                case O_SURUKLE:
                    dokunSurukle(a, b);
                    break;
                case O_BIRAK:
                    dokunBirak(a, b);
                    break;
                case O_GIZLENDI:
                    if (durum == OYUN) duraklat();
                    tusSol = tusSag = dokun = false;
                    break;
            }
        }
    }

    protected void keyPressed(int kod) {
        olayEkle(O_TUS, kod, 0);
    }

    protected void keyRepeated(int kod) {
        olayEkle(O_TUS_TEKRAR, kod, 0);
    }

    protected void keyReleased(int kod) {
        olayEkle(O_TUS_BIRAK, kod, 0);
    }

    protected void pointerPressed(int x, int y) {
        olayEkle(O_DOKUN, mx(x, y), my(x, y));
    }

    protected void pointerDragged(int x, int y) {
        olayEkle(O_SURUKLE, mx(x, y), my(x, y));
    }

    protected void pointerReleased(int x, int y) {
        olayEkle(O_BIRAK, mx(x, y), my(x, y));
    }

    /** Ham tuş kodunu eyleme çevirir (Nokia yön tuşu, seçim tuşları, QWERTY). */
    private int eylem(int kod) {
        switch (kod) {
            case -6: return SOL_YZ;
            case -7: return SAG_YZ;
            case -5: case 10: case 13: case 32: return ATES;
            case -8: case 8: case 27: return GERI;
            case 'a': case 'A': case '4': return SOL;
            case 'd': case 'D': case '6': return SAG;
            case 'w': case 'W': case '2': return YUKARI;
            case 's': case 'S': case '8': return ASAGI;
            case '5': return ATES;
            case 'p': case 'P': return DURAKLAT;
            default:
                break;
        }
        try {
            switch (getGameAction(kod)) {
                case Canvas.LEFT: return yonCevir(SOL);
                case Canvas.RIGHT: return yonCevir(SAG);
                case Canvas.UP: return yonCevir(YUKARI);
                case Canvas.DOWN: return yonCevir(ASAGI);
                case Canvas.FIRE: return ATES;
                default: return YOK;
            }
        } catch (Throwable t) {
            return YOK;
        }
    }

    private void tusBas(int e, boolean tekrar) {
        switch (durum) {
            case OYUN:
                if (tekrar) return;
                if (e == SOL) tusSol = true;
                else if (e == SAG) tusSag = true;
                else if (e == SAG_YZ || e == SOL_YZ || e == GERI || e == DURAKLAT) duraklat();
                break;
            case MENU:
            case AYARLAR:
            case DURAK:
            case BITTI:
                listeTus(e, tekrar);
                break;
            case REKORLAR:
                if (tekrar) return;
                if (e == SOL || e == YUKARI) { sekme = (sekme + 2) % 3; ses.cal(Ses.TIK); }
                else if (e == SAG || e == ASAGI) { sekme = (sekme + 1) % 3; ses.cal(Ses.TIK); }
                else if (e != YOK) menuyeDon(3);
                break;
            case YARDIM:
                if (tekrar) return;
                if (e == SOL || e == YUKARI) { if (sayfa > 0) { sayfa--; ses.cal(Ses.TIK); } }
                else if (e == SAG || e == ASAGI || e == ATES || e == SOL_YZ) {
                    if (sayfa < 1) { sayfa++; ses.cal(Ses.TIK); } else if (e == ATES || e == SOL_YZ) menuyeDon(4);
                } else if (e == SAG_YZ || e == GERI || e == DURAKLAT) menuyeDon(4);
                break;
        }
    }

    private int listeSayisi() {
        switch (durum) {
            case MENU: return 6;
            case AYARLAR: return 8;
            case DURAK: return 3;
            case BITTI: return 2;
            default: return 0;
        }
    }

    private void listeTus(int e, boolean tekrar) {
        int n = listeSayisi();
        if (n == 0) return;
        if (durum == BITTI && bittiSure < 700) return;
        if (e == YUKARI) {
            secim = (secim + n - 1) % n;
            silOnay = false;
            ses.cal(Ses.TIK);
        } else if (e == ASAGI) {
            secim = (secim + 1) % n;
            silOnay = false;
            ses.cal(Ses.TIK);
        } else if (tekrar) {
            return;
        } else if (e == SOL || e == SAG) {
            degistir(secim, e == SOL ? -1 : 1);
        } else if (e == ATES || e == SOL_YZ) {
            sec(secim);
        } else if (e == SAG_YZ || e == GERI) {
            geri();
        }
    }

    private void dokunBas(int x, int y) {
        if (durum == OYUN) {
            dokun = true;
            dokX = x;
            dokBolge = bolgeBul(x, y, true);
            return;
        }
        if (durum == BITTI && bittiSure < 700) return;
        if (listeSayisi() > 0) {
            int i = dugmeBul(x, y);
            basili = i;
            if (i >= 0 && i != secim) {
                secim = i;
                silOnay = false;
            }
        } else if (durum == REKORLAR) {
            if (y >= sekmeY && y < sekmeY + 40 && x >= sekmeX0 && x < sekmeX0 + sekmeW * 3) {
                sekme = (x - sekmeX0) / sekmeW;
                ses.cal(Ses.TIK);
            } else if (icinde(x, y, geriX, geriY)) {
                basili = 0;
            }
        } else if (durum == YARDIM) {
            if (icinde(x, y, geriX, geriY)) basili = 0;
        }
    }

    private void dokunSurukle(int x, int y) {
        if (durum == OYUN) {
            if (!dokun) return;
            dokX = x;
            if (dokBolge != 2) dokBolge = bolgeBul(x, y, false);
            return;
        }
        if (listeSayisi() > 0 && basili >= 0) {
            int i = dugmeBul(x, y);
            if (i != basili) basili = -1;
        }
    }

    private void dokunBirak(int x, int y) {
        if (durum == OYUN) {
            if (dokBolge == 2 && bolgeBul(x, y, true) == 2) duraklat();
            dokun = false;
            return;
        }
        if (listeSayisi() > 0) {
            int i = dugmeBul(x, y);
            if (i >= 0 && i == basili) {
                if (durum == MENU && i == 1) degistir(1, 1);
                else sec(i);
            }
        } else if (durum == REKORLAR || durum == YARDIM) {
            if (basili == 0 && icinde(x, y, geriX, geriY)) menuyeDon(durum == REKORLAR ? 3 : 4);
            else if (durum == YARDIM && y >= okY - 30 && y < okY + 30) {
                if (x < okSolX + 50 && sayfa > 0) { sayfa--; ses.cal(Ses.TIK); }
                else if (x > okSagX - 50 && sayfa < 1) { sayfa++; ses.cal(Ses.TIK); }
            }
        }
        basili = -1;
    }

    private boolean icinde(int x, int y, int bx, int by) {
        return x >= bx && x < bx + Kaynak.btnW() && y >= by && y < by + Kaynak.btnH();
    }

    private int dugmeBul(int x, int y) {
        for (int i = 0; i < dN; i++) if (icinde(x, y, dX[i], dY[i])) return i;
        return -1;
    }

    /** Oyun sırasında dokunulan bölge. */
    private int bolgeBul(int x, int y, boolean durdurDahil) {
        if (durdurDahil) {
            int bx, by = 6;
            if (panelW > 0) bx = W - panelW / 2 - 26;
            else bx = W - 58;
            if (x >= bx - 12 && x < bx + 64 && y >= by - 6 && y < by + 64) return 2;
        }
        if (panelW > 0) {
            if (x < fx) return -1;
            if (x >= fx + FW) return 1;
        }
        return 0;
    }

    // ================================================================ eylemler
    private void sec(int i) {
        ses.cal(Ses.TIK);
        switch (durum) {
            case MENU:
                switch (i) {
                    case 0: oyunBaslat(); break;
                    case 1: degistir(1, 1); break;
                    case 2: durum = AYARLAR; secim = 0; silOnay = false; break;
                    case 3: durum = REKORLAR; sekme = ayar.zorluk; break;
                    case 4: durum = YARDIM; sayfa = 0; break;
                    case 5: midlet.cikis(); break;
                }
                break;
            case AYARLAR:
                if (i <= 5) degistir(i, 1);
                else if (i == 6) {
                    if (silOnay) {
                        ayar.rekorlariSil();
                        silOnay = false;
                    } else silOnay = true;
                } else menuyeDon(2);
                break;
            case DURAK:
                if (i == 0) devamEt();
                else if (i == 1) oyunBaslat();
                else menuyeDon(0);
                break;
            case BITTI:
                if (i == 0) oyunBaslat();
                else menuyeDon(0);
                break;
        }
    }

    private void degistir(int i, int yon) {
        if (durum == MENU && i == 1) {
            ayar.zorluk = (ayar.zorluk + 3 + yon) % 3;
            ayar.kaydet();
            ses.cal(Ses.TIK);
        } else if (durum == AYARLAR) {
            switch (i) {
                case 0:
                    // AÇIK (efekt + müzik) -> EFEKT (müziksiz) -> KAPALI -> AÇIK
                    if (ayar.ses && ayar.muzik) ayar.muzik = false;
                    else if (ayar.ses) ayar.ses = false;
                    else {
                        ayar.ses = true;
                        ayar.muzik = true;
                    }
                    ses.sesAcik(ayar.ses);
                    ses.muzikAcik(ayar.muzik);
                    break;
                case 1:
                    ayar.titresim = !ayar.titresim;
                    if (ayar.titresim) midlet.titret(60);
                    break;
                case 2:
                    ayar.dokunmatik = 1 - ayar.dokunmatik;
                    break;
                case 3:
                    if (!egimHazirla()) {
                        ayar.egim = 0;
                    } else {
                        ayar.egim = (ayar.egim + 3 + yon) % 3;
                    }
                    break;
                case 4:
                    ayar.ekran = (ayar.ekran + 4 + yon) % 4;
                    solArka = sagArka = null;
                    yerlesim();
                    break;
                case 5:
                    ayar.dil = 1 - ayar.dil;
                    Metin.dil = ayar.dil;
                    break;
                default:
                    return;
            }
            ayar.kaydet();
            ses.cal(Ses.TIK);
        }
    }

    private void geri() {
        switch (durum) {
            case MENU: midlet.cikis(); break;
            case AYARLAR: menuyeDon(2); break;
            case DURAK: devamEt(); break;
            case BITTI: menuyeDon(0); break;
        }
    }

    private void menuyeDon(int sec) {
        durum = MENU;
        secim = sec;
        basili = -1;
        silOnay = false;
        if (egim != null) egim.okuma(false);
    }

    private boolean egimHazirla() {
        if (egim != null) return true;
        if (egimDenendi) return false;
        egimDenendi = true;
        try {
            Class.forName("javax.microedition.sensor.SensorManager");
            EgimKaynagi e = (EgimKaynagi) Class.forName("gokzip.Egim").newInstance();
            if (e.ac()) {
                egim = e;
                return true;
            }
        } catch (Throwable t) {
            // JSR-256 yok
        }
        return false;
    }

    private void oyunBaslat() {
        yerlesim();
        int z = ayar.zorluk;
        dunya = new Dunya(FW, H, z, ayar.enYuksek[z], ses, midlet, ayar.titresim);
        durum = OYUN;
        tusSol = tusSag = dokun = false;
        if (ayar.egim > 0 && egimHazirla()) egim.okuma(true);
        ses.cal(Ses.ZIPLA);
    }

    private void duraklat() {
        if (durum != OYUN) return;
        durum = DURAK;
        secim = 0;
        basili = -1;
        tusSol = tusSag = dokun = false;
        if (egim != null) egim.okuma(false);
        donmusHazirla();
    }

    private void devamEt() {
        durum = OYUN;
        tusSol = tusSag = dokun = false;
        if (egim != null && ayar.egim > 0) egim.okuma(true);
    }

    private void oyunBitti() {
        int z = ayar.zorluk;
        bittiSkor = dunya.skor();
        bittiMetre = dunya.metre();
        bittiYildiz = dunya.toplananYildiz;
        bittiEzilen = dunya.ezilen;
        int eski = ayar.rekor(z);
        bittiSira = ayar.ekle(z, bittiSkor, bittiMetre, (int) dunya.yukseklik());
        yeniRekor = bittiSkor > eski && bittiSkor > 0;
        if (yeniRekor) ses.cal(Ses.REKOR);
        durum = BITTI;
        bittiSure = 0;
        secim = 0;
        basili = -1;
        if (egim != null) egim.okuma(false);
        donmusHazirla();
    }

    /**
     * Oyunun o anki görüntüsünü karartılmış hâlde saklar (duraklatma / oyun sonu arka planı).
     * Karartma piksel piksel yapılır; drawRGB saydamlığının cihaza göre farklı
     * davranmasından etkilenmez.
     */
    private void donmusHazirla() {
        try {
            // fiziksel ekran boyutunda hazırlanır, sonra dönüşümsüz çizilir
            int pw = PW, ph = PH;
            if (cizimTamponu == null || cizimTamponu.getWidth() != pw || cizimTamponu.getHeight() != ph)
                cizimTamponu = Image.createImage(pw, ph);
            Ciz g = new Ciz();
            g.baglan(cizimTamponu.getGraphics(), don, W, H);
            g.setClip(0, 0, W, H);
            oyunCiz(g);
            if (pikseller == null || pikseller.length != pw * ph) pikseller = new int[pw * ph];
            int[] p = pikseller;
            cizimTamponu.getRGB(p, 0, pw, 0, 0, pw, ph);
            for (int i = 0; i < p.length; i++) {
                int c = p[i];
                p[i] = 0xff000000 | (((c >> 2) & 0x3f3f3f) + ((c >> 3) & 0x1f1f1f) + 0x000410);
            }
            donmus = Image.createRGBImage(p, pw, ph, false);
        } catch (Throwable t) {
            donmus = null;
        }
    }

    // ================================================================ güncelleme
    private void guncelle() {
        zaman += Dunya.ADIM_MS;
        if (durum == OYUN) {
            girdiHesapla();
            dunya.guncelle();
            if (dunya.bitti) oyunBitti();
        } else if (durum == BITTI) {
            bittiSure += Dunya.ADIM_MS;
        }
    }

    private void girdiHesapla() {
        boolean sol = tusSol, sag = tusSag;
        float gi = 0;
        int ks = getKeyStates();
        int solM = LEFT_PRESSED, sagM = RIGHT_PRESSED;
        if (don == 1) {
            solM = UP_PRESSED;
            sagM = DOWN_PRESSED;
        } else if (don == 2) {
            solM = DOWN_PRESSED;
            sagM = UP_PRESSED;
        }
        if ((ks & solM) != 0) sol = true;
        if ((ks & sagM) != 0) sag = true;
        if (dokun) {
            if (dokBolge == -1) sol = true;
            else if (dokBolge == 1) sag = true;
            else if (dokBolge == 0) {
                if (ayar.dokunmatik == 1) {
                    if (dokX < fx + FW / 2) sol = true;
                    else sag = true;
                } else {
                    float dx = dokX - (fx + dunya.ox);
                    if (dx > 6 || dx < -6) {
                        gi = dx / (40f * H / 480f);
                        if (gi > 1) gi = 1;
                        if (gi < -1) gi = -1;
                    }
                }
            }
        }
        if (sol && !sag) gi = -1;
        else if (sag && !sol) gi = 1;
        if (gi == 0 && egim != null && ayar.egim > 0) {
            // telefon yana çevrildiyse oyuncunun sağı/solu cihazın uzun ekseni olur
            float e = don == 1 ? -egim.degerY() : (don == 2 ? egim.degerY() : egim.deger());
            if (ayar.egim == 2) e = -e;
            float m = Math.abs(e);
            if (m > 0.05f) {
                gi = (m - 0.05f) / 0.28f;
                if (gi > 1) gi = 1;
                if (e < 0) gi = -gi;
            }
        }
        solBasili = gi < -0.3f;
        sagBasili = gi > 0.3f;
        dunya.girdi = gi;
    }

    // ================================================================ çizim
    private void ciz(Ciz g) {
        g.setClip(0, 0, W, H);
        switch (durum) {
            case MENU: menuCiz(g); break;
            case AYARLAR: ayarlarCiz(g); break;
            case REKORLAR: rekorlarCiz(g); break;
            case YARDIM: yardimCiz(g); break;
            case OYUN: oyunCiz(g); break;
            case DURAK: duraklatCiz(g); break;
            case BITTI: bittiCiz(g); break;
        }
    }

    private void arkaPlan(Ciz g) {
        for (int y = 0; y < H; y += 16) {
            g.setColor(Kaynak.karistir(0x4aa8ea, 0xc9eeff, (float) y / H));
            g.fillRect(0, y, W, 16);
        }
        Image[] bl = {Kaynak.bulut3, Kaynak.bulut1, Kaynak.bulut2, Kaynak.bulut1};
        int[] by = {H / 10, H / 3, H / 5, H / 2};
        for (int i = 0; i < 4; i++) {
            Image im = bl[i];
            if (im == null) continue;
            int gen = W + im.getWidth();
            int x = (int) ((i * 211 + zaman * (12 + i * 7) / 1000) % gen) - im.getWidth();
            g.drawImage(im, x, by[i], Kaynak.TL);
        }
        if (Kaynak.tepe != null) {
            int tw = Kaynak.tepe.getWidth();
            for (int x = 0; x < W; x += tw) g.drawImage(Kaynak.tepe, x, H, Graphics.BOTTOM | Graphics.LEFT);
        }
    }

    /** Seçim tuşu etiketleri; telefon çevrildiyse tuşların yeni konumuna (ekran kenarına) yazılır. */
    private void yumusakTuslar(Ciz g, String sol, String sag) {
        g.setFont(Kaynak.F_KUCUK_K);
        int alt = H - Kaynak.F_KUCUK_K.getHeight() - 4, ust = 4;
        int TR = Graphics.TOP | Graphics.RIGHT;
        int solX = 8, solY = alt, solA = Kaynak.TL, sagX = W - 8, sagY = alt, sagA = TR;
        if (don == 1) { // sol tuş sağ altta, sağ tuş sağ üstte
            solX = W - 8; solA = TR;
            sagY = ust;
        } else if (don == 2) { // sol tuş sol üstte, sağ tuş sol altta
            solY = ust;
            sagX = 8; sagA = Kaynak.TL;
        }
        if (sol != null) Kaynak.yazi(g, sol, solX, solY, solA, 0xffffff, 0x14204a);
        if (sag != null) Kaynak.yazi(g, sag, sagX, sagY, sagA, 0xffffff, 0x14204a);
    }

    private void baslik(Ciz g, String s, int y) {
        g.setFont(Kaynak.F_BUYUK);
        Kaynak.yazi(g, s, W / 2, y, Kaynak.TH, 0xffffff, 0x14204a);
    }

    /** Dikey düğme listesi çizer ve dokunma alanlarını kaydeder. */
    private void dugmeler(Ciz g, String[] s, int x, int y, int ara) {
        dN = s.length;
        for (int i = 0; i < s.length; i++) {
            dX[i] = x;
            dY[i] = y + i * ara;
            boolean sec = (basili >= 0) ? basili == i : secim == i;
            Kaynak.dugme(g, s[i], x, dY[i], sec);
        }
    }

    private void menuCiz(Ciz g) {
        arkaPlan(g);
        int bw = Kaynak.btnW(), bh = Kaynak.btnH();
        String[] s = {T("OYNA", "PLAY"), T("ZORLUK: ", "LEVEL: ") + Metin.zorlukB(ayar.zorluk), T("AYARLAR", "SETTINGS"),
                T("REKORLAR", "HIGH SCORES"), T("NASIL OYNANIR", "HOW TO PLAY"), T("ÇIKIŞ", "EXIT")};
        int ara = bh + 4;
        boolean yatay = W > H;
        int bx, byy, lx, ly;
        if (yatay) {
            bx = W - bw - Math.max(16, W / 28);
            byy = (H - ara * s.length) / 2 + 6;
            lx = bx / 2;
            ly = H / 14;
        } else {
            bx = (W - bw) / 2;
            byy = H - ara * s.length - 30;
            lx = W / 2;
            ly = H / 20;
        }
        if (Kaynak.logo != null) g.drawImage(Kaynak.logo, lx, ly, Kaynak.TH);
        // rekor
        int ry = ly + (Kaynak.logo != null ? Kaynak.logo.getHeight() : 40) + 2;
        g.setFont(Kaynak.F_KUCUK_K);
        int rek = ayar.rekor(ayar.zorluk);
        Kaynak.yazi(g, T("Rekor (", "Best (") + Metin.zorluk(ayar.zorluk) + "): " + rek, lx, ry, Kaynak.TH, 0xfff3b0, 0x14204a);
        // zıplayan Pıtı
        if (yatay || byy - ry > 150) {
            int taban = yatay ? H - 120 : byy - 20;
            int tavan = ry + Kaynak.F_KUCUK_K.getHeight() + 10;
            int yuk = Math.max(40, taban - tavan - 60);
            int T = 1100;
            float p = (zaman % T) / (float) T;
            int py = taban - (int) (4 * yuk * p * (1 - p));
            if (Kaynak.platform != null)
                g.drawRegion(Kaynak.platform, 0, 0, 64, 18, Sprite.TRANS_NONE, lx - 32, taban - 2, Kaynak.TL);
            if (Kaynak.oyuncu != null) {
                int kare = (p < 0.06f || p > 0.95f) ? 1 : 0;
                int tr = ((zaman / T) % 2 == 0) ? Sprite.TRANS_NONE : Sprite.TRANS_MIRROR;
                g.drawRegion(Kaynak.oyuncu, kare * 56, 0, 56, 56, tr, lx - 28, py - 54, Kaynak.TL);
            }
            if (Kaynak.yildiz != null) {
                int kare = (zaman / 220) % 2;
                int yy = tavan + 20 + (int) (Math.sin(zaman * 0.004) * 6);
                g.drawRegion(Kaynak.yildiz, kare * 24, 0, 24, 24, Sprite.TRANS_NONE, lx + 70, yy, Kaynak.TL);
                g.drawRegion(Kaynak.yildiz, (1 - kare) * 24, 0, 24, 24, Sprite.TRANS_NONE, lx - 100, yy + 40, Kaynak.TL);
            }
        }
        dugmeler(g, s, bx, byy, ara);
        yumusakTuslar(g, T("Seç", "Select"), T("Çıkış", "Exit"));
    }

    private String ekranAdi() {
        switch (ayar.ekran) {
            case 1: return T("GENİŞ", "WIDE");
            case 2: return T("YATAY (SOLA)", "ROTATED LEFT");
            case 3: return T("YATAY (SAĞA)", "ROTATED RIGHT");
            default: return T("NORMAL", "NORMAL");
        }
    }

    private String ekranAciklama() {
        switch (ayar.ekran) {
            case 1: return T("Tüm ekran oyun alanı, yan paneller yok.", "Full-screen field, no side panels.");
            case 2: return T("Telefonu sola (saat yönünün tersine) çevir; oyun dik görünür.",
                    "Turn the phone left (counter-clockwise); the game stands upright.");
            case 3: return T("Telefonu sağa (saat yönünde) çevir; oyun dik görünür.",
                    "Turn the phone right (clockwise); the game stands upright.");
            default: return T("Dar oyun alanı ve yanlarda büyük yön tuşları.", "Narrow field with big arrow panels at the sides.");
        }
    }

    private void ayarlarCiz(Ciz g) {
        arkaPlan(g);
        int bw = Kaynak.btnW(), bh = Kaynak.btnH();
        String egimDurum;
        if (egimDenendi && egim == null) egimDurum = T("YOK", "N/A");
        else egimDurum = ayar.egim == 0 ? T("KAPALI", "OFF") : (ayar.egim == 1 ? T("AÇIK", "ON") : T("TERS", "INVERTED"));
        String acikS = T("AÇIK", "ON"), kapaliS = T("KAPALI", "OFF");
        String[] s = {
                T("SES: ", "SOUND: ") + (!ayar.ses ? kapaliS : (ayar.muzik ? T("MÜZİKLİ", "WITH MUSIC") : T("EFEKT", "EFFECTS"))),
                T("TİTREŞİM: ", "VIBRATION: ") + (ayar.titresim ? acikS : kapaliS),
                T("DOKUNMATİK: ", "TOUCH: ") + (ayar.dokunmatik == 0 ? T("TAKİP", "FOLLOW") : T("BÖLGE", "HALVES")),
                T("EĞİM: ", "TILT: ") + egimDurum,
                T("EKRAN: ", "SCREEN: ") + ekranAdi(),
                T("DİL: TÜRKÇE", "LANGUAGE: ENGLISH"),
                silOnay ? T("EMİN MİSİN? TEKRAR BAS", "SURE? PRESS AGAIN") : T("REKORLARI SİL", "CLEAR SCORES"),
                T("GERİ", "BACK")};
        String[] acik = {
                T("MÜZİKLİ: efektler ve kısık müzik. EFEKT: yalnızca efektler. KAPALI: ses yok.",
                        "WITH MUSIC: effects and quiet music. EFFECTS: effects only. OFF: no sound."),
                T("Düşman ezdiğinde ya da düştüğünde telefon titrer.", "The phone vibrates when you squash an enemy or fall."),
                T("TAKİP: Pıtı parmağının olduğu yöne gider. BÖLGE: ekranın sol ya da sağ yarısına dokun.",
                        "FOLLOW: Piti moves toward your finger. HALVES: touch the left or right half of the screen."),
                (egimDenendi && egim == null) ? T("Bu telefonda ivmeölçer erişimi bulunamadı.", "No accelerometer access on this phone.")
                        : T("Telefonu sağa sola yatırarak yönlendir. Yön ters geliyorsa TERS seç.",
                        "Tilt the phone left and right to steer. Choose INVERTED if the direction is reversed."),
                ekranAciklama(),
                T("Oyunun dilini Türkçe ile İngilizce arasında değiştirir.", "Switches the game language between Turkish and English."),
                T("Tüm zorluklardaki rekorları kalıcı olarak siler.", "Permanently deletes the high scores of every level."),
                T("Ana menüye döner.", "Returns to the main menu.")};
        int ara = bh + 2;
        int th = Kaynak.F_BUYUK.getHeight();
        int ipH = Kaynak.F_KUCUK.getHeight() * 2 + 16;
        boolean ikiSutun = W >= bw * 2 + 30;
        int satir = ikiSutun ? 4 : s.length;
        int toplam = th + 10 + ara * satir + ipH;
        int y0 = Math.max(4, (H - toplam) / 2 - 10);
        baslik(g, T("AYARLAR", "SETTINGS"), y0);
        int by = y0 + th + 10;
        if (ikiSutun) {
            int bosluk = Math.min(20, W - bw * 2 - 10);
            int x1 = (W - bw * 2 - bosluk) / 2, x2 = x1 + bw + bosluk;
            dN = s.length;
            for (int i = 0; i < s.length; i++) {
                dX[i] = i < 4 ? x1 : x2;
                dY[i] = by + (i % 4) * ara;
                boolean sec = (basili >= 0) ? basili == i : secim == i;
                Kaynak.dugme(g, s[i], dX[i], dY[i], sec);
            }
        } else {
            dugmeler(g, s, (W - bw) / 2, by, ara);
        }
        // açıklama
        int iy = by + ara * satir + 4;
        int iw = Math.min(W - 24, ikiSutun ? bw * 2 + 20 : 460);
        Kaynak.kutu(g, (W - iw) / 2, iy, iw, ipH - 6, 0x24386b, 0x172650, 0x7f9be0);
        g.setFont(Kaynak.F_KUCUK);
        Vector v = Kaynak.sar(acik[secim], Kaynak.F_KUCUK, iw - 24);
        int fh = Kaynak.F_KUCUK.getHeight();
        int ty = iy + (ipH - 6 - fh * Math.min(2, v.size())) / 2;
        g.setColor(0xe6eeff);
        for (int i = 0; i < v.size() && i < 2; i++) g.drawString((String) v.elementAt(i), W / 2, ty + i * fh, Kaynak.TH);
        yumusakTuslar(g, T("Değiştir", "Change"), T("Geri", "Back"));
    }

    private void rekorlarCiz(Ciz g) {
        arkaPlan(g);
        int th = Kaynak.F_BUYUK.getHeight();
        int bw = Kaynak.btnW(), bh = Kaynak.btnH();
        int kw = Math.min(W - 24, 420);
        int satir = Math.max(Kaynak.sayiYuk(true), Kaynak.F_ORTA.getHeight()) + 10;
        int kh = 40 + 12 + satir * Ayar.LISTE + 16;
        int toplam = th + 10 + kh + 10 + bh;
        int y0 = Math.max(4, (H - toplam) / 2);
        baslik(g, T("REKORLAR", "HIGH SCORES"), y0);
        int kx = (W - kw) / 2, ky = y0 + th + 10;
        Kaynak.kutu(g, kx, ky, kw, kh, 0x24386b, 0x172650, 0x7f9be0);
        // sekmeler
        sekmeW = (kw - 24) / 3;
        sekmeX0 = kx + 12;
        sekmeY = ky + 10;
        g.setFont(Kaynak.F_ORTA);
        for (int i = 0; i < 3; i++) {
            int sx = sekmeX0 + i * sekmeW;
            boolean s = i == sekme;
            g.setColor(s ? 0xffb02e : 0x2e4683);
            g.fillRoundRect(sx + 3, sekmeY, sekmeW - 6, 34, 16, 16);
            g.setColor(s ? 0x5a2a00 : 0xcfdcff);
            g.drawString(Metin.zorlukB(i), sx + sekmeW / 2, sekmeY + (34 - Kaynak.F_ORTA.getHeight()) / 2, Kaynak.TH);
        }
        int ly = sekmeY + 34 + 14;
        for (int i = 0; i < Ayar.LISTE; i++) {
            int yy = ly + i * satir;
            int sk = ayar.skor[sekme][i];
            g.setFont(Kaynak.F_ORTA);
            int renk = i == 0 ? 0xffd84d : (i == 1 ? 0xe0e6f0 : (i == 2 ? 0xe8a86b : 0xbfcde8));
            g.setColor(renk);
            g.drawString((i + 1) + ".", kx + 24, yy + 2, Kaynak.TL);
            if (sk > 0) {
                Kaynak.sayi(g, sk, kx + kw / 2 + 40, yy, 1, true);
                g.setColor(0xbfcde8);
                g.setFont(Kaynak.F_KUCUK);
                g.drawString(ayar.metre[sekme][i] + " m", kx + kw - 24, yy + 4, Graphics.TOP | Graphics.RIGHT);
            } else {
                g.setColor(0x6f82b0);
                g.drawString("-", kx + kw / 2, yy + 2, Kaynak.TH);
            }
        }
        geriX = (W - bw) / 2;
        geriY = ky + kh + 10;
        Kaynak.dugme(g, T("GERİ", "BACK"), geriX, geriY, basili == 0);
        yumusakTuslar(g, null, T("Geri", "Back"));
    }

    private void yardimCiz(Ciz g) {
        arkaPlan(g);
        int th = Kaynak.F_BUYUK.getHeight();
        int bh = Kaynak.btnH(), bw = Kaynak.btnW();
        int kw = W - 24, kx = 12;
        int ky = th + 12;
        int kh = H - ky - bh - 16;
        baslik(g, sayfa == 0 ? T("NASIL OYNANIR", "HOW TO PLAY") : T("PLATFORMLAR VE ÖĞELER", "PLATFORMS AND ITEMS"), 6);
        Kaynak.kutu(g, kx, ky, kw, kh, 0x24386b, 0x172650, 0x7f9be0);
        if (sayfa == 0) {
            String[] p = Metin.dil == Metin.EN ? new String[]{
                    "Bounce Piti from platform to platform and climb as high as you can. Piti jumps automatically on landing on a platform.",
                    "KEYS: D-pad left/right or A/D. Press the right soft key or P to pause.",
                    "TOUCH: Hold your finger on the screen and Piti moves toward it. The big side arrows also work on the NORMAL screen. The top-right button pauses. SCREEN: ROTATED lets you turn the phone sideways and play upright.",
                    "Leave one edge and you come back on the other. Jump on enemies' heads; touching them from the side or below knocks you out. While a spring or trampoline launches you, you smash any enemy you hit. Fall off the bottom and the game is over!",
                    "LEVEL: Easy has close platforms and few enemies. Hard has bigger gaps and more moving, broken platforms and enemies. The higher you go, the harder it gets. Each level has its own score table."}
                    : new String[]{
                    "Pıtı'yı platformdan platforma zıplatıp olabildiğince yükseğe çıkar. Pıtı bir platforma değince kendiliğinden zıplar.",
                    "TUŞLAR: Yön tuşu sol/sağ ya da A/D. Duraklatmak için sağ seçim tuşu ya da P.",
                    "DOKUNMATİK: Parmağını ekranda tut, Pıtı o yöne gider. NORMAL ekranda yandaki büyük oklar da çalışır. Sağ üstteki düğme oyunu duraklatır. EKRAN: YATAY ile telefonu yana çevirip oyunu dik oynayabilirsin.",
                    "Bir kenardan çıkarsan öbür kenardan girersin. Düşmanların tepesine zıpla; yandan ya da alttan çarparsan düşersin. Yay ya da trambolinle fırlarken çarptığın düşmanı devirirsin. Aşağı düşersen oyun biter!",
                    "ZORLUK: Kolay'da platformlar sık, düşmanlar seyrek. Zor'da boşluklar büyür; kayan, kırık platformlar ve düşmanlar çoğalır. Yükseldikçe oyun zorlaşır. Her zorluğun rekor listesi ayrıdır."};
            Font f = Kaynak.F_KUCUK;
            int fh = f.getHeight();
            int yy = ky + 12;
            g.setFont(f);
            for (int i = 0; i < p.length; i++) {
                Vector v = Kaynak.sar(p[i], f, kw - 36);
                g.setColor(i == 0 ? 0xffffff : 0xdbe5ff);
                for (int j = 0; j < v.size(); j++) {
                    if (yy + fh > ky + kh - 8) break;
                    g.drawString((String) v.elementAt(j), kx + 18, yy, Kaynak.TL);
                    yy += fh;
                }
                yy += fh / 2;
            }
            // köşede zıplayan Pıtı
            if (Kaynak.oyuncu != null && yy < ky + kh - 80) {
                float p2 = (zaman % 900) / 900f;
                int py = ky + kh - 24 - (int) (4 * 40 * p2 * (1 - p2));
                int px = kx + kw - 70;
                if (Kaynak.platform != null)
                    g.drawRegion(Kaynak.platform, 0, 0, 64, 18, Sprite.TRANS_NONE, px - 32, ky + kh - 26, Kaynak.TL);
                g.drawRegion(Kaynak.oyuncu, (p2 < 0.07f || p2 > 0.94f) ? 56 : 0, 0, 56, 56, Sprite.TRANS_NONE, px - 28, py - 54, Kaynak.TL);
            }
        } else {
            String[] ad = Metin.dil == Metin.EN ? new String[]{"Solid platform", "Sliding platform", "Rising and falling platform",
                    "Cloud: single use", "Broken: don't step on it!", "Spring: high jump", "Trampoline: huge jump", "Rocket: blast upward",
                    "Shield: protects from enemies", "Star: +25 points", "Pofuk: jump on its head", "Buzzer: flies around"}
                    : new String[]{"Sağlam platform", "Kayan platform", "İnip çıkan platform", "Bulut: tek kullanımlık",
                    "Kırık: üstüne basma!", "Yay: yüksek zıplama", "Trambolin: dev zıplama", "Roket: hızla yüksel",
                    "Kalkan: düşmanlardan korur", "Yıldız: +25 puan", "Pofuk: tepesine zıpla", "Vızvız: uçarak dolaşır"};
            int sut = 2, sat = 6;
            int cw = (kw - 20) / sut, rh = (kh - 16) / sat;
            Font f = Kaynak.F_KUCUK;
            g.setFont(f);
            for (int i = 0; i < ad.length; i++) {
                int cx = kx + 10 + (i / sat) * cw, cy = ky + 8 + (i % sat) * rh;
                int ix = cx + 36, iy = cy + rh / 2;
                ikonCiz(g, i, ix, iy);
                g.setColor(0xe6eeff);
                Vector v = Kaynak.sar(ad[i], f, cw - 84);
                int fh = f.getHeight();
                int ty = iy - fh * Math.min(2, v.size()) / 2;
                for (int j = 0; j < v.size() && j < 2; j++)
                    g.drawString((String) v.elementAt(j), cx + 76, ty + j * fh, Kaynak.TL);
            }
        }
        // sayfa okları
        okY = ky + kh + 8 + bh / 2;
        okSolX = 16;
        okSagX = W - 16;
        g.setFont(Kaynak.F_ORTA);
        int ay = okY - Kaynak.F_ORTA.getHeight() / 2;
        // dar (dik) ekranda yazı GERİ düğmesine taşmasın: yalnızca ok işareti
        String onceki = T("< Önceki", "< Back"), sonraki = T("Sonraki >", "Next >");
        int yer = (W - bw) / 2 - 24;
        if (Kaynak.F_ORTA.stringWidth(onceki) > yer || Kaynak.F_ORTA.stringWidth(sonraki) > yer) {
            onceki = "<";
            sonraki = ">";
            g.setFont(Kaynak.F_BUYUK);
            ay = okY - Kaynak.F_BUYUK.getHeight() / 2;
            okSolX = 24;
            okSagX = W - 24;
        }
        if (sayfa > 0) Kaynak.yazi(g, onceki, okSolX, ay, Kaynak.TL, 0xffffff, 0x14204a);
        if (sayfa < 1) Kaynak.yazi(g, sonraki, okSagX, ay, Graphics.TOP | Graphics.RIGHT, 0xffffff, 0x14204a);
        geriX = (W - bw) / 2;
        geriY = ky + kh + 8;
        Kaynak.dugme(g, T("GERİ", "BACK"), geriX, geriY, basili == 0);
    }

    private void ikonCiz(Ciz g, int i, int x, int y) {
        int VH = Graphics.VCENTER | Graphics.HCENTER;
        if (i <= 4) {
            if (Kaynak.platform != null)
                g.drawRegion(Kaynak.platform, 0, i * 18, 64, 18, Sprite.TRANS_NONE, x, y, VH);
            return;
        }
        switch (i) {
            case 5:
                if (Kaynak.platform != null) g.drawRegion(Kaynak.platform, 0, 0, 64, 18, Sprite.TRANS_NONE, x, y + 10, VH);
                if (Kaynak.yay != null) g.drawRegion(Kaynak.yay, 0, 0, 26, 30, Sprite.TRANS_NONE, x - 13, y - 20, Kaynak.TL);
                break;
            case 6:
                if (Kaynak.trambolin != null) g.drawRegion(Kaynak.trambolin, 0, 0, 52, 22, Sprite.TRANS_NONE, x, y, VH);
                break;
            case 7:
                if (Kaynak.roket != null) g.drawImage(Kaynak.roket, x, y, VH);
                break;
            case 8:
                if (Kaynak.kalkan != null) g.drawImage(Kaynak.kalkan, x, y, VH);
                break;
            case 9:
                if (Kaynak.yildiz != null) g.drawRegion(Kaynak.yildiz, 0, 0, 24, 24, Sprite.TRANS_NONE, x, y, VH);
                break;
            case 10:
                if (Kaynak.dusman1 != null) g.drawRegion(Kaynak.dusman1, 0, 0, 58, 46, Sprite.TRANS_NONE, x, y, VH);
                break;
            case 11:
                if (Kaynak.dusman2 != null) g.drawRegion(Kaynak.dusman2, 0, 0, 56, 42, Sprite.TRANS_NONE, x, y, VH);
                break;
        }
    }

    // ---------------------------------------------------------------- oyun içi
    private void oyunCiz(Ciz g) {
        if (dunya == null) return;
        dunya.ciz(g, fx);
        g.setClip(0, 0, W, H);
        if (panelW > 0) panelleriCiz(g);
        else ustBilgiCiz(g);
    }

    private void panelArka(Ciz g, int x0, boolean ayna) {
        g.setColor(0x0c1328);
        g.fillRect(x0, 0, panelW, H);
        if (Kaynak.panel != null) {
            int pw = Math.min(panelW, Kaynak.panel.getWidth());
            int ph = Math.min(H, Kaynak.panel.getHeight());
            int sx = ayna ? 0 : Kaynak.panel.getWidth() - pw;
            g.drawRegion(Kaynak.panel, sx, 0, pw, ph, ayna ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE,
                    ayna ? x0 : x0 + panelW - pw, 0, Kaynak.TL);
        }
    }

    private void etiket(Ciz g, String s, int x, int y) {
        g.setFont(Kaynak.F_KUCUK_K);
        g.setColor(0x8fa8e0);
        g.drawString(s, x, y, Kaynak.TH);
    }

    /** Yan panellerin değişmeyen kısımlarını bir kez opak görüntüye çizer (her karede hızlı kopya). */
    private void panelOnbellek() {
        if (solArka != null && solArka.getWidth() == panelW && solArka.getHeight() == H) return;
        try {
            solArka = Image.createImage(panelW, H);
            Ciz g = new Ciz();
            g.baglan(solArka.getGraphics(), 0, panelW, H);
            panelArka(g, 0, false);
            if (Kaynak.logoK != null && panelW >= Kaynak.logoK.getWidth())
                g.drawImage(Kaynak.logoK, panelW / 2, 8, Kaynak.TH);
            sagArka = Image.createImage(panelW, H);
            g.baglan(sagArka.getGraphics(), 0, panelW, H);
            panelArka(g, 0, true);
            if (Kaynak.durdur != null) g.drawImage(Kaynak.durdur, panelW / 2, 6, Kaynak.TH);
        } catch (Throwable t) {
            solArka = sagArka = null;
        }
    }

    private void panelleriCiz(Ciz g) {
        int pw = panelW, cx = pw / 2;
        int z = ayar.zorluk;
        int fk = Kaynak.F_KUCUK_K.getHeight();
        panelOnbellek();
        // ---- sol panel
        if (solArka != null) g.drawImage(solArka, 0, 0, Kaynak.TL);
        else panelArka(g, 0, false);
        int y = 8;
        if (Kaynak.logoK != null && pw >= Kaynak.logoK.getWidth()) {
            if (solArka == null) g.drawImage(Kaynak.logoK, cx, y, Kaynak.TH);
            y += Kaynak.logoK.getHeight() + 8;
        }
        etiket(g, T("SKOR", "SCORE"), cx, y);
        y += fk + 2;
        int skor = dunya.skor();
        Kaynak.sayi(g, skor, cx, y, 0, skor >= 100000);
        y += Kaynak.sayiYuk(false) + 8;
        etiket(g, T("REKOR", "BEST"), cx, y);
        y += fk + 2;
        Kaynak.sayi(g, Math.max(ayar.rekor(z), 0), cx, y, 0, true);
        y += Kaynak.sayiYuk(true) + 10;
        etiket(g, T("YÜKSEKLİK", "HEIGHT"), cx, y);
        y += fk + 2;
        g.setFont(Kaynak.F_ORTA);
        Kaynak.yazi(g, dunya.metre() + " m", cx, y, Kaynak.TH, 0xffffff, 0x0b1530);
        y += Kaynak.F_ORTA.getHeight() + 6;
        int rh = ayar.enYuksek[z];
        if (rh > 0) {
            int bw = pw - 36, bx = 18;
            float t = dunya.yukseklik() / rh;
            if (t > 1) t = 1;
            g.setColor(0x0b1530);
            g.fillRoundRect(bx - 2, y - 2, bw + 4, 12, 10, 10);
            g.setColor(t >= 1 ? 0xffd84d : 0x58c84a);
            g.fillRoundRect(bx, y, Math.max(6, (int) (bw * t)), 8, 8, 8);
        }
        // sol ok
        if (Kaynak.ok != null) {
            int s = Kaynak.ok.getHeight();
            if (H - y > s + 20)
                g.drawRegion(Kaynak.ok, solBasili ? s : 0, 0, s, s, Sprite.TRANS_NONE, cx - s / 2, H - s - 10, Kaynak.TL);
        }
        // ---- sağ panel
        int x0 = W - pw;
        if (sagArka != null) g.drawImage(sagArka, x0, 0, Kaynak.TL);
        else panelArka(g, x0, true);
        int rx = x0 + cx;
        y = 6;
        if (Kaynak.durdur != null) {
            if (sagArka == null) g.drawImage(Kaynak.durdur, rx, y, Kaynak.TH);
            y += Kaynak.durdur.getHeight() + 10;
        } else y += 60;
        etiket(g, T("ZORLUK", "LEVEL"), rx, y);
        y += fk + 2;
        g.setFont(Kaynak.F_ORTA);
        int zr = z == 0 ? 0x7fe07a : (z == 1 ? 0xffd84d : 0xff7a6b);
        Kaynak.yazi(g, Metin.zorluk(z), rx, y, Kaynak.TH, zr, 0x0b1530);
        y += Kaynak.F_ORTA.getHeight() + 12;
        // güçlendirmeler
        if (dunya.roketSure > 0) {
            guc(g, Kaynak.roket, x0 + 14, y, dunya.roketSure, Dunya.ROKET_MS, 0xff8a1f);
            y += 50;
        }
        if (dunya.kalkanSure > 0) {
            guc(g, Kaynak.kalkan, x0 + 14, y, dunya.kalkanSure, Dunya.KALKAN_MS, 0x5fc8ff);
            y += 50;
        }
        // istatistik
        g.setFont(Kaynak.F_ORTA);
        int fo = Kaynak.F_ORTA.getHeight();
        if (Kaynak.yildiz != null)
            g.drawRegion(Kaynak.yildiz, 0, 0, 24, 24, Sprite.TRANS_NONE, x0 + 22, y + (fo - 24) / 2, Kaynak.TL);
        Kaynak.yazi(g, "x " + dunya.toplananYildiz, x0 + 54, y, Kaynak.TL, 0xffffff, 0x0b1530);
        y += Math.max(fo, 26) + 6;
        g.setFont(Kaynak.F_KUCUK_K);
        g.setColor(0xc9d6f5);
        g.drawString(T("Ezilen: ", "Squashed: ") + dunya.ezilen, rx, y, Kaynak.TH);
        // sağ ok
        if (Kaynak.ok != null) {
            int s = Kaynak.ok.getHeight();
            if (H - y > s + 30)
                g.drawRegion(Kaynak.ok, sagBasili ? s : 0, 0, s, s, Sprite.TRANS_MIRROR, rx - s / 2, H - s - 10, Kaynak.TL);
        }
    }

    private void guc(Ciz g, Image ikon, int x, int y, int kalan, int toplam, int renk) {
        if (ikon != null) {
            int iw = Math.min(ikon.getWidth(), 32), ih = Math.min(ikon.getHeight(), 42);
            g.drawRegion(ikon, 0, 0, iw, ih, Sprite.TRANS_NONE, x + 16 - iw / 2, y + 21 - ih / 2, Kaynak.TL);
        }
        int bx = x + 38, bw = panelW - 38 - 28;
        g.setColor(0x0b1530);
        g.fillRoundRect(bx - 2, y + 15, bw + 4, 12, 10, 10);
        g.setColor(renk);
        g.fillRoundRect(bx, y + 17, Math.max(4, bw * kalan / toplam), 8, 8, 8);
    }

    /** Panelsiz (yatay ya da dar) ekranda bilgileri oyun alanının üstüne çizer. */
    private void ustBilgiCiz(Ciz g) {
        Kaynak.sayi(g, dunya.skor(), 10, 6, -1, false);
        int y = 8 + Kaynak.sayiYuk(false);
        g.setFont(Kaynak.F_KUCUK_K);
        int fk = Kaynak.F_KUCUK_K.getHeight();
        Kaynak.yazi(g, dunya.metre() + " m   " + T("Rekor: ", "Best: ") + ayar.rekor(ayar.zorluk), 10, y, Kaynak.TL, 0xffffff, 0x0b1530);
        y += fk + 4;
        if (dunya.roketSure > 0) {
            ustGuc(g, Kaynak.roket, 10, y, dunya.roketSure, Dunya.ROKET_MS, 0xff8a1f);
            y += 30;
        }
        if (dunya.kalkanSure > 0) ustGuc(g, Kaynak.kalkan, 10, y, dunya.kalkanSure, Dunya.KALKAN_MS, 0x5fc8ff);
        int sx = W - 66;
        if (Kaynak.durdur != null) g.drawImage(Kaynak.durdur, W - 58, 6, Kaynak.TL);
        else sx = W - 10;
        String ys = "x " + dunya.toplananYildiz;
        g.setFont(Kaynak.F_ORTA);
        int yw = Kaynak.F_ORTA.stringWidth(ys);
        Kaynak.yazi(g, ys, sx, 8 + (26 - Kaynak.F_ORTA.getHeight()) / 2, Graphics.TOP | Graphics.RIGHT, 0xffffff, 0x0b1530);
        if (Kaynak.yildiz != null)
            g.drawRegion(Kaynak.yildiz, 0, 0, 24, 24, Sprite.TRANS_NONE, sx - yw - 28, 9, Kaynak.TL);
    }

    private void ustGuc(Ciz g, Image ikon, int x, int y, int kalan, int toplam, int renk) {
        if (ikon != null) {
            int iw = Math.min(ikon.getWidth(), 28), ih = Math.min(ikon.getHeight(), 28);
            g.drawRegion(ikon, 0, 0, iw, ih, Sprite.TRANS_NONE, x, y, Kaynak.TL);
        }
        int bx = x + 34, bw = 90;
        g.setColor(0x0b1530);
        g.fillRoundRect(bx - 2, y + 8, bw + 4, 12, 10, 10);
        g.setColor(renk);
        g.fillRoundRect(bx, y + 10, Math.max(4, bw * kalan / toplam), 8, 8, 8);
    }

    // ---------------------------------------------------------------- katmanlar
    private void ortuCiz(Ciz g) {
        if (donmus != null) g.hamResim(donmus);
        else {
            g.setColor(0x0b1530);
            g.fillRect(0, 0, W, H);
        }
    }

    private void duraklatCiz(Ciz g) {
        ortuCiz(g);
        int bw = Kaynak.btnW(), bh = Kaynak.btnH();
        String[] s = {T("DEVAM", "RESUME"), T("YENİDEN BAŞLA", "RESTART"), T("ANA MENÜ", "MAIN MENU")};
        int th = Kaynak.F_BUYUK.getHeight();
        int kw = bw + 30, kh = 20 + th + 14 + (bh + 4) * s.length + 10;
        int kx = (W - kw) / 2, ky = (H - kh) / 2;
        Kaynak.kutu(g, kx, ky, kw, kh, 0x24386b, 0x172650, 0x7f9be0);
        g.setFont(Kaynak.F_BUYUK);
        Kaynak.yazi(g, T("DURAKLATILDI", "PAUSED"), W / 2, ky + 18, Kaynak.TH, 0xffffff, 0x0b1530);
        dugmeler(g, s, kx + 15, ky + 20 + th + 14, bh + 4);
        yumusakTuslar(g, T("Seç", "Select"), T("Devam", "Resume"));
    }

    private void bittiCiz(Ciz g) {
        ortuCiz(g);
        int bw = Kaynak.btnW(), bh = Kaynak.btnH();
        int th = Kaynak.F_BUYUK.getHeight(), fo = Kaynak.F_ORTA.getHeight(), fk = Kaynak.F_KUCUK.getHeight();
        int kw = bw + 30;
        int kh = 16 + th + 8 + Kaynak.sayiYuk(false) + 6 + fo + 6 + fk * 3 + 12 + (bh + 4) * 2 + 6;
        int kx = (W - kw) / 2;
        int hedefY = (H - kh) / 2;
        float t = bittiSure / 380f;
        if (t > 1) t = 1;
        float tt = 1 - t;
        int ky = hedefY - (int) ((hedefY + kh) * tt * tt);
        Kaynak.kutu(g, kx, ky, kw, kh, 0x24386b, 0x172650, 0x7f9be0);
        int y = ky + 16;
        g.setFont(Kaynak.F_BUYUK);
        Kaynak.yazi(g, T("OYUN BİTTİ", "GAME OVER"), W / 2, y, Kaynak.TH, 0xffffff, 0x0b1530);
        y += th + 8;
        float sayT = (bittiSure - 300) / 900f;
        if (sayT < 0) sayT = 0;
        if (sayT > 1) sayT = 1;
        Kaynak.sayi(g, (int) (bittiSkor * sayT), W / 2, y, 0, false);
        y += Kaynak.sayiYuk(false) + 6;
        g.setFont(Kaynak.F_ORTA);
        if (yeniRekor) {
            if (sayT >= 1 && (bittiSure / 250) % 2 == 0)
                Kaynak.yazi(g, T("YENİ REKOR!", "NEW RECORD!"), W / 2, y, Kaynak.TH, 0xffe14d, 0x5a2a00);
        } else {
            g.setColor(0xc9d6f5);
            g.drawString(T("Rekor: ", "Best: ") + ayar.rekor(ayar.zorluk), W / 2, y, Kaynak.TH);
        }
        y += fo + 6;
        g.setFont(Kaynak.F_KUCUK);
        g.setColor(0xe6eeff);
        g.drawString(T("Yükseklik: ", "Height: ") + bittiMetre + " m  |  " + Metin.zorluk(ayar.zorluk), W / 2, y, Kaynak.TH);
        y += fk;
        g.drawString(T("Yıldız: ", "Stars: ") + bittiYildiz + T("  |  Ezilen düşman: ", "  |  Enemies squashed: ") + bittiEzilen, W / 2, y, Kaynak.TH);
        y += fk;
        if (bittiSira > 0) {
            // listeye girdi ama birinci değil
            g.setColor(0x9fe7a0);
            g.drawString(Metin.dil == Metin.EN ? "#" + (bittiSira + 1) + " on the score table!"
                    : "Rekor listesinde " + (bittiSira + 1) + ". sıra!", W / 2, y, Kaynak.TH);
        }
        y += fk + 12;
        String[] s = {T("TEKRAR OYNA", "PLAY AGAIN"), T("ANA MENÜ", "MAIN MENU")};
        dugmeler(g, s, kx + 15, y, bh + 4);
        if (bittiSure >= 700) yumusakTuslar(g, T("Seç", "Select"), T("Menü", "Menu"));
    }
}
