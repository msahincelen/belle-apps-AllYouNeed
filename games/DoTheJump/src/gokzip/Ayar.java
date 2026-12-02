package gokzip;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import javax.microedition.rms.RecordStore;

/** Ayarlar ve rekor tablosu; telefonda RMS ile kalıcı saklanır. */
final class Ayar {

    static final int LISTE = 5;
    private static final String DEPO = "GokZip1";
    private static final int SURUM = 2;

    int zorluk = 1;
    boolean ses = true;
    /** Arka plan müziği (ses açıkken). */
    boolean muzik = true;
    boolean titresim = true;
    /** 0: parmağı takip et, 1: ekranın sol/sağ yarısı */
    int dokunmatik = 0;
    /** 0: kapalı, 1: açık, 2: ters */
    int egim = 0;
    /** 0: normal (dar alan + yan paneller), 1: geniş (tam ekran, panelsiz), 2/3: telefon sola/sağa çevrili, oyun dik */
    int ekran = 0;
    /** Metin.TR / Metin.EN */
    int dil = Metin.varsayilan();

    final int[][] skor = new int[3][LISTE];
    final int[][] metre = new int[3][LISTE];
    /** zorluk başına ulaşılan en yüksek nokta (normalize piksel) */
    final int[] enYuksek = new int[3];

    void yukle() {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(DEPO, true);
            if (rs.getNumRecords() > 0) {
                byte[] b = rs.getRecord(1);
                DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
                int v = in.readByte();
                if (v == 1 || v == 2) {
                    zorluk = sinir(in.readByte(), 0, 2);
                    ses = in.readBoolean();
                    titresim = in.readBoolean();
                    dokunmatik = sinir(in.readByte(), 0, 1);
                    egim = sinir(in.readByte(), 0, 2);
                    if (v >= 2) {
                        dil = sinir(in.readByte(), 0, 1);
                        ekran = sinir(in.readByte(), 0, 3);
                    }
                    for (int z = 0; z < 3; z++) {
                        enYuksek[z] = in.readInt();
                        for (int i = 0; i < LISTE; i++) {
                            skor[z][i] = in.readInt();
                            metre[z][i] = in.readInt();
                        }
                    }
                    try {
                        muzik = in.readBoolean(); // sonradan eklendi; eski kayıtta yok
                    } catch (Throwable t) {
                        muzik = true;
                    }
                }
            }
        } catch (Throwable t) {
            // bozuk/eksik kayıt: varsayılanlarla devam
        } finally {
            kapat(rs);
        }
    }

    void kaydet() {
        RecordStore rs = null;
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bo);
            out.writeByte(SURUM);
            out.writeByte(zorluk);
            out.writeBoolean(ses);
            out.writeBoolean(titresim);
            out.writeByte(dokunmatik);
            out.writeByte(egim);
            out.writeByte(dil);
            out.writeByte(ekran);
            for (int z = 0; z < 3; z++) {
                out.writeInt(enYuksek[z]);
                for (int i = 0; i < LISTE; i++) {
                    out.writeInt(skor[z][i]);
                    out.writeInt(metre[z][i]);
                }
            }
            out.writeBoolean(muzik);
            out.flush();
            byte[] b = bo.toByteArray();
            rs = RecordStore.openRecordStore(DEPO, true);
            if (rs.getNumRecords() == 0) rs.addRecord(b, 0, b.length);
            else rs.setRecord(1, b, 0, b.length);
        } catch (Throwable t) {
            // depolama dolu vb.: oyun devam eder
        } finally {
            kapat(rs);
        }
    }

    /** Skoru tabloya ekler; sırasını (0..4) ya da listeye giremediyse -1 döndürür. */
    int ekle(int z, int s, int m, int yukseklik) {
        if (yukseklik > enYuksek[z]) enYuksek[z] = yukseklik;
        int sira = -1;
        for (int i = 0; i < LISTE; i++) {
            if (s > skor[z][i]) {
                sira = i;
                break;
            }
        }
        if (sira >= 0) {
            for (int i = LISTE - 1; i > sira; i--) {
                skor[z][i] = skor[z][i - 1];
                metre[z][i] = metre[z][i - 1];
            }
            skor[z][sira] = s;
            metre[z][sira] = m;
        }
        kaydet();
        return sira;
    }

    int rekor(int z) {
        return skor[z][0];
    }

    void rekorlariSil() {
        for (int z = 0; z < 3; z++) {
            enYuksek[z] = 0;
            for (int i = 0; i < LISTE; i++) {
                skor[z][i] = 0;
                metre[z][i] = 0;
            }
        }
        kaydet();
    }

    private static int sinir(int v, int a, int b) {
        return v < a ? a : (v > b ? b : v);
    }

    private static void kapat(RecordStore rs) {
        if (rs != null) {
            try {
                rs.closeRecordStore();
            } catch (Throwable t) {
                // yok say
            }
        }
    }
}
