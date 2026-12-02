package javax.microedition.media;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
/** Sahte Manager: her çağrıyı günlüğe yazan oynatıcılar üretir. */
public class Manager {
    public static final List<String> gunluk = new ArrayList<String>();
    public static boolean calarkenSarmaHatasi = false;
    public static int oynaticiSayisi = 0;
    public static synchronized void yaz(String s) { gunluk.add(System.currentTimeMillis() % 100000 + " " + s); }
    public static Player createPlayer(InputStream in, String tip) throws MediaException {
        oynaticiSayisi++;
        yaz("olustur " + tip);
        final int no = oynaticiSayisi;
        return new Player() {
            int durum = UNREALIZED;
            public void realize() { durum = REALIZED; yaz("p" + no + " realize"); }
            public void prefetch() { durum = PREFETCHED; yaz("p" + no + " prefetch"); }
            public void start() { durum = STARTED; yaz("p" + no + " start"); }
            public void stop() { durum = PREFETCHED; yaz("p" + no + " stop"); }
            public void deallocate() { durum = REALIZED; yaz("p" + no + " deallocate"); }
            public void close() { durum = CLOSED; yaz("p" + no + " close"); }
            public long setMediaTime(long t) throws MediaException {
                if (calarkenSarmaHatasi && durum == STARTED) throw new MediaException("desteklenmiyor");
                yaz("p" + no + " sar " + (t / 1000) + "ms" + (durum == STARTED ? " (calarken)" : ""));
                return t;
            }
            public int getState() { return durum; }
            public Control getControl(String s) {
                if (!s.equals("VolumeControl")) return null;
                return new javax.microedition.media.control.VolumeControl() {
                    public int setLevel(int l) { yaz("p" + no + " seviye " + l); return l; }
                    public int getLevel() { return 0; } public void setMute(boolean m) {} public boolean isMuted() { return false; }
                };
            }
            public void setLoopCount(int n) { yaz("p" + no + " dongu " + n); }
        };
    }
}
