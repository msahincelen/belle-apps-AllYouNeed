package gokzip;

import java.io.ByteArrayInputStream;
import java.util.Random;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.control.StopTimeControl;
import javax.microedition.media.control.VolumeControl;

/**
 * Ses efektleri. Tüm sesler açılışta kodla sentezlenir (WAV, 11 kHz, 8 bit),
 * çalma ayrı bir iş parçacığında yapılır; böylece oyun döngüsü hiç beklemez.
 * Sesler tek bir WAV'da durur, tek oynatıcı sessizlik dahil sürekli çalar (bkz. SUREKLI).
 */
final class Ses implements Runnable {

    static final int ZIPLA = 0, YAY = 1, TRAMB = 2, KIRIK = 3, YILDIZ = 4, ROKET = 5,
            EZME = 6, VURUL = 7, DUSUS = 8, TIK = 9, KALKAN = 10, REKOR = 11;
    private static final int ADET = 12;
    private static final int SR = 11025;

    private final Player[] calar = new Player[ADET];
    private volatile boolean hazir;
    private volatile boolean calisiyor = true;
    private int bekleyen = -1;
    private volatile boolean acik = true;
    /** Uygulama ön planda mı (arka planda ses aygıtı bırakılır). */
    private volatile boolean etkin = true;

    void baslat() {
        Thread t = new Thread(this);
        t.start();
    }

    void cal(int id) {
        if (!acik || !hazir) return;
        synchronized (this) {
            bekleyen = id;
            notify();
        }
    }

    boolean acik() {
        return acik;
    }

    /** Arka plan müziği açık mı (efektlerden bağımsız). */
    private volatile boolean muzikAcik = true;

    void muzikAcik(boolean a) {
        muzikAcik = a;
        uyandir();
    }

    /** Ses ayarı açılıp kapatıldığında. */
    void sesAcik(boolean a) {
        acik = a;
        uyandir();
    }

    /** Uygulama ön plana (true) ya da arka plana (false) geçtiğinde. */
    void etkin(boolean e) {
        etkin = e;
        uyandir();
    }

    void bitir() {
        calisiyor = false;
        uyandir();
    }

    private synchronized void uyandir() {
        notify();
    }

    // ---------------------------------------------------------------- çalma yöntemleri
    /*
     * Hoparlör yükselticisi, çalma her durduğunda kapanıp yeniden başladığında açılır
     * ve bu sırada "pıt" diye ses çıkarır. Bunu önlemek için:
     *
     * SUREKLI (asıl yöntem): tüm sesler tek bir WAV'da, başta uzun bir sessizlikten sonra
     *   aralıklarla durur. Tek oynatıcı oyun ön plandayken HİÇ DURMADAN çalar; boşta
     *   sessizlik bölümünde bekler. Bir ses istenince o sesin başına atlanır, ses
     *   bitince yeniden sessizliğe dönülür. Çalma kesilmediği için yükseltici kapanmaz.
     * TEK (yedek): aynı WAV, ses başına başa sar / başlat / sessizlikte durdur.
     * AYRI (son yedek): her ses kendi oynatıcısıyla.
     */
    private static final int SUREKLI = 0, TEK = 1, AYRI = 2;
    private int yontem = SUREKLI;
    private Player tek;
    private StopTimeControl durdurma;
    private final long[] basUs = new long[ADET];
    private final int[] uzMs = new int[ADET];
    /** Tek oynatıcı çalıyor mu (SUREKLI yöntemde sessizlik dahil). */
    private boolean oynuyor;
    /** Çalan sesin bitiş anı (ms), yoksa 0. */
    private long sesBitis;
    /** Sessizlik bölümüne son dönüş anı (ms). */
    private long sessizBas;
    private static final int SESSIZ_MS = 8000, ARA_MS = 300, ON_MS = 40;

    public void run() {
        hazirla();
        hazir = true;
        while (calisiyor) {
            int id = -1;
            synchronized (this) {
                if (bekleyen < 0 && calisiyor) {
                    long t = beklemeSuresi();
                    if (t != 0) {
                        try {
                            if (t < 0) wait();
                            else wait(t);
                        } catch (InterruptedException e) {
                            // devam
                        }
                    }
                }
                if (bekleyen >= 0) {
                    id = bekleyen;
                    bekleyen = -1;
                }
            }
            if (!calisiyor) break;
            try {
                bakim();
                if (id >= 0 && acik) {
                    if (yontem == SUREKLI) surekliCal(id);
                    else if (yontem == TEK) tekCal(id);
                    else oynat(id);
                }
            } catch (Throwable t) {
                // ses hatası oyunu durdurmasın
            }
        }
        try {
            if (tek != null) tek.close();
        } catch (Throwable t) {
            // yok say
        }
        try {
            if (muzik != null) muzik.close();
        } catch (Throwable t) {
            // yok say
        }
        for (int i = 0; i < ADET; i++) kapat(i);
    }

    // ---------------------------------------------------------------- müzik
    /** Döngüde çalan kısık MIDI müziği (efekt oynatıcısından ayrı, telefon karıştırır). */
    private Player muzik;
    private boolean muzikCaliyor;
    /** Müzik ses düzeyi (0-100): kısık. */
    private static final int MUZIK_SEVIYE = 36;
    /**
     * Efekt ses düzeyi (0-100). Tam düzeydeki efektler telefonun hoparlör sınırlayıcısını
     * çalıştırıp müziği dalgalandırıyordu (efekt gelince müzik kısılıp geri açılıyor);
     * efektler daha kısık çalınınca toplam ses sınırın altında kalır.
     */
    private static final int EFEKT_SEVIYE = 60;

    private static void seviye(Player p, int s) {
        try {
            VolumeControl v = (VolumeControl) p.getControl("VolumeControl");
            if (v != null) v.setLevel(s);
        } catch (Throwable t) {
            // desteklenmiyorsa yok say
        }
    }

    private void muzikHazirla() {
        try {
            Player p = Manager.createPlayer(new ByteArrayInputStream(Muzik.midi()), "audio/midi");
            p.realize();
            p.setLoopCount(-1);
            seviye(p, MUZIK_SEVIYE);
            p.prefetch();
            muzik = p;
        } catch (Throwable t) {
            muzik = null;
        }
    }

    private void muzikBakim() {
        if (muzik == null) return;
        boolean istenen = acik && etkin && muzikAcik;
        try {
            if (istenen && (!muzikCaliyor || muzik.getState() != Player.STARTED)) {
                muzik.start();
                muzikCaliyor = true;
            } else if (!istenen && muzikCaliyor) {
                muzikCaliyor = false;
                if (muzik.getState() == Player.STARTED) muzik.stop();
            }
        } catch (Throwable t) {
            try {
                muzik.close();
            } catch (Throwable t2) {
                // yok say
            }
            muzik = null;
            muzikCaliyor = false;
        }
    }

    /** -1: süresiz bekle, 0: hemen iş var, >0: en geç bu kadar ms sonra bakım. */
    private long beklemeSuresi() {
        long simdi = System.currentTimeMillis();
        boolean istenen = acik && etkin && tek != null;
        if (yontem == SUREKLI && istenen != oynuyor) return 0;
        if (muzik != null && (acik && etkin && muzikAcik) != muzikCaliyor) return 0;
        if (!oynuyor) return -1;
        long hedef;
        if (sesBitis > 0) hedef = sesBitis;
        else if (yontem == SUREKLI) hedef = sessizBas + SESSIZ_MS - 1500;
        else return -1;
        long t = hedef - simdi;
        return t <= 0 ? 0 : t;
    }

    /** Zamanlanmış işler: başlat/durdur, ses bitince sessizliğe dön, sessizlik bitmeden başa sar. */
    private void bakim() {
        muzikBakim();
        if (tek == null) return;
        long simdi = System.currentTimeMillis();
        if (yontem == SUREKLI) {
            boolean istenen = acik && etkin;
            if (istenen && (!oynuyor || tek.getState() != Player.STARTED)) {
                try {
                    if (tek.getState() < Player.PREFETCHED) tek.prefetch();
                    tek.setMediaTime(0);
                    tek.start();
                    oynuyor = true;
                    sesBitis = 0;
                    sessizBas = simdi;
                } catch (Throwable t) {
                    yedegeGec();
                }
                return;
            }
            if (!istenen && oynuyor) {
                durdur();
                return;
            }
            if (!oynuyor) return;
            if ((sesBitis > 0 && simdi >= sesBitis) || (sesBitis == 0 && simdi - sessizBas >= SESSIZ_MS - 1500)) {
                try {
                    tek.setMediaTime(0); // sessizliğe dön (çalma sürer)
                    sesBitis = 0;
                    sessizBas = simdi;
                } catch (Throwable t) {
                    yedegeGec();
                }
            }
        } else if (yontem == TEK) {
            if (oynuyor && (!acik || !etkin || (sesBitis > 0 && simdi >= sesBitis))) durdur();
        }
    }

    private void durdur() {
        oynuyor = false;
        sesBitis = 0;
        try {
            if (tek.getState() == Player.STARTED) tek.stop();
        } catch (Throwable t) {
            // yok say
        }
    }

    /** Sürekli çalma desteklenmiyor: başa sar / başlat / durdur yöntemine geç. */
    private void yedegeGec() {
        durdur();
        yontem = TEK;
        try {
            durdurma = (StopTimeControl) tek.getControl("StopTimeControl");
        } catch (Throwable t) {
            durdurma = null;
        }
    }

    private void surekliCal(int id) {
        if (!oynuyor) {
            bakim(); // çalmayı başlat
            if (yontem != SUREKLI) {
                tekCal(id);
                return;
            }
        }
        try {
            tek.setMediaTime(basUs[id]); // çalarken sesin başına atla
            sesBitis = System.currentTimeMillis() + uzMs[id] + 30;
        } catch (Throwable t) {
            yedegeGec();
            tekCal(id);
        }
    }

    private void tekCal(int id) {
        try {
            if (tek.getState() == Player.STARTED) tek.stop();
            tek.setMediaTime(basUs[id]);
            if (durdurma != null) {
                try {
                    durdurma.setStopTime(basUs[id] + uzMs[id] * 1000L);
                } catch (Throwable t) {
                    durdurma = null;
                }
            }
            tek.start();
            oynuyor = true;
            sesBitis = System.currentTimeMillis() + uzMs[id] + 30;
        } catch (Throwable t) {
            // tek oynatıcı hiç çalışmıyor: ses başına oynatıcıya geç
            try {
                tek.close();
            } catch (Throwable t2) {
                // yok say
            }
            tek = null;
            oynuyor = false;
            yontem = AYRI;
            oynat(id);
        }
    }

    /** Son çalınan sesin oynatıcısı (AYRI yöntem; ses aygıtını yalnızca o tutar). */
    private int sonId = -1;

    private void oynat(int id) {
        if (veri[id] == null) return;
        if (sonId >= 0 && sonId != id && calar[sonId] != null) {
            try {
                if (calar[sonId].getState() == Player.STARTED) calar[sonId].stop();
            } catch (Throwable t) {
                // yok say
            }
            try {
                calar[sonId].deallocate();
            } catch (Throwable t) {
                kapat(sonId);
            }
        }
        sonId = id;
        for (int deneme = 0; deneme < 2; deneme++) {
            try {
                Player p = calar[id];
                if (p == null || p.getState() == Player.CLOSED) p = olustur(id);
                if (p.getState() == Player.STARTED) p.stop();
                if (p.getState() < Player.PREFETCHED) p.prefetch();
                try {
                    p.setMediaTime(0);
                } catch (Throwable t) {
                    kapat(id);
                    p = olustur(id);
                    p.prefetch();
                }
                p.start();
                return;
            } catch (Throwable t) {
                kapat(id);
            }
        }
    }

    private Player olustur(int id) throws Exception {
        Player p = Manager.createPlayer(new ByteArrayInputStream(veri[id]), "audio/x-wav");
        p.realize();
        seviye(p, EFEKT_SEVIYE);
        calar[id] = p;
        return p;
    }

    private void kapat(int id) {
        try {
            if (calar[id] != null) calar[id].close();
        } catch (Throwable t) {
            // yok say
        }
        calar[id] = null;
    }

    private final byte[][] veri = new byte[ADET][];

    private void hazirla() {
        int ara = SR * ARA_MS / 1000;
        int n = SR * (SESSIZ_MS + ON_MS) / 1000;
        float[][] parca = new float[ADET][];
        for (int i = 0; i < ADET; i++) {
            try {
                parca[i] = sentez(i);
                veri[i] = wav(parca[i]);
                n += parca[i].length + ara;
            } catch (Throwable t) {
                parca[i] = null;
            }
        }
        try {
            byte[] b = wavBasligi(n);
            for (int i = 44; i < b.length; i++) b[i] = (byte) 128; // sessizlik
            int k = SR * (SESSIZ_MS + ON_MS) / 1000;
            for (int i = 0; i < ADET; i++) {
                if (parca[i] == null) continue;
                basUs[i] = (long) k * 1000000L / SR;
                uzMs[i] = parca[i].length * 1000 / SR;
                ornekYaz(parca[i], b, 44 + k);
                k += parca[i].length + ara;
                parca[i] = null;
            }
            Player p = Manager.createPlayer(new ByteArrayInputStream(b), "audio/x-wav");
            p.realize();
            seviye(p, EFEKT_SEVIYE);
            p.prefetch();
            tek = p;
        } catch (Throwable t) {
            tek = null;
            yontem = AYRI;
        }
        muzikHazirla();
    }

    // ---------------------------------------------------------------- sentez
    private static final int SIN = 0, KARE = 1, UCGEN = 2, GURULTU = 3;
    private final Random rnd = new Random(7);

    private float[] tampon(int ms) {
        return new float[SR * ms / 1000];
    }

    /** f0'dan f1'e kayan ton; titreşim (vibrato) ve üstel sönüm ile. */
    private void ton(float[] b, int basMs, int uzMs, float f0, float f1, float ses, int dalga,
                     float vibHz, float vibDer) {
        int bas = SR * basMs / 1000, n = SR * uzMs / 1000;
        double faz = 0;
        float lp = 0;
        int atak = SR * 4 / 1000;
        for (int i = 0; i < n && bas + i < b.length; i++) {
            float t = (float) i / n;
            float f = f0 + (f1 - f0) * t;
            if (vibDer > 0) f += vibDer * (float) Math.sin(2 * Math.PI * vibHz * i / SR);
            faz += 2 * Math.PI * f / SR;
            float v;
            switch (dalga) {
                case KARE:
                    v = Math.sin(faz) >= 0 ? 0.6f : -0.6f;
                    break;
                case UCGEN: {
                    double p = (faz / (2 * Math.PI)) % 1.0;
                    v = (float) (p < 0.5 ? 4 * p - 1 : 3 - 4 * p);
                    break;
                }
                case GURULTU: {
                    float x = rnd.nextFloat() * 2 - 1;
                    lp += (x - lp) * (0.15f + 0.6f * (1 - t));
                    v = lp * 1.6f;
                    break;
                }
                default:
                    v = (float) Math.sin(faz);
            }
            float zarf = (1 - t);
            zarf = zarf * zarf;
            if (i < atak) zarf *= (float) i / atak;
            b[bas + i] += v * ses * zarf;
        }
    }

    private float[] sentez(int id) {
        float[] b;
        switch (id) {
            case ZIPLA:
                b = tampon(120);
                ton(b, 0, 120, 330, 780, 0.55f, SIN, 0, 0);
                ton(b, 0, 90, 330, 780, 0.15f, KARE, 0, 0);
                break;
            case YAY:
                b = tampon(320);
                ton(b, 0, 320, 180, 860, 0.6f, SIN, 28, 70);
                break;
            case TRAMB:
                b = tampon(460);
                ton(b, 0, 460, 150, 1050, 0.6f, SIN, 22, 90);
                ton(b, 0, 200, 300, 600, 0.12f, KARE, 0, 0);
                break;
            case KIRIK:
                b = tampon(190);
                ton(b, 0, 190, 0, 0, 0.75f, GURULTU, 0, 0);
                ton(b, 0, 70, 130, 70, 0.5f, SIN, 0, 0);
                break;
            case YILDIZ:
                b = tampon(200);
                ton(b, 0, 80, 1320, 1320, 0.45f, UCGEN, 0, 0);
                ton(b, 60, 140, 1760, 1760, 0.45f, UCGEN, 0, 0);
                break;
            case ROKET:
                b = tampon(650);
                ton(b, 0, 650, 0, 0, 0.6f, GURULTU, 0, 0);
                ton(b, 0, 650, 80, 170, 0.35f, KARE, 0, 0);
                break;
            case EZME:
                b = tampon(200);
                ton(b, 0, 70, 150, 90, 0.6f, KARE, 0, 0);
                ton(b, 40, 160, 420, 950, 0.5f, SIN, 0, 0);
                break;
            case VURUL:
                b = tampon(420);
                ton(b, 0, 420, 720, 110, 0.45f, KARE, 9, 40);
                break;
            case DUSUS:
                b = tampon(850);
                ton(b, 0, 850, 1150, 170, 0.5f, SIN, 0, 0);
                break;
            case TIK:
                b = tampon(30);
                ton(b, 0, 30, 1500, 1200, 0.3f, KARE, 0, 0);
                break;
            case KALKAN:
                b = tampon(260);
                ton(b, 0, 90, 660, 660, 0.45f, UCGEN, 0, 0);
                ton(b, 80, 90, 880, 880, 0.45f, UCGEN, 0, 0);
                ton(b, 160, 100, 1100, 1100, 0.45f, UCGEN, 0, 0);
                break;
            default: { // REKOR fanfarı
                b = tampon(720);
                int[] nota = {523, 659, 784, 1047};
                for (int i = 0; i < 4; i++) {
                    int uz = i == 3 ? 330 : 130;
                    ton(b, i * 120, uz, nota[i], nota[i], 0.4f, UCGEN, 0, 0);
                    ton(b, i * 120, uz, nota[i], nota[i], 0.1f, KARE, 0, 0);
                }
            }
        }
        return b;
    }

    private static byte[] wav(float[] s) {
        byte[] b = wavBasligi(s.length);
        ornekYaz(s, b, 44);
        return b;
    }

    /** 11 kHz, 8 bit, tek kanal WAV başlığı; örnekler için yer ayrılmış dizi döner. */
    private static byte[] wavBasligi(int n) {
        byte[] b = new byte[44 + n];
        yazAscii(b, 0, "RIFF");
        yaz32(b, 4, 36 + n);
        yazAscii(b, 8, "WAVE");
        yazAscii(b, 12, "fmt ");
        yaz32(b, 16, 16);
        yaz16(b, 20, 1);
        yaz16(b, 22, 1);
        yaz32(b, 24, SR);
        yaz32(b, 28, SR);
        yaz16(b, 32, 1);
        yaz16(b, 34, 8);
        yazAscii(b, 36, "data");
        yaz32(b, 40, n);
        return b;
    }

    private static void ornekYaz(float[] s, byte[] b, int o) {
        for (int i = 0; i < s.length; i++) {
            int v = (int) (s[i] * 120) + 128;
            if (v < 0) v = 0;
            if (v > 255) v = 255;
            b[o + i] = (byte) v;
        }
    }

    private static void yazAscii(byte[] b, int o, String s) {
        for (int i = 0; i < 4; i++) b[o + i] = (byte) s.charAt(i);
    }

    private static void yaz32(byte[] b, int o, int v) {
        b[o] = (byte) v;
        b[o + 1] = (byte) (v >> 8);
        b[o + 2] = (byte) (v >> 16);
        b[o + 3] = (byte) (v >> 24);
    }

    private static void yaz16(byte[] b, int o, int v) {
        b[o] = (byte) v;
        b[o + 1] = (byte) (v >> 8);
    }
}
