package gokzip;

/**
 * Arka plan müziği: kodla üretilen, döngüye uygun 8 ölçülük bir MIDI parçası.
 * Vurmalı ve tiz çalgı yok: uzun tutulan yaylılar (ezgi), sıcak pad (akor) ve
 * kesintisiz synth bas. La minör, 126 vuruş/dk; bas sekizlikleri birbirine bağlı
 * çalar, akıcı ama aksiyon hissi veren bir itki yaratır. Kısık çalınır.
 */
final class Muzik {

    private static final int TPQ = 96;          // dörtlükte tik
    private static final int SEKIZLIK = TPQ / 2;
    private static final int OLCU = TPQ * 4;
    private static final int TEMPO_US = 476190; // 126 vuruş/dk

    // Am - F - C - G - Am - F - G - E
    private static final int[] KOK = {45, 41, 48, 43, 45, 41, 43, 40};
    private static final int[][] AKOR = {
            {57, 60, 64}, {57, 60, 65}, {55, 60, 64}, {55, 59, 62},
            {57, 60, 64}, {57, 60, 65}, {55, 59, 62}, {56, 59, 64}};
    // ezgi (yaylılar): ölçü başına {başlangıç sekizlik, uzunluk sekizlik, nota}; en tiz nota E5
    private static final int[][] EZGI = {
            {0, 4, 69, 4, 4, 72},
            {0, 4, 72, 4, 4, 69},
            {0, 4, 67, 4, 4, 72},
            {0, 8, 71},
            {0, 4, 76, 4, 4, 72},
            {0, 2, 74, 2, 2, 72, 4, 4, 69},
            {0, 4, 71, 4, 4, 74},
            {0, 8, 68}};

    // olay listesi: tik, sıra (kapatma önce), 3 bayt
    private static int[] tik, sira, b0, b1, b2;
    private static int n;

    private static void olay(int t, int s, int a, int b, int c) {
        tik[n] = t;
        sira[n] = s;
        b0[n] = a;
        b1[n] = b;
        b2[n] = c;
        n++;
    }

    private static void nota(int kanal, int nota, int bas, int uz, int guc) {
        olay(bas, 1, 0x90 | kanal, nota, guc);
        olay(bas + uz, 0, 0x80 | kanal, nota, 0);
    }

    static byte[] midi() {
        tik = new int[512];
        sira = new int[512];
        b0 = new int[512];
        b1 = new int[512];
        b2 = new int[512];
        n = 0;
        for (int o = 0; o < 8; o++) {
            int ob = o * OLCU;
            // pad: tüm ölçü boyunca tutulan akor
            for (int i = 0; i < 3; i++) nota(1, AKOR[o][i], ob, OLCU - 4, 42);
            // bas: birbirine bağlı sekizlikler, 3. ve 7. sekizlikte oktav
            for (int i = 0; i < 8; i++) {
                int nt = KOK[o] + ((i == 2 || i == 6) ? 12 : 0);
                nota(2, nt, ob + i * SEKIZLIK, SEKIZLIK - 2, i % 2 == 0 ? 64 : 52);
            }
            // ezgi: yaylılar, uzun notalar
            int[] e = EZGI[o];
            for (int i = 0; i + 2 < e.length; i += 3)
                nota(0, e[i + 2], ob + e[i] * SEKIZLIK, e[i + 1] * SEKIZLIK - 4, 56);
        }
        // tike göre sırala (aynı tikte kapatmalar önce)
        for (int i = 1; i < n; i++) {
            int t = tik[i], s = sira[i], x = b0[i], y = b1[i], z = b2[i];
            int j = i - 1;
            while (j >= 0 && (tik[j] > t || (tik[j] == t && sira[j] > s))) {
                tik[j + 1] = tik[j];
                sira[j + 1] = sira[j];
                b0[j + 1] = b0[j];
                b1[j + 1] = b1[j];
                b2[j + 1] = b2[j];
                j--;
            }
            tik[j + 1] = t;
            sira[j + 1] = s;
            b0[j + 1] = x;
            b1[j + 1] = y;
            b2[j + 1] = z;
        }
        byte[] iz = new byte[n * 6 + 64];
        int k = 0;
        // tempo, çalgılar (GM): 0 yaylılar, 1 sıcak pad, 2 synth bas
        k = yaz(iz, k, new int[]{0, 0xFF, 0x51, 3, TEMPO_US >> 16, (TEMPO_US >> 8) & 255, TEMPO_US & 255});
        k = yaz(iz, k, new int[]{0, 0xC0, 48, 0, 0xC1, 89, 0, 0xC2, 38});
        int onceki = 0;
        for (int i = 0; i < n; i++) {
            k = degisken(iz, k, tik[i] - onceki);
            onceki = tik[i];
            iz[k++] = (byte) b0[i];
            iz[k++] = (byte) b1[i];
            iz[k++] = (byte) b2[i];
        }
        k = degisken(iz, k, 8 * OLCU - onceki);
        k = yaz(iz, k, new int[]{0xFF, 0x2F, 0});
        byte[] m = new byte[22 + k];
        int[] baslik = {'M', 'T', 'h', 'd', 0, 0, 0, 6, 0, 0, 0, 1, 0, TPQ, 'M', 'T', 'r', 'k',
                (k >> 24) & 255, (k >> 16) & 255, (k >> 8) & 255, k & 255};
        for (int i = 0; i < 22; i++) m[i] = (byte) baslik[i];
        System.arraycopy(iz, 0, m, 22, k);
        tik = sira = b0 = b1 = b2 = null; // bir kez üretilir
        return m;
    }

    private static int yaz(byte[] b, int k, int[] v) {
        for (int i = 0; i < v.length; i++) b[k++] = (byte) v[i];
        return k;
    }

    private static int degisken(byte[] b, int k, int v) {
        if (v >= 0x200000) b[k++] = (byte) (0x80 | ((v >> 21) & 0x7f));
        if (v >= 0x4000) b[k++] = (byte) (0x80 | ((v >> 14) & 0x7f));
        if (v >= 0x80) b[k++] = (byte) (0x80 | ((v >> 7) & 0x7f));
        b[k++] = (byte) (v & 0x7f);
        return k;
    }

    private Muzik() {
    }
}
