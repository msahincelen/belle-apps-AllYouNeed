package gokzip;

import java.lang.reflect.Field;

/**
 * Ekransız oynanabilirlik testi: basit bir yapay oyuncu Dunya'yı tam hızda oynatır.
 * Düşmanlar kalkanla etkisiz bırakılır; amaç platform üretiminin her zorlukta
 * adil (ulaşılabilir) olduğunu ve zorluk eğrisini ölçmektir.
 */
public class BotTest {
    static boolean rapor = true;

    static Field fPlat;
    static int genislik = 360;
    static int takilma = 0;
    static boolean sonOlu;

    public static void main(String[] a) throws Exception {
        fPlat = Dunya.class.getDeclaredField("plat");
        fPlat.setAccessible(true);
        int tekrar = a.length > 0 ? Integer.parseInt(a[0]) : 20;
        int toplamHata = 0;
        int[] gen = {360, 640};
        String[] mod = {"DIKEY (360)", "YATAY (640)"};
        for (int m = 0; m < 2; m++) {
            genislik = gen[m];
            System.out.println("-- " + mod[m]);
            toplamHata += olc(tekrar);
        }
        System.out.println(toplamHata == 0 ? "BOT TESTI GECTI" : "BOT TESTI: ulasilamayan platform supheli");
    }

    static int olc(int tekrar) throws Exception {
        int hedef = 40000; // normalize yükseklik (~800 m)
        String[] ad = {"Kolay", "Normal", "Zor"};
        int hata = 0;
        for (int z = 0; z < 3; z++) {
            int basarili = 0, dusen = 0;
            takilma = 0;
            long topH = 0;
            for (int t = 0; t < tekrar; t++) {
                sonOlu = false;
                int h = oyna(z, hedef, false);
                topH += h;
                if (h >= hedef) basarili++;
                if (sonOlu) dusen++;
            }
            System.out.println(ad[z] + ": " + tekrar + " kosu -> " + basarili + " ulasti (" + hedef + "), "
                    + takilma + " bot takildi, " + dusen + " dustu; ortalama yukseklik " + (topH / tekrar));
            // bot kusursuz değil; düşüşlerin %20'yi aşması üretimde sorun olabileceğini gösterir
            if (dusen > tekrar * 0.2) hata++;
        }
        for (int z = 0; z < 3; z++) {
            long topH = 0;
            for (int t = 0; t < tekrar; t++) topH += oyna(z, hedef, true);
            System.out.println(ad[z] + " (dusmanlar acik): ortalama " + (topH / tekrar));
        }
        return hata;
    }

    static int oyna(int z, int hedef, boolean dusmanlar) throws Exception {
        Dunya d = new Dunya(genislik, 480, z, 0, new Ses(), null, false);
        int adim = 0;
        float sonSekmeY = 0, sonSekmeX = 0;
        int sonTip = -1;
        float oncekiVy = 0;
        Dunya.Plat[] ps = (Dunya.Plat[]) fPlat.get(d);
        int sonIlerleme = 0;
        float enH = 0;
        while (!d.olu && d.yukseklik() < hedef && adim < 400000) {
            if (d.yukseklik() > enH + 1) { enH = d.yukseklik(); sonIlerleme = adim; }
            if (adim - sonIlerleme > 1500) { // 30 sn ilerleme yok: bot takıldı
                takilma++;
                if (rapor && !dusmanlar) {
                    float enYakin = 1e9f, dxY = 0;
                    for (int i = 0; i < ps.length; i++) {
                        Dunya.Plat p = ps[i];
                        if (!p.aktif || p.tip == Dunya.P_KIRIK || p.durum != 0) continue;
                        float dy = d.oy - p.y;
                        if (dy > 5 && dy < enYakin) {
                            enYakin = dy;
                            dxY = Math.abs(p.x + 32 - d.ox);
                            if (dxY > d.FW / 2) dxY = d.FW - dxY;
                        }
                    }
                    System.out.println("  takildi z=" + z + " h=" + (int) d.yukseklik() + " ustteki en yakin: dy=" + (int) enYakin + " dx=" + (int) dxY);
                }
                break;
            }
            if (!dusmanlar) d.kalkanSure = 5000;
            d.girdi = karar(d);
            d.guncelle();
            if (oncekiVy > 0 && d.ovy < 0) {
                sonSekmeY = d.oy;
                sonSekmeX = d.ox;
                sonTip = -1;
                for (int i = 0; i < ps.length; i++)
                    if (ps[i].aktif && Math.abs(ps[i].y - d.oy) < 1) sonTip = ps[i].tip;
            }
            oncekiVy = d.ovy;
            adim++;
        }
        if (d.olu && !dusmanlar && rapor) {
            // son sekmenin üstündeki en yakın kırık olmayan platform
            float enY = -1e9f; Dunya.Plat en = null;
            for (int i = 0; i < ps.length; i++) {
                Dunya.Plat p = ps[i];
                if (!p.aktif || p.tip == Dunya.P_KIRIK) continue;
                if (p.y < sonSekmeY - 1 && p.y > enY) { enY = p.y; en = p; }
            }
            if (en == null) {
                int akt = 0; float ust = 1e9f;
                for (int i = 0; i < ps.length; i++) if (ps[i].aktif) { akt++; if (ps[i].y < ust) ust = ps[i].y; }
                System.out.println("  olum(yok) z=" + z + " h=" + (int) d.yukseklik() + " aktif=" + akt + " sonSekmeY=" + (int) sonSekmeY
                        + " oy=" + (int) d.oy + " kamY=" + (int) d.kamY + " enUst=" + (int) ust + " sonTip=" + sonTip);
            }
            if (en != null) {
                float dx = Math.abs(en.x + 32 - sonSekmeX); if (dx > d.FW / 2) dx = d.FW - dx;
                System.out.println("  olum z=" + z + " h=" + (int) d.yukseklik() + " sonTip=" + sonTip + " sonraki: bosluk="
                        + (int) (sonSekmeY - en.y) + " dx=" + (int) dx + " tip=" + en.tip + " vx=" + (int) en.vx + " genlik=" + (int) en.genlik);
            }
        }
        sonOlu = d.olu;
        return (int) d.yukseklik();
    }

    /** Hedef platformu seçip ona doğru yönlenir. */
    static float karar(Dunya d) throws Exception {
        Dunya.Plat[] ps = (Dunya.Plat[]) fPlat.get(d);
        float G = 760, vy = d.ovy;
        float tepe = vy < 0 ? d.oy - vy * vy / (2 * G) : d.oy;
        Dunya.Plat en = null;
        for (int i = 0; i < ps.length; i++) {
            Dunya.Plat p = ps[i];
            if (!p.aktif || p.durum != 0 || p.tip == Dunya.P_KIRIK) continue;
            if (p.y < tepe + 6) continue;          // tepe noktasının üstünde: ulaşılamaz
            if (p.y > d.oy + 2 && vy < 0) {
                // yükselirken altımızda kalanlar da aday (geri düşüş)
            }
            if (p.y > d.kamY + 480) continue;
            // yatayda yetişilebilir mi? (iniş süresi x en yüksek hız)
            float fk = p.y - d.oy;
            float kk = vy * vy + 2 * G * fk;
            if (kk <= 0) continue;
            float tt = (-vy + (float) Math.sqrt(kk)) / G;
            float ddx = Math.abs(p.x + 32 + p.vx * tt - d.ox);
            if (ddx > d.FW / 2) ddx = d.FW - ddx;
            float maxV = d.genis ? 396 : 330;
            if (ddx - 30 > maxV * tt * 0.85f) continue;
            if (en == null || p.y < en.y) en = p;
        }
        if (en == null) return 0;
        // iniş anına kadar geçecek süre ve platformun o andaki konumu
        float fark = en.y - d.oy;
        float kok = vy * vy + 2 * G * fark;
        float t = kok > 0 ? (-vy + (float) Math.sqrt(kok)) / G : 0;
        float px = en.x;
        if (en.tip == Dunya.P_YATAY) {
            float vx = en.vx;
            float kalan = t;
            while (kalan > 0) {
                float adim = Math.min(kalan, 0.02f);
                px += vx * adim;
                if (px < en.solX) { px = en.solX; vx = -vx; }
                if (px > en.sagX) { px = en.sagX; vx = -vx; }
                kalan -= adim;
            }
        }
        float hedefX = px + 32;
        float dx = hedefX - d.ox;
        if (dx > d.FW / 2) dx -= d.FW;
        if (dx < -d.FW / 2) dx += d.FW;
        // gereken ortalama hız: varış süresine göre
        if (Math.abs(dx) < 4) return 0;
        if (t > 0.05f) {
            float gerek = dx / t / 330f;
            if (Math.abs(gerek) < 0.15f && Math.abs(dx) < 20) return 0;
        }
        float g = dx / 25f;
        return g > 1 ? 1 : (g < -1 ? -1 : g);
    }
}
