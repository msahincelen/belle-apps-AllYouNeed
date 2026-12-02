package gokzip;

import java.util.Random;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/**
 * Oyun dünyası: fizik, platform üretimi, düşmanlar, eşyalar, parçacıklar ve çizim.
 * Koordinatlar: y aşağı doğru artar; yükseldikçe y küçülür. Tüm hız/mesafe
 * değerleri 480 piksel yüksekliğe göre tanımlıdır ve k ile ölçeklenir.
 */
final class Dunya {

    /** Fizik adımı (ms). Oyun her karede tam 2 adım ilerler: 34 ms'de bir kare, ~30 FPS, eşit aralıklı. */
    static final int ADIM_MS = 17;
    private static final float DT = ADIM_MS / 1000f;

    // platform tipleri (platform.png'deki sıra)
    static final int P_NORMAL = 0, P_YATAY = 1, P_DIKEY = 2, P_TEK = 3, P_KIRIK = 4;
    // eşyalar
    static final int E_YOK = 0, E_YAY = 1, E_TRAMB = 2, E_ROKET = 3, E_KALKAN = 4;

    private static final int PW = 64, PH = 18, OF = 56;

    // --- zorluk tabloları: {Kolay, Normal, Zor} ---
    private static final float[] BOSLUK_MIN0 = {30, 38, 46}, BOSLUK_MIN1 = {45, 56, 66};
    private static final float[] BOSLUK_MAX0 = {70, 86, 100}, BOSLUK_MAX1 = {100, 120, 134};
    private static final float[] YATAY0 = {0.04f, 0.08f, 0.12f}, YATAY1 = {0.22f, 0.32f, 0.42f};
    private static final float[] DIKEY1 = {0.06f, 0.10f, 0.15f};
    private static final float[] TEK0 = {0.02f, 0.04f, 0.06f}, TEK1 = {0.10f, 0.16f, 0.22f};
    private static final float[] KIRIK = {0.12f, 0.22f, 0.32f};
    private static final float[] HIZ0 = {50, 70, 90}, HIZ1 = {110, 150, 190};
    private static final float[] YAY_O = {0.09f, 0.07f, 0.055f}, TRAMB_O = {0.025f, 0.02f, 0.016f};
    private static final float[] ROKET_O = {0.014f, 0.010f, 0.008f}, KALKAN_O = {0.016f, 0.012f, 0.009f};
    private static final float[] DUSMAN_BAS = {5000, 3000, 1800};
    private static final float[] DUSMAN_ARA0 = {2600, 1700, 1100}, DUSMAN_ARA1 = {4200, 3000, 2000};
    private static final float ZOR_TAVAN = 36000; // bu yükseklikte zorluk tavan yapar
    private static final float ULASIM = 140;      // en büyük güvenli boşluk (zıplama ~155)

    /** Bölge eşikleri (normalize yükseklik) ve adları. */
    private static final int[] BOLGE_H = {6000, 13000, 21000, 30000};
    private static final String[] BOLGE_TR = {"GÜN BATIMI", "ALACAKARANLIK", "GECE", "UZAY"};
    private static final String[] BOLGE_EN = {"SUNSET", "DUSK", "NIGHT", "SPACE"};
    /** Geniş (yatay) alanda her basamağa eklenen fazladan platform olasılığı */
    private static final float[] EK_PLATFORM = {0.55f, 0.42f, 0.30f};
    /** Gökyüzü renk durakları: yükseklik, üst renk, alt renk */
    private static final int[] GOK_H = {0, 6000, 13000, 21000, 30000};
    private static final int[] GOK_UST = {0x4aa8ea, 0xf07a4a, 0x5a3585, 0x0d1a48, 0x020309};
    private static final int[] GOK_ALT = {0xbfe9ff, 0xffd59a, 0xe0789a, 0x34408c, 0x0e1634};

    // ---------------------------------------------------------------- yapı
    static final class Plat {
        float x, y, oncekiY, vx, tabanY, genlik, faz, fazHiz;
        /** kayan platformun gidip geldiği aralık */
        float solX, sagX;
        int tip, durum, anim, esya, esyaX, esyaAnim;
        boolean aktif;
    }

    static final class Dusman {
        float x, y, merkezX, tabanY, genlik, faz, fazHiz, vy;
        int tip;
        boolean aktif, olu;
    }

    static final class Yildiz {
        float x, y;
        int faz;
        boolean aktif;
    }

    static final class Parca {
        float x, y, vx, vy, yercekimi;
        int omur, maxOmur, renk, boy;
        boolean aktif;
    }

    private final Plat[] plat = new Plat[80];
    private final Dusman[] dusman = new Dusman[8];
    private final Yildiz[] yildiz = new Yildiz[16];
    private final Parca[] parca = new Parca[90];

    // ---------------------------------------------------------------- durum
    final int FW, FH, zorluk;
    private final float k;
    /** Yatay (tam ekran) oyun alanı mı */
    final boolean genis;
    private final float MAX_DX;
    private final float G, ZIPLA, YAY_V, TRAMB_V, EZME_V, ROKET_V, MAXVX, IVME, SURTUNME, MAX_DUSUS;
    private final Random r = new Random();
    private final Ses ses;
    private final GokZip midlet;
    private final boolean titresim;

    float ox, oy, ovx, ovy;      // oyuncu: merkez x, ayak y
    int yon = 1;
    private int comelme, donAci, donSure;
    int roketSure, kalkanSure;
    static final int ROKET_MS = 2600, KALKAN_MS = 9000;
    boolean olu, bitti, dustu;
    private int oluSure;
    float kamY;
    private final float baslangicY = 0;
    float enYuksek;               // normalize piksel
    int bonus, ezilen, toplananYildiz;
    float girdi;                  // -1..1
    int zaman;

    private float uretY, sonGenlik, sonMerkez;
    /** Yay ya da trambolinle yükselirken düşmanlara çarpınca onları devirir. */
    private boolean gucluZiplama;
    private boolean bildirimRekor;
    private int sonTip;
    private float sonrakiDusmanH, sonRoketH = -9999;
    private final int rekorH;
    private boolean rekorGecildi;
    String bildirim;
    private int bildirimSure;
    private int bolge;
    // düşen roket gövdesi
    private float drX, drY, drVy;
    private boolean drVar;

    Dunya(int fw, int fh, int zorluk, int rekorH, Ses ses, GokZip midlet, boolean titresim) {
        FW = fw;
        FH = fh;
        this.zorluk = zorluk;
        this.rekorH = rekorH;
        this.ses = ses;
        this.midlet = midlet;
        this.titresim = titresim;
        k = fh / 480f;
        G = 760 * k;
        ZIPLA = (float) Math.sqrt(2 * 760 * 160) * k;
        YAY_V = (float) Math.sqrt(2 * 760 * 480) * k;
        TRAMB_V = (float) Math.sqrt(2 * 760 * 900) * k;
        EZME_V = (float) Math.sqrt(2 * 760 * 210) * k;
        ROKET_V = 900 * k;
        genis = fw > fh * 1.1f;
        MAXVX = 330 * k * (genis ? 1.2f : 1f);
        MAX_DX = 230 * k;
        IVME = 2600 * k;
        SURTUNME = 1700 * k;
        MAX_DUSUS = 950 * k;
        for (int i = 0; i < plat.length; i++) plat[i] = new Plat();
        for (int i = 0; i < dusman.length; i++) dusman[i] = new Dusman();
        for (int i = 0; i < yildiz.length; i++) yildiz[i] = new Yildiz();
        for (int i = 0; i < parca.length; i++) parca[i] = new Parca();
        sifirla();
    }

    void sifirla() {
        for (int i = 0; i < plat.length; i++) plat[i].aktif = false;
        for (int i = 0; i < dusman.length; i++) dusman[i].aktif = false;
        for (int i = 0; i < yildiz.length; i++) yildiz[i].aktif = false;
        for (int i = 0; i < parca.length; i++) parca[i].aktif = false;
        kamY = baslangicY + 60 * k - FH;
        float ilkY = baslangicY - 14 * k;
        Plat p = platEkle(FW / 2f - PW / 2f, ilkY, P_NORMAL);
        p.esya = E_YOK;
        ox = FW / 2f;
        oy = ilkY;
        ovx = 0;
        ovy = -ZIPLA;
        yon = 1;
        comelme = donSure = donAci = 0;
        roketSure = kalkanSure = 0;
        olu = bitti = dustu = false;
        oluSure = 0;
        enYuksek = 0;
        bonus = ezilen = toplananYildiz = 0;
        girdi = 0;
        zaman = 0;
        uretY = ilkY;
        sonMerkez = FW / 2f;
        gucluZiplama = false;
        sonGenlik = 0;
        sonTip = P_NORMAL;
        sonrakiDusmanH = DUSMAN_BAS[zorluk];
        sonRoketH = -9999;
        rekorGecildi = rekorH <= 0;
        bildirim = null;
        bildirimSure = 0;
        bolge = 0;
        drVar = false;
        // başlangıçta rahat bir merdiven
        for (int i = 0; i < 3; i++) {
            float y = uretY - (50 + r.nextInt(20)) * k;
            float px = genis ? yakinX() : 20 * k + r.nextFloat() * (FW - PW - 40 * k);
            platEkle(px, y, P_NORMAL);
            sonMerkez = px + PW / 2f;
            uretY = y;
        }
        uret();
    }

    int skor() {
        return (int) (enYuksek / 3) + bonus;
    }

    int metre() {
        return (int) (enYuksek / 50);
    }

    float yukseklik() {
        return enYuksek;
    }

    // ================================================================ üretim
    private static float ara(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private Plat platEkle(float x, float y, int tip) {
        for (int i = 0; i < plat.length; i++) {
            Plat p = plat[i];
            if (!p.aktif) {
                p.aktif = true;
                p.x = x;
                p.y = p.oncekiY = p.tabanY = y;
                p.tip = tip;
                p.durum = 0;
                p.anim = 0;
                p.vx = 0;
                p.genlik = 0;
                // geniş alanda kayan platform başladığı yerin çevresinde kalır (erişim garantisi bozulmasın)
                p.solX = genis ? Math.max(0, x - 110 * k) : 0;
                p.sagX = genis ? Math.min(FW - PW, x + 110 * k) : FW - PW;
                p.faz = r.nextFloat() * 6.28f;
                p.fazHiz = 0;
                p.esya = E_YOK;
                p.esyaAnim = 0;
                return p;
            }
        }
        return plat[0]; // havuz dolu (olmamalı): en eskisini yeniden kullan
    }

    private void uret() {
        int z = zorluk;
        while (uretY > kamY - FH * 0.6f) {
            float h = (baslangicY - uretY) / k;
            float t = h / ZOR_TAVAN;
            if (t > 1) t = 1;
            float minB = ara(BOSLUK_MIN0[z], BOSLUK_MIN1[z], t);
            float maxB = ara(BOSLUK_MAX0[z], BOSLUK_MAX1[z], t);
            float bosluk = minB + r.nextFloat() * (maxB - minB);
            if (bosluk < sonGenlik * 2.2f) bosluk = sonGenlik * 2.2f;
            if (bosluk > ULASIM - sonGenlik) bosluk = ULASIM - sonGenlik;
            // tek kullanımlık buluttan sonra geri dönüş yok: bir sonraki adım biraz daha affedici
            if (sonTip == P_TEK && bosluk > ULASIM - 18) bosluk = ULASIM - 18;
            float y = uretY - bosluk * k;

            int tip = P_NORMAL;
            float pY = ara(YATAY0[z], YATAY1[z], t);
            float pD = h > 4000 ? ara(0, DIKEY1[z], t) : 0;
            float pT = ara(TEK0[z], TEK1[z], t);
            float s = r.nextFloat();
            if (s < pY) tip = P_YATAY;
            else if (s < pY + pD) tip = P_DIKEY;
            else if (s < pY + pD + pT) tip = P_TEK;
            if (sonTip == P_TEK && tip == P_DIKEY) tip = P_NORMAL;

            float genlik = 0;
            if (tip == P_DIKEY) {
                genlik = Math.min(45, Math.min(ULASIM - bosluk, bosluk * 0.45f));
                if (genlik < 14) {
                    tip = P_YATAY;
                    genlik = 0;
                }
            }
            // geniş alanda zorunlu basamak bir öncekinden yatayda çok uzak olmasın
            float x = genis ? yakinX() : r.nextFloat() * (FW - PW);
            Plat p = platEkle(x, y, tip);
            if (tip == P_YATAY) {
                float hiz = ara(HIZ0[z], HIZ1[z], t) * (0.75f + r.nextFloat() * 0.5f) * k;
                p.vx = r.nextInt(2) == 0 ? hiz : -hiz;
            } else if (tip == P_DIKEY) {
                p.genlik = genlik * k;
                p.fazHiz = 1.4f + r.nextFloat() * (1.0f + t);
            }
            // eşya
            if (tip == P_NORMAL || tip == P_YATAY) esyaKoy(p, h);
            // geniş alanda fazladan (isteğe bağlı) platform: ekran boş görünmesin
            if (genis && r.nextFloat() < EK_PLATFORM[z]) {
                float ey = uretY - bosluk * k * (0.25f + r.nextFloat() * 0.5f);
                float ex = x + PW / 2f + FW / 2f + (r.nextFloat() - 0.5f) * FW * 0.4f;
                ex = ex % FW - PW / 2f;
                if (ex < 0) ex = 0;
                if (ex > FW - PW) ex = FW - PW;
                Plat ek = platEkle(ex, ey, r.nextFloat() < pY ? P_YATAY : P_NORMAL);
                if (ek.tip == P_YATAY) ek.vx = (r.nextInt(2) == 0 ? 1 : -1) * ara(HIZ0[z], HIZ1[z], t) * 0.8f * k;
                esyaKoy(ek, h);
            }
            // kırık tuzak platform
            if (h > 250 && r.nextFloat() < KIRIK[z] * (0.5f + 0.5f * t)) {
                float ky = uretY - bosluk * k * (0.35f + r.nextFloat() * 0.3f);
                float kx = r.nextFloat() * (FW - PW);
                if (Math.abs(kx - x) < PW && Math.abs(ky - y) < 30 * k) kx = (kx + FW / 2f) % (FW - PW);
                platEkle(kx, ky, P_KIRIK);
            }
            // yıldız
            if (r.nextFloat() < 0.22f) yildizEkle(r.nextFloat() * (FW - 30 * k) + 15 * k, uretY - bosluk * k * (0.3f + r.nextFloat() * 0.4f));
            // düşman
            if (h >= sonrakiDusmanH && bosluk > 60) {
                float dy = uretY - bosluk * k * 0.5f;
                dusmanEkle(dy, x);
                float ara = ara(DUSMAN_ARA0[z], DUSMAN_ARA1[z], r.nextFloat()) * (1 - 0.3f * t);
                sonrakiDusmanH = h + ara;
            }
            sonGenlik = genlik;
            sonTip = tip;
            sonMerkez = x + PW / 2f;
            uretY = y;
        }
    }

    /** Bir önceki zorunlu basamağa yatayda en fazla MAX_DX uzaklıkta (sarma dahil) rastgele x. */
    private float yakinX() {
        float c = sonMerkez + (r.nextFloat() * 2 - 1) * MAX_DX;
        if (c < 0) c += FW;
        if (c >= FW) c -= FW;
        float x = c - PW / 2f;
        if (x < 0) x = 0;
        if (x > FW - PW) x = FW - PW;
        return x;
    }

    private void esyaKoy(Plat p, float h) {
        int z = zorluk;
        float s = r.nextFloat();
        float a = YAY_O[z], b = a + TRAMB_O[z];
        float c = b + (h > 1500 && h - sonRoketH > 2500 ? ROKET_O[z] : 0);
        float d = c + (h > DUSMAN_BAS[z] * 0.8f ? KALKAN_O[z] : 0);
        if (s < a) {
            p.esya = E_YAY;
            p.esyaX = 6 + r.nextInt(PW - 26 - 12);
        } else if (s < b) {
            p.esya = E_TRAMB;
            p.esyaX = (PW - 52) / 2;
        } else if (s < c) {
            p.esya = E_ROKET;
            p.esyaX = (PW - 28) / 2;
            sonRoketH = h;
        } else if (s < d) {
            p.esya = E_KALKAN;
            p.esyaX = (PW - 32) / 2;
        }
    }

    private void yildizEkle(float x, float y) {
        for (int i = 0; i < yildiz.length; i++) {
            if (!yildiz[i].aktif) {
                Yildiz y2 = yildiz[i];
                y2.aktif = true;
                y2.x = x;
                y2.y = y;
                y2.faz = r.nextInt(1000);
                return;
            }
        }
    }

    private void dusmanEkle(float y, float platX) {
        for (int i = 0; i < dusman.length; i++) {
            Dusman d = dusman[i];
            if (d.aktif) continue;
            d.aktif = true;
            d.olu = false;
            d.tip = r.nextInt(2);
            d.tabanY = d.y = y;
            d.vy = 0;
            d.faz = r.nextFloat() * 6.28f;
            // oyuncunun hedef platformundan yatayda uzak dursun
            float mx = 0;
            for (int deneme = 0; deneme < 6; deneme++) {
                mx = 30 * k + r.nextFloat() * (FW - 60 * k);
                float fark = Math.abs(mx - (platX + PW / 2f));
                if (fark > FW / 2f) fark = FW - fark;
                if (fark > 80 * k) break;
            }
            d.merkezX = d.x = mx;
            if (d.tip == 1) {
                d.genlik = (50 + r.nextInt(60)) * k;
                d.fazHiz = 1.2f + r.nextFloat() * 1.2f;
            } else {
                d.genlik = 0;
                d.fazHiz = 2.5f;
            }
            return;
        }
    }

    // ================================================================ güncelleme
    void guncelle() {
        zaman += ADIM_MS;
        if (bildirimSure > 0) bildirimSure -= ADIM_MS;
        platformlariGuncelle();
        if (olu) {
            oluSure += ADIM_MS;
            ovy += G * DT;
            if (ovy > MAX_DUSUS) ovy = MAX_DUSUS;
            oy += ovy * DT;
            ox += ovx * DT;
            donAci = (donAci + 18) % 360;
            if (oluSure > (dustu ? 900 : 1500)) bitti = true;
            nesneleriGuncelle(oy);
            return;
        }
        // --- yatay hareket
        float hedef = girdi * MAXVX;
        if (girdi != 0) {
            if (ovx < hedef) ovx = Math.min(hedef, ovx + IVME * DT);
            else ovx = Math.max(hedef, ovx - IVME * DT);
        } else {
            if (ovx > 0) ovx = Math.max(0, ovx - SURTUNME * DT);
            else ovx = Math.min(0, ovx + SURTUNME * DT);
        }
        ox += ovx * DT;
        if (ox < 0) ox += FW;
        if (ox >= FW) ox -= FW;
        if (girdi > 0.1f) yon = 1;
        else if (girdi < -0.1f) yon = -1;
        if (comelme > 0) comelme -= ADIM_MS;
        if (donSure > 0) {
            donSure -= ADIM_MS;
            donAci = (donAci + 15) % 360;
            if (donSure <= 0) donAci = 0;
        }
        if (kalkanSure > 0) kalkanSure -= ADIM_MS;

        // --- dikey hareket
        float eskiY = oy;
        if (roketSure > 0) {
            roketSure -= ADIM_MS;
            ovy = -ROKET_V;
            if ((zaman / ADIM_MS) % 2 == 0) {
                float ax = ox - yon * 12 * k;
                parcaEkle(ax + (r.nextFloat() - 0.5f) * 8 * k, oy - 6 * k, (r.nextFloat() - 0.5f) * 60 * k,
                        (180 + r.nextFloat() * 120) * k, 0, 260 + r.nextInt(120),
                        r.nextInt(3) == 0 ? 0xffe14d : (r.nextInt(2) == 0 ? 0xff8a1f : 0xd9d9d9), 4 + r.nextInt(4));
            }
            if (roketSure <= 0) {
                roketSure = 0;
                ovy = -ZIPLA * 0.6f;
                drVar = true;
                drX = ox - yon * 14 * k;
                drY = oy - 40 * k;
                drVy = -120 * k;
            }
        } else {
            ovy += G * DT;
            if (ovy > MAX_DUSUS) ovy = MAX_DUSUS;
        }
        oy += ovy * DT;

        // --- platforma iniş (yalnızca düşerken)
        if (ovy > 0) {
            for (int i = 0; i < plat.length; i++) {
                Plat p = plat[i];
                if (!p.aktif || p.durum != 0) continue;
                if (eskiY <= p.oncekiY + 2 && oy >= p.y && yatayCakisir(ox, 15 * k, p.x, PW)) {
                    if (p.tip == P_KIRIK) {
                        p.durum = 1;
                        p.anim = 0;
                        ses.cal(Ses.KIRIK);
                        kirintiSac(p.x + PW / 2f, p.y, 0x8a5a2b, 8);
                        continue;
                    }
                    oy = p.y;
                    zipla(p);
                    break;
                }
            }
        }

        // --- eşya toplama (roket / kalkan)
        for (int i = 0; i < plat.length; i++) {
            Plat p = plat[i];
            if (!p.aktif || (p.esya != E_ROKET && p.esya != E_KALKAN)) continue;
            float ew = p.esya == E_ROKET ? 28 : 32, eh = p.esya == E_ROKET ? 42 : 32;
            float ex = p.x + p.esyaX + ew / 2f, ey = p.y - eh / 2f;
            if (Math.abs(ex - ox) < (ew / 2f + 14) * k && Math.abs(ey - (oy - 24 * k)) < (eh / 2f + 22) * k) {
                if (p.esya == E_ROKET) {
                    roketSure = ROKET_MS;
                    donSure = 0;
                    donAci = 0;
                    ses.cal(Ses.ROKET);
                } else {
                    kalkanSure = KALKAN_MS;
                    ses.cal(Ses.KALKAN);
                }
                kirintiSac(ex, ey, 0xffffff, 10);
                p.esya = E_YOK;
            }
        }

        // --- yıldızlar
        for (int i = 0; i < yildiz.length; i++) {
            Yildiz y = yildiz[i];
            if (!y.aktif) continue;
            if (Math.abs(y.x - ox) < 24 * k && Math.abs(y.y - (oy - 26 * k)) < 30 * k) {
                y.aktif = false;
                bonus += 25;
                toplananYildiz++;
                ses.cal(Ses.YILDIZ);
                kirintiSac(y.x, y.y, 0xffd84d, 7);
            }
        }

        // --- düşmanlar
        for (int i = 0; i < dusman.length; i++) {
            Dusman d = dusman[i];
            if (!d.aktif || d.olu) continue;
            float dw = 21 * k, dh = 16 * k;
            float fx = d.x - ox;
            if (fx > FW / 2f) fx -= FW;
            if (fx < -FW / 2f) fx += FW;
            boolean temas = Math.abs(fx) < dw + 13 * k && (oy > d.y - dh) && (oy - 42 * k < d.y + dh);
            if (!temas) continue;
            if (roketSure > 0 || kalkanSure > 0) {
                dusmanOldur(d, 50);
            } else if (gucluZiplama && ovy < 0) {
                // yay/trambolinle hızla yükselirken kaçmak mümkün değil: düşman devrilir
                dusmanOldur(d, 100);
                ezilen++;
                if (titresim) midlet.titret(30);
            } else if (ovy > 0 && eskiY <= d.y - dh + 16 * k) {
                dusmanOldur(d, 150);
                ezilen++;
                ovy = -EZME_V;
                comelme = 120;
                if (titresim) midlet.titret(30);
            } else {
                ol(false);
                return;
            }
        }

        // --- kamera
        float kHedef = oy - FH * 0.45f;
        if (kHedef < kamY) kamY = kHedef;

        // --- yükseklik, skor, bildirimler
        float h = (baslangicY - oy) / k;
        if (h > enYuksek) {
            enYuksek = h;
            if (bolge < BOLGE_H.length && enYuksek >= BOLGE_H[bolge]) {
                bildir(Metin.dil == Metin.EN ? BOLGE_EN[bolge] : BOLGE_TR[bolge]);
                bolge++;
            }
            if (!rekorGecildi && enYuksek > rekorH) {
                rekorGecildi = true;
                bildir(Metin.t("YENİ REKOR!", "NEW RECORD!"));
                bildirimRekor = true;
                ses.cal(Ses.REKOR);
            }
        }

        // --- düşüş
        if (oy - kamY > FH + 50 * k) {
            ol(true);
        }

        nesneleriGuncelle(kamY + FH);
        uret();
    }

    private void bildir(String s) {
        bildirim = s;
        bildirimRekor = false;
        bildirimSure = 2000;
    }

    int bildirimKalan() {
        return bildirimSure;
    }

    private void zipla(Plat p) {
        boolean ozel = false;
        float ayak = ox;
        if (p.esya == E_YAY) {
            float sx = p.x + p.esyaX;
            if (yatayCakisir(ayak, 12 * k, sx - 2, 30)) {
                ovy = -YAY_V;
                gucluZiplama = true;
                p.esyaAnim = 350;
                ses.cal(Ses.YAY);
                ozel = true;
            }
        } else if (p.esya == E_TRAMB) {
            float sx = p.x + p.esyaX;
            if (yatayCakisir(ayak, 12 * k, sx, 52)) {
                ovy = -TRAMB_V;
                gucluZiplama = true;
                p.esyaAnim = 250;
                donSure = 1150;
                ses.cal(Ses.TRAMB);
                ozel = true;
            }
        }
        if (!ozel) {
            gucluZiplama = false;
            ovy = -ZIPLA;
            ses.cal(Ses.ZIPLA);
        }
        comelme = 110;
        // toz
        for (int i = 0; i < 4; i++) {
            parcaEkle(ox + (r.nextFloat() - 0.5f) * 20 * k, p.y, (r.nextFloat() - 0.5f) * 120 * k,
                    -(20 + r.nextFloat() * 60) * k, 0, 220 + r.nextInt(100), 0xffffff, 3 + r.nextInt(3));
        }
        if (p.tip == P_TEK) {
            p.durum = 2;
            p.anim = 0;
            kirintiSac(p.x + PW / 2f, p.y + 6 * k, 0xf2f6ff, 10);
        }
    }

    private void dusmanOldur(Dusman d, int puan) {
        d.olu = true;
        d.vy = -160 * k;
        bonus += puan;
        ses.cal(Ses.EZME);
        kirintiSac(d.x, d.y, d.tip == 0 ? 0xb06ae8 : 0x8fd43a, 9);
    }

    private void ol(boolean dusme) {
        olu = true;
        dustu = dusme;
        oluSure = 0;
        roketSure = 0;
        kalkanSure = 0;
        ovx *= 0.3f;
        if (dusme) {
            ses.cal(Ses.DUSUS);
        } else {
            ovy = -140 * k;
            ses.cal(Ses.VURUL);
            kirintiSac(ox, oy - 26 * k, 0xffe066, 10);
        }
        if (titresim) midlet.titret(dusme ? 120 : 250);
    }

    private boolean yatayCakisir(float merkez, float yarim, float px, float pw) {
        float a = merkez - yarim, b = merkez + yarim;
        if (b > px && a < px + pw) return true;
        // ekran kenarından sarma
        if (b - FW > px && a - FW < px + pw) return true;
        return b + FW > px && a + FW < px + pw;
    }

    private void platformlariGuncelle() {
        float alt = kamY + FH + 40 * k;
        for (int i = 0; i < plat.length; i++) {
            Plat p = plat[i];
            if (!p.aktif) continue;
            p.oncekiY = p.y;
            if (p.tip == P_YATAY && p.durum == 0) {
                p.x += p.vx * DT;
                if (p.x < p.solX) {
                    p.x = p.solX;
                    p.vx = -p.vx;
                } else if (p.x > p.sagX) {
                    p.x = p.sagX;
                    p.vx = -p.vx;
                }
            } else if (p.tip == P_DIKEY) {
                p.faz += p.fazHiz * DT;
                p.y = p.tabanY + (float) Math.sin(p.faz) * p.genlik;
            }
            if (p.esyaAnim > 0) p.esyaAnim -= ADIM_MS;
            if (p.durum == 1) { // kırılıyor: düşer
                p.anim += ADIM_MS;
                p.y += (60 + p.anim * 0.5f) * k * DT * 6;
                if (p.anim > 700) p.aktif = false;
            } else if (p.durum == 2) { // bulut dağılıyor
                p.anim += ADIM_MS;
                if (p.anim > 260) p.aktif = false;
            }
            if (p.y > alt && !olu) p.aktif = false;
        }
    }

    private void nesneleriGuncelle(float altSinir) {
        float alt = altSinir + 60 * k;
        for (int i = 0; i < dusman.length; i++) {
            Dusman d = dusman[i];
            if (!d.aktif) continue;
            if (d.olu) {
                d.vy += G * DT;
                d.y += d.vy * DT;
                if (d.y - kamY > FH + 80 * k) d.aktif = false;
                continue;
            }
            d.faz += d.fazHiz * DT;
            if (d.tip == 1) {
                d.x = d.merkezX + (float) Math.sin(d.faz) * d.genlik;
                d.y = d.tabanY + (float) Math.sin(d.faz * 2.3f) * 6 * k;
            } else {
                d.y = d.tabanY + (float) Math.sin(d.faz) * 4 * k;
            }
            if (d.y > alt && !olu) d.aktif = false;
        }
        for (int i = 0; i < yildiz.length; i++) {
            if (yildiz[i].aktif && yildiz[i].y > alt && !olu) yildiz[i].aktif = false;
        }
        for (int i = 0; i < parca.length; i++) {
            Parca q = parca[i];
            if (!q.aktif) continue;
            q.omur -= ADIM_MS;
            if (q.omur <= 0) {
                q.aktif = false;
                continue;
            }
            q.vy += q.yercekimi * DT;
            q.x += q.vx * DT;
            q.y += q.vy * DT;
        }
        if (drVar) {
            drVy += G * DT;
            drY += drVy * DT;
            if (drY - kamY > FH + 60 * k) drVar = false;
        }
    }

    private void parcaEkle(float x, float y, float vx, float vy, float g, int omur, int renk, int boy) {
        for (int i = 0; i < parca.length; i++) {
            Parca q = parca[i];
            if (!q.aktif) {
                q.aktif = true;
                q.x = x;
                q.y = y;
                q.vx = vx;
                q.vy = vy;
                q.yercekimi = g;
                q.omur = q.maxOmur = omur;
                q.renk = renk;
                q.boy = boy;
                return;
            }
        }
    }

    private void kirintiSac(float x, float y, int renk, int adet) {
        for (int i = 0; i < adet; i++) {
            float a = r.nextFloat() * 6.283f;
            float v = (60 + r.nextFloat() * 160) * k;
            parcaEkle(x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 80 * k, 600 * k,
                    350 + r.nextInt(250), renk, 3 + r.nextInt(4));
        }
    }

    // ================================================================ çizim
    void ciz(Ciz g, int fx) {
        g.setClip(fx, 0, FW, FH);
        float hAlt = (baslangicY - (kamY + FH)) / k;
        gokyuzu(g, fx, hAlt);
        uzakKatman(g, fx, hAlt);
        // tepeler
        int tepeAlt = (int) (baslangicY + 60 * k - kamY);
        if (tepeAlt > -10 && Kaynak.tepe != null) {
            Image t = Kaynak.tepe;
            g.drawImage(t, fx + FW / 2 - t.getWidth() / 2, tepeAlt, Graphics.BOTTOM | Graphics.LEFT);
            if (tepeAlt < FH) {
                g.setColor(0x2f7d2a);
                g.fillRect(fx, tepeAlt, FW, FH - tepeAlt);
            }
        }
        rekorCizgisi(g, fx);

        int cy = (int) kamY;
        // platformlar ve eşyalar
        for (int i = 0; i < plat.length; i++) {
            Plat p = plat[i];
            if (!p.aktif) continue;
            int sx = fx + (int) p.x, sy = (int) p.y - cy;
            if (sy < -60 || sy > FH + 20) continue;
            int kare = p.tip;
            if (p.durum == 1) kare = 5 + Math.min(2, p.anim / 120);
            if (p.durum == 2) {
                bulutDagilma(g, sx, sy, p.anim);
                continue;
            }
            if (Kaynak.platform != null)
                g.drawRegion(Kaynak.platform, 0, kare * PH, PW, PH, Sprite.TRANS_NONE, sx, sy - 2, Kaynak.TL);
            else {
                g.setColor(0x3f9a26);
                g.fillRoundRect(sx, sy, PW, PH - 4, 10, 10);
            }
            if (p.esya != E_YOK) esyaCiz(g, p, sx, sy);
        }
        // yıldızlar
        if (Kaynak.yildiz != null) {
            for (int i = 0; i < yildiz.length; i++) {
                Yildiz y = yildiz[i];
                if (!y.aktif) continue;
                int sy = (int) y.y - cy + (int) (Math.sin((zaman + y.faz) * 0.006) * 3);
                if (sy < -30 || sy > FH + 30) continue;
                int kare = ((zaman + y.faz) / 220) % 2;
                g.drawRegion(Kaynak.yildiz, kare * 24, 0, 24, 24, Sprite.TRANS_NONE, fx + (int) y.x - 12, sy - 12, Kaynak.TL);
            }
        }
        // düşmanlar
        for (int i = 0; i < dusman.length; i++) {
            Dusman d = dusman[i];
            if (!d.aktif) continue;
            int sy = (int) d.y - cy;
            if (sy < -60 || sy > FH + 60) continue;
            Image im = d.tip == 0 ? Kaynak.dusman1 : Kaynak.dusman2;
            if (im == null) continue;
            int w = im.getWidth() / 2, h = im.getHeight();
            int kare = d.olu ? 0 : (zaman / (d.tip == 0 ? 400 : 90)) % 2;
            if (d.tip == 0 && !d.olu && (zaman / 400) % 6 != 0) kare = 0;
            int tr = d.olu ? Sprite.TRANS_MIRROR_ROT180 : Sprite.TRANS_NONE;
            int sx = fx + (int) d.x;
            g.drawRegion(im, kare * w, 0, w, h, tr, sx - w / 2, sy - h / 2, Kaynak.TL);
            if (d.x < w) g.drawRegion(im, kare * w, 0, w, h, tr, sx + FW - w / 2, sy - h / 2, Kaynak.TL);
            else if (d.x > FW - w) g.drawRegion(im, kare * w, 0, w, h, tr, sx - FW - w / 2, sy - h / 2, Kaynak.TL);
        }
        // düşen roket gövdesi
        if (drVar && Kaynak.roket != null) {
            g.drawRegion(Kaynak.roket, 0, 0, 28, 42, Sprite.TRANS_ROT180, fx + (int) drX - 14, (int) drY - cy - 21, Kaynak.TL);
        }
        // oyuncu
        int psx = fx + (int) ox, psy = (int) oy - cy;
        oyuncuCiz(g, psx, psy);
        if (ox < 30 * k) oyuncuCiz(g, psx + FW, psy);
        else if (ox > FW - 30 * k) oyuncuCiz(g, psx - FW, psy);
        // parçacıklar
        for (int i = 0; i < parca.length; i++) {
            Parca q = parca[i];
            if (!q.aktif) continue;
            int b = q.boy * q.omur / q.maxOmur + 1;
            g.setColor(q.renk);
            g.fillRect(fx + (int) q.x - b / 2, (int) q.y - cy - b / 2, b, b);
        }
        // bildirim
        if (bildirimSure > 0 && bildirim != null) {
            int gecen = 2000 - bildirimSure;
            int yy = FH / 4;
            if (gecen < 200) yy -= (200 - gecen) / 4;
            g.setFont(Kaynak.F_BUYUK);
            int renk = bildirimRekor ? 0xffe14d : 0xffffff;
            if (bildirimSure > 400 || (bildirimSure / 80) % 2 == 0)
                Kaynak.yazi(g, bildirim, fx + FW / 2, yy, Kaynak.TH, renk, 0x14204a);
        }
        g.setClip(0, 0, 4096, 4096);
    }

    private void oyuncuCiz(Ciz g, int sx, int sy) {
        // kalkan baloncuğu arkada değil önde çizilir; roket arkada
        if (roketSure > 0 && Kaynak.roket != null) {
            int rx = sx - yon * (int) (14 * k) - 14;
            g.drawImage(Kaynak.roket, rx, sy - 50, Kaynak.TL);
        }
        int tr = yon < 0 ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE;
        if ((olu || donSure > 0) && Kaynak.oyuncuDon != null) {
            int kare = ((donAci + 22) / 45) % 8;
            if (yon < 0) kare = (8 - kare) % 8;
            g.drawRegion(Kaynak.oyuncuDon, kare * OF, 0, OF, OF, tr, sx - OF / 2, sy - 52, Kaynak.TL);
        } else if (Kaynak.oyuncu != null) {
            int kare = roketSure > 0 ? 2 : (comelme > 0 ? 1 : 0);
            g.drawRegion(Kaynak.oyuncu, kare * OF, 0, OF, OF, tr, sx - OF / 2, sy - 54, Kaynak.TL);
        } else {
            g.setColor(0xff9a2e);
            g.fillArc(sx - 19, sy - 44, 38, 38, 0, 360);
        }
        if (kalkanSure > 0 && Kaynak.balon != null) {
            if (kalkanSure > 1500 || (kalkanSure / 120) % 2 == 0)
                g.drawImage(Kaynak.balon, sx, sy - 27, Graphics.VCENTER | Graphics.HCENTER);
        }
    }

    private void esyaCiz(Ciz g, Plat p, int sx, int sy) {
        int ex = sx + p.esyaX;
        switch (p.esya) {
            case E_YAY:
                if (Kaynak.yay != null) {
                    int kare = p.esyaAnim > 0 ? 1 : 0;
                    g.drawRegion(Kaynak.yay, kare * 26, 0, 26, 30, Sprite.TRANS_NONE, ex, sy - 28, Kaynak.TL);
                }
                break;
            case E_TRAMB:
                if (Kaynak.trambolin != null) {
                    int kare = p.esyaAnim > 0 ? 1 : 0;
                    g.drawRegion(Kaynak.trambolin, 0, kare * 22, 52, 22, Sprite.TRANS_NONE, ex, sy - 20, Kaynak.TL);
                }
                break;
            case E_ROKET:
                if (Kaynak.roket != null) g.drawImage(Kaynak.roket, ex, sy - 41, Kaynak.TL);
                break;
            case E_KALKAN:
                if (Kaynak.kalkan != null) {
                    int b = (int) (Math.sin(zaman * 0.005) * 3);
                    g.drawImage(Kaynak.kalkan, ex, sy - 36 + b, Kaynak.TL);
                }
                break;
        }
    }

    private void bulutDagilma(Ciz g, int sx, int sy, int anim) {
        int yay = anim / 12;
        g.setColor(0xf2f6ff);
        for (int i = 0; i < 5; i++) {
            int bx = sx + 6 + i * 12 + (i - 2) * yay;
            int r2 = Math.max(2, 10 - anim / 30);
            g.fillArc(bx - r2, sy + 4 - (i % 2) * yay / 2 - r2, r2 * 2, r2 * 2, 0, 360);
        }
    }

    private void rekorCizgisi(Ciz g, int fx) {
        if (rekorH <= 0) return;
        int sy = (int) (baslangicY - rekorH * k - kamY);
        if (sy < -10 || sy > FH + 10) return;
        g.setColor(0xffffff);
        for (int x = 0; x < FW; x += 16) g.fillRect(fx + x, sy, 9, 2);
        g.setColor(0xe8424d);
        for (int x = 8; x < FW; x += 16) g.fillRect(fx + x, sy, 8, 2);
        g.setFont(Kaynak.F_KUCUK_K);
        Kaynak.yazi(g, Metin.t("REKOR", "RECORD"), fx + FW - 6, sy - Kaynak.F_KUCUK_K.getHeight() - 1,
                Graphics.TOP | Graphics.RIGHT, 0xffffff, 0x8a1520);
    }

    private void gokyuzu(Ciz g, int fx, float hAlt) {
        float hUst = hAlt + FH / k;
        int ust = gokRengi(GOK_UST, hUst), alt = gokRengi(GOK_ALT, hAlt);
        int bant = 16;
        for (int y = 0; y < FH; y += bant) {
            g.setColor(Kaynak.karistir(ust, alt, (float) y / FH));
            g.fillRect(fx, y, FW, bant);
        }
    }

    private static int gokRengi(int[] tablo, float h) {
        if (h <= GOK_H[0]) return tablo[0];
        for (int i = 1; i < GOK_H.length; i++) {
            if (h < GOK_H[i]) {
                float t = (h - GOK_H[i - 1]) / (GOK_H[i] - GOK_H[i - 1]);
                return Kaynak.karistir(tablo[i - 1], tablo[i], t);
            }
        }
        return tablo[tablo.length - 1];
    }

    private static int karma(int i) {
        int x = i * 0x45d9f3b + 0x1234567;
        x = ((x >>> 16) ^ x) * 0x45d9f3b;
        x = (x >>> 16) ^ x;
        return x & 0x7fffffff;
    }

    private void uzakKatman(Ciz g, int fx, float hAlt) {
        // yıldızlar (gece/uzay)
        float ya = (hAlt - 13000) / 9000f;
        if (ya > 0) {
            if (ya > 1) ya = 1;
            int kay = (int) (-kamY * 0.12f);
            for (int i = 0; i < 46; i++) {
                int h1 = karma(i), h2 = karma(i + 977);
                int sx = h1 % FW;
                int sy = ((h2 % (FH * 2)) + kay) % FH;
                if (sy < 0) sy += FH;
                float par = (i % 5 == 0) ? 0.55f + 0.45f * (float) Math.sin(zaman * 0.004 + i) : 0.8f;
                int c = (int) (255 * ya * par);
                g.setColor(c, c, Math.min(255, c + 20));
                int b = (i % 7 == 0) ? 2 : 1;
                g.fillRect(fx + sx, sy, b, b);
            }
        }
        float hEkran = hAlt; // ekran alt kenarının yüksekliği
        // ay ve gezegen
        gokCismi(g, fx, Kaynak.ay, hEkran, 21000, (int) (FW * 0.74f));
        gokCismi(g, fx, Kaynak.gezegen, hEkran, 31500, (int) (FW * 0.28f));
        // bulutlar
        Image[] bl = {Kaynak.bulut1, Kaynak.bulut2, Kaynak.bulut3};
        if (bl[0] == null) return;
        float katman = (-kamY - FH) * 0.35f + 400 * k; // kaydırılmış piksel
        int ara = (int) (170 * k);
        int i0 = (int) Math.floor((katman - 80) / ara);
        int i1 = (int) ((katman + FH + 80) / ara);
        for (int i = i0; i <= i1; i++) {
            if (i < 0) continue;
            float bulutH = (i * ara - 400 * k) / (0.35f * k);
            if (bulutH > 19000) break;
            int h = karma(i + 31);
            Image im = bl[h % 3];
            int sy = FH - (int) (i * ara - katman) - im.getHeight();
            int genis = FW + im.getWidth();
            int sx = (int) ((h % genis + zaman * (0.004f + (h % 5) * 0.002f)) % genis) - im.getWidth();
            g.drawImage(im, fx + sx, sy, Kaynak.TL);
        }
    }

    private void gokCismi(Ciz g, int fx, Image im, float hEkran, int h0, int x) {
        if (im == null) return;
        int sy = (int) (FH * 0.3f + (hEkran - h0) * k * 0.06f);
        if (sy < -im.getHeight() || sy > FH + im.getHeight()) return;
        g.drawImage(im, fx + x, sy, Graphics.VCENTER | Graphics.HCENTER);
    }
}
